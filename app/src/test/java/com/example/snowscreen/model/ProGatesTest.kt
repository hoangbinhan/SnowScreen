package com.hoangbinhan.snowscreen.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProGatesTest {

    private val everythingOn = SnowSettings(
        sensorTiltEnabled = true,
        randomWindGusts = true,
        enable3dSnow = true,
        enableNaturalClassic = true,
        enableSnowPile = true,
        flakeCount = 150
    ).withAllShapeColors(0xFF80D8FF.toInt())

    @Test
    fun proKeepsEverything() {
        assertEquals(everythingOn, ProGates.apply(everythingOn, isPro = true, physicsUnlocked = false))
    }

    @Test
    fun adUnlockKeepsPhysicsButNotColors() {
        val gated = ProGates.apply(everythingOn, isPro = false, physicsUnlocked = true)
        assertTrue(gated.sensorTiltEnabled)
        assertTrue(gated.randomWindGusts)
        assertTrue(gated.enable3dSnow)
        assertTrue(gated.enableNaturalClassic)
        assertTrue(gated.enableSnowPile)
        assertFalse(gated.hasCustomShapeColors())
    }

    @Test
    fun freeGetsPlainSnow() {
        val gated = ProGates.apply(everythingOn, isPro = false, physicsUnlocked = false)
        assertFalse(gated.sensorTiltEnabled)
        assertFalse(gated.randomWindGusts)
        assertFalse(gated.enable3dSnow)
        assertFalse(gated.enableNaturalClassic)
        assertFalse(gated.enableSnowPile)
        assertFalse(gated.hasCustomShapeColors())
        // Presets still set the density, so it is not reset here.
        assertEquals(150, gated.flakeCount)
    }
}
