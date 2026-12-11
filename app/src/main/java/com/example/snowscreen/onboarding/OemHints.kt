package com.hoangbinhan.snowscreen.onboarding

import android.os.Build

/** Phone makers that stop background apps aggressively. Drives the last step of the permission guide. */
enum class Oem { XIAOMI, OPPO, SAMSUNG, GENERIC }

object OemHints {

    /** Maps a manufacturer string (e.g. [Build.MANUFACTURER]) to a known [Oem]. Case-insensitive. */
    fun detect(manufacturer: String = Build.MANUFACTURER): Oem {
        return when (manufacturer.trim().lowercase()) {
            "xiaomi", "redmi", "poco" -> Oem.XIAOMI
            "oppo", "realme" -> Oem.OPPO
            "samsung" -> Oem.SAMSUNG
            else -> Oem.GENERIC
        }
    }
}
