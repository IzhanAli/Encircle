package com.izhandroid.lenssearch.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.TimeInterpolator
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.os.Build
import android.util.AttributeSet
import android.util.DisplayMetrics
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.RoundedCorner
import android.view.View
import android.view.animation.LinearInterpolator
import android.view.animation.OvershootInterpolator
import com.google.android.material.color.MaterialColors
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

/**
 * Full-screen canvas for the assist session:
 *  - Circle mode: shows the frozen screenshot exactly over the live screen, lets the user
 *    lasso or tap a region, then animates a selection frame and reports the region.
 *  - Both modes: draws the rotating blue-yellow-red edge glow and the hand-off bloom.
 */
class CaptureStageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    /** Receives the picked region in screenshot pixels. */
    var onRegionPicked: ((Rect) -> Unit)? = null

    private enum class Phase { IDLE, FROZEN, PICKED, HANDOFF }

    private var phase = Phase.IDLE
    private val density = resources.displayMetrics.density

    private val primary = MaterialColors.getColor(this, androidx.appcompat.R.attr.colorPrimary)
    private val tertiary = MaterialColors.getColor(this, com.google.android.material.R.attr.colorTertiary)
    private val secondary =
        MaterialColors.getColor(this, com.google.android.material.R.attr.colorSecondary)

    // Frozen screenshot, mapped from display space into this view.
    private var bitmap: Bitmap? = null
    private val bitmapMatrix = Matrix()
    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val screenOffset = IntArray(2)
    private var displayWidth = 0f
    private var displayHeight = 0f

    /**
     * The screenshot can arrive before this view's first layout (cold start), so the
     * display→view mapping is computed lazily and redone after every layout.
     */
    private var mappingValid = false

    private val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }

    /** Screen rect minus the rounded selection, filled even-odd (no clip-out, which some renderers square off). */
    private val scrimPath = Path()

    // Lasso stroke.
    private val lasso = Path()
    private val lassoBounds = RectF()
    private var lastX = 0f
    private var lastY = 0f
    private var downX = 0f
    private var downY = 0f
    private var lassoAlpha = 1f
    private val lassoPaint = strokePaint(dp(5f))

    // Selection frame that springs from the stroke to the final region.
    private val frame = RectF()
    private val frameFrom = RectF()
    private val frameTo = RectF()
    private var hasFrame = false
    private val framePaint = strokePaint(dp(3f))

    // Edge glow.
    private val edgeRect = RectF()
    private var edgeCornerRadius = dp(28f)
    private val edgePaint = strokePaint(dp(4f))
    private var edgeShader: SweepGradient? = null

    /**
     * Soft glow from stacked translucent strokes. BlurMaskFilter halos get clipped to the
     * path's bounding box on the GPU renderer, which shows up as square corners.
     */
    private val glowPaint = strokePaint(0f)
    private val edgeMatrix = Matrix()
    private var edgeRotation = 0f
    private var edgeAlpha = 0f

    private var reveal = 0f
    private var handoff = 0f
    private var handoffFromIdle = false

    private val spin = ValueAnimator.ofFloat(0f, 360f).apply {
        duration = 3_200L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            edgeRotation = it.animatedValue as Float
            invalidate()
        }
    }
    private var revealAnim: ValueAnimator? = null
    private var frameAnim: ValueAnimator? = null
    private var handoffAnim: ValueAnimator? = null

    /** Shows [screenshot] frozen over the screen and starts accepting a lasso. */
    fun freeze(screenshot: Bitmap) {
        release()
        bitmap = screenshot
        mappingValid = false
        phase = Phase.FROZEN
        performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
        revealAnim = animate01(Motion.DURATION_LONG, Motion.EMPHASIZED_DECELERATE, { p ->
            reveal = p
            edgeAlpha = p
        })
        spin.start()
        invalidate()
    }

    /** Bloom + fade while Lens opens underneath, then [onEnd]. */
    fun playHandoff(onEnd: () -> Unit) {
        handoffFromIdle = phase == Phase.IDLE
        if (handoffFromIdle) performHapticFeedback(confirmHaptic())
        phase = Phase.HANDOFF
        if (!spin.isStarted) spin.start()
        handoffAnim = animate01(Motion.DURATION_LONG, Motion.EMPHASIZED_DECELERATE, { p -> handoff = p }, onEnd)
    }

    /** Drops the screenshot and every running animation. */
    fun release() {
        spin.cancel()
        listOf(revealAnim, frameAnim, handoffAnim).forEach { it?.cancel() }
        revealAnim = null
        frameAnim = null
        handoffAnim = null
        bitmap = null
        phase = Phase.IDLE
        lasso.rewind()
        hasFrame = false
        reveal = 0f
        handoff = 0f
        edgeAlpha = 0f
        lassoAlpha = 1f
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        readCornerRadius()
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        mappingValid = false
    }

    override fun onDetachedFromWindow() {
        release()
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val sweep = SweepGradient(w / 2f, h / 2f, intArrayOf(primary, tertiary, secondary, primary), null)
        edgeShader = sweep
        edgePaint.shader = sweep
        val diagonal = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), primary, tertiary, Shader.TileMode.CLAMP)
        lassoPaint.shader = diagonal
        framePaint.shader = diagonal
        readCornerRadius()
    }

    @SuppressLint("ClickableViewAccessibility") // "Whole screen" is the accessible path.
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (phase != Phase.FROZEN) return phase != Phase.IDLE
        val x = event.x
        val y = event.y
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lasso.rewind()
                lasso.moveTo(x, y)
                lastX = x
                lastY = y
                downX = x
                downY = y
                lassoBounds.set(x, y, x, y)
                lassoAlpha = 1f
                parent?.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until event.historySize) addPoint(event.getHistoricalX(i), event.getHistoricalY(i))
                addPoint(x, y)
            }
            MotionEvent.ACTION_UP -> {
                addPoint(x, y)
                commit()
            }
            MotionEvent.ACTION_CANCEL -> lasso.rewind()
        }
        invalidate()
        return true
    }

    private fun addPoint(x: Float, y: Float) {
        lasso.quadTo(lastX, lastY, (x + lastX) / 2f, (y + lastY) / 2f)
        lastX = x
        lastY = y
        lassoBounds.union(x, y)
    }

    private fun commit() {
        val shot = bitmap
        if (shot == null || !ensureMapping(shot)) {
            lasso.rewind()
            return
        }
        val minStroke = dp(28f)
        val tapped = lassoBounds.width() < minStroke && lassoBounds.height() < minStroke
        val picked = SelectionGeometry.pick(
            stroke = Box(lassoBounds.left, lassoBounds.top, lassoBounds.right, lassoBounds.bottom),
            tapX = downX,
            tapY = downY,
            viewWidth = width.toFloat(),
            viewHeight = height.toFloat(),
            minStroke = minStroke,
            padding = dp(16f),
        )
        val region = SelectionGeometry.toBitmap(
            box = picked,
            offsetX = screenOffset[0].toFloat(),
            offsetY = screenOffset[1].toFloat(),
            displayWidth = displayWidth,
            displayHeight = displayHeight,
            bitmapWidth = shot.width,
            bitmapHeight = shot.height,
        )
        if (region == null) {
            lasso.rewind()
            return
        }

        phase = Phase.PICKED
        performHapticFeedback(confirmHaptic())
        if (tapped) frameFrom.set(downX, downY, downX, downY) else frameFrom.set(lassoBounds)
        frameTo.set(picked.left, picked.top, picked.right, picked.bottom)
        frame.set(frameFrom)
        hasFrame = true
        frameAnim = animate01(Motion.DURATION_MEDIUM, OvershootInterpolator(1.4f), { p ->
            frame.set(
                lerp(frameFrom.left, frameTo.left, p),
                lerp(frameFrom.top, frameTo.top, p),
                lerp(frameFrom.right, frameTo.right, p),
                lerp(frameFrom.bottom, frameTo.bottom, p),
            )
            lassoAlpha = 1f - p.coerceIn(0f, 1f)
        }) {
            onRegionPicked?.invoke(Rect(region.left, region.top, region.right, region.bottom))
        }
    }

    override fun onDraw(canvas: Canvas) {
        val fade = 1f - handoff
        val shot = bitmap
        if (shot != null) {
            if (ensureMapping(shot)) {
                bitmapPaint.alpha = (255 * fade).toInt()
                canvas.drawBitmap(shot, bitmapMatrix, bitmapPaint)
            }

            val scrim = (SCRIM_ALPHA * reveal * fade).toInt()
            if (scrim > 0) {
                scrimPath.rewind()
                // rewind() resets the native fill type, so set it every time.
                scrimPath.fillType = Path.FillType.EVEN_ODD
                scrimPath.addRect(0f, 0f, width.toFloat(), height.toFloat(), Path.Direction.CW)
                if (hasFrame) {
                    val radius = FRAME_RADIUS * density
                    scrimPath.addRoundRect(frame, radius, radius, Path.Direction.CW)
                }
                scrimPaint.alpha = scrim
                canvas.drawPath(scrimPath, scrimPaint)
            }
        }

        if (lassoAlpha > 0f && phase != Phase.IDLE) {
            val alpha = lassoAlpha * fade
            glow(lassoPaint, alpha) { canvas.drawPath(lasso, it) }
            lassoPaint.alpha = (255 * alpha).toInt()
            canvas.drawPath(lasso, lassoPaint)
        }

        if (hasFrame) {
            val radius = FRAME_RADIUS * density
            glow(framePaint, fade) { canvas.drawRoundRect(frame, radius, radius, it) }
            framePaint.alpha = (255 * fade).toInt()
            canvas.drawRoundRect(frame, radius, radius, framePaint)
        }

        drawEdge(canvas)
    }

    private fun drawEdge(canvas: Canvas) {
        val alpha = when {
            phase == Phase.HANDOFF && handoffFromIdle -> sin(PI * handoff).toFloat()
            phase == Phase.HANDOFF -> edgeAlpha * (1f - handoff)
            else -> edgeAlpha
        }
        if (alpha <= 0.01f) return
        val stroke = dp(4f) + if (phase == Phase.HANDOFF) dp(18f) * handoff else 0f

        edgeMatrix.setRotate(edgeRotation, width / 2f, height / 2f)
        edgeShader?.setLocalMatrix(edgeMatrix)

        val inset = stroke / 2f
        edgeRect.set(inset, inset, width - inset, height - inset)
        val radius = max(0f, edgeCornerRadius - inset)

        edgePaint.strokeWidth = stroke
        glow(edgePaint, alpha) { canvas.drawRoundRect(edgeRect, radius, radius, it) }
        edgePaint.alpha = (alpha * 255).toInt()
        canvas.drawRoundRect(edgeRect, radius, radius, edgePaint)
    }

    /** Draws [draw] a few times with [base]'s shader at growing widths and falling opacity. */
    private inline fun glow(base: Paint, alpha: Float, draw: (Paint) -> Unit) {
        glowPaint.shader = base.shader
        for (i in GLOW_WIDTHS.indices) {
            glowPaint.strokeWidth = base.strokeWidth * GLOW_WIDTHS[i]
            glowPaint.alpha = (255 * alpha * GLOW_ALPHAS[i]).toInt()
            draw(glowPaint)
        }
    }

    /**
     * The screenshot covers the whole display; place it so it lines up with the live screen.
     * Returns false until this view is attached and laid out.
     */
    private fun ensureMapping(shot: Bitmap): Boolean {
        if (mappingValid) return true
        if (!isAttachedToWindow || !isLaidOut || width == 0 || height == 0) return false

        getLocationOnScreen(screenOffset)
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        display?.getRealMetrics(metrics)
        displayWidth = metrics.widthPixels.takeIf { it > 0 }?.toFloat() ?: (width + screenOffset[0]).toFloat()
        displayHeight = metrics.heightPixels.takeIf { it > 0 }?.toFloat() ?: (height + screenOffset[1]).toFloat()
        bitmapMatrix.setScale(displayWidth / shot.width, displayHeight / shot.height)
        bitmapMatrix.postTranslate(-screenOffset[0].toFloat(), -screenOffset[1].toFloat())
        mappingValid = true
        return true
    }

    private fun readCornerRadius() {
        if (Build.VERSION.SDK_INT >= 31) {
            rootWindowInsets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius
                ?.takeIf { it > 0 }
                ?.let { edgeCornerRadius = it.toFloat() }
        }
    }

    /** Runs a 0→1 animation; [onEnd] fires only if it finishes (not when cancelled). */
    private fun animate01(
        duration: Long,
        interpolator: TimeInterpolator,
        onUpdate: (Float) -> Unit,
        onEnd: (() -> Unit)? = null,
    ): ValueAnimator = ValueAnimator.ofFloat(0f, 1f).also { anim ->
        anim.duration = duration
        anim.interpolator = interpolator
        anim.addUpdateListener {
            onUpdate(it.animatedValue as Float)
            invalidate()
        }
        if (onEnd != null) {
            anim.addListener(object : AnimatorListenerAdapter() {
                private var cancelled = false
                override fun onAnimationCancel(animation: Animator) {
                    cancelled = true
                }

                override fun onAnimationEnd(animation: Animator) {
                    if (!cancelled) onEnd()
                }
            })
        }
        anim.start()
    }

    private fun strokePaint(width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private fun confirmHaptic() =
        if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY

    private fun dp(value: Float) = value * density

    private fun lerp(from: Float, to: Float, t: Float) = from + (to - from) * t

    private companion object {
        const val SCRIM_ALPHA = 96
        const val FRAME_RADIUS = 24f
        val GLOW_WIDTHS = floatArrayOf(5f, 3.2f, 2f)
        val GLOW_ALPHAS = floatArrayOf(0.07f, 0.12f, 0.2f)
    }
}
