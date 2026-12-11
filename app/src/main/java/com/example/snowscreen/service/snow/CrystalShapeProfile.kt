package com.hoangbinhan.snowscreen.service.snow

/** Motion behavior classification for classic snowflake shapes (`0..7`). */
enum class ShapeMotionGroup {
    /** Faceted ice crystals that gently spin, 3D-tumble, and glint when 3D mode is enabled. */
    CRYSTALLINE,

    /** Soft snow clusters/dust that drift fluidly without rigid spinning or harsh glints. */
    AMORPHOUS
}

/**
 * Per-shape visual scale and motion factors for the 8 classic snowflake types (`0..7`).
 */
data class CrystalShapeProfile(
    val flakeType: Int,
    val motionGroup: ShapeMotionGroup,
    val radiusFactor: Float,
    val spinFactor: Float,
    val tiltFactor: Float
)

object CrystalShapeProfiles {
    private val profiles = arrayOf(
        CrystalShapeProfile(0, ShapeMotionGroup.CRYSTALLINE, radiusFactor = 1.05f, spinFactor = 1.00f, tiltFactor = 1.00f), // Stellar Dendrite
        CrystalShapeProfile(1, ShapeMotionGroup.CRYSTALLINE, radiusFactor = 0.95f, spinFactor = 0.85f, tiltFactor = 1.00f), // Hexagonal Plate
        CrystalShapeProfile(2, ShapeMotionGroup.CRYSTALLINE, radiusFactor = 1.00f, spinFactor = 1.00f, tiltFactor = 1.00f), // 8-Point Crystal Star
        CrystalShapeProfile(3, ShapeMotionGroup.AMORPHOUS,   radiusFactor = 1.12f, spinFactor = 0.15f, tiltFactor = 0.35f), // Fluffy Cluster
        CrystalShapeProfile(4, ShapeMotionGroup.CRYSTALLINE, radiusFactor = 1.02f, spinFactor = 1.00f, tiltFactor = 1.00f), // Diamond Tip Crystal
        CrystalShapeProfile(5, ShapeMotionGroup.CRYSTALLINE, radiusFactor = 1.05f, spinFactor = 1.00f, tiltFactor = 1.00f), // 12-Point Radiant Star
        CrystalShapeProfile(6, ShapeMotionGroup.CRYSTALLINE, radiusFactor = 0.96f, spinFactor = 0.95f, tiltFactor = 1.00f), // Cross Ice Crystal
        CrystalShapeProfile(7, ShapeMotionGroup.AMORPHOUS,   radiusFactor = 0.66f, spinFactor = 0.00f, tiltFactor = 0.25f)  // Soft Snow Dust
    )

    const val SHAPE_COUNT: Int = 8

    fun forType(flakeType: Int): CrystalShapeProfile =
        profiles[flakeType.coerceIn(0, profiles.lastIndex)]
}
