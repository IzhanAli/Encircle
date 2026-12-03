package com.izhandroid.lenssearch

import android.app.Application
import android.content.Intent
import com.google.android.material.color.DynamicColors
import com.izhandroid.lenssearch.capture.ShotProvider
import com.izhandroid.lenssearch.capture.ShotVault
import com.izhandroid.lenssearch.ui.theme.FlexFonts

class LensSearchApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Wallpaper-based Material You colors on Android 12+; the blue/red/yellow palette
        // in values/colors.xml is the fallback everywhere else.
        DynamicColors.applyToActivitiesIfAvailable(this)
        FlexFonts.load(this)

        // Once a capture is gone, take back every read grant handed out for it.
        ShotVault.onDropped = { shot ->
            revokeUriPermission(ShotProvider.uriFor(this, shot), Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
