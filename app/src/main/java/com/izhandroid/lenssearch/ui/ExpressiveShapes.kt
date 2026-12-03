package com.izhandroid.lenssearch.ui

import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.star

/**
 * Material 3 Expressive-style shapes built on the public graphics-shapes API (MDC's own
 * MaterialShapes catalog is library-restricted). All are centered on the origin with an
 * outer radius of 1, so they morph and scale together.
 */
object ExpressiveShapes {
    val cookie9: RoundedPolygon = RoundedPolygon.star(9, 1f, 0.8f, CornerRounding(0.4f), CornerRounding(0.4f))
    val softBurst: RoundedPolygon = RoundedPolygon.star(12, 1f, 0.78f, CornerRounding(0.12f), CornerRounding(0.12f))
    val flower: RoundedPolygon = RoundedPolygon.star(6, 1f, 0.7f, CornerRounding(0.42f), CornerRounding(0.18f))
    val sunny: RoundedPolygon = RoundedPolygon.star(8, 1f, 0.86f, CornerRounding(0.12f), CornerRounding(0.12f))
    val pentagon: RoundedPolygon = RoundedPolygon(5, 1f, 0f, 0f, CornerRounding(0.45f))
    val cookie12: RoundedPolygon = RoundedPolygon.star(12, 1f, 0.85f, CornerRounding(0.3f), CornerRounding(0.3f))

    /** The order the hero morphs through, looping back to the first. */
    val cycle: List<RoundedPolygon> = listOf(cookie9, softBurst, flower, sunny, pentagon, cookie12)
}
