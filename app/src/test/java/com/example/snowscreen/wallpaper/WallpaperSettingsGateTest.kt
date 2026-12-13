package com.hoangbinhan.snowscreen.wallpaper

import com.hoangbinhan.snowscreen.model.SnowSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperSettingsGateTest {

    private val custom = SnowSettings(
        sensorTiltEnabled = true,
        randomWindGusts = true,
        enable3dSnow = true,
        enableNaturalClassic = true,
        colorStar = 0xFFFF0000.toInt()
    )

    @Test
    fun freeUsersGetPlainSnow() {
        val s = WallpaperSettingsGate.forWallpaper(custom, isPro = false)
        assertFalse(s.sensorTiltEnabled || s.randomWindGusts || s.enable3dSnow || s.enableNaturalClassic)
        assertEquals(SnowSettings.DEFAULT_SHAPE_COLOR, s.colorForType(2))
        assertTrue(s.enableNaturalSnow)
    }

    @Test
    fun proKeepsChoices() {
        val s = WallpaperSettingsGate.forWallpaper(custom, isPro = true)
        assertTrue(s.enableNaturalClassic && s.enable3dSnow && s.randomWindGusts)
        assertEquals(0xFFFF0000.toInt(), s.colorForType(2))
    }

    @Test
    fun fallsBackToNaturalSnowWhenNothingWouldShow() {
        // Classic shapes only, drawn by hand in the overlay: the wallpaper can't, so it shows natural snow.
        val classicOnly = SnowSettings(enableNaturalSnow = false, enableNaturalClassic = false)
        assertTrue(WallpaperSettingsGate.forWallpaper(classicOnly, isPro = true).enableNaturalSnow)
    }

    @Test
    fun proCrystalsAloneAreEnough() {
        val crystalsOnly = SnowSettings(enableNaturalSnow = false, enableNaturalClassic = true)
        val s = WallpaperSettingsGate.forWallpaper(crystalsOnly, isPro = true)
        assertFalse(s.enableNaturalSnow)
        assertTrue(WallpaperSettingsGate.drawsCrystals(s))
    }

    @Test
    fun backgroundPhotoIsProOnly() {
        assertTrue(WallpaperSettingsGate.showsPhoto(isPro = true, hasPhoto = true))
        // A free user who picked a photo earlier (or whose Pro was refunded) gets the night sky.
        assertFalse(WallpaperSettingsGate.showsPhoto(isPro = false, hasPhoto = true))
        assertFalse(WallpaperSettingsGate.showsPhoto(isPro = true, hasPhoto = false))
        assertFalse(WallpaperSettingsGate.showsPhoto(isPro = false, hasPhoto = false))
    }
}
