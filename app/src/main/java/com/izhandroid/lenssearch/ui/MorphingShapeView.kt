package com.izhandroid.lenssearch.ui

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import android.view.animation.OvershootInterpolator
import androidx.core.content.ContextCompat
import androidx.core.graphics.withRotation
import androidx.core.graphics.withTranslation
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.toPath
import com.google.android.material.color.MaterialColors
import com.izhandroid.lenssearch.R
import kotlin.math.floor
import kotlin.math.min

/**
 * Hero mark: the Encircle Search glyph on a slowly spinning Material 3 Expressive shape that
 * morphs through [ExpressiveShapes]. Turns primary once the app is the assistant.
 */
class MorphingShapeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val shapes = ExpressiveShapes.cycle
    private val morphs = shapes.indices.map { Morph(shapes[it], shapes[(it + 1) % shapes.size]) }

    private val idleFill = MaterialColors.getColor(this, com.google.android.material.R.attr.colorTertiaryContainer)
    private val activeFill = MaterialColors.getColor(this, androidx.appcompat.R.attr.colorPrimary)
    private val idleGlyph = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnTertiaryContainer)
    private val activeGlyph = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnPrimary)

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = idleFill }
    private val glyph: Drawable = requireNotNull(ContextCompat.getDrawable(context, R.drawable.ic_lens_glyph)).mutate()
    private val path = Path()
    private val overshoot = OvershootInterpolator(1.6f)
    private val argb = ArgbEvaluator()

    private var clock = 0f
    private var activeAmount = 0f
    private var active = false

    /** One full trip through every shape; each step holds, then morphs with overshoot. */
    private val ticker = ValueAnimator.ofFloat(0f, shapes.size.toFloat()).apply {
        duration = STEP_MS * shapes.size
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            clock = it.animatedValue as Float
            invalidate()
        }
    }
    private var colorAnim: ValueAnimator? = null

    init {
        glyph.setTint(idleGlyph)
    }

    fun setActive(isActive: Boolean, animate: Boolean = true) {
        if (isActive == active) return
        active = isActive
        colorAnim?.cancel()
        val target = if (isActive) 1f else 0f
        if (!animate) {
            applyActive(target)
            return
        }
        colorAnim = ValueAnimator.ofFloat(activeAmount, target).apply {
            duration = Motion.DURATION_LONG
            interpolator = Motion.EMPHASIZED_DECELERATE
            addUpdateListener { applyActive(it.animatedValue as Float) }
            start()
        }
    }

    private fun applyActive(amount: Float) {
        activeAmount = amount
        fillPaint.color = argb.evaluate(amount, idleFill, activeFill) as Int
        glyph.setTint(argb.evaluate(amount, idleGlyph, activeGlyph) as Int)
        invalidate()
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        if (isVisible && ValueAnimator.areAnimatorsEnabled()) {
            if (ticker.isStarted) ticker.resume() else ticker.start()
        } else {
            ticker.pause()
        }
    }

    override fun onDetachedFromWindow() {
        ticker.cancel()
        colorAnim?.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val radius = min(width, height) / 2f
        if (radius <= 0f) return

        val step = floor(clock).toInt().coerceIn(0, morphs.lastIndex)
        val local = clock - step
        val progress = if (local < HOLD) 0f else overshoot.getInterpolation((local - HOLD) / (1f - HOLD))
        path.rewind()
        morphs[step].toPath(progress, path)

        val spin = clock / shapes.size * 360f * SPIN_TURNS
        canvas.withTranslation(width / 2f, height / 2f) {
            withRotation(spin) {
                // Leave room for the overshoot so the shape never clips.
                scale(radius * SHAPE_SCALE, radius * SHAPE_SCALE)
                drawPath(path, fillPaint)
            }
        }

        val glyphSize = (radius * 0.95f).toInt()
        val left = (width - glyphSize) / 2
        val top = (height - glyphSize) / 2
        glyph.setBounds(left, top, left + glyphSize, top + glyphSize)
        glyph.draw(canvas)
    }

    private companion object {
        const val STEP_MS = 2_600L
        const val HOLD = 0.55f
        const val SPIN_TURNS = 1.5f
        const val SHAPE_SCALE = 0.9f
    }
}
