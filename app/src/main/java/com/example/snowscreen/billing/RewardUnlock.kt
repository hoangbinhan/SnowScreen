package com.hoangbinhan.snowscreen.billing

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Unlock earned by watching a rewarded ad: Physics & Smart Toggles only, never the sliders or colors.
 *
 * Kept in memory for the app process, so the screen, the snow overlay and the live wallpaper agree on it.
 * It ends when the app is fully closed; Pro is the permanent unlock.
 */
object RewardUnlock {
    private val _physicsUnlocked = MutableStateFlow(false)
    val physicsUnlocked: StateFlow<Boolean> = _physicsUnlocked.asStateFlow()

    fun unlockPhysics() {
        _physicsUnlocked.value = true
    }
}
