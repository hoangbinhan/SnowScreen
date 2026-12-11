package com.hoangbinhan.snowscreen.model

import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class HsvColor(
    val hue: Float,
    val saturation: Float,
    val value: Float
)

/**
 * Pure-Kotlin color palette, HEX parser/formatter, and HSV<->RGB converter
 * shared between the Compose color picker and JVM unit tests.
 */
object ShapeColorCodec {

    const val DEFAULT_WHITE: Int = 0xFFFFFFFF.toInt()

    val PRESET_COLORS: List<Int> = listOf(
        0xFFFFFFFF.toInt(), // Snow White
        0xFF80D8FF.toInt(), // Ice Cyan
        0xFF00E5FF.toInt(), // Electric Cyan
        0xFF60A5FA.toInt(), // Frost Blue
        0xFF3B82F6.toInt(), // Royal Blue
        0xFF34D399.toInt(), // Emerald Mint
        0xFFFBBF24.toInt(), // Festive Gold
        0xFFFB923C.toInt(), // Warm Amber
        0xFFFB7185.toInt(), // Coral Rose
        0xFFEF4444.toInt(), // Crimson
        0xFFF472B6.toInt(), // Soft Pink
        0xFFC084FC.toInt()  // Lavender
    )

    fun normalizeOpaque(argb: Int): Int = argb or 0xFF000000.toInt()

    /**
     * Parses a 6-digit RGB HEX string (with optional leading '#').
     * Returns an opaque ARGB color (0xFFRRGGBB), or null when invalid.
     */
    fun parseHex(input: String): Int? {
        val trimmed = input.trim()
        val hex = if (trimmed.startsWith("#")) trimmed.substring(1) else trimmed
        if (hex.length != 6) return null
        for (ch in hex) {
            val isHexDigit = ch in '0'..'9' || ch in 'a'..'f' || ch in 'A'..'F'
            if (!isHexDigit) return null
        }
        val rgb = hex.toIntOrNull(16) ?: return null
        return 0xFF000000.toInt() or rgb
    }

    fun formatHex(argb: Int): String =
        String.format(Locale.US, "#%06X", argb and 0x00FFFFFF)

    fun rgbToHsv(argb: Int): HsvColor {
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f

        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val delta = maxC - minC

        val hue = when {
            delta <= 1e-6f -> 0f
            maxC == r -> 60f * (((g - b) / delta) % 6f)
            maxC == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }.let { h ->
            val wrapped = ((h % 360f) + 360f) % 360f
            if (wrapped >= 360f) 0f else wrapped
        }

        val sat = if (maxC <= 1e-6f) 0f else (delta / maxC).coerceIn(0f, 1f)
        val value = maxC.coerceIn(0f, 1f)
        return HsvColor(hue = hue, saturation = sat, value = value)
    }

    fun hsvToRgb(hue: Float, saturation: Float, value: Float): Int {
        val h = ((hue % 360f) + 360f) % 360f
        val s = saturation.coerceIn(0f, 1f)
        val v = value.coerceIn(0f, 1f)

        val c = v * s
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = v - c

        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }

        val r = ((r1 + m) * 255f).roundToInt().coerceIn(0, 255)
        val g = ((g1 + m) * 255f).roundToInt().coerceIn(0, 255)
        val b = ((b1 + m) * 255f).roundToInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
}
