package com.hoangbinhan.snowscreen.service.theme

import kotlin.math.sin
import kotlin.random.Random

/**
 * Falling petals or hearts: position, spin and a "flip" phase (petals turning over in the air).
 * Plain arrays, no allocation per frame. Pure Kotlin so it can be unit tested.
 */
class ThemeParticleSim(val capacity: Int = MAX_PARTICLES, seed: Int = 7) {

    companion object {
        const val MAX_PARTICLES = 140
        const val MIN_PARTICLES = 12

        /** Petals are bigger than snowflakes, so the slider's flake count is scaled down. */
        fun countFor(flakeCount: Int): Int = (flakeCount * 0.45f).toInt().coerceIn(MIN_PARTICLES, MAX_PARTICLES)
    }

    private val random = Random(seed)

    val x = FloatArray(capacity)
    val y = FloatArray(capacity)
    /** 0.6..1.4 size factor; bigger ones are "closer", fall faster and are more opaque. */
    val scale = FloatArray(capacity)
    val rotation = FloatArray(capacity)
    val flip = FloatArray(capacity)
    val sprite = IntArray(capacity)
    private val fallSpeed = FloatArray(capacity)
    private val spinSpeed = FloatArray(capacity)
    private val flipSpeed = FloatArray(capacity)
    private val swayPhase = FloatArray(capacity)
    private val swaySpeed = FloatArray(capacity)

    var count = 0
        private set

    private var width = 0f
    private var height = 0f
    private var density = 1f
    private var spriteCount = 1

    fun resize(w: Int, h: Int, dpDensity: Float) {
        val wasEmpty = width <= 0f || height <= 0f
        width = w.toFloat()
        height = h.toFloat()
        density = dpDensity
        if (wasEmpty) {
            for (i in 0 until count) spawn(i, anywhere = true)
        }
    }

    /** Sets how many particles fall and how many sprite kinds the current theme has. */
    fun configure(targetCount: Int, sprites: Int) {
        val target = targetCount.coerceIn(0, capacity)
        val kindsChanged = sprites != spriteCount
        spriteCount = sprites.coerceAtLeast(1)
        if (kindsChanged) {
            for (i in 0 until count) sprite[i] = random.nextInt(spriteCount)
        }
        while (count < target) {
            spawn(count, anywhere = true)
            count++
        }
        if (count > target) count = target
    }

    /**
     * Advances by [dt] seconds. [speedMul] is the speed slider; [windDpPerSec] pushes sideways
     * (positive = right).
     */
    fun step(dt: Float, speedMul: Float, windDpPerSec: Float) {
        if (width <= 0f || height <= 0f) return
        val margin = 40f * density
        val windPx = windDpPerSec * density
        val speed = speedMul.coerceIn(0.2f, 3f)
        for (i in 0 until count) {
            swayPhase[i] += swaySpeed[i] * dt
            val sway = sin(swayPhase[i]) * 28f * density
            y[i] += fallSpeed[i] * density * speed * dt
            x[i] += (sway + windPx * scale[i]) * dt
            rotation[i] += spinSpeed[i] * dt
            flip[i] += flipSpeed[i] * dt

            if (y[i] > height + margin) {
                spawn(i, anywhere = false)
            } else if (x[i] > width + margin) {
                x[i] = -margin
            } else if (x[i] < -margin) {
                x[i] = width + margin
            }
        }
    }

    private fun spawn(i: Int, anywhere: Boolean) {
        val w = if (width > 0f) width else 1080f
        val h = if (height > 0f) height else 1920f
        scale[i] = 0.6f + random.nextFloat() * 0.8f
        x[i] = random.nextFloat() * w
        y[i] = if (anywhere) random.nextFloat() * h else -40f * density * scale[i]
        rotation[i] = random.nextFloat() * 360f
        flip[i] = random.nextFloat() * 6.2832f
        sprite[i] = random.nextInt(spriteCount)
        // Bigger (closer) particles fall faster, like the snow's depth layers.
        fallSpeed[i] = (45f + random.nextFloat() * 45f) * (0.7f + scale[i] * 0.4f)
        spinSpeed[i] = (random.nextFloat() - 0.5f) * 120f
        flipSpeed[i] = 1.2f + random.nextFloat() * 2.4f
        swayPhase[i] = random.nextFloat() * 6.2832f
        swaySpeed[i] = 0.8f + random.nextFloat() * 1.2f
    }
}
