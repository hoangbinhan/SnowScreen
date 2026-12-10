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
            enableDendrite = prefs.getBoolean(KEY_DENDRITE, defaults.enableDendrite),
            enableHexagon = prefs.getBoolean(KEY_HEXAGON, defaults.enableHexagon),
            enableStar = prefs.getBoolean(KEY_STAR, defaults.enableStar),
            enableCluster = prefs.getBoolean(KEY_CLUSTER, defaults.enableCluster),
            enableDiamond = prefs.getBoolean(KEY_DIAMOND, defaults.enableDiamond),
            enableStar12 = prefs.getBoolean(KEY_STAR12, defaults.enableStar12),
            enableCross = prefs.getBoolean(KEY_CROSS, defaults.enableCross),
            enableDust = prefs.getBoolean(KEY_DUST, defaults.enableDust),
            enableNaturalSnow = prefs.getBoolean(KEY_NATURAL_SNOW, defaults.enableNaturalSnow),
            weatherMode = WeatherMode.entries.find { it.name == savedWeather } ?: defaults.weatherMode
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
            .putBoolean(KEY_DENDRITE, settings.enableDendrite)
            .putBoolean(KEY_HEXAGON, settings.enableHexagon)
            .putBoolean(KEY_STAR, settings.enableStar)
            .putBoolean(KEY_CLUSTER, settings.enableCluster)
            .putBoolean(KEY_DIAMOND, settings.enableDiamond)
            .putBoolean(KEY_STAR12, settings.enableStar12)
            .putBoolean(KEY_CROSS, settings.enableCross)
            .putBoolean(KEY_DUST, settings.enableDust)
            .putBoolean(KEY_NATURAL_SNOW, settings.enableNaturalSnow)
            .putString(KEY_WEATHER_MODE, settings.weatherMode.name)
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
        const val KEY_DENDRITE = "shape_dendrite"
        const val KEY_HEXAGON = "shape_hexagon"
        const val KEY_STAR = "shape_star"
        const val KEY_CLUSTER = "shape_cluster"
        const val KEY_DIAMOND = "shape_diamond"
        const val KEY_STAR12 = "shape_star12"
        const val KEY_CROSS = "shape_cross"
        const val KEY_DUST = "shape_dust"
        const val KEY_NATURAL_SNOW = "shape_natural_snow"
        const val KEY_WEATHER_MODE = "weather_mode"
    }
}
