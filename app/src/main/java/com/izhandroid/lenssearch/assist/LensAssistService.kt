package com.izhandroid.lenssearch.assist

import android.os.Bundle
import android.service.voice.VoiceInteractionService
import android.service.voice.VoiceInteractionSession
import java.lang.ref.WeakReference

/**
 * Bound permanently by the system while Encircle Search is the digital assistant. Each assist
 * gesture spins up a [LensSession] through [LensSessionService].
 */
class LensAssistService : VoiceInteractionService() {

    override fun onReady() {
        super.onReady()
        running = WeakReference(this)
    }

    override fun onShutdown() {
        running = null
        super.onShutdown()
    }

    companion object {
        @Volatile
        private var running: WeakReference<LensAssistService>? = null

        /**
         * Starts a capture as if the user made the assist gesture. Returns false when the
         * service isn't the active assistant (the system only binds the active one).
         */
        fun capture(): Boolean {
            val service = running?.get() ?: return false
            service.showSession(
                Bundle(),
                VoiceInteractionSession.SHOW_WITH_ASSIST or VoiceInteractionSession.SHOW_WITH_SCREENSHOT,
            )
            return true
        }
    }
}
