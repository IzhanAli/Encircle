package com.izhandroid.lenssearch.ui

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Axis-aligned box in floating-point pixels. */
data class Box(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
}

/** Integer pixel box inside a bitmap. */
data class PixelBox(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top
}

/**
 * Turns a lasso stroke into the region sent to Lens. Pure math, no Android types, so the
 * rules are unit-tested on the JVM.
 */
object SelectionGeometry {

    /**
     * @param stroke bounds of the user's stroke, in view pixels.
     * @param tapX tapY where the gesture started; used when the stroke is just a tap.
     * @param minStroke strokes smaller than this on both axes count as a tap.
     * @param padding breathing room added around a drawn stroke.
     * @param tapFraction side of the square picked by a tap, as a fraction of the short view side.
     */
    fun pick(
        stroke: Box,
        tapX: Float,
        tapY: Float,
        viewWidth: Float,
        viewHeight: Float,
        minStroke: Float,
        padding: Float,
        tapFraction: Float = 0.4f,
    ): Box {
        val raw = if (stroke.width < minStroke && stroke.height < minStroke) {
            val half = min(viewWidth, viewHeight) * tapFraction / 2f
            Box(tapX - half, tapY - half, tapX + half, tapY + half)
        } else {
            Box(stroke.left - padding, stroke.top - padding, stroke.right + padding, stroke.bottom + padding)
        }
        return Box(
            left = raw.left.coerceIn(0f, viewWidth),
            top = raw.top.coerceIn(0f, viewHeight),
            right = raw.right.coerceIn(0f, viewWidth),
            bottom = raw.bottom.coerceIn(0f, viewHeight),
        )
    }

    /**
     * Maps a box in view pixels to screenshot pixels. The screenshot covers the whole display
     * ([displayWidth] x [displayHeight]); the view sits at ([offsetX], [offsetY]) on screen.
     * Returns null if the result would be empty or the sizes are degenerate (e.g. a view
     * that hasn't been laid out yet).
     */
    fun toBitmap(
        box: Box,
        offsetX: Float,
        offsetY: Float,
        displayWidth: Float,
        displayHeight: Float,
        bitmapWidth: Int,
        bitmapHeight: Int,
    ): PixelBox? {
        if (!(displayWidth > 0f && displayHeight > 0f) || bitmapWidth <= 0 || bitmapHeight <= 0) return null
        val sx = bitmapWidth / displayWidth
        val sy = bitmapHeight / displayHeight
        val left = ((box.left + offsetX) * sx).roundToInt().coerceIn(0, bitmapWidth)
        val top = ((box.top + offsetY) * sy).roundToInt().coerceIn(0, bitmapHeight)
        val right = ((box.right + offsetX) * sx).roundToInt().coerceIn(0, bitmapWidth)
        val bottom = ((box.bottom + offsetY) * sy).roundToInt().coerceIn(0, bitmapHeight)
        return PixelBox(left, top, max(left, right), max(top, bottom)).takeIf { it.width > 0 && it.height > 0 }
    }
}
