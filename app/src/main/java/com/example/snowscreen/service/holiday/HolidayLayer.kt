package com.hoangbinhan.snowscreen.service.holiday

import android.content.Context
import android.graphics.Canvas
import com.hoangbinhan.snowscreen.R
import com.hoangbinhan.snowscreen.model.SnowSettings

/**
 * Owns the Pro holiday effects and draws them around the snow:
 * fireworks behind the snow, then sleigh, gifts, snow pile and the light border in front.
 *
 * Each effect is created only while it is switched on, and its bitmaps are freed when it is switched off.
 */
class HolidayLayer(private val context: Context) {

    private val density = context.resources.displayMetrics.density
    private var width = 0
    private var height = 0

    private var lights: LightBorderEffect? = null
    private var pile: SnowPileEffect? = null
    private var sleigh: SleighEffect? = null
    private var gifts: GiftFallEffect? = null
    private var fireworks: FireworksEffect? = null

    /** Space kept free under the snow pile, in px: the height of a button navigation bar, 0 with gestures. */
    var pileBottomInset: Int = 0
        set(value) {
            field = value
            pile?.bottomInset = value.toFloat()
        }

    val isActive: Boolean
        get() = lights != null || pile != null || sleigh != null || gifts != null || fireworks != null

    fun updateSettings(settings: SnowSettings) {
        lights = toggle(settings.enableLightBorder, lights, { LightBorderEffect(density) }, { it.release() })
        pile = toggle(
            settings.enableSnowPile,
            pile,
            { SnowPileEffect(density).also { it.bottomInset = pileBottomInset.toFloat() } },
            { it.clear() }
        )
        sleigh = toggle(settings.enableSantaSleigh, sleigh, { SleighEffect(density) }, { it.release() })
        gifts = toggle(settings.enableFallingGifts, gifts, { GiftFallEffect(density) }, { it.release() })
        fireworks = toggle(
            settings.enableFireworks,
            fireworks,
            { FireworksEffect(density) { year -> context.getString(R.string.new_year_greeting, year) } },
            { }
        )
        pile?.intensity = settings.flakeCount / 70f
    }

    private inline fun <T : Any> toggle(
        enabled: Boolean,
        current: T?,
        create: () -> T,
        dispose: (T) -> Unit
    ): T? {
        if (enabled) {
            if (current != null) return current
            val effect = create()
            if (width > 0 && height > 0) resizeEffect(effect, width, height)
            return effect
        }
        current?.let(dispose)
        return null
    }

    private fun resizeEffect(effect: Any, w: Int, h: Int) {
        when (effect) {
            is LightBorderEffect -> effect.resize(w, h)
            is SnowPileEffect -> effect.resize(w, h)
            is SleighEffect -> effect.resize(w, h)
            is GiftFallEffect -> effect.resize(w, h)
            is FireworksEffect -> effect.resize(w, h)
        }
    }

    fun resize(w: Int, h: Int) {
        width = w
        height = h
        lights?.resize(w, h)
        pile?.resize(w, h)
        sleigh?.resize(w, h)
        gifts?.resize(w, h)
        fireworks?.resize(w, h)
    }

    fun step(dt: Float) {
        lights?.step(dt)
        pile?.step(dt)
        sleigh?.step(dt)
        gifts?.step(dt)
        fireworks?.step(dt)
    }

    /** Drawn before the snow, so flakes fall in front of the fireworks. */
    fun drawBehindSnow(canvas: Canvas) {
        fireworks?.draw(canvas)
    }

    /** Drawn after the snow. */
    fun drawInFrontOfSnow(canvas: Canvas) {
        sleigh?.draw(canvas)
        gifts?.draw(canvas)
        pile?.draw(canvas)
        lights?.draw(canvas)
    }

    fun release() {
        lights?.release()
        sleigh?.release()
        gifts?.release()
        lights = null
        pile = null
        sleigh = null
        gifts = null
        fireworks = null
    }
}
