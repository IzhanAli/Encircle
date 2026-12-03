package com.izhandroid.lenssearch

import com.izhandroid.lenssearch.ui.Box
import com.izhandroid.lenssearch.ui.PixelBox
import com.izhandroid.lenssearch.ui.SelectionGeometry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SelectionGeometryTest {

    private fun pick(stroke: Box, tapX: Float = 0f, tapY: Float = 0f) = SelectionGeometry.pick(
        stroke = stroke,
        tapX = tapX,
        tapY = tapY,
        viewWidth = 1000f,
        viewHeight = 2000f,
        minStroke = 50f,
        padding = 20f,
        tapFraction = 0.4f,
    )

    @Test
    fun drawnStrokeIsPadded() {
        assertEquals(Box(80f, 180f, 420f, 520f), pick(Box(100f, 200f, 400f, 500f)))
    }

    @Test
    fun paddedStrokeIsClampedToTheView() {
        assertEquals(Box(0f, 0f, 1000f, 320f), pick(Box(5f, 10f, 995f, 300f)))
    }

    @Test
    fun tapPicksSquareAroundTheTouchPoint() {
        // 40% of the short side (1000) = 400 → ±200 around the tap.
        assertEquals(Box(300f, 800f, 700f, 1200f), pick(Box(500f, 1000f, 510f, 1005f), tapX = 500f, tapY = 1000f))
    }

    @Test
    fun tapNearAnEdgeIsClamped() {
        assertEquals(Box(0f, 0f, 250f, 250f), pick(Box(50f, 50f, 50f, 50f), tapX = 50f, tapY = 50f))
    }

    @Test
    fun longThinStrokeIsNotTreatedAsATap() {
        // Only 10px tall but 300px wide: a deliberate underline, not a tap.
        assertEquals(Box(80f, 480f, 420f, 530f), pick(Box(100f, 500f, 400f, 510f)))
    }

    @Test
    fun viewBoxMapsToBitmapPixelsWithOffsetAndScale() {
        // Half-resolution screenshot of a 1080x2400 display; view starts 100px down.
        val mapped = SelectionGeometry.toBitmap(
            box = Box(100f, 100f, 300f, 500f),
            offsetX = 0f,
            offsetY = 100f,
            displayWidth = 1080f,
            displayHeight = 2400f,
            bitmapWidth = 540,
            bitmapHeight = 1200,
        )
        assertEquals(PixelBox(50, 100, 150, 300), mapped)
    }

    @Test
    fun unmeasuredDisplayMapsToNullInsteadOfCrashing() {
        // Regression: a session view not yet laid out reported a 0x0 display → NaN crop.
        for ((w, h) in listOf(0f to 0f, 0f to 2400f, Float.NaN to 2400f)) {
            val mapped = SelectionGeometry.toBitmap(
                box = Box(0f, 0f, 100f, 100f),
                offsetX = 0f,
                offsetY = 0f,
                displayWidth = w,
                displayHeight = h,
                bitmapWidth = 1080,
                bitmapHeight = 2400,
            )
            assertNull(mapped)
        }
    }

    @Test
    fun boxOutsideTheBitmapMapsToNull() {
        val mapped = SelectionGeometry.toBitmap(
            box = Box(2000f, 3000f, 2100f, 3100f),
            offsetX = 0f,
            offsetY = 0f,
            displayWidth = 1080f,
            displayHeight = 2400f,
            bitmapWidth = 1080,
            bitmapHeight = 2400,
        )
        assertNull(mapped)
    }
}
