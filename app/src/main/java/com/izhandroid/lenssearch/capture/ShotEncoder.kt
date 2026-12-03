package com.izhandroid.lenssearch.capture

import android.graphics.Bitmap
import android.graphics.Rect
import java.io.ByteArrayOutputStream

/** Turns the assist screenshot into image bytes entirely in memory. */
object ShotEncoder {
    const val MIME = "image/jpeg"
    private const val QUALITY = 92

    /** Encodes [source], optionally cropped to [crop] (in bitmap pixels). Run off the main thread. */
    fun encode(source: Bitmap, crop: Rect? = null): ByteArray {
        val bitmap = if (crop == null) source else cropOf(source, crop)
        try {
            val out = ByteArrayOutputStream(maxOf(64 * 1024, bitmap.width * bitmap.height / 4))
            check(bitmap.compress(Bitmap.CompressFormat.JPEG, QUALITY, out)) { "JPEG encoding failed" }
            return out.toByteArray()
        } finally {
            if (bitmap !== source) bitmap.recycle()
        }
    }

    private fun cropOf(source: Bitmap, crop: Rect): Bitmap {
        val region = Rect(crop)
        require(region.intersect(0, 0, source.width, source.height)) { "Crop lies outside the screenshot" }
        // Assist screenshots are often HARDWARE bitmaps; copy to a CPU bitmap before cropping.
        val readable = if (source.config == Bitmap.Config.HARDWARE) {
            source.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            source
        }
        val cropped = Bitmap.createBitmap(readable, region.left, region.top, region.width(), region.height())
        if (readable !== source && readable !== cropped) readable.recycle()
        return cropped
    }
}
