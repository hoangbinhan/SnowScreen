package com.hoangbinhan.snowscreen.model

import android.content.Context

/** Keeps the user's snow settings on disk so they survive closing the app. */
class SnowPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun load(): SnowSettings {
        val defaults = SnowSettings()
        val savedWeather = prefs.getString(KEY_WEATHER_MODE, null)
        return SnowSettings(
            flakeCount = prefs.getInt(KEY_FLAKE_COUNT, defaults.flakeCount),
            speedMultiplier = prefs.getFloat(KEY_SPEED, defaults.speedMultiplier),
            sizeMultiplier = prefs.getFloat(KEY_SIZE, defaults.sizeMultiplier),
            wind = prefs.getFloat(KEY_WIND, defaults.wind),
            sensorTiltEnabled = prefs.getBoolean(KEY_TILT, defaults.sensorTiltEnabled),
            randomWindGusts = prefs.getBoolean(KEY_GUSTS, defaults.randomWindGusts),
            enable3dSnow = prefs.getBoolean(KEY_3D_SNOW, defaults.enable3dSnow),
            enableNaturalClassic = prefs.getBoolean(KEY_NATURAL_CLASSIC, defaults.enableNaturalClassic),
            googleGuardEnabled = prefs.getBoolean(KEY_GOOGLE_GUARD, defaults.googleGuardEnabled),
            enableDendrite = prefs.getBoolean(KEY_DENDRITE, defaults.enableDendrite),
            enableHexagon = prefs.getBoolean(KEY_HEXAGON, defaults.enableHexagon),
            enableStar = prefs.getBoolean(KEY_STAR, defaults.enableStar),
            enableCluster = prefs.getBoolean(KEY_CLUSTER, defaults.enableCluster),
            enableDiamond = prefs.getBoolean(KEY_DIAMOND, defaults.enableDiamond),
            enableStar12 = prefs.getBoolean(KEY_STAR12, defaults.enableStar12),
            enableCross = prefs.getBoolean(KEY_CROSS, defaults.enableCross),
            enableDust = prefs.getBoolean(KEY_DUST, defaults.enableDust),
            enableNaturalSnow = prefs.getBoolean(KEY_NATURAL_SNOW, defaults.enableNaturalSnow),
            colorDendrite = ShapeColorCodec.normalizeOpaque(prefs.getInt(KEY_COLOR_DENDRITE, defaults.colorDendrite)),
            colorHexagon = ShapeColorCodec.normalizeOpaque(prefs.getInt(KEY_COLOR_HEXAGON, defaults.colorHexagon)),
            colorStar = ShapeColorCodec.normalizeOpaque(prefs.getInt(KEY_COLOR_STAR, defaults.colorStar)),
            colorCluster = ShapeColorCodec.normalizeOpaque(prefs.getInt(KEY_COLOR_CLUSTER, defaults.colorCluster)),
            colorDiamond = ShapeColorCodec.normalizeOpaque(prefs.getInt(KEY_COLOR_DIAMOND, defaults.colorDiamond)),
            colorStar12 = ShapeColorCodec.normalizeOpaque(prefs.getInt(KEY_COLOR_STAR12, defaults.colorStar12)),
            colorCross = ShapeColorCodec.normalizeOpaque(prefs.getInt(KEY_COLOR_CROSS, defaults.colorCross)),
            colorDust = ShapeColorCodec.normalizeOpaque(prefs.getInt(KEY_COLOR_DUST, defaults.colorDust)),
            colorNaturalSnow = ShapeColorCodec.normalizeOpaque(prefs.getInt(KEY_COLOR_NATURAL_SNOW, defaults.colorNaturalSnow)),
            weatherMode = WeatherMode.entries.find { it.name == savedWeather } ?: defaults.weatherMode,
            enableLightBorder = prefs.getBoolean(KEY_LIGHT_BORDER, defaults.enableLightBorder),
            enableSnowPile = prefs.getBoolean(KEY_SNOW_PILE, defaults.enableSnowPile),
            enableSantaSleigh = prefs.getBoolean(KEY_SANTA_SLEIGH, defaults.enableSantaSleigh),
            enableFallingGifts = prefs.getBoolean(KEY_FALLING_GIFTS, defaults.enableFallingGifts),
            enableFireworks = prefs.getBoolean(KEY_FIREWORKS, defaults.enableFireworks)
        )
    }

    fun save(settings: SnowSettings) {
        prefs.edit()
            .putInt(KEY_FLAKE_COUNT, settings.flakeCount)
            .putFloat(KEY_SPEED, settings.speedMultiplier)
            .putFloat(KEY_SIZE, settings.sizeMultiplier)
            .putFloat(KEY_WIND, settings.wind)
            .putBoolean(KEY_TILT, settings.sensorTiltEnabled)
            .putBoolean(KEY_GUSTS, settings.randomWindGusts)
            .putBoolean(KEY_3D_SNOW, settings.enable3dSnow)
            .putBoolean(KEY_NATURAL_CLASSIC, settings.enableNaturalClassic)
            .putBoolean(KEY_GOOGLE_GUARD, settings.googleGuardEnabled)
            .putBoolean(KEY_DENDRITE, settings.enableDendrite)
            .putBoolean(KEY_HEXAGON, settings.enableHexagon)
            .putBoolean(KEY_STAR, settings.enableStar)
            .putBoolean(KEY_CLUSTER, settings.enableCluster)
            .putBoolean(KEY_DIAMOND, settings.enableDiamond)
            .putBoolean(KEY_STAR12, settings.enableStar12)
            .putBoolean(KEY_CROSS, settings.enableCross)
            .putBoolean(KEY_DUST, settings.enableDust)
            .putBoolean(KEY_NATURAL_SNOW, settings.enableNaturalSnow)
            .putInt(KEY_COLOR_DENDRITE, settings.colorDendrite)
            .putInt(KEY_COLOR_HEXAGON, settings.colorHexagon)
            .putInt(KEY_COLOR_STAR, settings.colorStar)
            .putInt(KEY_COLOR_CLUSTER, settings.colorCluster)
            .putInt(KEY_COLOR_DIAMOND, settings.colorDiamond)
            .putInt(KEY_COLOR_STAR12, settings.colorStar12)
            .putInt(KEY_COLOR_CROSS, settings.colorCross)
            .putInt(KEY_COLOR_DUST, settings.colorDust)
            .putInt(KEY_COLOR_NATURAL_SNOW, settings.colorNaturalSnow)
            .putString(KEY_WEATHER_MODE, settings.weatherMode.name)
            .putBoolean(KEY_LIGHT_BORDER, settings.enableLightBorder)
            .putBoolean(KEY_SNOW_PILE, settings.enableSnowPile)
            .putBoolean(KEY_SANTA_SLEIGH, settings.enableSantaSleigh)
            .putBoolean(KEY_FALLING_GIFTS, settings.enableFallingGifts)
            .putBoolean(KEY_FIREWORKS, settings.enableFireworks)
            .apply()
    }

    private companion object {
        const val PREF_NAME = "snow_settings"
        const val KEY_FLAKE_COUNT = "flake_count"
        const val KEY_SPEED = "speed"
        const val KEY_SIZE = "size"
        const val KEY_WIND = "wind"
        const val KEY_TILT = "tilt_enabled"
        const val KEY_GUSTS = "gusts_enabled"
        const val KEY_3D_SNOW = "enable_3d_snow"
        const val KEY_NATURAL_CLASSIC = "enable_natural_classic"
        const val KEY_GOOGLE_GUARD = "google_guard_enabled"
        const val KEY_DENDRITE = "shape_dendrite"
        const val KEY_HEXAGON = "shape_hexagon"
        const val KEY_STAR = "shape_star"
        const val KEY_CLUSTER = "shape_cluster"
        const val KEY_DIAMOND = "shape_diamond"
        const val KEY_STAR12 = "shape_star12"
        const val KEY_CROSS = "shape_cross"
        const val KEY_DUST = "shape_dust"
        const val KEY_NATURAL_SNOW = "shape_natural_snow"
        const val KEY_COLOR_DENDRITE = "color_dendrite"
        const val KEY_COLOR_HEXAGON = "color_hexagon"
        const val KEY_COLOR_STAR = "color_star"
        const val KEY_COLOR_CLUSTER = "color_cluster"
        const val KEY_COLOR_DIAMOND = "color_diamond"
        const val KEY_COLOR_STAR12 = "color_star12"
        const val KEY_COLOR_CROSS = "color_cross"
        const val KEY_COLOR_DUST = "color_dust"
        const val KEY_COLOR_NATURAL_SNOW = "color_natural_snow"
        const val KEY_WEATHER_MODE = "weather_mode"
        const val KEY_LIGHT_BORDER = "holiday_light_border"
        const val KEY_SNOW_PILE = "holiday_snow_pile"
        const val KEY_SANTA_SLEIGH = "holiday_santa_sleigh"
        const val KEY_FALLING_GIFTS = "holiday_falling_gifts"
        const val KEY_FIREWORKS = "holiday_fireworks"
    }
}
