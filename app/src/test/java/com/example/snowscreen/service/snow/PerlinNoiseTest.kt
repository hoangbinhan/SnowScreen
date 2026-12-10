package com.hoangbinhan.snowscreen.service.snow

import org.junit.Assert.assertTrue
import org.junit.Test

class PerlinNoiseTest {

    @Test
    fun perlin2_returnsFiniteBoundedValuesAcrossGrid() {
        for (ix in -10..10) {
            for (iy in -10..10) {
                val x = ix * 0.37f
                val y = iy * 0.53f
                val value = PerlinNoise.perlin2(x, y)
                assertTrue("Expected finite perlin2 value at ($x, $y)", value.isFinite())
                assertTrue("Expected perlin2 in [-1.5, 1.5], got $value", value in -1.5f..1.5f)
            }
        }
    }

    @Test
    fun perlin3GradXY_returnsFiniteGradients() {
        val out = FloatArray(2)
        var nonZeroFound = false
        for (i in 0..20) {
            val x = i * 0.31f + 0.17f
            val y = i * 0.43f + 0.29f
            val z = i * 0.19f + 0.11f
            PerlinNoise.perlin3GradXY(x, y, z, out)
            assertTrue("Expected finite dN/dx", out[0].isFinite())
            assertTrue("Expected finite dN/dy", out[1].isFinite())
            if (out[0] != 0f || out[1] != 0f) nonZeroFound = true
        }
        assertTrue("Expected non-zero gradients across samples", nonZeroFound)
    }
}
