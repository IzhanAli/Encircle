package com.izhandroid.lenssearch.capture

import android.os.Handler
import android.os.Looper
import java.util.UUID

/**
 * Holds the most recent capture in memory only. A new capture replaces the old one, and
 * every capture is dropped after [TTL_MS] so Lens can re-read it briefly but it never lingers.
 */
object ShotVault {
    const val TTL_MS = 10 * 60 * 1000L

    class Shot internal constructor(val id: String, val bytes: ByteArray, val mimeType: String) {
        val displayName: String get() = ShotNames.displayName(id, mimeType)
        val size: Long get() = bytes.size.toLong()
    }

    /** Runs on the main thread whenever a capture is replaced, expires or is cleared. */
    @Volatile
    var onDropped: ((Shot) -> Unit)? = null

    @Volatile
    private var current: Shot? = null
    private val main = Handler(Looper.getMainLooper())
    private val expire = Runnable { drop() }

    fun put(bytes: ByteArray, mimeType: String): Shot {
        val shot = Shot(newId(), bytes, mimeType)
        val previous = current
        current = shot
        main.removeCallbacks(expire)
        main.postDelayed(expire, TTL_MS)
        previous?.let { main.post { onDropped?.invoke(it) } }
        return shot
    }

    fun get(id: String): Shot? = current?.takeIf { it.id == id }

    fun clear() {
        main.removeCallbacks(expire)
        drop()
    }

    private fun drop() {
        val dropped = current ?: return
        current = null
        main.post { onDropped?.invoke(dropped) }
    }

    private fun newId(): String = UUID.randomUUID().toString().replace("-", "").take(20)
}
