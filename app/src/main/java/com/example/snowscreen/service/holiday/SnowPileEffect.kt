package com.hoangbinhan.snowscreen.service.holiday

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import kotlin.math.ceil
import kotlin.math.sin
import kotlin.random.Random

/**
 * Snow piling up along the bottom edge of the screen. The height is capped at [MAX_HEIGHT_DP] so it never
 * hides more than a thin strip of the app below (the overlay never takes touches anyway).
 */
class SnowPileEffect(private val density: Float) {

    private var model: SnowPileModel? = null
    private var viewW = 0f
    private var viewH = 0f
    private val columnWidth = 3f * density
    private val maxHeight = MAX_HEIGHT_DP * density

    /** Distance from the bottom of the view to the ground the pile sits on, in px. */
    var bottomInset: Float = 0f
        set(value) {
            if (field == value) return
            field = value
            updateShader()
        }

    /** Y of the ground the pile sits on. */
    private val floorY: Float get() = viewH - bottomInset

    private val fillPath = Path()
    private val edgePath = Path()
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.4f * density
        color = Color.argb(150, 170, 200, 235)
    }
    private val sparklePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.1f * density
        strokeCap = Paint.Cap.ROUND
        color = Color.WHITE
    }

    private val sparkleCount = 14
    private val sparkleColumn = IntArray(sparkleCount)
    private val sparklePhase = FloatArray(sparkleCount)
    private val random = Random(11)
    private var time = 0f

    /** Snow density (flakes) drives how fast the pile grows: more snow, faster pile. */
    var intensity: Float = 1f

    fun resize(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        val columns = ceil(w / columnWidth).toInt() + 1
        val old = model
        val fresh = SnowPileModel(columns, columnWidth, maxHeight)
        // Keep what has piled up so far when the screen rotates.
        if (old != null) {
            for (i in 0 until fresh.size) {
                val src = (i.toFloat() / fresh.size * old.size).toInt().coerceIn(0, old.size - 1)
                fresh.heights[i] = old.heights[src]
            }
        }
        model = fresh
        viewW = w.toFloat()
        viewH = h.toFloat()
        updateShader()
        for (i in 0 until sparkleCount) {
            sparkleColumn[i] = random.nextInt(columns)
            sparklePhase[i] = random.nextFloat() * 6.28f
        }
    }

    private fun updateShader() {
        if (viewH <= 0f) return
        fillPaint.shader = LinearGradient(
            0f, floorY - maxHeight, 0f, floorY,
            Color.argb(250, 255, 255, 255),
            Color.argb(245, 214, 230, 250),
            Shader.TileMode.CLAMP
        )
    }

    fun step(dt: Float) {
        time += dt
        val m = model ?: return
        // Grows visibly within a minute at the default density and settles around 85% of the cap;
        // the slow melt keeps the surface changing instead of freezing in place.
        val rate = maxHeight / 70f * intensity.coerceIn(0.5f, 3f)
        m.step(dt, rate, meltRate = 0.06f * density)
    }

    fun draw(canvas: Canvas) {
        val m = model ?: return
        if (m.maxCurrentHeight() < 0.5f) return

        val floor = floorY
        fillPath.reset()
        edgePath.reset()
        fillPath.moveTo(0f, floor)
        val n = m.size
        for (i in 0 until n) {
            val x = (i * columnWidth).coerceAtMost(viewW)
            val y = floor - m.heights[i]
            fillPath.lineTo(x, y)
            if (i == 0) edgePath.moveTo(x, y) else edgePath.lineTo(x, y)
        }
        fillPath.lineTo(viewW, floor)
        fillPath.close()

        canvas.drawPath(fillPath, fillPaint)
        canvas.drawPath(edgePath, edgePaint)

        // A few glints on the surface.
        val arm = 2.2f * density
        for (i in 0 until sparkleCount) {
            val col = sparkleColumn[i].coerceIn(0, n - 1)
            val h = m.heights[col]
            if (h < 6f * density) continue
            val a = sin(time * 2.5f + sparklePhase[i])
            if (a <= 0.35f) continue
            sparklePaint.alpha = ((a - 0.35f) / 0.65f * 255).toInt()
            val x = col * columnWidth
            val y = floor - h + 3f * density
            canvas.drawLine(x - arm, y, x + arm, y, sparklePaint)
            canvas.drawLine(x, y - arm, x, y + arm, sparklePaint)
        }
    }

    fun clear() {
        model?.clear()
    }

    companion object {
        /** Tallest the pile can get. It levels out at about 85% of this. */
        const val MAX_HEIGHT_DP = 30f
    }
}
