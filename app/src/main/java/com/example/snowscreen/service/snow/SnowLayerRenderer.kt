package com.hoangbinhan.snowscreen.service.snow

import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LightingColorFilter
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import kotlin.math.roundToInt

/**
 * Batches visible particles from a [SnowEngine] into a single GPU
 * `Canvas.drawVertices` call on API 29+ hardware-accelerated canvases,
 * falling back to `Canvas.drawBitmap` on older or software canvases.
 */
class SnowLayerRenderer(private val atlas: SnowAtlas) {
    private val shaderPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
        shader = BitmapShader(atlas.bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    }
    private val fallbackPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val dstRect = RectF()
    private var verts = FloatArray(0)
    private var uvs = FloatArray(0)
    private var colors = IntArray(0)
    private var indices = ShortArray(0)
    private val quadOrder = intArrayOf(0, 1, 2, 0, 2, 3)
    private var cachedTintColor: Int = Color.WHITE

    private fun updateTint(tintColor: Int) {
        val normalized = tintColor or 0xFF000000.toInt()
        if (normalized == cachedTintColor) return
        cachedTintColor = normalized
        val filter = if (normalized == Color.WHITE) null else LightingColorFilter(normalized, 0)
        shaderPaint.colorFilter = filter
        fallbackPaint.colorFilter = filter
    }

    fun draw(canvas: Canvas, engine: SnowEngine, viewHeight: Float, tintColor: Int = Color.WHITE) {
        val n = engine.count
        if (n == 0 || atlas.bitmap.isRecycled) return
        updateTint(tintColor)

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || !canvas.isHardwareAccelerated) {
            for (i in 0 until n) {
                val r = engine.radius[i] * atlas.paddingScale
                val cy = engine.drawY[i]
                if (cy + r < 0f || cy - r > viewHeight) continue
                val cx = engine.drawX[i]
                dstRect.set(cx - r, cy - r, cx + r, cy + r)
                fallbackPaint.alpha = (engine.alpha[i] * 255f).roundToInt().coerceIn(0, 255)
                val src = atlas.rectFor(engine.randVariant[i], r * 2f)
                canvas.drawBitmap(atlas.bitmap, src, dstRect, fallbackPaint)
            }
            return
        }

        if (n * 4 > colors.size) {
            verts = FloatArray(n * 8)
            uvs = FloatArray(n * 8)
            colors = IntArray(n * 4)
            indices = ShortArray(n * 6) { k ->
                ((k / 6) * 4 + quadOrder[k % 6]).toShort()
            }
        }

        var vis = 0
        for (i in 0 until n) {
            val r = engine.radius[i] * atlas.paddingScale
            val cy = engine.drawY[i]
            if (cy + r < 0f || cy - r > viewHeight) continue
            val cx = engine.drawX[i]
            val src = atlas.rectFor(engine.randVariant[i], r * 2f)
            val base = vis * 8
            verts[base] = cx - r
            verts[base + 1] = cy - r
            verts[base + 2] = cx + r
            verts[base + 3] = cy - r
            verts[base + 4] = cx + r
            verts[base + 5] = cy + r
            verts[base + 6] = cx - r
            verts[base + 7] = cy + r

            uvs[base] = src.left.toFloat()
            uvs[base + 1] = src.top.toFloat()
            uvs[base + 2] = src.right.toFloat()
            uvs[base + 3] = src.top.toFloat()
            uvs[base + 4] = src.right.toFloat()
            uvs[base + 5] = src.bottom.toFloat()
            uvs[base + 6] = src.left.toFloat()
            uvs[base + 7] = src.bottom.toFloat()

            val c = ((engine.alpha[i] * 255f).roundToInt().coerceIn(0, 255) shl 24) or 0x00FFFFFF
            colors.fill(c, vis * 4, vis * 4 + 4)
            vis++
        }
        if (vis > 0) {
            canvas.drawVertices(
                Canvas.VertexMode.TRIANGLES,
                vis * 8,
                verts,
                0,
                uvs,
                0,
                colors,
                0,
                indices,
                0,
                vis * 6,
                shaderPaint
            )
        }
    }

    fun release() {
        atlas.recycle()
    }
}
