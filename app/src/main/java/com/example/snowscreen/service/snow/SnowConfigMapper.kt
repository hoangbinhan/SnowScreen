package com.hoangbinhan.snowscreen.service.snow

import com.hoangbinhan.snowscreen.model.SnowSettings
import com.hoangbinhan.snowscreen.model.WeatherMode
import kotlin.math.roundToInt

/**
 * Balanced output configurations derived from [SnowSettings] and live tilt input
 * for classic shapes, [SnowConfig] main natural snow, and [SnowConfig] foreground bokeh.
 */
data class MappedSnowConfigs(
    val classicCount: Int,
    val mainConfig: SnowConfig?,
    val bokehConfig: SnowConfig?,
    val classicConfig: SnowConfig? = null
)

object SnowConfigMapper {

    fun enabledClassicTypes(settings: SnowSettings): IntArray {
        val list = ArrayList<Int>(8)
        if (settings.enableDendrite) list.add(0)
        if (settings.enableHexagon) list.add(1)
        if (settings.enableStar) list.add(2)
        if (settings.enableCluster) list.add(3)
        if (settings.enableDiamond) list.add(4)
        if (settings.enableStar12) list.add(5)
        if (settings.enableCross) list.add(6)
        if (settings.enableDust) list.add(7)
        return list.toIntArray()
    }

    fun hasClassicShapesEnabled(settings: SnowSettings): Boolean =
        settings.enableDendrite ||
            settings.enableHexagon ||
            settings.enableStar ||
            settings.enableCluster ||
            settings.enableDiamond ||
            settings.enableStar12 ||
            settings.enableCross ||
            settings.enableDust

    fun map(settings: SnowSettings, tiltWind: Float = 0f): MappedSnowConfigs {
        val hasClassic = hasClassicShapesEnabled(settings)
        val hasNatural = settings.enableNaturalSnow
        val useNaturalClassic = hasClassic && settings.enableNaturalClassic

        val classicCount = when {
            !hasClassic || useNaturalClassic -> 0
            hasNatural -> (settings.flakeCount * 0.5f).roundToInt().coerceAtLeast(1)
            else -> settings.flakeCount.coerceAtLeast(0)
        }

        val intensityNorm = ((settings.flakeCount - 50f) / 250f).coerceIn(0f, 1f)
        val speedNorm = ((settings.speedMultiplier - 0.5f) / 2.5f).coerceIn(0f, 1f)
        val sizeNorm = ((settings.sizeMultiplier - 0.5f) / 1.5f).coerceIn(0f, 1f)

        val fallSpeed = lerp(28f, 115f, speedNorm)
        val sizeScale = lerp(0.65f, 1.5f, sizeNorm)
        val windDpPerSec = (settings.wind + tiltWind) * 28f

        val layers = when (settings.weatherMode) {
            WeatherMode.GENTLE -> 3
            WeatherMode.BLIZZARD -> 5
            WeatherMode.MAGICAL, WeatherMode.CUSTOM -> 4
        }

        val turbParam = when (settings.weatherMode) {
            WeatherMode.GENTLE -> 0.45f
            WeatherMode.BLIZZARD -> 0.75f
            WeatherMode.MAGICAL -> 0.70f
            WeatherMode.CUSTOM -> 0.55f
        }

        val gustParam = if (!settings.randomWindGusts) {
            0f
        } else {
            when (settings.weatherMode) {
                WeatherMode.GENTLE -> 0.30f
                WeatherMode.BLIZZARD -> 0.80f
                WeatherMode.MAGICAL -> 0.45f
                WeatherMode.CUSTOM -> 0.50f
            }
        }

        val turbulence = turbParam * 40f
        val flutter = turbParam * 5f
        val gusts = gustParam * 45f

        val mainConfig = if (!hasNatural) {
            null
        } else {
            val baseDensity = lerp(1.0f, 7.0f, intensityNorm)
            val sharedScale = if (hasClassic) 0.55f else 1.0f
            SnowConfig(
                density = baseDensity * sharedScale,
                fallSpeed = fallSpeed,
                minRadius = 1.2f * sizeScale,
                maxRadius = 4.2f * sizeScale,
                layers = layers,
                wind = windDpPerSec,
                opacity = 0.95f,
                gusts = gusts,
                turbulence = turbulence,
                flutter = flutter
            )
        }

        val bokehConfig = if (!hasNatural) {
            null
        } else {
            SnowConfig(
                density = lerp(0.03f, 0.08f, intensityNorm),
                fallSpeed = fallSpeed * 2.2f,
                minRadius = 4f * sizeScale,
                maxRadius = 8f * sizeScale,
                layers = 2,
                wind = windDpPerSec * 2.2f,
                opacity = 0.4f,
                gusts = gusts * 2.2f,
                turbulence = turbulence * 2.2f,
                flutter = flutter * 2f,
                respawnSpread = 2.8f
            )
        }

        val classicConfig = if (!useNaturalClassic) {
            null
        } else {
            val baseClassicDensity = lerp(1.0f, 7.0f, intensityNorm)
            val classicSharedScale = if (hasNatural) 0.50f else 1.0f
            SnowConfig(
                density = baseClassicDensity * classicSharedScale,
                fallSpeed = fallSpeed * 0.92f,
                minRadius = 2.4f * sizeScale,
                maxRadius = 7.4f * sizeScale,
                layers = layers,
                wind = windDpPerSec,
                opacity = 0.96f,
                gusts = gusts,
                turbulence = turbulence,
                flutter = flutter
            )
        }

        return MappedSnowConfigs(
            classicCount = classicCount,
            mainConfig = mainConfig,
            bokehConfig = bokehConfig,
            classicConfig = classicConfig
        )
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}
