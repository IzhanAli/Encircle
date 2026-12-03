package com.izhandroid.lenssearch.assist

import android.content.Intent
import android.os.RemoteException
import android.speech.RecognitionService
import android.speech.SpeechRecognizer

/**
 * Android only grants the assistant role to apps whose voice-interaction service declares
 * a RecognitionService, so this exists purely to qualify. Encircle Search does no speech
 * recognition and holds no microphone permission; on the versions tested (Android 13 and
 * 17) the system keeps the user's existing recognizer as the default anyway. Any request
 * that does land here is refused immediately.
 */
class RoleStubRecognitionService : RecognitionService() {

    override fun onStartListening(recognizerIntent: Intent, listener: Callback) {
        try {
            listener.error(SpeechRecognizer.ERROR_CLIENT)
        } catch (_: RemoteException) {
            // The caller is already gone.
        }
    }

    override fun onStopListening(listener: Callback) = Unit

    override fun onCancel(listener: Callback) = Unit
}
