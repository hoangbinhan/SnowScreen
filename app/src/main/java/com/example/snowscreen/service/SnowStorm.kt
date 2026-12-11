package com.hoangbinhan.snowscreen.service

import com.hoangbinhan.snowscreen.model.SnowSettings
import com.hoangbinhan.snowscreen.model.WeatherMode
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * A short snowstorm started by shaking the phone: more flakes, faster fall and a strong
 * sideways wind, then a smooth return to the user's own settings.
 * Pure Kotlin so the timeline can be unit tested; [SnowView] applies the result.
 */
class SnowStorm(
    private val durationSec: Float = 7f,
    private val fadeOutSec: Float = 2.5f
) {
    var timeLeft = 0f
        private set
    private var windSign = 1f

    val isActive: Boolean get() = timeLeft > 0f

    fun start(windSign: Float) {
        this.windSign = if (windSign < 0f) -1f else 1f
        timeLeft = durationSec
    }

    fun stop() {
        timeLeft = 0f
    }

    /** Advances the storm and returns its level 0..[LEVELS] (0 = over). */
    fun step(dt: Float): Int {
        if (timeLeft <= 0f) return 0
        timeLeft = max(0f, timeLeft - dt.coerceAtLeast(0f))
        return level()
    }

    /** Full strength until the last [fadeOutSec], then down in [LEVELS] steps. */
    fun level(): Int {
        if (timeLeft <= 0f) return 0
        val intensity = min(1f, timeLeft / fadeOutSec)
        return ceil(intensity * LEVELS).toInt().coerceIn(1, LEVELS)
    }

    /** The user's [base] settings pushed toward a blizzard by [level] / [LEVELS]. */
    fun apply(base: SnowSettings, level: Int): SnowSettings {
        if (level <= 0) return base
        val t = level.coerceAtMost(LEVELS) / LEVELS.toFloat()
        val stormCount = (base.flakeCount * 2.5f).coerceIn(220f, 400f)
        val stormSpeed = max(base.speedMultiplier * 1.8f, 2.0f).coerceAtMost(3.0f)
        return base.copy(
            flakeCount = lerp(base.flakeCount.toFloat(), stormCount, t).roundToInt(),
            speedMultiplier = lerp(base.speedMultiplier, stormSpeed, t),
            wind = lerp(base.wind, windSign * 2.8f, t),
            weatherMode = if (t >= 0.5f) WeatherMode.BLIZZARD else base.weatherMode
        )
    }

    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

    companion object {
        const val LEVELS = 10
    }
}
