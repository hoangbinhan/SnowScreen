package com.hoangbinhan.snowscreen.service.holiday

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

/**
 * A string of Christmas lights hung around the screen edge, following the rounded display corners.
 * Bulb positions and glow bitmaps are prepared in [resize]; [draw] allocates nothing.
 */
class LightBorderEffect(private val density: Float) {

    private val palette = intArrayOf(
        Color.rgb(255, 59, 48),   // red
        Color.rgb(52, 199, 89),   // green
        Color.rgb(255, 204, 0),   // gold
        Color.rgb(10, 132, 255),  // blue
        Color.rgb(255, 55, 145)   // pink
    )

    private val glowSize = (26f * density).toInt().coerceAtLeast(8)
    private val glowBitmaps: Array<Bitmap> = Array(palette.size) { i -> makeGlow(palette[i]) }

    private val wirePath = Path()
    private val wirePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.6f * density
        color = Color.argb(200, 20, 70, 35)
    }
    private val bulbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val capPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.rgb(60, 72, 60)
    }
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.WHITE
    }
    private val glowPaint = Paint(Paint.FILTER_BITMAP_FLAG)

    private var bulbX = FloatArray(0)
    private var bulbY = FloatArray(0)
    private var bulbPhase = FloatArray(0)
    private var bulbCount = 0

    private var time = 0f

    fun resize(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        val inset = 7f * density
        // Most modern phones have rounded display corners; following them keeps every bulb visible.
        val cornerRadius = 30f * density
        wirePath.reset()
        wirePath.addRoundRect(
            RectF(inset, inset, w - inset, h - inset),
            cornerRadius, cornerRadius,
            Path.Direction.CW
        )
        val measure = PathMeasure(wirePath, true)
        val length = measure.length
        val spacing = 30f * density
        bulbCount = max(4, (length / spacing).toInt())
        bulbX = FloatArray(bulbCount)
        bulbY = FloatArray(bulbCount)
        bulbPhase = FloatArray(bulbCount) { (it * 2.399f) % (2f * PI.toFloat()) }
        val pos = FloatArray(2)
        val step = length / bulbCount
        for (i in 0 until bulbCount) {
            measure.getPosTan(i * step, pos, null)
            bulbX[i] = pos[0]
            bulbY[i] = pos[1]
        }
    }

    fun step(dt: Float) {
        time += dt
    }

    fun draw(canvas: Canvas) {
        if (bulbCount == 0) return
        canvas.drawPath(wirePath, wirePaint)

        // Three patterns, 8 s each: chase, alternating groups, random twinkle.
        val pattern = ((time / 8f).toInt()) % 3
        val bulbRadius = 3.4f * density
        val half = glowSize / 2f
        for (i in 0 until bulbCount) {
            val brightness = when (pattern) {
                0 -> 0.55f + 0.45f * sin(time * 6f - i * 0.55f)
                1 -> if (((time * 1.6f).toInt() + i) % 2 == 0) 1f else 0.2f
                else -> 0.45f + 0.55f * sin(time * (2.2f + (i % 5) * 0.35f) + bulbPhase[i])
            }.coerceIn(0.12f, 1f)

            val colorIndex = i % palette.size
            val x = bulbX[i]
            val y = bulbY[i]

            glowPaint.alpha = (brightness * 235).toInt()
            canvas.drawBitmap(glowBitmaps[colorIndex], x - half, y - half, glowPaint)

            canvas.drawCircle(x, y - bulbRadius * 1.15f, bulbRadius * 0.55f, capPaint)
            bulbPaint.color = palette[colorIndex]
            bulbPaint.alpha = (110 + 145 * brightness).toInt()
            canvas.drawCircle(x, y, bulbRadius, bulbPaint)
            highlightPaint.alpha = (60 + 150 * brightness).toInt()
            canvas.drawCircle(x - bulbRadius * 0.3f, y - bulbRadius * 0.3f, bulbRadius * 0.32f, highlightPaint)
        }
    }

    fun release() {
        glowBitmaps.forEach { it.recycle() }
    }

    private fun makeGlow(color: Int): Bitmap {
        val bmp = Bitmap.createBitmap(glowSize, glowSize, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val r = glowSize / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                r, r, r,
                intArrayOf(
                    Color.argb(200, Color.red(color), Color.green(color), Color.blue(color)),
                    Color.argb(70, Color.red(color), Color.green(color), Color.blue(color)),
                    Color.argb(0, Color.red(color), Color.green(color), Color.blue(color))
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawCircle(r, r, r, paint)
        return bmp
    }
}
