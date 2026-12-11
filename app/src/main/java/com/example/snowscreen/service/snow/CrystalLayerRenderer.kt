package com.hoangbinhan.snowscreen.service.snow

import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LightingColorFilter
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import com.hoangbinhan.snowscreen.model.SnowSettings
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Batches visible particles for the 8 classic snowflake shapes using [CrystalAtlas],
 * supporting per-particle 2D rotation, optional 3D perspective tumble + facet shimmer,
 * and uniform per-shape Pro color tinting across GPU `drawVertices` (API 29+) and
 * `drawBitmap` (API 24-28).
 */
class CrystalLayerRenderer(private val atlas: CrystalAtlas) {

    private val shaderPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
        shader = BitmapShader(atlas.bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    }
    private val fallbackPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val localDstRect = RectF()
    private val quadOrder = intArrayOf(0, 1, 2, 0, 2, 3)
    private val transformScratch = FloatArray(3) // scaleX, scaleY, shimmer

    private var verts = FloatArray(0)
    private var uvs = FloatArray(0)
    private var colors = IntArray(0)
    private var indices = ShortArray(0)

    private val uniqueColors = IntArray(CrystalShapeProfiles.SHAPE_COUNT)
    private val groupFilters = arrayOfNulls<LightingColorFilter>(CrystalShapeProfiles.SHAPE_COUNT)
    private val cachedGroupColors = IntArray(CrystalShapeProfiles.SHAPE_COUNT) { Color.WHITE }
    private val typeColors = IntArray(CrystalShapeProfiles.SHAPE_COUNT) { Color.WHITE }

