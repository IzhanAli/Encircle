package com.izhandroid.lenssearch.capture

import android.content.ClipDescription
import android.content.ContentProvider
import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.content.res.AssetFileDescriptor
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import android.util.Log
import androidx.annotation.RequiresApi
import java.io.FileNotFoundException
import java.io.IOException

/**
 * Serves captures from [ShotVault] to whoever holds a URI grant (Lens), straight from RAM.
 *
 * On Android 11+ each open gets an anonymous memfd: RAM-backed, seekable and sized, so
 * receivers that stat or seek the file work, yet nothing exists on any filesystem. Older
 * versions fall back to a pipe.
 */
class ShotProvider : ContentProvider() {

    override fun onCreate(): Boolean = true

    override fun getType(uri: Uri): String? = shotFor(uri)?.mimeType

    override fun getStreamTypes(uri: Uri, mimeTypeFilter: String): Array<String>? =
        shotFor(uri)?.mimeType
            ?.takeIf { ClipDescription.compareMimeTypes(it, mimeTypeFilter) }
            ?.let { arrayOf(it) }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? {
        val shot = shotFor(uri) ?: return null
        val columns = (projection ?: DEFAULT_COLUMNS).filter { it in SUPPORTED_COLUMNS }.toTypedArray()
        return MatrixCursor(columns, 1).apply {
            addRow(
                columns.map { column ->
                    when (column) {
                        OpenableColumns.DISPLAY_NAME -> shot.displayName
                        OpenableColumns.SIZE -> shot.size
                        else -> shot.mimeType
                    }
                },
            )
        }
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor =
        open(requireReadable(uri, mode))

    override fun openAssetFile(uri: Uri, mode: String): AssetFileDescriptor {
        val shot = requireReadable(uri, mode)
        val fd = open(shot)
        val seekable = fd.statSize >= 0
        return AssetFileDescriptor(fd, 0, if (seekable) shot.size else AssetFileDescriptor.UNKNOWN_LENGTH)
    }

    private fun requireReadable(uri: Uri, mode: String): ShotVault.Shot {
        if (mode != "r") throw SecurityException("Captures are read-only")
        return shotFor(uri) ?: throw FileNotFoundException("Capture expired or unknown")
    }

    private fun open(shot: ShotVault.Shot): ParcelFileDescriptor {
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                return memoryFile(shot)
            } catch (e: ErrnoException) {
                Log.w(TAG, "memfd unavailable, streaming through a pipe", e)
            } catch (e: IOException) {
                Log.w(TAG, "memfd unavailable, streaming through a pipe", e)
            }
        }
        return pipe(shot)
    }

    @RequiresApi(30)
    private fun memoryFile(shot: ShotVault.Shot): ParcelFileDescriptor {
        val fd = Os.memfd_create(shot.displayName, OsConstants.MFD_CLOEXEC)
        try {
            var written = 0
            while (written < shot.bytes.size) {
                written += Os.write(fd, shot.bytes, written, shot.bytes.size - written)
            }
            Os.lseek(fd, 0, OsConstants.SEEK_SET)
            return ParcelFileDescriptor.dup(fd)
        } finally {
            runCatching { Os.close(fd) }
        }
    }

    private fun pipe(shot: ShotVault.Shot): ParcelFileDescriptor {
        val (reader, writer) = ParcelFileDescriptor.createPipe()
        Thread({
            try {
                ParcelFileDescriptor.AutoCloseOutputStream(writer).use { it.write(shot.bytes) }
            } catch (e: IOException) {
                Log.d(TAG, "Reader closed the pipe early", e)
            }
        }, "lens-shot-pipe").start()
        return reader
    }

    private fun shotFor(uri: Uri): ShotVault.Shot? {
        val segments = uri.pathSegments
        if (segments.size != 2 || segments[0] != PATH) return null
        val id = ShotNames.idFrom(segments[1]) ?: return null
        return ShotVault.get(id)
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? =
        throw UnsupportedOperationException("Read-only provider")

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException("Read-only provider")

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException("Read-only provider")

    companion object {
        private const val TAG = "ShotProvider"
        private const val PATH = "shot"
        private val DEFAULT_COLUMNS = arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        private val SUPPORTED_COLUMNS = setOf(
            OpenableColumns.DISPLAY_NAME,
            OpenableColumns.SIZE,
            MediaStore.MediaColumns.MIME_TYPE,
        )

        fun uriFor(context: Context, shot: ShotVault.Shot): Uri = Uri.Builder()
            .scheme(ContentResolver.SCHEME_CONTENT)
            .authority("${context.packageName}.shots")
            .appendPath(PATH)
            .appendPath(shot.displayName)
            .build()
    }
}
