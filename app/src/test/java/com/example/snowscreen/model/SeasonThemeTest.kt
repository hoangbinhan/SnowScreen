package com.hoangbinhan.snowscreen.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SeasonThemeTest {

    @Test
    fun unknownOrMissingNameFallsBackToSnow() {
        assertEquals(SeasonTheme.SNOW, SeasonTheme.fromName(null))
        assertEquals(SeasonTheme.SNOW, SeasonTheme.fromName("SOMETHING_ELSE"))
        assertEquals(SeasonTheme.SAKURA, SeasonTheme.fromName("SAKURA"))
    }

    @Test
    fun defaultSettingsKeepSnow() {
        assertEquals(SeasonTheme.SNOW, SnowSettings().seasonTheme)
    }

    @Test
    fun withoutSnowShapesTurnsEveryShapeOffAndKeepsTheRest() {
        val base = SnowSettings(flakeCount = 123, seasonTheme = SeasonTheme.VALENTINE)
        val off = base.withoutSnowShapes()
        assertFalse(off.enableDendrite || off.enableHexagon || off.enableStar || off.enableCluster)
        assertFalse(off.enableDiamond || off.enableStar12 || off.enableCross || off.enableDust || off.enableNaturalSnow)
        assertEquals(123, off.flakeCount)
        assertEquals(SeasonTheme.VALENTINE, off.seasonTheme)
    }
}
