package com.hoangbinhan.snowscreen.service.snow

import android.graphics.Bitmap
import android.graphics.Rect
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Procedural sprite sheet with a box-filtered mipmap chain for anti-aliased
 * particle rendering across screen densities and particle sizes.
 */
class SnowAtlas(
    val bitmap: Bitmap,
    private val mipLevels: List<Array<Rect>>,
    val paddingScale: Float
) {
    fun rectFor(variantSeed: Float, diameterPx: Float): Rect {
        var level = 0
        while (level + 1 < mipLevels.size && mipLevels[level + 1][0].width().toFloat() >= diameterPx) {
            level++
        }
        val rects = mipLevels[level]
        val idx = (variantSeed * rects.size).toInt().coerceIn(0, rects.size - 1)
        return rects[idx]
    }

    fun recycle() {
        if (!bitmap.isRecycled) {
            bitmap.recycle()
        }
    }

    companion object {
        fun createMain(rng: Random = Random(0xA11CE)): SnowAtlas {
            val harmonics = floatArrayOf(
                0f, 0f, 0.03f, 0.035f, 0f, 0.03f, 0f, 0.025f, 0f, 0.02f, 0f, 0.018f
            )
            return generate(8, 64, harmonics, 0.44f, 1.6f, rng) { r ->
                val t = ((r - 0.25f) / 0.75f).coerceIn(0f, 1f)
                1f - t * t * (3f - 2f * t)
            }
        }

        fun createBokeh(rng: Random = Random(0xB04E4)): SnowAtlas =
            generate(1, 128, floatArrayOf(), 0.46f, 2.8f, rng) { r ->
                exp((-4.5f * r * r).toDouble()).toFloat()
            }

        private fun generate(
            count: Int,
            baseSize: Int,
            harmonics: FloatArray,
            radiusScale: Float,
            paddingScale: Float,
            rng: Random,
            falloff: (Float) -> Float
        ): SnowAtlas {
            val half = baseSize / 2f
            var currentTiles = List(count) {
                val phases = FloatArray(harmonics.size) { rng.nextFloat() * (2f * PI.toFloat()) }
                FloatArray(baseSize * baseSize) { idx ->
                    val dx = (idx % baseSize) + 0.5f - half
                    val dy = (idx / baseSize) + 0.5f - half
                    val theta = atan2(dy.toDouble(), dx.toDouble()).toFloat()
                    var mod = 1f
                    for (k in harmonics.indices) {
                        val amp = harmonics[k]
                        if (amp != 0f) mod += amp * sin((k * theta + phases[k]).toDouble()).toFloat()
                    }
                    val dist = sqrt((dx * dx + dy * dy).toDouble()).toFloat()
                    falloff(dist / (radiusScale * baseSize * mod)).coerceIn(0f, 1f)
                }
            }

            val mipSizes = generateSequence(baseSize) { it / 2 }.takeWhile { it >= 8 }.toList()
            val atlasW = baseSize * count
            val atlasH = mipSizes.sum()
            val pixels = IntArray(atlasW * atlasH)
            val rectsList = ArrayList<Array<Rect>>(mipSizes.size)

            var yOffset = 0
            mipSizes.forEachIndexed { levelIdx, sz ->
                if (levelIdx > 0) {
                    val prevSz = sz * 2
                    currentTiles = currentTiles.map { src ->
                        FloatArray(sz * sz) { i ->
                            val sx = (i % sz) * 2
                            val sy = (i / sz) * 2
                            (src[sy * prevSz + sx] + src[sy * prevSz + sx + 1] +
                                src[(sy + 1) * prevSz + sx] + src[(sy + 1) * prevSz + sx + 1]) * 0.25f
                        }
                    }
                }
                val rowRects = Array(count) { v ->
                    val xOff = v * sz
                    val tile = currentTiles[v]
                    for (py in 0 until sz) {
                        for (px in 0 until sz) {
                            val alpha = (tile[py * sz + px] * 255f).toInt().coerceIn(0, 255)
                            pixels[(yOffset + py) * atlasW + xOff + px] = (alpha shl 24) or 0x00FFFFFF
                        }
                    }
                    Rect(xOff, yOffset, xOff + sz, yOffset + sz)
                }
                rectsList.add(rowRects)
                yOffset += sz
            }

            val bmp = Bitmap.createBitmap(pixels, atlasW, atlasH, Bitmap.Config.ARGB_8888)
            return SnowAtlas(bmp, rectsList, paddingScale)
        }
    }
}
