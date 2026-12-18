package com.example.elsa

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class ElsaView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var listening = false
    private var speaking = false

    fun setSpeaking(on: Boolean) {
        speaking = on
        invalidate()
    }
    private var happyUntil = 0L
    private var phase = 0f
    private var animator: ValueAnimator? = null

    private val path = Path()
    private val rect = RectF()

    private fun fill(hex: String) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor(hex)
    }

    private fun line(hex: String, width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.parseColor(hex)
        strokeWidth = width
        strokeCap = Paint.Cap.ROUND
    }

    private fun r(l: Float, t: Float, rr: Float, b: Float): RectF {
        rect.set(l, t, rr, b)
        return rect
    }

    private val glowPaint = fill("#FF8FC7")
    private val ringPaint = line("#FFB3DD", 1.4f)
    private val hairPaint = fill("#8A5CF6")
    private val hairBackPaint = fill("#6A3FD6")
    private val skinPaint = fill("#FFE2D1")
    private val dressPaint = fill("#FF6FAE")
    private val blushPaint = fill("#FF8FA8")
    private val eyePaint = fill("#2B1B5E")
    private val whitePaint = fill("#FFFFFF")
    private val mouthPaint = fill("#D9456E")
    private val tonguePaint = fill("#FF8FA8")
    private val starPaint = fill("#FFD54F")
    private val tiePaint = fill("#FF6FAE")
    private val sparklePaint = fill("#FFFFFF")
    private val eyeLine = line("#2B1B5E", 1.8f)
    private val smileLine = line("#C2456B", 1.6f)

    fun setListening(on: Boolean) {
        listening = on
        invalidate()
    }

    fun celebrate() {
        happyUntil = System.currentTimeMillis() + 1800
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        val scale = android.provider.Settings.Global.getFloat(
            context.contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        if (scale == 0f) {
            invalidate()
            return
        }
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 3600
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                phase = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        animator = null
        super.onDetachedFromWindow()
    }

    private fun blinkOpen(now: Long): Float {
        val m = now % 3600
        return if (m < 180) abs(m - 90) / 90f else 1f
    }

    private fun drawStar(c: Canvas, cx: Float, cy: Float, outer: Float, inner: Float, p: Paint) {
        path.reset()
        for (i in 0 until 10) {
            val rad = if (i % 2 == 0) outer else inner
            val a = -PI / 2 + i * PI / 5
            val px = cx + (rad * cos(a)).toFloat()
            val py = cy + (rad * sin(a)).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        c.drawPath(path, p)
    }

    private fun drawSparkle(c: Canvas, x: Float, y: Float, size: Float, p: Paint) {
        val q = size * 0.28f
        path.reset()
        path.moveTo(x, y - size)
        path.lineTo(x + q, y - q)
        path.lineTo(x + size, y)
        path.lineTo(x + q, y + q)
        path.lineTo(x, y + size)
        path.lineTo(x - q, y + q)
        path.lineTo(x - size, y)
        path.lineTo(x - q, y - q)
        path.close()
        c.drawPath(path, p)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val s = min(width, height) / 100f
        if (s <= 0f) return

        val now = System.currentTimeMillis()
        val t = (phase * 2.0 * PI).toFloat()
        val happy = now < happyUntil
        val bob = sin(t) * 1.6f
        val jump = if (happy) abs(sin(now / 130.0)).toFloat() * 4f else 0f

        canvas.save()
        canvas.translate(
            (width - 100f * s) / 2f,
            (height - 100f * s) / 2f + (bob - jump) * s
        )
        canvas.scale(s, s)

        // Glow and listening rings
        glowPaint.alpha = if (listening) 90 else 45
        canvas.drawCircle(50f, 50f, 46f + sin(t) * 1.5f, glowPaint)
        if (listening) {
            for (k in 0..1) {
                val p = (phase + k * 0.5f) % 1f
                ringPaint.alpha = ((1f - p) * 160f).toInt()
                canvas.drawCircle(50f, 50f, 30f + p * 20f, ringPaint)
            }
        }

        // Twin tails
        val sway = sin(t) * 4f
        canvas.save()
        canvas.rotate(12f + sway, 23f, 44f)
        canvas.drawOval(r(12f, 40f, 34f, 92f), hairPaint)
        canvas.restore()
        canvas.save()
        canvas.rotate(-12f - sway, 77f, 44f)
        canvas.drawOval(r(66f, 40f, 88f, 92f), hairPaint)
        canvas.restore()

        // Neck and dress
        canvas.drawRect(r(45f, 70f, 55f, 80f), skinPaint)
        path.reset()
        path.moveTo(37f, 76f)
        path.lineTo(63f, 76f)
        path.lineTo(73f, 99f)
        path.lineTo(27f, 99f)
        path.close()
        canvas.drawPath(path, dressPaint)
        canvas.drawCircle(50f, 78f, 2.6f, starPaint)

        // Back hair and head
        canvas.drawCircle(50f, 44f, 31f, hairBackPaint)
        canvas.drawCircle(50f, 48f, 27f, skinPaint)

        // Blush
        blushPaint.alpha = 150
        canvas.drawOval(r(26f, 56f, 36f, 62f), blushPaint)
        canvas.drawOval(r(64f, 56f, 74f, 62f), blushPaint)

        // Eyes
        val open = blinkOpen(now)
        for (x in floatArrayOf(39f, 61f)) {
            if (happy) {
                canvas.drawArc(r(x - 5.5f, 49f, x + 5.5f, 57f), 200f, 140f, false, eyeLine)
            } else {
                canvas.drawOval(
                    r(x - 5.2f, 52f - 7f * open, x + 5.2f, 52f + 7f * open),
                    eyePaint
                )
                if (open > 0.5f) {
                    canvas.drawCircle(x - 1.8f, 49.5f, 1.9f, whitePaint)
                    canvas.drawCircle(x + 2f, 54.5f, 1f, whitePaint)
                }
            }
        }

        // Mouth
        when {
            happy -> {
                canvas.drawOval(r(45f, 60f, 55f, 68f), mouthPaint)
                canvas.drawOval(r(47.5f, 64f, 52.5f, 67.5f), tonguePaint)
            }

            speaking -> {
                val o = ((sin(now / 90.0) + 1.0) / 2.0).toFloat()
                canvas.drawOval(r(45f, 59.5f, 55f, 61f + 7f * o), mouthPaint)
            }

            listening -> {
                val o = ((sin(now / 220.0) + 1.0) / 2.0).toFloat()
                canvas.drawOval(r(47.5f, 60f, 52.5f, 63f + 3f * o), mouthPaint)
            }
            else -> canvas.drawArc(r(44f, 57f, 56f, 67f), 25f, 130f, false, smileLine)
        }

        // Bangs
        path.reset()
        path.moveTo(21f, 46f)
        path.cubicTo(18f, 16f, 82f, 16f, 79f, 46f)
        path.quadTo(72f, 40f, 66f, 32f)
        path.quadTo(58f, 42f, 50f, 30f)
        path.quadTo(42f, 42f, 34f, 32f)
        path.quadTo(28f, 40f, 21f, 46f)
        path.close()
        canvas.drawPath(path, hairPaint)

        // Hair ties and star clip
        canvas.drawCircle(22f, 46f, 3.2f, tiePaint)
        canvas.drawCircle(78f, 46f, 3.2f, tiePaint)
        drawStar(canvas, 67f, 25f, 5f + sin(t * 2f) * 0.6f, 2.2f, starPaint)

        // Twinkling sparkles
        val spots = arrayOf(
            floatArrayOf(10f, 20f), floatArrayOf(90f, 28f),
            floatArrayOf(8f, 62f), floatArrayOf(92f, 66f)
        )
        for ((i, spot) in spots.withIndex()) {
            val tw = (sin(t * 2f + i * 1.7f) + 1f) / 2f
            sparklePaint.alpha = (60 + tw * 195f).toInt()
            drawSparkle(canvas, spot[0], spot[1], 2.5f + tw * 2.5f, sparklePaint)
        }

        canvas.restore()
    }
}