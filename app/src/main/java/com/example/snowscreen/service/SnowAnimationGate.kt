package com.hoangbinhan.snowscreen.service

internal data class WindowVisibilityOutcome(
    val shouldAnimate: Boolean,
    val shouldRecoverOverlay: Boolean,
)

/**
 * Pure-Kotlin lifecycle gate deciding when [SnowView]'s frame loop may run
 * and when revealing a previously hidden overlay window requires surface recovery.
 */
internal class SnowAnimationGate(initialScreenOn: Boolean) {

    var paused: Boolean = false
        private set
    var screenOn: Boolean = initialScreenOn
        private set
    var attached: Boolean = false
        private set
    var viewVisible: Boolean = true
        private set
    var windowVisible: Boolean = false
        private set
    var wasHiddenWhileAttached: Boolean = false
        private set

    val shouldAnimate: Boolean
        get() = !paused && screenOn && attached && viewVisible && windowVisible

    fun onAttached(viewVisible: Boolean, windowVisible: Boolean): Boolean {
        attached = true
        this.viewVisible = viewVisible
        this.windowVisible = windowVisible
        wasHiddenWhileAttached = false
        return shouldAnimate
    }

    fun onDetached(): Boolean {
        attached = false
        windowVisible = false
        wasHiddenWhileAttached = false
        return false
    }

    fun setPaused(paused: Boolean): Boolean {
        this.paused = paused
        return shouldAnimate
    }

    fun setScreenOn(on: Boolean): Boolean {
        screenOn = on
        return shouldAnimate
    }

    fun onViewVisibilityChanged(visible: Boolean): Boolean {
        viewVisible = visible
        return shouldAnimate
    }

    fun onWindowVisibilityChanged(visible: Boolean): WindowVisibilityOutcome {
        windowVisible = visible
        if (!visible) {
            if (attached) {
                wasHiddenWhileAttached = true
            }
            return WindowVisibilityOutcome(shouldAnimate = false, shouldRecoverOverlay = false)
        }
        val recover = attached && wasHiddenWhileAttached && !paused && screenOn && viewVisible
        if (attached) {
            wasHiddenWhileAttached = false
        }
        return WindowVisibilityOutcome(shouldAnimate = shouldAnimate, shouldRecoverOverlay = recover)
    }
}
