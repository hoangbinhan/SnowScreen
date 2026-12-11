package com.hoangbinhan.snowscreen.service

import com.hoangbinhan.snowscreen.model.SnowSettings
import com.hoangbinhan.snowscreen.model.WeatherMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SnowStormTest {

    @Test
    fun notStarted_leavesSettingsUnchanged() {
        val storm = SnowStorm()
        val base = SnowSettings()
        assertFalse(storm.isActive)
        assertEquals(0, storm.level())
        assertEquals(base, storm.apply(base, storm.level()))
    }

    @Test
    fun fullStrength_isABlizzard() {
        val storm = SnowStorm()
        storm.start(windSign = 1f)
        val base = SnowSettings(flakeCount = 70, speedMultiplier = 0.7f, wind = -1f)
        val stormy = storm.apply(base, storm.level())
        assertEquals(SnowStorm.LEVELS, storm.level())
        assertTrue(stormy.flakeCount >= 220)
        assertTrue(stormy.speedMultiplier >= 2.0f)
        assertEquals(2.8f, stormy.wind, 0.001f)
        assertEquals(WeatherMode.BLIZZARD, stormy.weatherMode)
    }

    @Test
    fun negativeWindSign_blowsTheOtherWay() {
        val storm = SnowStorm()
        storm.start(windSign = -1f)
        assertEquals(-2.8f, storm.apply(SnowSettings(), SnowStorm.LEVELS).wind, 0.001f)
    }

    @Test
    fun fadesOut_inSteps_thenEnds() {
        val storm = SnowStorm(durationSec = 7f, fadeOutSec = 2.5f)
        storm.start(1f)
        var last = storm.level()
        var t = 0f
        while (storm.isActive) {
            val level = storm.step(1f / 60f)
            assertTrue("level must never go up", level <= last)
            last = level
            t += 1f / 60f
        }
        assertEquals(0, last)
        assertEquals(7f, t, 0.05f)
    }

    @Test
    fun flakeCount_isCapped() {
        val storm = SnowStorm()
        storm.start(1f)
        val stormy = storm.apply(SnowSettings(flakeCount = 300), SnowStorm.LEVELS)
        assertTrue(stormy.flakeCount <= 400)
    }

    @Test
    fun otherSettings_areKept() {
        val storm = SnowStorm()
        storm.start(1f)
        val base = SnowSettings(enableStar = false, colorStar = 0xFFFF0000.toInt(), googleGuardEnabled = false)
        val stormy = storm.apply(base, 5)
        assertEquals(base.enableStar, stormy.enableStar)
        assertEquals(base.colorStar, stormy.colorStar)
        assertEquals(base.googleGuardEnabled, stormy.googleGuardEnabled)
    }
}
