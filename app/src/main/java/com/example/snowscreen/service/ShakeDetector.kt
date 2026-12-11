package com.hoangbinhan.snowscreen.service

import kotlin.math.sqrt

/**
 * Detects a deliberate shake from raw accelerometer readings (m/s²).
 * Pure Kotlin so it can be unit tested.
 *
 * A shake is [requiredPeaks] strong jolts (above [thresholdG] times gravity) within [windowMs].
 * Jolts closer than [debounceMs] count as one, and after a shake nothing fires for [cooldownMs],
 * so walking, a bump in the car or putting the phone down doesn't start a storm.
 */
class ShakeDetector(
    private val thresholdG: Float = 2.4f,
    private val requiredPeaks: Int = 3,
    private val windowMs: Long = 900L,
    private val debounceMs: Long = 90L,
    private val cooldownMs: Long = 4_000L
) {
    private var firstPeakAt = NONE
    private var lastPeakAt = NONE
    private var peaks = 0
    private var lastShakeAt = NONE

    /** Feeds one reading; returns true exactly when a shake completes. */
    fun onAcceleration(x: Float, y: Float, z: Float, nowMs: Long): Boolean {
        val g = sqrt(x * x + y * y + z * z) / GRAVITY
        if (g < thresholdG) return false
        if (lastShakeAt != NONE && nowMs - lastShakeAt < cooldownMs) return false
        if (lastPeakAt != NONE && nowMs - lastPeakAt < debounceMs) return false

        if (firstPeakAt == NONE || nowMs - firstPeakAt > windowMs) {
            firstPeakAt = nowMs
            peaks = 0
        }
        peaks++
        lastPeakAt = nowMs

        if (peaks >= requiredPeaks) {
            lastShakeAt = nowMs
            firstPeakAt = NONE
            peaks = 0
            return true
        }
        return false
    }

    fun reset() {
        firstPeakAt = NONE
        lastPeakAt = NONE
        peaks = 0
    }

    private companion object {
        const val NONE = Long.MIN_VALUE
        const val GRAVITY = 9.80665f
    }
}
