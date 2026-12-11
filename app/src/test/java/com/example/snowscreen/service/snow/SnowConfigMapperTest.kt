package com.hoangbinhan.snowscreen.service.snow

import com.hoangbinhan.snowscreen.model.SnowSettings
import com.hoangbinhan.snowscreen.model.WeatherMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SnowConfigMapperTest {

    private fun allClassicOffSettings() = SnowSettings(
        enableDendrite = false,
        enableHexagon = false,
        enableStar = false,
        enableCluster = false,
        enableDiamond = false,
        enableStar12 = false,
        enableCross = false,
        enableDust = false
    )

    @Test
    fun pureNaturalSnowfall_includesMainAndSparseBokehWithZeroClassicCount() {
        val settings = allClassicOffSettings().copy(enableNaturalSnow = true)
        val mapped = SnowConfigMapper.map(settings, tiltWind = 0f)

        assertEquals(0, mapped.classicCount)
        assertNotNull(mapped.mainConfig)
        assertNotNull(mapped.bokehConfig)
        assertEquals(2, mapped.bokehConfig!!.layers)
        assertEquals(0.4f, mapped.bokehConfig!!.opacity, 0.001f)
        assertTrue(mapped.bokehConfig!!.density <= 0.08f)
        assertTrue(mapped.bokehConfig!!.respawnSpread >= 2.5f)
    }

    @Test
    fun disabledNaturalSnowfall_returnsNullMainAndBokehConfigs() {
        val settings = SnowSettings(enableNaturalSnow = false)
        val mapped = SnowConfigMapper.map(settings)

        assertEquals(settings.flakeCount, mapped.classicCount)
        assertNull(mapped.mainConfig)
        assertNull(mapped.bokehConfig)
    }

    @Test
    fun mixedClassicAndNatural_balancesCounts() {
        val settings = SnowSettings(
            flakeCount = 120,
            enableDendrite = true,
            enableNaturalSnow = true
        )
        val pureNatural = allClassicOffSettings().copy(
            flakeCount = 120,
            enableNaturalSnow = true
        )

        val mixedMapped = SnowConfigMapper.map(settings)
        val pureMapped = SnowConfigMapper.map(pureNatural)

        assertEquals(60, mixedMapped.classicCount)
        assertNotNull(mixedMapped.bokehConfig)
        assertTrue(mixedMapped.mainConfig!!.density < pureMapped.mainConfig!!.density)
    }

    @Test
    fun gustsDisabled_zeroesGustsOnMainAndBokeh() {
        val settings = allClassicOffSettings().copy(
            enableNaturalSnow = true,
            randomWindGusts = false,
            weatherMode = WeatherMode.BLIZZARD
        )
        val mapped = SnowConfigMapper.map(settings)

        assertEquals(0f, mapped.mainConfig!!.gusts, 0.0001f)
        assertEquals(0f, mapped.bokehConfig!!.gusts, 0.0001f)
    }

    @Test
    fun presetsAndTilt_driveLayersSpeedAndWind() {
        val gentle = SnowConfigMapper.map(
            allClassicOffSettings().copy(
                enableNaturalSnow = true,
                flakeCount = 70,
                speedMultiplier = 0.7f,
                wind = -1.0f,
                weatherMode = WeatherMode.GENTLE
            ),
            tiltWind = 0.5f
        )
        val blizzard = SnowConfigMapper.map(
            allClassicOffSettings().copy(
                enableNaturalSnow = true,
                flakeCount = 250,
                speedMultiplier = 2.2f,
                wind = 1.5f,
                weatherMode = WeatherMode.BLIZZARD
            ),
            tiltWind = 0.5f
        )

        assertEquals(3, gentle.mainConfig!!.layers)
        assertEquals(5, blizzard.mainConfig!!.layers)
        assertTrue(blizzard.mainConfig!!.fallSpeed > gentle.mainConfig!!.fallSpeed)
        assertTrue(blizzard.mainConfig!!.density > gentle.mainConfig!!.density)
        assertEquals((-1.0f + 0.5f) * 28f, gentle.mainConfig!!.wind, 0.001f)
        assertEquals(gentle.mainConfig!!.fallSpeed * 2.2f, gentle.bokehConfig!!.fallSpeed, 0.001f)
    }

    @Test
    fun classicConfig_nullByDefaultAndActiveOnlyWhenNaturalClassicEnabled() {
        val defaultClassic = SnowConfigMapper.map(
            allClassicOffSettings().copy(
                flakeCount = 180,
                enableDendrite = true,
                enableDust = true,
                enableNaturalSnow = false,
                weatherMode = WeatherMode.MAGICAL
            )
        )
        assertEquals(180, defaultClassic.classicCount)
        assertNull(defaultClassic.classicConfig)

        val noClassic = SnowConfigMapper.map(
            allClassicOffSettings().copy(enableNaturalSnow = true, enableNaturalClassic = true)
        )
        assertNull(noClassic.classicConfig)

        val pureClassic = SnowConfigMapper.map(
            allClassicOffSettings().copy(
                flakeCount = 180,
                enableDendrite = true,
                enableDust = true,
                enableNaturalSnow = false,
                enableNaturalClassic = true,
                weatherMode = WeatherMode.MAGICAL
            )
        )
        val mixed = SnowConfigMapper.map(
            allClassicOffSettings().copy(
                flakeCount = 180,
                enableDendrite = true,
                enableDust = true,
                enableNaturalSnow = true,
                enableNaturalClassic = true,
                weatherMode = WeatherMode.MAGICAL
            )
        )

        assertEquals(0, pureClassic.classicCount)
        assertEquals(0, mixed.classicCount)
        assertNotNull(pureClassic.classicConfig)
        assertNotNull(mixed.classicConfig)
        assertEquals(pureClassic.classicConfig!!.density * 0.50f, mixed.classicConfig!!.density, 0.001f)
        assertEquals(4, pureClassic.classicConfig!!.layers)
        assertTrue(mixed.classicConfig!!.maxRadius > mixed.mainConfig!!.maxRadius)
    }

    @Test
    fun enabledClassicTypes_returnsOnlySelectedIndices() {
        val settings = allClassicOffSettings().copy(enableHexagon = true, enableCross = true, enableDust = true)
        val enabled = SnowConfigMapper.enabledClassicTypes(settings)
        assertEquals(3, enabled.size)
        assertTrue(enabled.contentEquals(intArrayOf(1, 6, 7)))
    }
}
