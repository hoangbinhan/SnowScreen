package com.hoangbinhan.snowscreen.model

enum class SnowShape(val flakeType: Int) {
    DENDRITE(0),
    HEXAGON(1),
    STAR(2),
    CLUSTER(3),
    DIAMOND(4),
    STAR12(5),
    CROSS(6),
    DUST(7),
    NATURAL_SNOW(8);

    companion object {
        fun fromFlakeType(flakeType: Int): SnowShape? = entries.find { it.flakeType == flakeType }
    }
}

data class SnowSettings(
    val flakeCount: Int = 70,
    val speedMultiplier: Float = 0.7f,
    val sizeMultiplier: Float = 0.7f,
    val wind: Float = -1.0f,
    val sensorTiltEnabled: Boolean = true,
    val randomWindGusts: Boolean = true,
    val enable3dSnow: Boolean = false,
    val enableNaturalClassic: Boolean = false,
    val googleGuardEnabled: Boolean = true,
    // 8 Snowflake shape toggles
    val enableDendrite: Boolean = true, // Type 0
    val enableHexagon: Boolean = true,  // Type 1
    val enableStar: Boolean = true,     // Type 2
    val enableCluster: Boolean = true,  // Type 3
    val enableDiamond: Boolean = true,  // Type 4
    val enableStar12: Boolean = true,   // Type 5
    val enableCross: Boolean = true,    // Type 6
    val enableDust: Boolean = true,     // Type 7
    val enableNaturalSnow: Boolean = true, // Type 8: Organic curl-swirl snow + foreground bokeh
    // Per-shape ARGB colors (normalized opaque 0xFFRRGGBB, default snow white)
    val colorDendrite: Int = DEFAULT_SHAPE_COLOR,
    val colorHexagon: Int = DEFAULT_SHAPE_COLOR,
    val colorStar: Int = DEFAULT_SHAPE_COLOR,
    val colorCluster: Int = DEFAULT_SHAPE_COLOR,
    val colorDiamond: Int = DEFAULT_SHAPE_COLOR,
    val colorStar12: Int = DEFAULT_SHAPE_COLOR,
    val colorCross: Int = DEFAULT_SHAPE_COLOR,
    val colorDust: Int = DEFAULT_SHAPE_COLOR,
    val colorNaturalSnow: Int = DEFAULT_SHAPE_COLOR,
    val weatherMode: WeatherMode = WeatherMode.GENTLE,
    // Holiday effects (Pro-only, drawn behind / on top of the snow by HolidayLayer)
    val enableLightBorder: Boolean = false,
    val enableSnowPile: Boolean = false,
    val enableSantaSleigh: Boolean = false,
    val enableFallingGifts: Boolean = false,
    val enableFireworks: Boolean = false
) {
    fun hasHolidayEffects(): Boolean =
        enableLightBorder || enableSnowPile || enableSantaSleigh || enableFallingGifts || enableFireworks

    fun withHolidayEffectsOff(): SnowSettings = copy(
        enableLightBorder = false,
        enableSnowPile = false,
        enableSantaSleigh = false,
        enableFallingGifts = false,
        enableFireworks = false
    )

    fun colorForType(flakeType: Int): Int = ShapeColorCodec.normalizeOpaque(
        when (SnowShape.fromFlakeType(flakeType)) {
            SnowShape.DENDRITE -> colorDendrite
            SnowShape.HEXAGON -> colorHexagon
            SnowShape.STAR -> colorStar
            SnowShape.CLUSTER -> colorCluster
            SnowShape.DIAMOND -> colorDiamond
            SnowShape.STAR12 -> colorStar12
            SnowShape.CROSS -> colorCross
            SnowShape.DUST -> colorDust
            SnowShape.NATURAL_SNOW -> colorNaturalSnow
            null -> DEFAULT_SHAPE_COLOR
        }
    )

    fun withShapeColor(flakeType: Int, argb: Int): SnowSettings {
        val normalized = ShapeColorCodec.normalizeOpaque(argb)
        return when (SnowShape.fromFlakeType(flakeType)) {
            SnowShape.DENDRITE -> copy(colorDendrite = normalized)
            SnowShape.HEXAGON -> copy(colorHexagon = normalized)
            SnowShape.STAR -> copy(colorStar = normalized)
            SnowShape.CLUSTER -> copy(colorCluster = normalized)
            SnowShape.DIAMOND -> copy(colorDiamond = normalized)
            SnowShape.STAR12 -> copy(colorStar12 = normalized)
            SnowShape.CROSS -> copy(colorCross = normalized)
            SnowShape.DUST -> copy(colorDust = normalized)
            SnowShape.NATURAL_SNOW -> copy(colorNaturalSnow = normalized)
            null -> this
        }
    }

    fun withAllShapeColors(argb: Int): SnowSettings {
        val normalized = ShapeColorCodec.normalizeOpaque(argb)
        return copy(
            colorDendrite = normalized,
            colorHexagon = normalized,
            colorStar = normalized,
            colorCluster = normalized,
            colorDiamond = normalized,
            colorStar12 = normalized,
            colorCross = normalized,
            colorDust = normalized,
            colorNaturalSnow = normalized
        )
    }

    fun hasCustomShapeColors(): Boolean =
        SnowShape.entries.any { colorForType(it.flakeType) != DEFAULT_SHAPE_COLOR }

    companion object {
        const val DEFAULT_SHAPE_COLOR: Int = ShapeColorCodec.DEFAULT_WHITE
    }
}

enum class WeatherMode {
    GENTLE,
    BLIZZARD,
    MAGICAL,
    CUSTOM
}
