package com.hoangbinhan.snowscreen.wallpaper

import com.hoangbinhan.snowscreen.model.SnowSettings

/**
 * Settings the live wallpaper draws with. Same Pro rules as the overlay: without Pro, tilt,
 * gusts, 3D, natural classic crystals and custom colors are off, so free users get plain snow.
 * The wallpaper has no hand-drawn classic flakes, so if nothing else would show it falls back
 * to the natural snow.
 */
object WallpaperSettingsGate {

    fun forWallpaper(saved: SnowSettings, isPro: Boolean): SnowSettings {
        val gated = if (isPro) {
            saved
        } else {
            saved.copy(
                sensorTiltEnabled = false,
                randomWindGusts = false,
                enable3dSnow = false,
                enableNaturalClassic = false
            ).withAllShapeColors(SnowSettings.DEFAULT_SHAPE_COLOR)
        }
        return if (gated.enableNaturalSnow || drawsCrystals(gated)) gated else gated.copy(enableNaturalSnow = true)
    }

    fun drawsCrystals(settings: SnowSettings): Boolean =
        settings.enableNaturalClassic && (
            settings.enableDendrite || settings.enableHexagon || settings.enableStar ||
                settings.enableCluster || settings.enableDiamond || settings.enableStar12 ||
                settings.enableCross || settings.enableDust
            )
}
