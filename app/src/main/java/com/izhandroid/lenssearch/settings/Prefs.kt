package com.izhandroid.lenssearch.settings

import android.content.Context
import androidx.core.content.edit

enum class CaptureMode {
    /** Whole screen goes straight to Lens. */
    INSTANT,

    /** Screen freezes; the user circles a region and only that crop goes to Lens. */
    CIRCLE,
}

class Prefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    var captureMode: CaptureMode
        get() = prefs.getString(KEY_MODE, null)
            ?.let { name -> CaptureMode.entries.firstOrNull { it.name == name } }
            ?: CaptureMode.INSTANT
        set(value) = prefs.edit { putString(KEY_MODE, value.name) }

    /** Set once a screenshot has reached the app: screen access is confirmed to work. */
    var captureVerified: Boolean
        get() = prefs.getBoolean(KEY_VERIFIED, false)
        set(value) = prefs.edit { putBoolean(KEY_VERIFIED, value) }

    private companion object {
        const val FILE = "lens_search"
        const val KEY_MODE = "capture_mode"
        const val KEY_VERIFIED = "capture_verified"
    }
}
