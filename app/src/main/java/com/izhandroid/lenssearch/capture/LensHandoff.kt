package com.izhandroid.lenssearch.capture

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipDescription
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.izhandroid.lenssearch.R
import com.izhandroid.lenssearch.util.queryActivities

/** Finds Google Lens on the device and hands it a capture URI through ACTION_SEND. */
object LensHandoff {
    private const val TAG = "LensHandoff"

    /** Lens ships inside the Google app; the standalone Lens package is a fallback. */
    private val LENS_HOSTS = listOf(
        "com.google.android.googlequicksearchbox",
        "com.google.ar.lens",
    )

    data class Target(val component: ComponentName, val appLabel: CharSequence)

    fun findLens(context: Context): Target? {
        val pm = context.packageManager
        for (host in LENS_HOSTS) {
            val probe = Intent(Intent.ACTION_SEND).setType(ShotEncoder.MIME).setPackage(host)
            val matches = pm.queryActivities(probe)
            // The Google app exposes several image share targets; prefer the Lens one.
            val pick = matches.firstOrNull { it.activityInfo.name.contains("lens", ignoreCase = true) }
                ?: matches.firstOrNull()
                ?: continue
            val info = pick.activityInfo
            return Target(ComponentName(info.packageName, info.name), info.applicationInfo.loadLabel(pm))
        }
        return null
    }

    /**
     * Starts Lens with a read grant on [uri]. Falls back to the system chooser when Lens is
     * missing. Returns false only if nothing could be started.
     */
    fun launch(context: Context, uri: Uri, mimeType: String): Boolean {
        val send = Intent(Intent.ACTION_SEND)
            .setType(mimeType)
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        // ClipData carries the URI grant reliably across ACTION_SEND.
        send.clipData = ClipData(ClipDescription(context.getString(R.string.app_name), arrayOf(mimeType)), ClipData.Item(uri))

        val lens = findLens(context)
        if (lens != null) {
            // Lens's share screen is a trampoline: the intent's grant dies when it finishes,
            // sometimes before Lens's main screen (another process) has read the image. An
            // app-held grant survives until LensSearchApp revokes it when the capture is dropped.
            context.grantUriPermission(lens.component.packageName, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val attempts = buildList {
            lens?.let { add(Intent(send).setComponent(it.component)) }
            add(
                Intent.createChooser(send, context.getString(R.string.chooser_title))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
        for (intent in attempts) {
            try {
                context.startActivity(intent)
                return true
            } catch (e: ActivityNotFoundException) {
                Log.w(TAG, "Could not start ${intent.component ?: "chooser"}", e)
            } catch (e: SecurityException) {
                Log.w(TAG, "Not allowed to start ${intent.component ?: "chooser"}", e)
            }
        }
        return false
    }
}
