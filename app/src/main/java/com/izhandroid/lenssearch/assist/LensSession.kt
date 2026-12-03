package com.izhandroid.lenssearch.assist

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.service.voice.VoiceInteractionSession
import android.util.Log
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import com.google.android.material.color.DynamicColors
import com.izhandroid.lenssearch.R
import com.izhandroid.lenssearch.capture.LensHandoff
import com.izhandroid.lenssearch.capture.ShotEncoder
import com.izhandroid.lenssearch.capture.ShotProvider
import com.izhandroid.lenssearch.capture.ShotVault
import com.izhandroid.lenssearch.databinding.SessionOverlayBinding
import com.izhandroid.lenssearch.settings.CaptureMode
import com.izhandroid.lenssearch.settings.Prefs
import com.izhandroid.lenssearch.ui.AppFonts
import com.izhandroid.lenssearch.ui.Motion
import com.izhandroid.lenssearch.util.Background

/**
 * One assist invocation. Android hands us a screenshot through [onHandleScreenshot]; we
 * encode it in memory, park it in [ShotVault] and hand Google Lens a content URI that
 * [ShotProvider] serves straight from RAM. Nothing is written to storage.
 */
class LensSession(context: Context) : VoiceInteractionSession(context) {

    private val ui: Context = DynamicColors.wrapContextIfAvailable(
        ContextThemeWrapper(context, R.style.Theme_LensSearch_Session),
    )
    private val density = context.resources.displayMetrics.density
    private val main = Handler(Looper.getMainLooper())

    private var views: SessionOverlayBinding? = null
    private var mode = CaptureMode.INSTANT
    private var screenshot: Bitmap? = null
    private var showing = false
    private var sending = false

    /** Bumped on every show/hide so async work from an earlier invocation is dropped. */
    private var generation = 0

    private val screenshotTimeout = Runnable {
        toast(R.string.toast_capture_timeout)
        hide()
    }

    init {
        // Must happen before the session window exists.
        setTheme(R.style.Theme_LensSearch_Session)
    }

    override fun onCreateContentView(): View {
        window.window?.let(::goEdgeToEdge)

        val binding = SessionOverlayBinding.inflate(LayoutInflater.from(ui))
        binding.stage.onRegionPicked = { region -> screenshot?.let { send(it, region) } }
        binding.wholeScreen.setOnClickListener { screenshot?.let { send(it, null) } }
        binding.close.setOnClickListener { hide() }
        binding.scrim.setOnClickListener { hide() }
        binding.captureOffClose.setOnClickListener { hide() }
        binding.captureOffSettings.setOnClickListener {
            Assistant.openSettings(context)
            hide()
        }
        ViewCompat.setOnApplyWindowInsetsListener(binding.overlayRoot) { _, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout(),
            )
            binding.controls.updatePadding(bottom = bars.bottom + dp(24))
            binding.captureOff.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                bottomMargin = bars.bottom + dp(16)
            }
            insets
        }
        AppFonts.applyTo(binding.root)
        views = binding
        return binding.root
    }

    override fun onShow(args: Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        showing = true
        sending = false
        generation++
        screenshot = null
        mode = Prefs(context).captureMode
        views?.resetOverlay()

        if (showFlags and SHOW_WITH_SCREENSHOT == 0) {
            showCaptureUnavailable()
        } else {
            main.postDelayed(screenshotTimeout, SCREENSHOT_TIMEOUT_MS)
        }
    }

    override fun onHandleScreenshot(screenshot: Bitmap?) {
        main.removeCallbacks(screenshotTimeout)
        if (!showing || sending || this.screenshot != null) return
        if (screenshot == null) {
            // "Use screenshot" is off, or the foreground app blocks capture.
            showCaptureUnavailable()
            return
        }
        this.screenshot = screenshot
        Prefs(context).captureVerified = true

        val binding = views
        if (mode == CaptureMode.CIRCLE && binding != null) {
            binding.stage.freeze(screenshot)
            binding.controls.enter()
        } else {
            send(screenshot, region = null)
        }
    }

    override fun onHide() {
        showing = false
        sending = false
        generation++
        main.removeCallbacks(screenshotTimeout)
        screenshot = null
        views?.resetOverlay()
        super.onHide()
    }

    override fun onDestroy() {
        main.removeCallbacks(screenshotTimeout)
        views?.stage?.release()
        views = null
        super.onDestroy()
    }

    private fun send(source: Bitmap, region: Rect?) {
        if (sending) return
        sending = true
        val ticket = generation
        views?.controls?.exit()

        Background.execute {
            val shot = runCatching { ShotVault.put(ShotEncoder.encode(source, region), ShotEncoder.MIME) }
                .onFailure { Log.w(TAG, "Encoding the capture failed", it) }
                .getOrNull()
            main.post { if (ticket == generation) deliver(shot) }
        }
    }

    private fun deliver(shot: ShotVault.Shot?) {
        if (shot == null) {
            toast(R.string.toast_capture_failed)
            hide()
            return
        }
        val launched = LensHandoff.launch(context, ShotProvider.uriFor(context, shot), shot.mimeType)
        if (!launched) {
            toast(R.string.toast_no_target)
            hide()
            return
        }
        val stage = views?.stage
        if (stage == null) hide() else stage.playHandoff { if (showing) hide() }
    }

    private fun showCaptureUnavailable() {
        val binding = views ?: run { hide(); return }
        binding.stage.release()
        binding.controls.isVisible = false
        binding.scrim.apply {
            animate().cancel()
            isVisible = true
            alpha = 0f
            animate().alpha(1f).setDuration(Motion.DURATION_MEDIUM).setInterpolator(Motion.STANDARD).start()
        }
        binding.captureOff.enter()
    }

    private fun SessionOverlayBinding.resetOverlay() {
        stage.release()
        listOf(controls, scrim, captureOff).forEach {
            it.animate().cancel()
            it.isVisible = false
        }
    }

    private fun View.enter() {
        animate().cancel()
        isVisible = true
        alpha = 0f
        translationY = dp(24).toFloat()
        animate().alpha(1f).translationY(0f)
            .setDuration(Motion.DURATION_MEDIUM)
            .setInterpolator(Motion.EMPHASIZED_DECELERATE)
            .start()
    }

    private fun View.exit() {
        animate().cancel()
        animate().alpha(0f).translationY(dp(16).toFloat())
            .setDuration(Motion.DURATION_SHORT)
            .setInterpolator(Motion.EMPHASIZED_ACCELERATE)
            .withEndAction { isVisible = false }
            .start()
    }

    private fun goEdgeToEdge(window: Window) {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        // The frozen screenshot must land exactly over the live screen: no window animation.
        window.setWindowAnimations(0)
        window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= 30) {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        // No-ops on Android 15+, where the window is always edge-to-edge and transparent.
        @Suppress("DEPRECATION")
        run {
            window.statusBarColor = Color.TRANSPARENT
            window.navigationBarColor = Color.TRANSPARENT
            if (Build.VERSION.SDK_INT >= 29) {
                window.isStatusBarContrastEnforced = false
                window.isNavigationBarContrastEnforced = false
            }
        }
    }

    private fun toast(@StringRes message: Int) =
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    private fun dp(value: Int): Int = (value * density).toInt()

    private companion object {
        const val TAG = "LensSession"
        const val SCREENSHOT_TIMEOUT_MS = 5_000L
    }
}
