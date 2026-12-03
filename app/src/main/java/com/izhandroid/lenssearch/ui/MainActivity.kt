package com.izhandroid.lenssearch.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.izhandroid.lenssearch.R
import com.izhandroid.lenssearch.assist.Assistant
import com.izhandroid.lenssearch.assist.LensAssistService
import com.izhandroid.lenssearch.capture.LensHandoff
import com.izhandroid.lenssearch.settings.CaptureMode
import com.izhandroid.lenssearch.settings.Prefs
import com.izhandroid.lenssearch.ui.home.HomeActions
import com.izhandroid.lenssearch.ui.home.HomeScreen
import com.izhandroid.lenssearch.ui.home.HomeState
import com.izhandroid.lenssearch.ui.theme.LensTheme
import kotlinx.coroutines.launch

/** Setup checklist, then preferences: capture style, assistant settings and the setup guide. */
class MainActivity : ComponentActivity() {

    private val prefs by lazy { Prefs(this) }

    /** Set when the user leaves for assistant settings, so we can offer help if they come back unset. */
    private var visitedAssistantSettings = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            LensTheme {
                val snackbars = remember { SnackbarHostState() }
                val scope = rememberCoroutineScope()
                var state by remember { mutableStateOf(readState()) }
                val notSet = getString(R.string.snackbar_not_set)
                val help = getString(R.string.snackbar_open_guide)

                LifecycleResumeEffect(Unit) {
                    state = readState()
                    if (visitedAssistantSettings && !state.assistant) {
                        scope.launch {
                            val result = snackbars.showSnackbar(notSet, help, duration = SnackbarDuration.Long)
                            if (result == SnackbarResult.ActionPerformed) openGuide()
                        }
                    }
                    visitedAssistantSettings = false
                    onPauseOrDispose { }
                }

                HomeScreen(
                    state = state,
                    actions = HomeActions(
                        openSettings = {
                            visitedAssistantSettings = true
                            Assistant.openSettings(this)
                        },
                        openGuide = ::openGuide,
                        tryIt = {
                            if (!LensAssistService.capture()) toast(R.string.toast_not_assistant)
                        },
                        setMode = { mode: CaptureMode ->
                            prefs.captureMode = mode
                            state = state.copy(mode = mode)
                        },
                    ),
                    snackbars = snackbars,
                )
            }
        }
    }

    private fun readState() = HomeState(
        assistant = Assistant.isDefault(this),
        screenAccess = Assistant.screenAccess(this),
        lensInstalled = LensHandoff.findLens(this) != null,
        mode = prefs.captureMode,
    )

    private fun openGuide() = startActivity(Intent(this, HelpActivity::class.java))

    private fun toast(message: Int) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
