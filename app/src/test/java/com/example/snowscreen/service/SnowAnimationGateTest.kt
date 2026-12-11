package com.hoangbinhan.snowscreen.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SnowAnimationGateTest {

    @Test
    fun `initial attach when visible and screen on animates without recovery`() {
        val gate = SnowAnimationGate(initialScreenOn = true)

        assertTrue(gate.onAttached(viewVisible = true, windowVisible = true))
        val windowOutcome = gate.onWindowVisibilityChanged(visible = true)
        assertTrue(windowOutcome.shouldAnimate)
        assertFalse(windowOutcome.shouldRecoverOverlay)
    }

    @Test
    fun `os hide followed by reveal pauses loop then resumes and requests single recovery`() {
        val gate = SnowAnimationGate(initialScreenOn = true)
        assertTrue(gate.onAttached(viewVisible = true, windowVisible = true))

        val hidden = gate.onWindowVisibilityChanged(visible = false)
        assertFalse(hidden.shouldAnimate)
        assertFalse(hidden.shouldRecoverOverlay)
        assertTrue(gate.wasHiddenWhileAttached)

        val revealed = gate.onWindowVisibilityChanged(visible = true)
        assertTrue(revealed.shouldAnimate)
        assertTrue(revealed.shouldRecoverOverlay)
        assertFalse(gate.wasHiddenWhileAttached)

        val duplicate = gate.onWindowVisibilityChanged(visible = true)
        assertTrue(duplicate.shouldAnimate)
        assertFalse(duplicate.shouldRecoverOverlay)
    }

    @Test
    fun `detach clears hidden flag so reattach never loops`() {
        val gate = SnowAnimationGate(initialScreenOn = true)
        gate.onAttached(viewVisible = true, windowVisible = true)
        gate.onWindowVisibilityChanged(visible = false)
        assertTrue(gate.wasHiddenWhileAttached)

        assertFalse(gate.onDetached())
        assertFalse(gate.wasHiddenWhileAttached)

        assertTrue(gate.onAttached(viewVisible = true, windowVisible = true))
        val revealAfterReattach = gate.onWindowVisibilityChanged(visible = true)
        assertTrue(revealAfterReattach.shouldAnimate)
        assertFalse(revealAfterReattach.shouldRecoverOverlay)
    }

    @Test
    fun `paused or invisible view blocks animation until visible and unpaused`() {
        val gate = SnowAnimationGate(initialScreenOn = true)
        gate.onAttached(viewVisible = true, windowVisible = true)

        assertFalse(gate.setPaused(true))
        assertFalse(gate.onViewVisibilityChanged(visible = false))
        assertFalse(gate.onWindowVisibilityChanged(visible = false).shouldAnimate)

        // Calling setPaused(false) while still View.INVISIBLE keeps loop stopped until VISIBLE.
        assertFalse(gate.setPaused(false))
        assertFalse(gate.onViewVisibilityChanged(visible = true))
        val winVisible = gate.onWindowVisibilityChanged(visible = true)
        assertTrue(winVisible.shouldAnimate)
        assertTrue(winVisible.shouldRecoverOverlay)
    }

    @Test
    fun `screen off stops animation and suppresses window recovery until unlocked`() {
        val gate = SnowAnimationGate(initialScreenOn = true)
        gate.onAttached(viewVisible = true, windowVisible = true)
        assertFalse(gate.setScreenOn(false))

        gate.onWindowVisibilityChanged(visible = false)
        val whileOff = gate.onWindowVisibilityChanged(visible = true)
        assertFalse(whileOff.shouldAnimate)
        assertFalse(whileOff.shouldRecoverOverlay)

        assertTrue(gate.setScreenOn(true))
    }
}
