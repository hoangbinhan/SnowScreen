package com.hoangbinhan.snowscreen.model

/** What falls on screen. SNOW is the free default; the others are Pro and replace the snow. */
enum class SeasonTheme {
    SNOW,
    /** Tết: yellow mai and pink đào blossoms with loose petals. */
    TET_BLOSSOM,
    /** Valentine's Day: red and pink hearts. */
    VALENTINE,
    /** Spring: sakura petals with a few whole blossoms. */
    SAKURA;

    companion object {
        fun fromName(name: String?): SeasonTheme = entries.find { it.name == name } ?: SNOW
    }
}

/** Same settings with every snow shape off, so the snow engines draw nothing while a theme is on. */
fun SnowSettings.withoutSnowShapes(): SnowSettings = copy(
    enableDendrite = false,
    enableHexagon = false,
    enableStar = false,
    enableCluster = false,
    enableDiamond = false,
    enableStar12 = false,
    enableCross = false,
    enableDust = false,
    enableNaturalSnow = false
)
