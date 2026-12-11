package com.hoangbinhan.snowscreen.service.snow

import android.graphics.Bitmap
import android.graphics.Rect
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Procedural mipmapped sprite sheet for the 8 classic snowflake shapes (`0..7`),
 * generating 4 soft-shaded organic micro-variants per shape with luminous cores,
 * tapered crystal geometry, Gaussian halos, and anti-aliased mip levels (`>= 8px`).
 */
class CrystalAtlas(
    val bitmap: Bitmap,
    private val mipLevels: Array<List<Array<Rect>>>,
    val paddingScale: Float
) {
    fun rectFor(flakeType: Int, variantSeed: Float, diameterPx: Float): Rect {
        val typeLevels = mipLevels[flakeType.coerceIn(0, mipLevels.lastIndex)]
        var level = 0
        while (level + 1 < typeLevels.size && typeLevels[level + 1][0].width().toFloat() >= diameterPx) {
            level++
        }
        val rects = typeLevels[level]
        val idx = (variantSeed * rects.size).toInt().coerceIn(0, rects.size - 1)
        return rects[idx]
    }

    fun recycle() {
        if (!bitmap.isRecycled) {
            bitmap.recycle()
        }
    }

    companion object {
        const val BASE_SIZE: Int = 72
        const val VARIANTS_PER_SHAPE: Int = 4
        const val PADDING_SCALE: Float = 1.75f

        fun create(rng: Random = Random(0xC4157A1)): CrystalAtlas {
            val mipSizes = generateSequence(BASE_SIZE) { it / 2 }.takeWhile { it >= 8 }.toList()
            val atlasW = BASE_SIZE * VARIANTS_PER_SHAPE
            val shapeHeight = mipSizes.sum()
            val atlasH = shapeHeight * CrystalShapeProfiles.SHAPE_COUNT
            val pixels = IntArray(atlasW * atlasH)

            val allShapeMips: Array<List<Array<Rect>>> = Array(CrystalShapeProfiles.SHAPE_COUNT) { shapeType ->
                var currentVariants = List(VARIANTS_PER_SHAPE) { variant ->
                    rasterizeVariant(shapeType, variant, BASE_SIZE, rng)
                }

                val levelsForShape = ArrayList<Array<Rect>>(mipSizes.size)
                var yOffset = shapeType * shapeHeight
                mipSizes.forEachIndexed { levelIdx, sz ->
                    if (levelIdx > 0) {
                        val prevSz = sz * 2
                        currentVariants = currentVariants.map { src ->
                            FloatArray(sz * sz) { idx ->
                                val sx = (idx % sz) * 2
                                val sy = (idx / sz) * 2
                                (src[sy * prevSz + sx] + src[sy * prevSz + sx + 1] +
                                    src[(sy + 1) * prevSz + sx] + src[(sy + 1) * prevSz + sx + 1]) * 0.25f
                            }
                        }
                    }
                    val rowRects = Array(VARIANTS_PER_SHAPE) { v ->
                        val xOff = v * sz
                        val tile = currentVariants[v]
                        for (py in 0 until sz) {
                            val dstRow = (yOffset + py) * atlasW + xOff
                            val srcRow = py * sz
                            for (px in 0 until sz) {
                                val alpha = (tile[srcRow + px] * 255f).toInt().coerceIn(0, 255)
                                pixels[dstRow + px] = (alpha shl 24) or 0x00FFFFFF
                            }
                        }
                        Rect(xOff, yOffset, xOff + sz, yOffset + sz)
                    }
                    levelsForShape.add(rowRects)
                    yOffset += sz
                }
                levelsForShape
            }

            val bmp = Bitmap.createBitmap(pixels, atlasW, atlasH, Bitmap.Config.ARGB_8888)
            return CrystalAtlas(bmp, allShapeMips, PADDING_SCALE)
        }

        private fun rasterizeVariant(
            shapeType: Int,
            variant: Int,
            size: Int,
            rng: Random
        ): FloatArray {
            val half = size * 0.5f
            val invHalf = 1f / half
            val phaseA = rng.nextFloat() * (2f * PI.toFloat())
            val phaseB = rng.nextFloat() * (2f * PI.toFloat())
            val jitter = (variant - 1.5f) * 0.045f

            val puffCentersX = FloatArray(6)
            val puffCentersY = FloatArray(6)
            val puffRadii = FloatArray(6)
            val puffWeights = FloatArray(6)
            if (shapeType == 3) {
                // Organic asymmetric overlapping cloud puffs for Fluffy Cluster
                puffCentersX[0] = (rng.nextFloat() - 0.5f) * 0.12f
                puffCentersY[0] = (rng.nextFloat() - 0.5f) * 0.12f
                puffRadii[0] = 0.42f + (rng.nextFloat() - 0.5f) * 0.06f
                puffWeights[0] = 0.85f
                for (k in 1 until 6) {
                    val ang = (k - 1) * (2f * PI.toFloat() / 5f) + rng.nextFloat() * 0.65f
                    val dist = 0.24f + rng.nextFloat() * 0.20f
                    puffCentersX[k] = cos(ang.toDouble()).toFloat() * dist
                    puffCentersY[k] = sin(ang.toDouble()).toFloat() * dist
                    puffRadii[k] = 0.24f + rng.nextFloat() * 0.12f
                    puffWeights[k] = 0.52f + rng.nextFloat() * 0.26f
                }
            }

            return FloatArray(size * size) { idx ->
                val x = ((idx % size) + 0.5f - half) * invHalf
                val y = ((idx / size) + 0.5f - half) * invHalf
                val r = sqrt((x * x + y * y).toDouble()).toFloat()
                if (r >= 0.99f) return@FloatArray 0f

                val rawAlpha = when (shapeType) {
                    0 -> sampleDendrite(x, y, r, jitter, phaseA)
                    1 -> sampleHexPlate(x, y, r, jitter, phaseA)
                    2 -> sampleStar8(x, y, r, jitter, phaseA)
                    3 -> sampleCluster(x, y, r, phaseA, phaseB, puffCentersX, puffCentersY, puffRadii, puffWeights)
                    4 -> sampleDiamondTip(x, y, r, jitter, phaseA)
                    5 -> sampleStar12(x, y, r, jitter, phaseA)
                    6 -> sampleCrossCrystal(x, y, r, jitter, phaseA)
                    else -> sampleSoftDust(x, y, r, phaseA, phaseB)
                }

                // Smooth radial aperture fade avoids clipping at tile edges across all mip levels
                val edgeFade = 1f - smoothstep(0.80f, 0.98f, r)
                (rawAlpha * edgeFade).coerceIn(0f, 1f)
            }
        }

        private fun sampleDendrite(x: Float, y: Float, r: Float, jitter: Float, phase: Float): Float {
            val sector = foldSector(x, y, 6)
            val fx = sector.x
            val fy = abs(sector.y)

            // Main tapered crystal arm with delicate organic frost edge modulation
            val frostMod = 1f + 0.14f * sin((r * 22f + phase).toDouble()).toFloat()
            val stem = taperedStroke(fx, fy, 0f, 0f, 0.68f + jitter * 0.5f, 0f, 0.046f * frostMod, 0.012f, 0.030f)

            // Primary feathery fern branches
            val b1Pos = 0.30f + jitter * 0.4f
            val b1Len = 0.25f + jitter * 0.25f
            val ang1 = 0.92f + jitter * 0.5f // ~53 deg
            val branch1 = taperedStroke(
                fx, fy, b1Pos, 0f,
                b1Pos + cos(ang1.toDouble()).toFloat() * b1Len,
                sin(ang1.toDouble()).toFloat() * b1Len,
                0.030f, 0.008f, 0.026f
            )

            // Secondary finer outer branches
            val b2Pos = 0.51f + jitter * 0.3f
            val b2Len = 0.14f - jitter * 0.15f
            val ang2 = 0.84f
            val branch2 = taperedStroke(
                fx, fy, b2Pos, 0f,
                b2Pos + cos(ang2.toDouble()).toFloat() * b2Len,
                sin(ang2.toDouble()).toFloat() * b2Len,
                0.022f, 0.007f, 0.024f
            )

            val structure = max(stem, max(branch1, branch2))
            val core = exp((-36f * r * r).toDouble()).toFloat() * 0.72f
            val halo = exp((-5.5f * r * r).toDouble()).toFloat() * 0.24f
            return max(structure * 0.90f, core) + halo * (1f - structure * 0.35f)
        }

        private fun sampleHexPlate(x: Float, y: Float, r: Float, jitter: Float, phase: Float): Float {
            val dHex = sdHexagon(x, y, 0.55f + jitter * 0.4f)
            val plateFill = (1f - smoothstep(-0.04f, 0.05f, dHex)) * (0.28f + 0.14f * smoothstep(0.18f, 0.54f, r))
            val rimDist = abs(dHex + 0.02f)
            val rim = 1f - smoothstep(0.012f, 0.052f, rimDist)

            val dInnerHex = sdHexagon(x, y, 0.28f - jitter * 0.2f)
            val innerRim = (1f - smoothstep(0.010f, 0.042f, abs(dInnerHex))) * 0.72f

            val sector = foldSector(x, y, 6)
            val vein = taperedStroke(sector.x, abs(sector.y), 0f, 0f, 0.54f, 0f, 0.026f, 0.010f, 0.025f) * 0.68f
            val hexCore = exp((-28f * r * r).toDouble()).toFloat() * 0.65f
            val frostShimmer = 0.94f + 0.06f * sin((phase + r * 14f).toDouble()).toFloat()
            val halo = exp((-5.0f * r * r).toDouble()).toFloat() * 0.22f

            val crystal = max(max(plateFill, rim * 0.88f), max(innerRim, max(vein, hexCore))) * frostShimmer
            return crystal + halo * (1f - crystal * 0.4f)
        }

        private fun sampleStar8(x: Float, y: Float, r: Float, jitter: Float, phase: Float): Float {
            val s4 = foldSector(x, y, 4)
            val primary = taperedStroke(s4.x, abs(s4.y), 0f, 0f, 0.69f + jitter * 0.4f, 0f, 0.044f, 0.008f, 0.028f)

            // Rotated 45 deg for secondary diagonal rays
            val c45 = 0.70710677f
            val rx = x * c45 - y * c45
            val ry = x * c45 + y * c45
            val sDiag = foldSector(rx, ry, 4)
            val secondary = taperedStroke(sDiag.x, abs(sDiag.y), 0f, 0f, 0.48f - jitter * 0.3f, 0f, 0.032f, 0.007f, 0.026f) * 0.84f

            val core = exp((-24f * r * r).toDouble()).toFloat() * 0.82f
            val corona = exp((-6.2f * r * r).toDouble()).toFloat() * 0.26f
            val body = max(max(primary * 0.94f, secondary), core)
            val micro = 0.96f + 0.04f * cos((phase + r * 10f).toDouble()).toFloat()
            return body * micro + corona * (1f - body * 0.35f)
        }

        private fun sampleCluster(
            x: Float,
            y: Float,
            r: Float,
            phaseA: Float,
            phaseB: Float,
            px: FloatArray,
            py: FloatArray,
            pr: FloatArray,
            pw: FloatArray
        ): Float {
            val theta = atan2(y.toDouble(), x.toDouble()).toFloat()
            val warp = 1f + 0.09f * sin((3f * theta + phaseA).toDouble()).toFloat() +
                0.05f * sin((5f * theta + phaseB).toDouble()).toFloat()
            var acc = 1f
            for (k in px.indices) {
                val dx = (x - px[k]) * warp
                val dy = (y - py[k]) * warp
                val rad = pr[k]
                val d2 = (dx * dx + dy * dy) / (rad * rad)
                val puff = (exp((-2.6f * d2).toDouble()).toFloat() * pw[k]).coerceIn(0f, 0.95f)
                acc *= (1f - puff)
            }
            val cloud = 1f - acc
            val mist = exp((-3.4f * r * r).toDouble()).toFloat() * 0.24f
            return (cloud * 0.90f + mist * (1f - cloud * 0.45f)).coerceIn(0f, 1f)
        }

        private fun sampleDiamondTip(x: Float, y: Float, r: Float, jitter: Float, phase: Float): Float {
            val s6 = foldSector(x, y, 6)
            val fx = s6.x
            val fy = abs(s6.y)

            val stemLen = 0.44f + jitter * 0.3f
            val stem = taperedStroke(fx, fy, 0f, 0f, stemLen, 0f, 0.036f, 0.016f, 0.025f)

            // Faceted diamond crystal tip centered past stem end
            val cx = stemLen + 0.13f
            val dx = abs(fx - cx) / 0.15f
            val dy = fy / 0.088f
            val dRhombus = (dx + dy) - 1f
            val diamondRim = 1f - smoothstep(-0.08f, 0.22f, abs(dRhombus))
            val diamondFill = (1f - smoothstep(-0.05f, 0.20f, dRhombus)) * 0.72f
            val facetHighlight = 0.92f + 0.08f * sin((phase + fx * 18f).toDouble()).toFloat()
            val tip = max(diamondFill, diamondRim * 0.92f) * facetHighlight

            // Subtle side frost barb
            val barb = taperedStroke(fx, fy, 0.25f, 0f, 0.32f, 0.085f, 0.018f, 0.006f, 0.022f) * 0.65f
            val core = exp((-32f * r * r).toDouble()).toFloat() * 0.72f
            val halo = exp((-5.4f * r * r).toDouble()).toFloat() * 0.24f
            val crystal = max(max(stem * 0.88f, tip), max(barb, core))
            return crystal + halo * (1f - crystal * 0.35f)
        }

        private fun sampleStar12(x: Float, y: Float, r: Float, jitter: Float, phase: Float): Float {
            val s6 = foldSector(x, y, 6)
            val primary = taperedStroke(s6.x, abs(s6.y), 0f, 0f, 0.69f + jitter * 0.35f, 0f, 0.038f, 0.007f, 0.024f)

            // Offset by 30 deg for alternating 6 secondary rays
            val angle30 = (PI / 6.0)
            val c30 = cos(angle30).toFloat()
            val s30 = sin(angle30).toFloat()
            val rx = x * c30 - y * s30
            val ry = x * s30 + y * c30
            val sAlt = foldSector(rx, ry, 6)
            val secondary = taperedStroke(sAlt.x, abs(sAlt.y), 0f, 0f, 0.45f - jitter * 0.25f, 0f, 0.028f, 0.006f, 0.022f) * 0.82f

            val core = exp((-22f * r * r).toDouble()).toFloat() * 0.86f
            val bloom = exp((-5.8f * r * r).toDouble()).toFloat() * 0.26f
            val wobble = 0.95f + 0.05f * sin((phase + r * 12f).toDouble()).toFloat()
            val crystal = max(max(primary * 0.92f, secondary), core) * wobble
            return crystal + bloom * (1f - crystal * 0.35f)
        }

        private fun sampleCrossCrystal(x: Float, y: Float, r: Float, jitter: Float, phase: Float): Float {
            val s4 = foldSector(x, y, 4)
            val fx = s4.x
            val fy = abs(s4.y)

            val mainLen = 0.60f + jitter * 0.3f
            val mainArm = taperedStroke(fx, fy, 0f, 0f, mainLen, 0f, 0.038f, 0.012f, 0.025f)
            // Soft luminous frost dew-pearl at needle tip instead of flat disk
            val tipDx = fx - (mainLen + 0.02f)
            val tipDist2 = tipDx * tipDx + fy * fy
            val tipPearl = exp((-tipDist2 / 0.0065f).toDouble()).toFloat() * 0.86f

            // Rotated 45 deg for delicate diagonal ice barbs
            val c45 = 0.70710677f
            val rx = x * c45 - y * c45
            val ry = x * c45 + y * c45
            val sDiag = foldSector(rx, ry, 4)
            val diagArm = taperedStroke(sDiag.x, abs(sDiag.y), 0f, 0f, 0.36f - jitter * 0.2f, 0f, 0.026f, 0.006f, 0.022f) * 0.78f

            val core = exp((-26f * r * r).toDouble()).toFloat() * 0.78f
            val halo = exp((-5.5f * r * r).toDouble()).toFloat() * 0.24f
            val shimmer = 0.96f + 0.04f * cos((phase + r * 12f).toDouble()).toFloat()
            val crystal = max(max(mainArm * 0.90f, tipPearl), max(diagArm, core)) * shimmer
            return crystal + halo * (1f - crystal * 0.35f)
        }

        private fun sampleSoftDust(x: Float, y: Float, r: Float, phaseA: Float, phaseB: Float): Float {
            val theta = atan2(y.toDouble(), x.toDouble()).toFloat()
            val mod = 1f + 0.05f * sin((2f * theta + phaseA).toDouble()).toFloat() +
                0.04f * sin((3f * theta + phaseB).toDouble()).toFloat()
            val rn = r / mod
            val inner = exp((-10.5f * rn * rn).toDouble()).toFloat() * 0.74f
            val outer = exp((-3.8f * rn * rn).toDouble()).toFloat() * 0.36f
            return (inner + outer).coerceIn(0f, 1f)
        }

        private data class SectorPoint(val x: Float, val y: Float)

        private fun foldSector(x: Float, y: Float, sectors: Int): SectorPoint {
            val r = sqrt((x * x + y * y).toDouble()).toFloat()
            if (r < 1e-5f) return SectorPoint(0f, 0f)
            val sectorSpan = (2.0 * PI / sectors).toFloat()
            var theta = atan2(y.toDouble(), x.toDouble()).toFloat()
            if (theta < 0f) theta += (2.0 * PI).toFloat()
            var local = theta % sectorSpan
            if (local > sectorSpan * 0.5f) local -= sectorSpan
            return SectorPoint(
                cos(local.toDouble()).toFloat() * r,
                sin(local.toDouble()).toFloat() * r
            )
        }

        private fun taperedStroke(
            px: Float,
            py: Float,
            ax: Float,
            ay: Float,
            bx: Float,
            by: Float,
            wStart: Float,
            wEnd: Float,
            feather: Float
        ): Float {
            val vx = bx - ax
            val vy = by - ay
            val lenSq = vx * vx + vy * vy
            if (lenSq < 1e-6f) return 0f
            val t = (((px - ax) * vx + (py - ay) * vy) / lenSq).coerceIn(0f, 1f)
            val qx = ax + vx * t
            val qy = ay + vy * t
            val dist = sqrt(((px - qx) * (px - qx) + (py - qy) * (py - qy)).toDouble()).toFloat()
            val halfWidth = wStart + (wEnd - wStart) * t
            return 1f - smoothstep(halfWidth - feather * 0.4f, halfWidth + feather, dist)
        }

        private fun sdHexagon(x: Float, y: Float, radius: Float): Float {
            // Standard exact SDF for regular flat-topped hexagon centered at origin
            val kx = -0.8660254f
            val ky = 0.5f
            val kz = 0.57735026f
            var px = abs(x)
            var py = abs(y)
            val dot = 2f * min(kx * px + ky * py, 0f)
            px -= dot * kx
            py -= dot * ky
            px -= px.coerceIn(-kz * radius, kz * radius)
            py -= radius
            val len = sqrt((px * px + py * py).toDouble()).toFloat()
            return if (py < 0f) -len else len
        }

        private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
            if (edge1 <= edge0) return if (x >= edge1) 1f else 0f
            val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
            return t * t * (3f - 2f * t)
        }
    }
}
