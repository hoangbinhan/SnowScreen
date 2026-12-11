package com.hoangbinhan.snowscreen.service.snow

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SnowEngineTest {

    private fun testConfig(density: Float = 4.0f) = SnowConfig(
        density = density,
        fallSpeed = 65f,
        minRadius = 1.2f,
        maxRadius = 4.2f,
        layers = 4,
        wind = 25f,
        opacity = 0.95f,
        gusts = 15f,
        turbulence = 20f,
        flutter = 2.5f
    )

    @Test
    fun resize_spawnsParticlesCappedAt1500() {
        val engine = SnowEngine(testConfig(density = 100f), dpDensityRaw = 1f, seed = 42)
        engine.resize(2000, 3000)

        assertTrue(engine.count > 0)
        assertTrue("Expected particle count <= 1500, got ${engine.count}", engine.count <= 1500)
    }

    @Test
    fun step_advancesParticlesWithoutNan() {
        val engine = SnowEngine(testConfig(), dpDensityRaw = 2.5f, seed = 7)
        engine.resize(1080, 1920)
        val initialCount = engine.count
        assertTrue(initialCount > 0)

        repeat(60) {
            engine.step(0.016f)
        }

        assertEquals(initialCount, engine.count)
        for (i in 0 until engine.count) {
            assertTrue(engine.drawX[i].isFinite())
            assertTrue(engine.drawY[i].isFinite())
            assertTrue(engine.radius[i] > 0f)
            assertTrue(engine.alpha[i] in 0f..1f)
        }
    }

    @Test
    fun clearAndResize_resetsAndRespawnsCleanly() {
        val engine = SnowEngine(testConfig(), dpDensityRaw = 2f, seed = 9)
        engine.resize(800, 1600)
        assertTrue(engine.count > 0)

        engine.clear()
        assertEquals(0, engine.count)

        engine.step(0.016f)
        assertTrue(engine.count > 0)
    }

    @Test
    fun resizeDimensions_scalesExistingParticlePositions() {
        val engine = SnowEngine(testConfig(density = 2.0f), dpDensityRaw = 2f, seed = 3)
        engine.resize(1000, 1000)
        val beforeCount = engine.count
        assertTrue(beforeCount > 0)

        engine.resize(2000, 1500)
        assertTrue(engine.count >= beforeCount)
        for (i in 0 until engine.count) {
            assertTrue(engine.drawX[i].isFinite())
            assertTrue(engine.drawY[i].isFinite())
        }
    }

    @Test
    fun classicEngine_respectsEnabledTypesReassignmentAndProfileSizing() {
        val dustOnly = SnowEngine(testConfig(density = 3.0f), dpDensityRaw = 2f, seed = 11, enableClassicFeatures = true)
        dustOnly.setEnabledTypes(intArrayOf(7)) // Soft Snow Dust
        dustOnly.resize(1080, 1920)
        assertTrue(dustOnly.count > 0)

        var dustRadiusSum = 0f
        for (i in 0 until dustOnly.count) {
            assertEquals(7, dustOnly.particleType[i])
            assertEquals(0f, dustOnly.rotSpeed[i], 0.0001f)
            dustRadiusSum += dustOnly.radius[i]
        }

        val clusterOnly = SnowEngine(testConfig(density = 3.0f), dpDensityRaw = 2f, seed = 11, enableClassicFeatures = true)
        clusterOnly.setEnabledTypes(intArrayOf(3)) // Fluffy Cluster
        clusterOnly.resize(1080, 1920)
        var clusterRadiusSum = 0f
        for (i in 0 until clusterOnly.count) {
            clusterRadiusSum += clusterOnly.radius[i]
        }
        assertTrue("Fluffy cluster average radius should exceed Soft Dust", (clusterRadiusSum / clusterOnly.count) > (dustRadiusSum / dustOnly.count))

        // Live reassignment when toggling types
        dustOnly.setEnabledTypes(intArrayOf(0, 4))
        for (i in 0 until dustOnly.count) {
            assertTrue(dustOnly.particleType[i] == 0 || dustOnly.particleType[i] == 4)
            assertTrue(dustOnly.rotSpeed[i] != 0f)
        }
    }

    @Test
    fun classicEngine_advancesRotationTiltAndEdgeAlphaCleanly() {
        val engine = SnowEngine(testConfig(density = 3.0f), dpDensityRaw = 2f, seed = 21, enableClassicFeatures = true)
        engine.setEnabledTypes(intArrayOf(0, 1, 2, 4, 5, 6))
        engine.resize(1080, 1920)
        assertTrue(engine.count > 0)

        val initialRot0 = engine.rotAngle[0]
        val initialTilt0 = engine.tiltPhase[0]
        repeat(20) {
            engine.step(0.016f)
        }

        assertTrue(engine.rotAngle[0] != initialRot0)
        assertTrue(engine.tiltPhase[0] != initialTilt0)
        for (i in 0 until engine.count) {
            assertTrue(engine.drawAlpha[i] in 0f..1f)
            assertTrue(engine.rotAngle[i].isFinite())
            assertTrue(engine.tiltPhase[i].isFinite())
        }
    }
}
