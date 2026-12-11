package com.hoangbinhan.snowscreen.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShapeColorCodecTest {

    @Test
    fun parseHex_acceptsValidSixDigitStringsWithOrWithoutHash() {
        assertEquals(0xFF80D8FF.toInt(), ShapeColorCodec.parseHex("#80D8FF"))
        assertEquals(0xFF80D8FF.toInt(), ShapeColorCodec.parseHex("80d8ff"))
        assertEquals(0xFF000000.toInt(), ShapeColorCodec.parseHex("  #000000  "))
        assertEquals(0xFFFFFFFF.toInt(), ShapeColorCodec.parseHex("#ffffff"))
    }

    @Test
    fun parseHex_rejectsInvalidLengthsOrNonHexCharacters() {
        assertNull(ShapeColorCodec.parseHex(""))
        assertNull(ShapeColorCodec.parseHex("#"))
        assertNull(ShapeColorCodec.parseHex("#FFF"))
        assertNull(ShapeColorCodec.parseHex("#12345"))
        assertNull(ShapeColorCodec.parseHex("#1234567"))
        assertNull(ShapeColorCodec.parseHex("#12345678"))
        assertNull(ShapeColorCodec.parseHex("#ZZZZZZ"))
        assertNull(ShapeColorCodec.parseHex("#12G456"))
    }

    @Test
    fun formatHex_outputsUppercaseSixDigitRgb() {
        assertEquals("#FFFFFF", ShapeColorCodec.formatHex(0xFFFFFFFF.toInt()))
        assertEquals("#80D8FF", ShapeColorCodec.formatHex(0x0080D8FF))
        assertEquals("#000000", ShapeColorCodec.formatHex(0xFF000000.toInt()))
    }

    @Test
    fun normalizeOpaque_forcesAlphaTo255() {
        assertEquals(0xFF123456.toInt(), ShapeColorCodec.normalizeOpaque(0x00123456))
        assertEquals(0xFF123456.toInt(), ShapeColorCodec.normalizeOpaque(0x7F123456))
    }

    @Test
    fun hsvRoundTrip_preservesPrimaryAndCustomColors() {
        val samples = listOf(
            0xFFFF0000.toInt(),
            0xFF00FF00.toInt(),
            0xFF0000FF.toInt(),
            0xFF80D8FF.toInt(),
            0xFFFBBF24.toInt(),
            0xFFC084FC.toInt(),
            0xFFFFFFFF.toInt(),
            0xFF000000.toInt()
        )
        for (color in samples) {
            val hsv = ShapeColorCodec.rgbToHsv(color)
            val reconstructed = ShapeColorCodec.hsvToRgb(hsv.hue, hsv.saturation, hsv.value)
            assertEquals(color, reconstructed)
        }
    }

    @Test
    fun presetColors_startWithSnowWhiteAndAreAllOpaque() {
        assertTrue(ShapeColorCodec.PRESET_COLORS.isNotEmpty())
        assertEquals(ShapeColorCodec.DEFAULT_WHITE, ShapeColorCodec.PRESET_COLORS.first())
        ShapeColorCodec.PRESET_COLORS.forEach { preset ->
            assertEquals(0xFF, (preset ushr 24) and 0xFF)
        }
    }
}
