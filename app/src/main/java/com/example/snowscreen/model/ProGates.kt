package com.hoangbinhan.snowscreen.model

/**
 * Which paid features a person may use.
 *
 * - Pro (the purchase) unlocks everything.
 * - A rewarded ad unlocks Physics & Smart Toggles only: tilt, gusts, natural crystals, 3D and snow pile-up.
 * - Custom shape colors stay Pro only. (The Configuration sliders are Pro only too; presets still change
 *   them, so they are gated on the screen, not here.)
 */
object ProGates {

    fun apply(settings: SnowSettings, isPro: Boolean, physicsUnlocked: Boolean): SnowSettings {
        if (isPro) return settings
        val physics = if (physicsUnlocked) {
            settings
        } else {
            settings.copy(
                sensorTiltEnabled = false,
                randomWindGusts = false,
                enable3dSnow = false,
                enableNaturalClassic = false,
                enableSnowPile = false
            )
        }
        return physics.withAllShapeColors(SnowSettings.DEFAULT_SHAPE_COLOR)
    }
}
