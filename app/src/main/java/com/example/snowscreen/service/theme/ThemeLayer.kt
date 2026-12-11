package com.hoangbinhan.snowscreen.service.theme

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import com.hoangbinhan.snowscreen.model.SeasonTheme
import com.hoangbinhan.snowscreen.model.SnowSettings
import kotlin.math.abs
import kotlin.math.cos
import kotlin.random.Random

/**
 * Draws the seasonal theme (Tết blossoms, Valentine hearts, sakura) in place of the snow.
 * Uses the same sliders as the snow: amount, speed, size, wind, gusts and tilt.
 */
class ThemeLayer(private val density: Float) {

    private val sim = ThemeParticleSim()
    private var sprites: List<Bitmap> = emptyList()
    private var theme = SeasonTheme.SNOW
    private var settings = SnowSettings()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    private var gustTimer = 0f
    private var gustWind = 0f

    val isActive: Boolean get() = theme != SeasonTheme.SNOW && sprites.isNotEmpty()

    fun updateSettings(newSettings: SnowSettings) {
        settings = newSettings
        if (newSettings.seasonTheme != theme) {
            theme = newSettings.seasonTheme
            recycleSprites()
            sprites = ThemeSprites.create(theme, density)
        }
        sim.configure(if (isActive) ThemeParticleSim.countFor(newSettings.flakeCount) else 0, sprites.size.coerceAtLeast(1))
    }

    fun resize(w: Int, h: Int) {
        sim.resize(w, h, density)
    }

    /** [tiltWind] is the same sideways push the snow gets from tilting the phone. */
    fun step(dt: Float, tiltWind: Float) {
        if (!isActive) return
        if (settings.randomWindGusts) {
            gustTimer += dt
            if (gustTimer > 6f) {
                gustWind = (Random.nextFloat() - 0.5f) * 6f
                gustTimer = 0f
            } else if (gustTimer > 3f) {
                gustWind *= 0.95f
            }
        } else {
            gustWind = 0f
            gustTimer = 0f
        }
        // Same scale the classic snow uses for wind (×45 px per unit), in dp here.
        val windDp = (settings.wind + gustWind + tiltWind) * 16f
        sim.step(dt, settings.speedMultiplier, windDp)
    }

    fun draw(canvas: Canvas) {
        if (!isActive) return
        val sizeMul = (settings.sizeMultiplier * 1.25f).coerceIn(0.4f, 2.5f)
        val kinds = sprites.size
        for (i in 0 until sim.count) {
            val bmp = sprites[sim.sprite[i] % kinds]
            val s = sim.scale[i] * sizeMul
            // Petals turn over as they fall: squash the width with the flip phase.
            val flipX = 0.3f + 0.7f * abs(cos(sim.flip[i]))
            paint.alpha = (150 + 105 * ((sim.scale[i] - 0.6f) / 0.8f)).toInt().coerceIn(0, 255)
            canvas.save()
            canvas.translate(sim.x[i], sim.y[i])
            canvas.rotate(sim.rotation[i])
            canvas.scale(s * flipX, s)
            canvas.drawBitmap(bmp, -bmp.width / 2f, -bmp.height / 2f, paint)
            canvas.restore()
        }
    }

    fun release() {
        recycleSprites()
        theme = SeasonTheme.SNOW
        sim.configure(0, 1)
    }

    private fun recycleSprites() {
        sprites.forEach { it.recycle() }
        sprites = emptyList()
    }
}
