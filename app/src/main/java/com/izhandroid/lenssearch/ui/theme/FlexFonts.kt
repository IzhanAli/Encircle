package com.izhandroid.lenssearch.ui.theme

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.core.provider.FontRequest
import androidx.core.provider.FontsContractCompat
import com.izhandroid.lenssearch.ui.AppFonts
import com.izhandroid.lenssearch.util.Background
import java.io.File

/**
 * Roboto Flex for the Compose screens. The Google Fonts provider in Play services serves it as
 * one variable file, so it's fetched once, kept in app storage (no flash of the fallback font
 * on later launches) and instantiated per weight through its 'wght' axis. Display and text
 * sizes get separate families so large headings use Roboto Flex's tighter optical size.
 */
object FlexFonts {

    /** Text styles (titles, body, labels). Null until the font is available. */
    var text: FontFamily? by mutableStateOf(null)
        private set

    /** Display and headline styles. Null until the font is available. */
    var display: FontFamily? by mutableStateOf(null)
        private set

    private var started = false

    fun load(context: Context) {
        if (started) return
        started = true
        val app = context.applicationContext
        val file = File(app.noBackupFilesDir, "fonts/RobotoFlex.ttf")
        if (file.length() > 0) {
            publish(file)
            return
        }
        Background.execute {
            if (fetch(app, file)) Handler(Looper.getMainLooper()).post { publish(file) }
        }
    }

    private fun publish(file: File) {
        text = family(file, opticalSize = 14f)
        display = family(file, opticalSize = 48f)
    }

    private fun family(file: File, opticalSize: Float) = FontFamily(
        WEIGHTS.map { weight ->
            Font(
                file = file,
                weight = FontWeight(weight),
                variationSettings = FontVariation.Settings(
                    FontVariation.weight(weight),
                    FontVariation.Setting("opsz", opticalSize),
                ),
            )
        },
    )

    /** Downloads the font through the provider and copies it into [target]. Background thread. */
    private fun fetch(context: Context, target: File): Boolean = runCatching {
        val certs = AppFonts.providerCerts(context) ?: return false
        val request = FontRequest(AppFonts.PROVIDER_AUTHORITY, AppFonts.PROVIDER_PACKAGE, "name=Roboto Flex", listOf(certs))
        val result = FontsContractCompat.fetchFonts(context, null, request)
        if (result.statusCode != FontsContractCompat.FontFamilyResult.STATUS_OK) return false
        val font = result.fonts.firstOrNull { it.resultCode == FontsContractCompat.Columns.RESULT_CODE_OK } ?: return false
        target.parentFile?.mkdirs()
        val partial = File(target.parentFile, target.name + ".part")
        context.contentResolver.openInputStream(font.uri)?.use { input ->
            partial.outputStream().use { input.copyTo(it) }
        } ?: return false
        partial.renameTo(target)
    }.getOrDefault(false)

    private val WEIGHTS = listOf(400, 500, 600, 700, 800)
}
