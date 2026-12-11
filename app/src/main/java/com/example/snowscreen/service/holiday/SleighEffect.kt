package com.hoangbinhan.snowscreen.service.holiday

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Santa's sleigh flies across the upper part of the screen every now and then,
 * leaving a short trail of golden sparkles.
 */
class SleighEffect(private val density: Float) {

    private val sprite: Bitmap = HolidaySprites.sleigh(density)
    private val spriteW = sprite.width.toFloat()
    private val spriteH = sprite.height.toFloat()
    private val spritePaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)

    private val random = Random(23)
    private var viewW = 0f
    private var viewH = 0f

    // Flight state
    private var flying = false
    // First pass comes soon after the effect is switched on, so the user sees it right away.
    private var waitSec = 2.5f
    private var progress = 0f
    private var durationSec = 9f
    private var leftToRight = true
    private var baseY = 0f
    private var amplitude = 0f
    private var x = 0f
    private var y = 0f

    // Sparkle trail (fixed pool, no allocation per frame)
    private val maxSparks = 48
    private val sx = FloatArray(maxSparks)
    private val sy = FloatArray(maxSparks)
    private val sLife = FloatArray(maxSparks)
    private var nextSpark = 0
    private var sparkTimer = 0f
    private val sparkLifeSec = 1.3f
    private val sparkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.rgb(255, 220, 120)
    }

    fun resize(w: Int, h: Int) {
        viewW = w.toFloat()
        viewH = h.toFloat()
    }

    fun step(dt: Float) {
        if (viewW <= 0f) return
        for (i in 0 until maxSparks) {
            if (sLife[i] > 0f) {
                sLife[i] -= dt
                sy[i] += 18f * density * dt
            }
        }

        if (!flying) {
            waitSec -= dt
            if (waitSec <= 0f) startFlight()
            return
        }

        progress += dt / durationSec
        if (progress >= 1f) {
            flying = false
            waitSec = 20f + random.nextFloat() * 25f
            return
        }

        val travel = viewW + spriteW * 2f
        val dx = -spriteW + travel * progress
        x = if (leftToRight) dx else viewW - dx - spriteW
        y = baseY + sin(progress * 6.2832f * 1.5f) * amplitude

        sparkTimer += dt
        while (sparkTimer > 0.045f) {
            sparkTimer -= 0.045f
            val tailX = if (leftToRight) x + spriteW * 0.05f else x + spriteW * 0.95f
            sx[nextSpark] = tailX + (random.nextFloat() - 0.5f) * 8f * density
            sy[nextSpark] = y + spriteH * 0.8f + (random.nextFloat() - 0.5f) * 8f * density
            sLife[nextSpark] = sparkLifeSec
            nextSpark = (nextSpark + 1) % maxSparks
        }
    }

    private fun startFlight() {
        flying = true
        progress = 0f
        durationSec = 8f + random.nextFloat() * 3f
        leftToRight = random.nextBoolean()
        baseY = viewH * (0.1f + random.nextFloat() * 0.22f)
        amplitude = spriteH * (0.25f + random.nextFloat() * 0.35f)
    }

    fun draw(canvas: Canvas) {
        val r = 1.6f * density
        for (i in 0 until maxSparks) {
            val life = sLife[i]
            if (life <= 0f) continue
            val t = life / sparkLifeSec
            sparkPaint.alpha = (255 * t).toInt()
            canvas.drawCircle(sx[i], sy[i], r * (0.4f + 0.6f * t), sparkPaint)
        }

        if (!flying) return
        // Tilt the sleigh slightly along its wave path.
        val tilt = cos(progress * 6.2832f * 1.5f) * 6f
        canvas.save()
        if (leftToRight) {
            canvas.rotate(-tilt, x + spriteW / 2f, y + spriteH / 2f)
            canvas.drawBitmap(sprite, x, y, spritePaint)
        } else {
            canvas.rotate(tilt, x + spriteW / 2f, y + spriteH / 2f)
            canvas.scale(-1f, 1f, x + spriteW / 2f, y + spriteH / 2f)
            canvas.drawBitmap(sprite, x, y, spritePaint)
        }
        canvas.restore()
    }

    fun release() {
        sprite.recycle()
    }
}
