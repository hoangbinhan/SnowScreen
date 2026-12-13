package com.hoangbinhan.snowscreen.wallpaper

import com.hoangbinhan.snowscreen.model.ProGates
import com.hoangbinhan.snowscreen.model.SnowSettings

/**
 * Settings the live wallpaper draws with. Same rules as the overlay ([ProGates]): Pro unlocks everything,
 * a rewarded ad only Physics & Smart Toggles, and free users get plain snow.
 * The wallpaper has no hand-drawn classic flakes, so if nothing else would show it falls back
 * to the natural snow.
 */
object WallpaperSettingsGate {

    fun forWallpaper(saved: SnowSettings, isPro: Boolean, physicsUnlocked: Boolean = false): SnowSettings {
        val gated = ProGates.apply(saved, isPro, physicsUnlocked)
        return if (gated.enableNaturalSnow || drawsCrystals(gated)) gated else gated.copy(enableNaturalSnow = true)
    }

    /** The background photo is Pro only, and a rewarded ad doesn't unlock it. Otherwise the night sky shows. */
    fun showsPhoto(isPro: Boolean, hasPhoto: Boolean): Boolean = isPro && hasPhoto

    fun drawsCrystals(settings: SnowSettings): Boolean =
        settings.enableNaturalClassic && (
            settings.enableDendrite || settings.enableHexagon || settings.enableStar ||
                settings.enableCluster || settings.enableDiamond || settings.enableStar12 ||
                settings.enableCross || settings.enableDust
            )
}
