package com.izhandroid.lenssearch.assist

import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.voice.VoiceInteractionService
import com.izhandroid.lenssearch.settings.Prefs

/** Digital-assistant role status and the settings screens that control it. */
object Assistant {

    fun isDefault(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= 29) {
            context.getSystemService(RoleManager::class.java)
                ?.isRoleHeld(RoleManager.ROLE_ASSISTANT) == true
        } else {
            runCatching {
                VoiceInteractionService.isActiveService(
                    context,
                    ComponentName(context, LensAssistService::class.java),
                )
            }.getOrDefault(false)
        }

    /**
     * Whether "Use screenshot" is on: the only switch capture needs (Settings ties it to
     * "Use text from screen" on its own). Phones that don't let apps read the setting give
     * null; then a capture that succeeded ([Prefs.captureVerified]) is the proof.
     */
    fun screenAccess(context: Context): Boolean? {
        val fromSettings = runCatching {
            Settings.Secure.getInt(context.contentResolver, KEY_SCREENSHOT, 1) == 1
        }.getOrNull()
        return fromSettings ?: if (Prefs(context).captureVerified) true else null
    }

    private const val KEY_SCREENSHOT = "assist_screenshot_enabled"

    /**
     * The assistant role can't be requested programmatically, so send the user to the
     * "Digital assistant app" page, which also holds the "Use screenshot" toggle.
     */
    fun openSettings(context: Context) {
        val actions = listOf(
            Settings.ACTION_VOICE_INPUT_SETTINGS,
            Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS,
            Settings.ACTION_SETTINGS,
        )
        for (action in actions) {
            try {
                context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (_: ActivityNotFoundException) {
                // try the next, broader screen
            }
        }
    }
}
