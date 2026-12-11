package com.hoangbinhan.snowscreen.service.snow

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.random.Random

/** Physics and visual configuration for one [SnowEngine] layer group. */
data class SnowConfig(
    val density: Float,
    val fallSpeed: Float,
    val minRadius: Float,
    val maxRadius: Float,
    val layers: Int,
    val wind: Float,
    val opacity: Float,
    val gusts: Float,
    val turbulence: Float,
    val flutter: Float,
    val respawnSpread: Float = 0f
)

/**
 * Structure-of-Arrays particle physics engine simulating multi-depth snowfall
 * with 3D Perlin curl turbulence, horizontal gust waves, and micro-flutter.
 */
class SnowEngine(
    private var config: SnowConfig,
    dpDensityRaw: Float,
    seed: Int = 1,
    private val enableClassicFeatures: Boolean = false
) {
    private val dpDensity = dpDensityRaw.coerceAtLeast(0.5f)
    private val rng = Random(seed)
    var width = 0f
        private set
    var height = 0f
        private set
    var count = 0
        private set

    private var curFallSpeed = config.fallSpeed
    private var curWind = config.wind
    private var curGusts = config.gusts
    private var curTurbulence = config.turbulence
    private var curFlutter = config.flutter
    private var curMinRadius = config.minRadius
    private var curMaxRadius = config.maxRadius
    private var curOpacity = config.opacity

    private var timeP = 0f
    private var timeQ = 0f
    private var timeR = 0f
    private var windSign = 1f
    private var frameCount = 0
    private var noiseStride = 1
    private val curlTmp = FloatArray(2)

    private var randLayer = FloatArray(0)
    private var randSize = FloatArray(0)
    var randVariant = FloatArray(0)
        private set
    private var randFlutterY = FloatArray(0)
    private var randSpeed = FloatArray(0)
    private var randTurb = FloatArray(0)

    private var baseFall = FloatArray(0)
    private var baseWind = FloatArray(0)
    private var gustAmp = FloatArray(0)
    private var turbAmp = FloatArray(0)
    private var flutterAmp = FloatArray(0)
    private var dirSign = FloatArray(0)
    private var turbScale = FloatArray(0)
    private var flutterSpeed = FloatArray(0)
    private var tau = FloatArray(0)
    private var zPhase = FloatArray(0)
    var radius = FloatArray(0)
        private set
    var alpha = FloatArray(0)
        private set

    private var posX = FloatArray(0)
    private var posY = FloatArray(0)
    private var velX = FloatArray(0)
    private var targetVx = FloatArray(0)
    private var curlVy = FloatArray(0)
    private var gustLift = FloatArray(0)
    private var flutterPhase = FloatArray(0)
    var drawX = FloatArray(0)
        private set
    var drawY = FloatArray(0)
        private set

    // Classic crystal properties (allocated only when enableClassicFeatures = true)
    private var enabledTypes = intArrayOf(0)
    var particleType = IntArray(0)
        private set
    var rotAngle = FloatArray(0)
        private set
    var rotSpeed = FloatArray(0)
        private set
    var tiltPhase = FloatArray(0)
        private set
    var tiltSpeed = FloatArray(0)
        private set
    var drawAlpha = FloatArray(0)
        private set

    fun setEnabledTypes(types: IntArray) {
        if (!enableClassicFeatures || types.isEmpty()) return
        val sanitized = IntArray(types.size) { types[it].coerceIn(0, CrystalShapeProfiles.SHAPE_COUNT - 1) }
        enabledTypes = sanitized
        for (i in 0 until count) {
            if (!containsType(sanitized, particleType[i])) {
                assignTypeAndMotion(i, sanitized[rng.nextInt(sanitized.size)])
                recomputeParams(i)
            }
        }
    }

    private fun containsType(arr: IntArray, value: Int): Boolean {
        for (v in arr) {
            if (v == value) return true
        }
        return false
    }

    private fun assignTypeAndMotion(i: Int, type: Int) {
        particleType[i] = type
        val profile = CrystalShapeProfiles.forType(type)
        val spinSign = if (rng.nextBoolean()) 1f else -1f
        rotSpeed[i] = spinSign * lerp(14f, 36f, rng.nextFloat()) * profile.spinFactor
        tiltSpeed[i] = lerp(1.1f, 2.2f, rng.nextFloat()) * profile.tiltFactor
    }

    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

    private fun gustWave(phase: Float): Float {
        val t = ((PerlinNoise.perlin2(phase, 91.7f) - 0.1f) / 0.35f).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun targetCount(): Int {
        if (width <= 0f || height <= 0f || config.density <= 0f) return 0
        val wDp = width / dpDensity
        val hDp = height / dpDensity
        return ((wDp * hDp / 10000f) * config.density).roundToInt().coerceIn(0, MAX_PARTICLES)
    }

    fun clear() {
        count = 0
    }

    fun resize(w: Int, h: Int) {
        val fw = w.toFloat()
        val fh = h.toFloat()
        if (fw == width && fh == height) return
        if (width > 0f && height > 0f) {
            val sx = fw / width
            val sy = fh / height
            for (i in 0 until count) {
                posX[i] *= sx
                posY[i] *= sy
            }
        }
        width = fw
        height = fh
        ensureCapacityAndSpawn(seedOnScreen = count == 0)
        for (i in 0 until count) updateFlutterDraw(i)
    }

    fun setConfig(newCfg: SnowConfig, instant: Boolean = false) {
        config = newCfg
        if (instant || count == 0) {
            curFallSpeed = newCfg.fallSpeed
            curWind = newCfg.wind
            curGusts = newCfg.gusts
            curTurbulence = newCfg.turbulence
            curFlutter = newCfg.flutter
            curMinRadius = newCfg.minRadius
            curMaxRadius = newCfg.maxRadius
            curOpacity = newCfg.opacity
        }
        if (instant) {
            for (i in 0 until count) recomputeParams(i)
        }
        val target = targetCount()
        pruneAbove(target)
        ensureCapacityAndSpawn(seedOnScreen = count == 0)
    }

    private fun recomputeParams(i: Int) {
        val layers = config.layers.coerceAtLeast(1)
        val layerT = if (layers == 1) 1f else {
            min((randLayer[i] * layers).toInt(), layers - 1) / (layers - 1f)
        }
        val depthScale = lerp(0.4f, 1f, layerT) * dpDensity
        baseFall[i] = curFallSpeed * depthScale * lerp(0.75f, 1.25f, randSpeed[i])
        baseWind[i] = curWind * depthScale
        gustAmp[i] = curGusts * depthScale
        turbAmp[i] = curTurbulence * depthScale
        turbScale[i] = lerp(0.6f, 1.4f, randTurb[i])
        dirSign[i] = if (abs(curWind) < 1f) 0f else sign(curWind)
        flutterAmp[i] = curFlutter * dpDensity * lerp(0.5f, 1f, layerT)
        flutterSpeed[i] = lerp(0.25f, 0.6f, randSize[i])
        tau[i] = lerp(0.15f, 0.35f, randSize[i])
        zPhase[i] = 37.3f * layerT
        val typeRadiusFactor = if (enableClassicFeatures) {
            CrystalShapeProfiles.forType(particleType[i]).radiusFactor
        } else {
            1f
        }
        radius[i] = lerp(curMinRadius, curMaxRadius, layerT) * lerp(0.8f, 1.2f, randSize[i]) * typeRadiusFactor * dpDensity
        alpha[i] = (curOpacity * lerp(0.25f, 1f, layerT)).coerceIn(0f, 1f)
    }

    private fun initParticle(i: Int) {
        randLayer[i] = rng.nextFloat()
        randSize[i] = rng.nextFloat()
        randVariant[i] = rng.nextFloat()
        randFlutterY[i] = rng.nextFloat() * 256f
        flutterPhase[i] = rng.nextFloat() * 256f
        randSpeed[i] = rng.nextFloat()
        randTurb[i] = rng.nextFloat()
        posX[i] = rng.nextFloat() * width
        if (enableClassicFeatures) {
            val type = enabledTypes[rng.nextInt(enabledTypes.size)]
            rotAngle[i] = rng.nextFloat() * 360f
            tiltPhase[i] = rng.nextFloat() * TWO_PI
            assignTypeAndMotion(i, type)
        }
        recomputeParams(i)
        sampleCurl(i)
        velX[i] = targetVx[i]
    }

    private fun sampleCurl(i: Int) {
        val xDp = posX[i] / dpDensity
        val yDp = posY[i] / dpDensity
        PerlinNoise.perlin3GradXY(xDp / 180f, yDp / 180f, timeP + zPhase[i], curlTmp)
        val s = if (dirSign[i] == 0f) windSign else dirSign[i]
        val gust = gustWave(timeQ - (xDp * s) / 2500f) * gustAmp[i] * turbScale[i]
        targetVx[i] = baseWind[i] + s * gust + curlTmp[1] * turbAmp[i] * turbScale[i]
        curlVy[i] = -curlTmp[0] * turbAmp[i] * turbScale[i] * 0.5f
        gustLift[i] = gust * 0.5f
    }

    private fun computeEdgeFade(y: Float, viewH: Float, rad: Float): Float {
        if (viewH <= 0f) return 1f
        val topSpan = (22f * dpDensity).coerceAtLeast(1f)
        val topT = ((y + rad) / topSpan).coerceIn(0f, 1f)
        val topFade = topT * topT * (3f - 2f * topT)

        val bottomSpan = (44f * dpDensity).coerceAtLeast(1f)
        val bottomFade = if (viewH > bottomSpan * 2f) {
            val bt = ((viewH + rad * 0.5f - y) / bottomSpan).coerceIn(0f, 1f)
            bt * bt * (3f - 2f * bt)
        } else {
            1f
        }
        return topFade * bottomFade
    }

    private fun updateFlutterDraw(i: Int) {
        val ph = flutterPhase[i]
        val b = randFlutterY[i]
        val amp = flutterAmp[i]
        drawX[i] = posX[i] + PerlinNoise.perlin2(ph, b) * amp
        val dy = posY[i] + PerlinNoise.perlin2(ph, b + 101.3f) * amp * 0.5f
        drawY[i] = dy
        if (enableClassicFeatures) {
            drawAlpha[i] = alpha[i] * computeEdgeFade(dy, height, radius[i])
        }
    }

    private fun swapRemove(i: Int) {
        val last = count - 1
        if (i != last) {
            randLayer[i] = randLayer[last]
            randSize[i] = randSize[last]
            randVariant[i] = randVariant[last]
            randFlutterY[i] = randFlutterY[last]
            randSpeed[i] = randSpeed[last]
            randTurb[i] = randTurb[last]
            baseFall[i] = baseFall[last]
            baseWind[i] = baseWind[last]
            gustAmp[i] = gustAmp[last]
            turbAmp[i] = turbAmp[last]
            flutterAmp[i] = flutterAmp[last]
            dirSign[i] = dirSign[last]
            turbScale[i] = turbScale[last]
            flutterSpeed[i] = flutterSpeed[last]
            tau[i] = tau[last]
            zPhase[i] = zPhase[last]
            radius[i] = radius[last]
            alpha[i] = alpha[last]
            posX[i] = posX[last]
            posY[i] = posY[last]
            velX[i] = velX[last]
            targetVx[i] = targetVx[last]
            curlVy[i] = curlVy[last]
            gustLift[i] = gustLift[last]
            flutterPhase[i] = flutterPhase[last]
            drawX[i] = drawX[last]
            drawY[i] = drawY[last]
            if (enableClassicFeatures) {
                particleType[i] = particleType[last]
                rotAngle[i] = rotAngle[last]
                rotSpeed[i] = rotSpeed[last]
                tiltPhase[i] = tiltPhase[last]
                tiltSpeed[i] = tiltSpeed[last]
                drawAlpha[i] = drawAlpha[last]
            }
        }
        count = last
    }

    private fun pruneAbove(target: Int) {
        var i = 0
        while (i < count && count > target) {
            if (drawY[i] + radius[i] < 0f) swapRemove(i) else i++
        }
    }

    private fun ensureCapacityAndSpawn(seedOnScreen: Boolean = false) {
        val target = targetCount()
        if (count >= target) return
        if (target > posX.size) {
            randLayer = randLayer.copyOf(target)
            randSize = randSize.copyOf(target)
            randVariant = randVariant.copyOf(target)
            randFlutterY = randFlutterY.copyOf(target)
            randSpeed = randSpeed.copyOf(target)
            randTurb = randTurb.copyOf(target)
            baseFall = baseFall.copyOf(target)
            baseWind = baseWind.copyOf(target)
            gustAmp = gustAmp.copyOf(target)
            turbAmp = turbAmp.copyOf(target)
            flutterAmp = flutterAmp.copyOf(target)
            dirSign = dirSign.copyOf(target)
            turbScale = turbScale.copyOf(target)
            flutterSpeed = flutterSpeed.copyOf(target)
            tau = tau.copyOf(target)
            zPhase = zPhase.copyOf(target)
            radius = radius.copyOf(target)
            alpha = alpha.copyOf(target)
            posX = posX.copyOf(target)
            posY = posY.copyOf(target)
            velX = velX.copyOf(target)
            targetVx = targetVx.copyOf(target)
            curlVy = curlVy.copyOf(target)
            gustLift = gustLift.copyOf(target)
            flutterPhase = flutterPhase.copyOf(target)
            drawX = drawX.copyOf(target)
            drawY = drawY.copyOf(target)
            if (enableClassicFeatures) {
                particleType = particleType.copyOf(target)
                rotAngle = rotAngle.copyOf(target)
                rotSpeed = rotSpeed.copyOf(target)
                tiltPhase = tiltPhase.copyOf(target)
                tiltSpeed = tiltSpeed.copyOf(target)
                drawAlpha = drawAlpha.copyOf(target)
            }
        }
        val span = height * (config.respawnSpread + 1.3f)
        for (i in count until target) {
            initParticle(i)
            posY[i] = if (seedOnScreen) {
                rng.nextFloat() * height - rng.nextFloat() * height * 0.2f
            } else {
                -(radius[i] + flutterAmp[i] * 0.5f) - rng.nextFloat() * span
            }
            updateFlutterDraw(i)
        }
        count = target
    }

    fun step(dtRaw: Float) {
        if (width <= 0f || height <= 0f) return
        val dt = dtRaw.coerceIn(0f, 0.1f)
        val smooth = 1f - exp((-dt / 0.6f).toDouble()).toFloat()
        curFallSpeed = lerp(curFallSpeed, config.fallSpeed, smooth)
        curWind = lerp(curWind, config.wind, smooth)
        curGusts = lerp(curGusts, config.gusts, smooth)
        curTurbulence = lerp(curTurbulence, config.turbulence, smooth)
        curFlutter = lerp(curFlutter, config.flutter, smooth)
        curMinRadius = lerp(curMinRadius, config.minRadius, smooth)
        curMaxRadius = lerp(curMaxRadius, config.maxRadius, smooth)
        curOpacity = lerp(curOpacity, config.opacity, smooth)

        timeP = (timeP + 0.07f * dt) % 256f
        timeQ = (timeQ + 0.20f * dt) % 256f
        timeR = (timeR + 0.02f * dt) % 256f
        if (gustWave(timeQ - (width / dpDensity) * 0.5f / 2500f) <= 0f) {
            windSign = if (PerlinNoise.perlin2(timeR, 57.3f) >= 0f) 1f else -1f
        }

        frameCount++
        noiseStride = if (dt > 0f) (0.05f / dt).toInt().coerceIn(1, 8) else 1
        ensureCapacityAndSpawn(seedOnScreen = count == 0)
        val target = targetCount()
        if (count > target) pruneAbove(target)

        // Smoothly propagate interpolated config values to active particles.
        for (i in 0 until count) recomputeParams(i)

        var i = 0
        while (i < count) {
            if ((frameCount + i) % noiseStride == 0) sampleCurl(i)
            val blend = 1f - exp((-dt / tau[i]).toDouble()).toFloat()
            velX[i] += (targetVx[i] - velX[i]) * blend
            posX[i] += velX[i] * dt

            val vy = max(baseFall[i] + curlVy[i], baseFall[i] * 0.25f) - gustLift[i]
            posY[i] += vy * dt
            flutterPhase[i] = (flutterPhase[i] + flutterSpeed[i] * dt) % 256f
            if (enableClassicFeatures) {
                val profile = CrystalShapeProfiles.forType(particleType[i])
                val windSpin = (velX[i] / dpDensity) * 0.12f * profile.spinFactor
                rotAngle[i] = (rotAngle[i] + (rotSpeed[i] + windSpin) * dt) % 360f
                tiltPhase[i] = (tiltPhase[i] + tiltSpeed[i] * dt) % TWO_PI
            }

            val margin = radius[i] + flutterAmp[i]
            if (posX[i] > width + margin) posX[i] -= width + margin * 2f
            else if (posX[i] < -margin) posX[i] += width + margin * 2f

            if (posY[i] - radius[i] > height) {
                if (count > target) {
                    swapRemove(i)
                    continue
                }
                initParticle(i)
                posY[i] = -(radius[i] + flutterAmp[i] * 0.5f) -
                    rng.nextFloat() * height * (config.respawnSpread + 0.3f)
                updateFlutterDraw(i)
            }
            i++
        }
        for (idx in 0 until count) updateFlutterDraw(idx)
    }

    private companion object {
        const val MAX_PARTICLES = 1500
        const val TWO_PI = (2.0 * PI).toFloat()
    }
}
