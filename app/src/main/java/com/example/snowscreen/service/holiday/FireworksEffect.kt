package com.hoangbinhan.snowscreen.service.holiday

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Fireworks: an occasional rocket any day, and on New Year's Eve a build-up, a 10-second countdown
 * and a five-minute show at local midnight with a "Happy New Year" greeting.
 *
 * Particles live in fixed arrays, so the frame loop allocates nothing.
 */
class FireworksEffect(
    private val density: Float,
    /** Returns the localized greeting for a year, e.g. "Happy New Year 2027!". */
    private val greetingFor: (year: Int) -> String
) {
    private val random = Random(47)

    private val palette = intArrayOf(
        Color.rgb(255, 82, 82),
        Color.rgb(255, 214, 64),
        Color.rgb(105, 240, 174),
        Color.rgb(64, 196, 255),
        Color.rgb(234, 128, 252),
        Color.rgb(255, 255, 255),
        Color.rgb(255, 171, 64)
    )

    // Rockets
    private val maxRockets = 10
    private val rActive = BooleanArray(maxRockets)
    private val rX = FloatArray(maxRockets)
    private val rY = FloatArray(maxRockets)
    private val rStartY = FloatArray(maxRockets)
    private val rTargetY = FloatArray(maxRockets)
    private val rT = FloatArray(maxRockets)
    private val rDur = FloatArray(maxRockets)
    private val rColor = IntArray(maxRockets)
    private val rBig = BooleanArray(maxRockets)

    // Sparks
    private val maxSparks = 900
    private val sX = FloatArray(maxSparks)
    private val sY = FloatArray(maxSparks)
    private val sVx = FloatArray(maxSparks)
    private val sVy = FloatArray(maxSparks)
    private val sLife = FloatArray(maxSparks)
    private val sMaxLife = FloatArray(maxSparks)
    private val sColor = IntArray(maxSparks)
    private val sGravity = FloatArray(maxSparks)
    private var nextSpark = 0

    private val sparkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 2.2f * density
    }
    private val rocketPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val countdownPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textSize = 120f * density
        color = Color.WHITE
        setShadowLayer(14f * density, 0f, 0f, Color.rgb(255, 200, 80))
    }
    private val greetingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textSize = 34f * density
        color = Color.rgb(255, 236, 179)
        setShadowLayer(10f * density, 0f, 0f, Color.rgb(255, 82, 82))
    }

    private var viewW = 0f
    private var viewH = 0f
    private var launchTimer = 1.2f

    private var clockTimer = 0f
    private var state = NewYearSchedule.State(NewYearSchedule.Mode.NORMAL)
    private var greetingYear = 0
    private var greetingText: String = ""

    fun resize(w: Int, h: Int) {
        viewW = w.toFloat()
        viewH = h.toFloat()
    }

    fun step(dt: Float) {
        if (viewW <= 0f) return
        updateClock(dt)

        launchTimer -= dt
        if (launchTimer <= 0f) {
            launch(big = state.mode == NewYearSchedule.Mode.CELEBRATION && random.nextFloat() < 0.35f)
            val (min, max) = NewYearSchedule.launchInterval(state.mode)
            launchTimer = min + random.nextFloat() * (max - min)
        }

        for (i in 0 until maxRockets) {
            if (!rActive[i]) continue
            rT[i] += dt
            val p = (rT[i] / rDur[i]).coerceAtMost(1f)
            // Ease out: fast launch, slowing near the top.
            val eased = 1f - (1f - p) * (1f - p)
            val prevY = rY[i]
            rY[i] = rStartY[i] + (rTargetY[i] - rStartY[i]) * eased
            // Faint trail behind the rocket.
            if (random.nextFloat() < 0.7f) {
                addSpark(rX[i], prevY, (random.nextFloat() - 0.5f) * 15f * density, 20f * density,
                    0.45f, Color.rgb(255, 210, 150), 40f * density)
            }
            if (p >= 1f) {
                rActive[i] = false
                explode(rX[i], rY[i], rColor[i], rBig[i])
            }
        }

        val drag = (1f - 1.25f * dt).coerceIn(0f, 1f)
        for (i in 0 until maxSparks) {
            if (sLife[i] <= 0f) continue
            sLife[i] -= dt
            sVx[i] *= drag
            sVy[i] = sVy[i] * drag + sGravity[i] * dt
            sX[i] += sVx[i] * dt
            sY[i] += sVy[i] * dt
        }
    }

    /** Reads the wall clock twice a second; the frame loop never touches Calendar. */
    private fun updateClock(dt: Float) {
        clockTimer -= dt
        if (clockTimer > 0f) return
        clockTimer = 0.5f
        val now = Calendar.getInstance()
        state = NewYearSchedule.stateAt(
            month = now.get(Calendar.MONTH) + 1,
            day = now.get(Calendar.DAY_OF_MONTH),
            hour = now.get(Calendar.HOUR_OF_DAY),
            minute = now.get(Calendar.MINUTE),
            second = now.get(Calendar.SECOND)
        )
        if (state.showGreeting) {
            val year = now.get(Calendar.YEAR)
            if (year != greetingYear) {
                greetingYear = year
                greetingText = greetingFor(year)
                // Shrink long translations so the greeting always fits on one line.
                val baseSize = 34f * density
                greetingPaint.textSize = baseSize
                val width = greetingPaint.measureText(greetingText)
                if (width > viewW * 0.9f && width > 0f) {
                    greetingPaint.textSize = baseSize * viewW * 0.9f / width
                }
            }
        }
    }

    private fun launch(big: Boolean) {
        val slot = rActive.indexOfFirst { !it }
        if (slot < 0) return
        rActive[slot] = true
        rX[slot] = viewW * (0.15f + random.nextFloat() * 0.7f)
        rStartY[slot] = viewH + 10f * density
        rY[slot] = rStartY[slot]
        rTargetY[slot] = viewH * (0.12f + random.nextFloat() * 0.33f)
        rT[slot] = 0f
        rDur[slot] = 0.9f + random.nextFloat() * 0.5f
        rColor[slot] = palette[random.nextInt(palette.size)]
        rBig[slot] = big
    }

    private fun explode(x: Float, y: Float, color: Int, big: Boolean) {
        val style = random.nextInt(3)
        val count = if (big) 110 else 70
        val speed = (if (big) 230f else 170f) * density
        val gravity = 70f * density
        val second = palette[random.nextInt(palette.size)]
        for (k in 0 until count) {
            val angle = k * (6.2832f / count) + random.nextFloat() * 0.08f
            val v = when (style) {
                0 -> speed * (0.35f + random.nextFloat() * 0.65f) // peony: filled sphere
                1 -> speed * (0.92f + random.nextFloat() * 0.08f) // ring
                else -> speed * (0.5f + random.nextFloat() * 0.5f) // willow: long, heavy, golden
            }
            val life = if (style == 2) 2.2f + random.nextFloat() * 0.6f else 1.2f + random.nextFloat() * 0.6f
            val c = when (style) {
                2 -> Color.rgb(255, 200, 90)
                1 -> if (k % 2 == 0) color else second
                else -> color
            }
            addSpark(x, y, cos(angle) * v, sin(angle) * v, life, c, if (style == 2) gravity * 1.6f else gravity)
        }
    }

    private fun addSpark(x: Float, y: Float, vx: Float, vy: Float, life: Float, color: Int, gravity: Float) {
        val i = nextSpark
        sX[i] = x
        sY[i] = y
        sVx[i] = vx
        sVy[i] = vy
        sLife[i] = life
        sMaxLife[i] = life
        sColor[i] = color
        sGravity[i] = gravity
        nextSpark = (nextSpark + 1) % maxSparks
    }

    fun draw(canvas: Canvas) {
        for (i in 0 until maxSparks) {
            val life = sLife[i]
            if (life <= 0f) continue
            val t = life / sMaxLife[i]
            sparkPaint.color = sColor[i]
            // Twinkle as the spark dies out.
            val flicker = if (t < 0.35f && random.nextFloat() < 0.3f) 0.3f else 1f
            sparkPaint.alpha = (255 * t * flicker).toInt().coerceIn(0, 255)
            val tail = 0.035f
            canvas.drawLine(sX[i] - sVx[i] * tail, sY[i] - sVy[i] * tail, sX[i], sY[i], sparkPaint)
        }

        val r = 2.6f * density
        for (i in 0 until maxRockets) {
            if (!rActive[i]) continue
            rocketPaint.color = rColor[i]
            canvas.drawCircle(rX[i], rY[i], r, rocketPaint)
        }

        if (state.mode == NewYearSchedule.Mode.COUNTDOWN && state.countdown > 0) {
            val text = COUNTDOWN_TEXT[state.countdown.coerceIn(1, 10)]
            canvas.drawText(text, viewW / 2f, viewH * 0.45f, countdownPaint)
        } else if (state.showGreeting && greetingText.isNotEmpty()) {
            canvas.drawText(greetingText, viewW / 2f, viewH * 0.42f, greetingPaint)
        }
    }

    private companion object {
        /** Pre-built strings so drawing the countdown allocates nothing. */
        val COUNTDOWN_TEXT = Array(11) { it.toString() }
    }
}
