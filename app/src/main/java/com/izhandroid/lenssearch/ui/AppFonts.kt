package com.izhandroid.lenssearch.ui

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.provider.FontRequest
import androidx.core.provider.FontsContractCompat
import androidx.core.view.children
import com.izhandroid.lenssearch.R
import com.izhandroid.lenssearch.util.Background
import java.lang.ref.WeakReference

/**
 * Roboto Flex for the View-based capture overlay (the settings screens use FlexFonts in
 * Compose), fetched from the Google Fonts provider in Play services. Roboto Flex is a variable font, so one file covers every weight:
 * each view keeps the weight its style asked for by setting the font's 'wght' axis (and
 * 'opsz' from its text size). Without the provider, the theme font stays.
 */
object AppFonts {
    private const val FAMILY = "Roboto Flex"
    const val PROVIDER_AUTHORITY = "com.google.android.gms.fonts"
    const val PROVIDER_PACKAGE = "com.google.android.gms"

    /** One request is enough for a variable font; weights come from the 'wght' axis. */
    private val WEIGHTS = intArrayOf(400)

    private val loaded = HashMap<Int, Typeface>()
    private val pending = HashSet<Int>()
    private val roots = mutableListOf<WeakReference<View>>()

    /** Applies Roboto Flex under [root] now and again as more weights arrive. Main thread only. */
    fun applyTo(root: View) {
        roots.removeAll { it.get() == null || it.get() === root }
        roots += WeakReference(root)
        restyle(root)
        requestMissing(root.context.applicationContext)
    }

    private fun requestMissing(context: Context) {
        val certs = providerCerts(context) ?: return
        for (weight in WEIGHTS) {
            if (weight in loaded || !pending.add(weight)) continue
            val request = FontRequest(PROVIDER_AUTHORITY, PROVIDER_PACKAGE, "name=$FAMILY&weight=$weight", listOf(certs))
            FontsContractCompat.requestFont(
                context,
                request,
                Typeface.NORMAL,
                Background,
                ContextCompat.getMainExecutor(context),
                object : FontsContractCompat.FontRequestCallback() {
                    override fun onTypefaceRetrieved(typeface: Typeface) {
                        pending -= weight
                        loaded[weight] = typeface
                        roots.forEach { ref -> ref.get()?.let(::restyle) }
                    }

                    override fun onTypefaceRequestFailed(reason: Int) {
                        pending -= weight
                    }
                },
            )
        }
    }

    private fun restyle(view: View) {
        if (view is TextView && view.getTag(R.id.font_keep) == null) {
            val wanted = (view.getTag(R.id.font_weight) as? Int)
                ?: (view.typeface?.weight ?: 400).also { view.setTag(R.id.font_weight, it) }
            nearestLoaded(wanted)?.let { face ->
                // The provider's file is variable with a 400 default instance; the weight must
                // come from the 'wght' axis. Optical size follows the text size so display
                // text gets Roboto Flex's tighter large-size forms.
                val opticalSize = (view.textSize / view.resources.displayMetrics.density).coerceIn(8f, 144f)
                val axes = "'wght' $wanted, 'opsz' ${opticalSize.toInt()}"
                val applied = face to axes
                if (view.getTag(R.id.font_applied) != applied) {
                    // setFontVariationSettings derives a new typeface from the current one and
                    // skips unchanged settings, so clear it, swap the base, then set the axes.
                    view.fontVariationSettings = null
                    view.typeface = face
                    view.fontVariationSettings = axes
                    view.setTag(R.id.font_applied, applied)
                }
            }
        }
        if (view is ViewGroup) view.children.forEach(::restyle)
    }

    /** Nearest loaded cut; ties (e.g. Material's 500 between 400 and 600) go to the heavier one. */
    private fun nearestLoaded(weight: Int): Typeface? =
        loaded.entries
            .minWithOrNull(compareBy<Map.Entry<Int, Typeface>>({ kotlin.math.abs(it.key - weight) }, { -it.key }))
            ?.value

    /**
     * The provider is verified against the signing certificate of the installed Play
     * services package (a system app whose package name can't be claimed by anything else).
     */
    @Suppress("DEPRECATION")
    fun providerCerts(context: Context): List<ByteArray>? {
        val signatures = try {
            context.packageManager.getPackageInfo(PROVIDER_PACKAGE, PackageManager.GET_SIGNATURES).signatures
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
        return signatures?.map { it.toByteArray() }?.takeIf { it.isNotEmpty() }
    }
}
