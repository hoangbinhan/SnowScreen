package com.hoangbinhan.snowscreen.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShakeDetectorTest {

    private val jolt = 9.80665f * 3f   // 3 g, well above the threshold
    private val rest = 9.80665f        // phone lying still

    private fun ShakeDetector.feed(value: Float, atMs: Long) = onAcceleration(value, 0f, 0f, atMs)

    @Test
    fun phoneAtRest_neverShakes() {
        val d = ShakeDetector()
        for (t in 0L..5_000L step 60L) assertFalse(d.feed(rest, t))
    }

    @Test
    fun threeQuickJolts_shake() {
        val d = ShakeDetector()
        assertFalse(d.feed(jolt, 0))
        assertFalse(d.feed(jolt, 200))
        assertTrue(d.feed(jolt, 400))
    }

    @Test
    fun singleBump_doesNotShake() {
        val d = ShakeDetector()
        assertFalse(d.feed(jolt, 0))
        assertFalse(d.feed(rest, 100))
        assertFalse(d.feed(rest, 3_000))
    }

    @Test
    fun joltsTooFarApart_doNotShake() {
        val d = ShakeDetector()
        assertFalse(d.feed(jolt, 0))
        assertFalse(d.feed(jolt, 1_000))
        assertFalse(d.feed(jolt, 2_000))
    }

    @Test
    fun readingsWithinDebounce_countOnce() {
        val d = ShakeDetector()
        assertFalse(d.feed(jolt, 0))
        assertFalse(d.feed(jolt, 30))
        assertFalse(d.feed(jolt, 60))
        assertTrue(d.feed(jolt, 200) || d.feed(jolt, 400))
    }

    @Test
    fun cooldown_blocksRepeatShakes() {
        val d = ShakeDetector()
        var shakes = 0
        // Keep shaking for 3 s: only the first shake counts.
        for (t in 0L..3_000L step 150L) if (d.feed(jolt, t)) shakes++
        assertEquals(1, shakes)
        // After the cooldown a new shake works again.
        assertFalse(d.feed(jolt, 8_000))
        assertFalse(d.feed(jolt, 8_200))
        assertTrue(d.feed(jolt, 8_400))
    }
}
