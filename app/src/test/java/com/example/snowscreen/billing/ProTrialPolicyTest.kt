package com.hoangbinhan.snowscreen.billing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProTrialPolicyTest {

    private val now = 1_800_000_000_000L

    @Test
    fun newTrialLastsOneHour() {
        val until = ProTrialPolicy.endFor(now)
        assertTrue(ProTrialPolicy.isActive(until, now))
        assertTrue(ProTrialPolicy.isActive(until, now + ProTrialPolicy.DURATION_MS - 1))
        assertFalse(ProTrialPolicy.isActive(until, now + ProTrialPolicy.DURATION_MS))
    }

    @Test
    fun noTrialStoredIsInactive() {
        assertFalse(ProTrialPolicy.isActive(0L, now))
        assertEquals(0L, ProTrialPolicy.remainingMs(0L, now))
        assertEquals(0, ProTrialPolicy.remainingMinutes(0L, now))
    }

    @Test
    fun clockMovedBackDoesNotStretchTrial() {
        val until = ProTrialPolicy.endFor(now)
        // User sets the clock two hours earlier: the stored end is now 3 hours away.
        assertFalse(ProTrialPolicy.isActive(until, now - 2 * ProTrialPolicy.DURATION_MS))
    }

    @Test
    fun remainingMinutesRoundsUp() {
        val until = ProTrialPolicy.endFor(now)
        assertEquals(60, ProTrialPolicy.remainingMinutes(until, now))
        assertEquals(1, ProTrialPolicy.remainingMinutes(until, until - 1))
        assertEquals(2, ProTrialPolicy.remainingMinutes(until, until - 60_001L))
    }

    @Test
    fun expiredTrialHasNothingLeft() {
        val until = ProTrialPolicy.endFor(now)
        assertEquals(0L, ProTrialPolicy.remainingMs(until, until + 5))
        assertEquals(0, ProTrialPolicy.remainingMinutes(until, until))
    }
}
