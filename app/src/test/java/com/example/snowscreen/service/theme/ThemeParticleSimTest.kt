package com.hoangbinhan.snowscreen.service.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeParticleSimTest {

    @Test
    fun countFollowsSliderWithinLimits() {
        assertEquals(ThemeParticleSim.MIN_PARTICLES, ThemeParticleSim.countFor(5))
        assertEquals(31, ThemeParticleSim.countFor(70))
        assertEquals(ThemeParticleSim.MAX_PARTICLES, ThemeParticleSim.countFor(1000))
    }

    @Test
    fun configureGrowsAndShrinks() {
        val sim = ThemeParticleSim()
        sim.resize(1080, 2400, 2.75f)
        sim.configure(40, 3)
        assertEquals(40, sim.count)
        sim.configure(10, 3)
        assertEquals(10, sim.count)
        sim.configure(500, 3)
        assertEquals(ThemeParticleSim.MAX_PARTICLES, sim.count)
    }

    @Test
    fun spritesStayInRangeAfterThemeChange() {
        val sim = ThemeParticleSim()
        sim.resize(1080, 2400, 2.75f)
        sim.configure(60, 5)
        sim.configure(60, 2)
        for (i in 0 until sim.count) assertTrue(sim.sprite[i] in 0..1)
    }

    @Test
    fun particlesFallAndRespawnAtTop() {
        val sim = ThemeParticleSim()
        sim.resize(1080, 2400, 2.75f)
        sim.configure(30, 2)
        repeat(60 * 60) { sim.step(1f / 60f, 1f, 0f) }
        // After a minute every particle has looped at least once and is still on or near the screen.
        for (i in 0 until sim.count) {
            assertTrue("y=${sim.y[i]}", sim.y[i] > -200f && sim.y[i] < 2400f + 200f)
            assertTrue("x=${sim.x[i]}", sim.x[i] > -200f && sim.x[i] < 1080f + 200f)
        }
    }

    @Test
    fun windPushesSideways() {
        val calm = ThemeParticleSim(seed = 1).apply { resize(1080, 2400, 1f); configure(20, 1) }
        val windy = ThemeParticleSim(seed = 1).apply { resize(1080, 2400, 1f); configure(20, 1) }
        val startX = windy.x.copyOf()
        calm.step(0.1f, 1f, 0f)
        windy.step(0.1f, 1f, 200f)
        var pushed = 0
        for (i in 0 until 20) if (windy.x[i] > calm.x[i]) pushed++
        assertEquals(20, pushed)
        assertTrue(startX.isNotEmpty())
    }

    @Test
    fun noStepBeforeSize() {
        val sim = ThemeParticleSim()
        sim.configure(10, 1)
        val before = sim.y.copyOf()
        sim.step(0.5f, 1f, 0f)
        for (i in 0 until 10) assertEquals(before[i], sim.y[i], 0f)
    }
}
