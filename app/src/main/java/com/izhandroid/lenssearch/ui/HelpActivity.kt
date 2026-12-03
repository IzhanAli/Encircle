package com.izhandroid.lenssearch.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.os.Build
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.izhandroid.lenssearch.R
import com.izhandroid.lenssearch.assist.Assistant
import com.izhandroid.lenssearch.assist.LensAssistService
import com.izhandroid.lenssearch.assist.PhoneBrand
import com.izhandroid.lenssearch.assist.RoleStubRecognitionService
import com.izhandroid.lenssearch.ui.help.HelpContent
import com.izhandroid.lenssearch.ui.help.HelpScreen
import com.izhandroid.lenssearch.ui.theme.LensTheme

/** Setup guide for phones that hide the digital-assistant setting. */
class HelpActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val content = HelpContent(
            phone = PhoneBrand.detect(Build.MANUFACTURER, Build.BRAND),
            roleCommands = roleCommands(),
            screenCommands = listOf(
                "adb shell settings put secure assist_structure_enabled 1",
                "adb shell settings put secure assist_screenshot_enabled 1",
            ),
        )
        setContent {
            LensTheme {
                HelpScreen(
                    content = content,
                    onBack = ::finish,
                    openSettings = { Assistant.openSettings(this) },
                    copy = ::copy,
                )
            }
        }
    }

    /** The role command needs Android 10+; Android 9 predates roles and uses secure settings. */
    private fun roleCommands(): List<String> =
        if (Build.VERSION.SDK_INT >= 29) {
            listOf("adb shell cmd role add-role-holder android.app.role.ASSISTANT $packageName")
        } else {
            val assistant = ComponentName(this, LensAssistService::class.java).flattenToShortString()
            val recognizer = ComponentName(this, RoleStubRecognitionService::class.java).flattenToShortString()
            listOf(
                "adb shell settings put secure assistant $assistant",
                "adb shell settings put secure voice_interaction_service $assistant",
                "adb shell settings put secure voice_recognition_service $recognizer",
            )
        }

    private fun copy(command: String) {
        getSystemService(ClipboardManager::class.java)
            .setPrimaryClip(ClipData.newPlainText(getString(R.string.help_adb_clip_label), command))
        // Android 13+ shows its own copy confirmation.
        if (Build.VERSION.SDK_INT < 33) Toast.makeText(this, R.string.help_adb_copied, Toast.LENGTH_SHORT).show()
        window.decorView.performHapticFeedback(
            if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY,
        )
    }
}
