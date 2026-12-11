package com.hoangbinhan.snowscreen.service

import android.content.Intent
import com.hoangbinhan.snowscreen.model.SnowSettings

/** Extra on a launcher/tile intent asking [com.hoangbinhan.snowscreen.MainActivity] to open the permission guide. */
const val EXTRA_SHOW_GUIDE = "EXTRA_SHOW_GUIDE"

/** Writes every snow setting onto an intent for [SnowService] ACTION_START / ACTION_UPDATE. */
fun Intent.putSnowSettings(settings: SnowSettings) {
    putExtra(SnowService.EXTRA_FLAKE_COUNT, settings.flakeCount)
    putExtra(SnowService.EXTRA_SPEED, settings.speedMultiplier)
    putExtra(SnowService.EXTRA_SIZE, settings.sizeMultiplier)
    putExtra(SnowService.EXTRA_WIND, settings.wind)
    putExtra(SnowService.EXTRA_TILT_ENABLED, settings.sensorTiltEnabled)
    putExtra(SnowService.EXTRA_GUSTS_ENABLED, settings.randomWindGusts)
    putExtra(SnowService.EXTRA_3D_SNOW, settings.enable3dSnow)
    putExtra(SnowService.EXTRA_NATURAL_CLASSIC, settings.enableNaturalClassic)
    putExtra(SnowService.EXTRA_GOOGLE_GUARD, settings.googleGuardEnabled)
    putExtra(SnowService.EXTRA_DENDRITE, settings.enableDendrite)
    putExtra(SnowService.EXTRA_HEXAGON, settings.enableHexagon)
    putExtra(SnowService.EXTRA_STAR, settings.enableStar)
    putExtra(SnowService.EXTRA_CLUSTER, settings.enableCluster)
    putExtra(SnowService.EXTRA_DIAMOND, settings.enableDiamond)
    putExtra(SnowService.EXTRA_STAR12, settings.enableStar12)
    putExtra(SnowService.EXTRA_CROSS, settings.enableCross)
    putExtra(SnowService.EXTRA_DUST, settings.enableDust)
    putExtra(SnowService.EXTRA_NATURAL_SNOW, settings.enableNaturalSnow)
    putExtra(SnowService.EXTRA_COLOR_DENDRITE, settings.colorDendrite)
    putExtra(SnowService.EXTRA_COLOR_HEXAGON, settings.colorHexagon)
    putExtra(SnowService.EXTRA_COLOR_STAR, settings.colorStar)
    putExtra(SnowService.EXTRA_COLOR_CLUSTER, settings.colorCluster)
    putExtra(SnowService.EXTRA_COLOR_DIAMOND, settings.colorDiamond)
    putExtra(SnowService.EXTRA_COLOR_STAR12, settings.colorStar12)
    putExtra(SnowService.EXTRA_COLOR_CROSS, settings.colorCross)
    putExtra(SnowService.EXTRA_COLOR_DUST, settings.colorDust)
    putExtra(SnowService.EXTRA_COLOR_NATURAL_SNOW, settings.colorNaturalSnow)
    putExtra(SnowService.EXTRA_WEATHER_MODE, settings.weatherMode.name)
    putExtra(SnowService.EXTRA_LIGHT_BORDER, settings.enableLightBorder)
    putExtra(SnowService.EXTRA_SNOW_PILE, settings.enableSnowPile)
    putExtra(SnowService.EXTRA_SANTA_SLEIGH, settings.enableSantaSleigh)
    putExtra(SnowService.EXTRA_FALLING_GIFTS, settings.enableFallingGifts)
    putExtra(SnowService.EXTRA_FIREWORKS, settings.enableFireworks)
}