    fun draw(
        canvas: Canvas,
        engine: SnowEngine,
        viewHeight: Float,
        settings: SnowSettings
    ) {
        val n = engine.count
        if (n == 0 || atlas.bitmap.isRecycled) return

        val uniqueCount = resolveColorGroups(settings)
        val enable3d = settings.enable3dSnow
        val useFallback = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || !canvas.isHardwareAccelerated

        if (useFallback) {
            drawFallback(canvas, engine, viewHeight, enable3d)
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

        for (groupIdx in 0 until uniqueCount) {
            val groupColor = uniqueColors[groupIdx]
            shaderPaint.colorFilter = filterForSlot(groupIdx, groupColor)

            var vis = 0
            for (i in 0 until n) {
                val type = engine.particleType[i].coerceIn(0, CrystalShapeProfiles.SHAPE_COUNT - 1)
                if (typeColors[type] != groupColor) continue

                val r = engine.radius[i] * atlas.paddingScale
                val cy = engine.drawY[i]
                if (cy + r < 0f || cy - r > viewHeight) continue

                val baseAlpha = engine.drawAlpha[i]
                if (baseAlpha <= 0.004f) continue

                computeTransform(type, engine.tiltPhase[i], enable3d)
                val cx = engine.drawX[i]
                val rx = r * transformScratch[0]
                val ry = r * transformScratch[1]
                val shimmer = transformScratch[2]
                val angleRad = engine.rotAngle[i] * DEG_TO_RAD
                val cosA = cos(angleRad.toDouble()).toFloat()
                val sinA = sin(angleRad.toDouble()).toFloat()

                val ux = cosA * rx
                val uy = sinA * rx
                val vx = -sinA * ry
                val vy = cosA * ry

                val base = vis * 8
                verts[base] = cx - ux - vx
                verts[base + 1] = cy - uy - vy
                verts[base + 2] = cx + ux - vx
                verts[base + 3] = cy + uy - vy
                verts[base + 4] = cx + ux + vx
                verts[base + 5] = cy + uy + vy
                verts[base + 6] = cx - ux + vx
                verts[base + 7] = cy - uy + vy

                val src = atlas.rectFor(type, engine.randVariant[i], r * 2f)
                uvs[base] = src.left.toFloat()
                uvs[base + 1] = src.top.toFloat()
                uvs[base + 2] = src.right.toFloat()
                uvs[base + 3] = src.top.toFloat()
                uvs[base + 4] = src.right.toFloat()
                uvs[base + 5] = src.bottom.toFloat()
                uvs[base + 6] = src.left.toFloat()
                uvs[base + 7] = src.bottom.toFloat()

                val finalAlpha = (baseAlpha * shimmer * 255f).roundToInt().coerceIn(0, 255)
                val c = (finalAlpha shl 24) or 0x00FFFFFF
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
    }

    private fun drawFallback(
        canvas: Canvas,
        engine: SnowEngine,
        viewHeight: Float,
        enable3d: Boolean
    ) {
        val n = engine.count
        for (i in 0 until n) {
            val r = engine.radius[i] * atlas.paddingScale
            val cy = engine.drawY[i]
            if (cy + r < 0f || cy - r > viewHeight) continue

            val baseAlpha = engine.drawAlpha[i]
            if (baseAlpha <= 0.004f) continue

            val type = engine.particleType[i].coerceIn(0, CrystalShapeProfiles.SHAPE_COUNT - 1)
            computeTransform(type, engine.tiltPhase[i], enable3d)
            val scaleX = transformScratch[0]
            val scaleY = transformScratch[1]
            val shimmer = transformScratch[2]

            fallbackPaint.colorFilter = filterForSlot(type, typeColors[type])
            fallbackPaint.alpha = (baseAlpha * shimmer * 255f).roundToInt().coerceIn(0, 255)
            val src = atlas.rectFor(type, engine.randVariant[i], r * 2f)

            canvas.save()
            canvas.translate(engine.drawX[i], cy)
            canvas.rotate(engine.rotAngle[i])
            if (scaleX != 1f || scaleY != 1f) {
                canvas.scale(scaleX, scaleY)
            }
            localDstRect.set(-r, -r, r, r)
            canvas.drawBitmap(atlas.bitmap, src, localDstRect, fallbackPaint)
            canvas.restore()
        }
    }

    private fun resolveColorGroups(settings: SnowSettings): Int {
        var uniqueCount = 0
        for (type in 0 until CrystalShapeProfiles.SHAPE_COUNT) {
            val normalized = settings.colorForType(type) or 0xFF000000.toInt()
            typeColors[type] = normalized
            var found = false
            for (g in 0 until uniqueCount) {
                if (uniqueColors[g] == normalized) {
                    found = true
                    break
                }
            }
            if (!found) {
                uniqueColors[uniqueCount++] = normalized
            }
        }
        return uniqueCount
    }

    private fun filterForSlot(slot: Int, normalizedColor: Int): LightingColorFilter? {
        if (normalizedColor == Color.WHITE) {
            cachedGroupColors[slot] = Color.WHITE
            groupFilters[slot] = null
            return null
        }
        val existing = groupFilters[slot]
        if (existing != null && cachedGroupColors[slot] == normalizedColor) {
            return existing
        }
        cachedGroupColors[slot] = normalizedColor
        return LightingColorFilter(normalizedColor, 0).also { groupFilters[slot] = it }
    }

    private fun computeTransform(type: Int, tiltPhase: Float, enable3d: Boolean) {
        if (!enable3d) {
            transformScratch[0] = 1f
            transformScratch[1] = 1f
            transformScratch[2] = 1f
            return
        }
        val profile = CrystalShapeProfiles.forType(type)
        val cTilt = cos(tiltPhase.toDouble()).toFloat()
        if (profile.motionGroup == ShapeMotionGroup.CRYSTALLINE) {
            val absTilt = abs(cTilt)
            val c2 = cTilt * cTilt
            transformScratch[0] = 1f + 0.06f * (1f - absTilt)
            transformScratch[1] = 0.44f + 0.56f * absTilt
            transformScratch[2] = 0.86f + 0.28f * (c2 * c2)
        } else {
            val breathe = 0.93f + 0.07f * cTilt
            transformScratch[0] = breathe
            transformScratch[1] = breathe
            transformScratch[2] = 0.90f + 0.14f * (0.5f + 0.5f * cTilt)
        }
    }

    fun release() {
        atlas.recycle()
    }

    private companion object {
        const val DEG_TO_RAD = (PI / 180.0).toFloat()
    }
}
