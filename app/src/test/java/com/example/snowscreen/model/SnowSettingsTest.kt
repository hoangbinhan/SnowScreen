package com.hoangbinhan.snowscreen.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SnowSettingsTest {

    @Test
    fun defaults_allShapesUseSnowWhiteAndNoCustomColorsReported() {
        val settings = SnowSettings()
        assertFalse(settings.enable3dSnow)
        assertFalse(settings.enableNaturalClassic)
        assertTrue(settings.googleGuardEnabled)
        assertFalse(settings.hasCustomShapeColors())
        for (shape in SnowShape.entries) {
            assertEquals(SnowSettings.DEFAULT_SHAPE_COLOR, settings.colorForType(shape.flakeType))
        }
    }

    @Test
    fun withShapeColor_updatesOnlyTargetShapeAndNormalizesAlpha() {
        val gold = 0x00FBBF24
        val updated = SnowSettings().withShapeColor(SnowShape.STAR.flakeType, gold)

        assertTrue(updated.hasCustomShapeColors())
        assertEquals(0xFFFBBF24.toInt(), updated.colorForType(SnowShape.STAR.flakeType))
        assertEquals(SnowSettings.DEFAULT_SHAPE_COLOR, updated.colorForType(SnowShape.DENDRITE.flakeType))
        assertEquals(SnowSettings.DEFAULT_SHAPE_COLOR, updated.colorForType(SnowShape.NATURAL_SNOW.flakeType))
    }

    @Test
    fun withShapeColor_ignoresUnknownFlakeTypeAndFallbacksToWhite() {
        val base = SnowSettings()
        val unchanged = base.withShapeColor(99, 0xFFEF4444.toInt())
        assertEquals(base, unchanged)
        assertEquals(SnowSettings.DEFAULT_SHAPE_COLOR, base.colorForType(-1))
    }

    @Test
    fun withAllShapeColors_updatesAndResetsAllNineShapesTogether() {
        val cyan = 0xFF00E5FF.toInt()
        val allCyan = SnowSettings().withAllShapeColors(cyan)

        assertTrue(allCyan.hasCustomShapeColors())
        SnowShape.entries.forEach { shape ->
            assertEquals(cyan, allCyan.colorForType(shape.flakeType))
        }

        val reset = allCyan.withAllShapeColors(SnowSettings.DEFAULT_SHAPE_COLOR)
        assertFalse(reset.hasCustomShapeColors())
        SnowShape.entries.forEach { shape ->
            assertEquals(SnowSettings.DEFAULT_SHAPE_COLOR, reset.colorForType(shape.flakeType))
        }
    }
}
