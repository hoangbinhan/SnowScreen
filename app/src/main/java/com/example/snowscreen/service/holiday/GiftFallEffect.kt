package com.hoangbinhan.snowscreen.service.holiday

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import kotlin.math.sin
import kotlin.random.Random

/** Presents, candy canes, bells and ornaments drifting down between the snowflakes. */
class GiftFallEffect(private val density: Float) {

    private val sprites: Array<Bitmap> =
        HolidaySprites.Gift.entries.map { HolidaySprites.gift(it, density) }.toTypedArray()
    private val spriteSize = sprites[0].width.toFloat()
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private val random = Random(31)

    private val capacity = 9
    private val active = BooleanArray(capacity)
    private val px = FloatArray(capacity)
    private val py = FloatArray(capacity)
    private val vy = FloatArray(capacity)
    private val swayPhase = FloatArray(capacity)
    private val swayAmp = FloatArray(capacity)
    private val rot = FloatArray(capacity)
    private val rotSpeed = FloatArray(capacity)
    private val scale = FloatArray(capacity)
    private val kind = IntArray(capacity)

    private var viewW = 0f
    private var viewH = 0f
    private var spawnTimer = 0.5f
    private var time = 0f

    fun resize(w: Int, h: Int) {
        viewW = w.toFloat()
        viewH = h.toFloat()
    }

    fun step(dt: Float) {
        if (viewW <= 0f) return
        time += dt
        spawnTimer -= dt
        if (spawnTimer <= 0f) {
            spawn()
            spawnTimer = 1.1f + random.nextFloat() * 1.6f
        }
        for (i in 0 until capacity) {
            if (!active[i]) continue
            py[i] += vy[i] * dt
            rot[i] += rotSpeed[i] * dt
            if (py[i] > viewH + spriteSize * 2f) active[i] = false
        }
    }

    private fun spawn() {
        val slot = active.indexOfFirst { !it }
        if (slot < 0) return
        active[slot] = true
        scale[slot] = 0.8f + random.nextFloat() * 0.5f
        px[slot] = random.nextFloat() * (viewW - spriteSize) + spriteSize / 2f
        py[slot] = -spriteSize * 1.5f
        vy[slot] = (45f + random.nextFloat() * 45f) * density
        swayPhase[slot] = random.nextFloat() * 6.28f
        swayAmp[slot] = (8f + random.nextFloat() * 14f) * density
        rot[slot] = (random.nextFloat() - 0.5f) * 40f
        rotSpeed[slot] = (random.nextFloat() - 0.5f) * 70f
        kind[slot] = random.nextInt(sprites.size)
    }

    fun draw(canvas: Canvas) {
        val half = spriteSize / 2f
        for (i in 0 until capacity) {
            if (!active[i]) continue
            val x = px[i] + sin(time * 1.4f + swayPhase[i]) * swayAmp[i]
            val y = py[i]
            canvas.save()
            canvas.rotate(rot[i], x, y)
            canvas.scale(scale[i], scale[i], x, y)
            canvas.drawBitmap(sprites[kind[i]], x - half, y - half, paint)
            canvas.restore()
        }
    }

    fun release() {
        sprites.forEach { it.recycle() }
    }
}
