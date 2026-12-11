package com.hoangbinhan.snowscreen.service.guard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ForegroundGuardTrackerTest {

    @Test
    fun queryWindowStart_uses24HourLookbackInitiallyAndWhenTimestampAheadOfClock() {
        val tracker = ForegroundGuardTracker()
        tracker.setMonitoringActive(true, nowElapsedMs = 1_000L)

        val now = 200_000_000L
        assertEquals(now - ForegroundGuardTracker.INITIAL_LOOKBACK_MS, tracker.queryWindowStart(now))

        val eventTime = now - 500L
        tracker.onEventsPolled(
            hasUsageAccess = true,
            latestEvent = ScreenComponent("com.android.vending", "AssetBrowserActivity"),
            lastEventTimestamp = eventTime,
            nowElapsedMs = 1_050L,
        )
        assertEquals(eventTime + 1L, tracker.queryWindowStart(now + 300L))

        // Wall clock jumped backwards behind lastQueryTimestamp -> reset cleanly to 24h lookback.
        val earlierWallClock = eventTime - 10_000L
        assertEquals(
            earlierWallClock - ForegroundGuardTracker.INITIAL_LOOKBACK_MS,
            tracker.queryWindowStart(earlierWallClock),
        )
    }

    @Test
    fun onEventsPolled_usesAdaptiveCadence300MsWithin10sAnd1000MsAfter() {
        val tracker = ForegroundGuardTracker()
        tracker.setMonitoringActive(true, nowElapsedMs = 10_000L)

        val switchStep = tracker.onEventsPolled(
            hasUsageAccess = true,
            latestEvent = ScreenComponent("com.android.vending", "Main"),
            lastEventTimestamp = 5_000L,
            nowElapsedMs = 10_200L,
        )
        assertTrue(switchStep.isGuarded)
        assertEquals(ForegroundGuardTracker.FAST_POLL_DELAY_MS, switchStep.nextDelayMs)

        // Stay on same screen < 10 seconds -> still fast 300 ms cadence.
        val midStep = tracker.onEventsPolled(
            hasUsageAccess = true,
            latestEvent = null,
            lastEventTimestamp = null,
            nowElapsedMs = 19_900L,
        )
        assertTrue(midStep.isGuarded)
        assertEquals(ForegroundGuardTracker.FAST_POLL_DELAY_MS, midStep.nextDelayMs)

        // Idle on same screen >= 10 seconds -> slows to 1000 ms battery-saving cadence.
        val steadyStep = tracker.onEventsPolled(
            hasUsageAccess = true,
            latestEvent = null,
            lastEventTimestamp = null,
            nowElapsedMs = 20_200L,
        )
        assertTrue(steadyStep.isGuarded)
        assertEquals(ForegroundGuardTracker.STEADY_POLL_DELAY_MS, steadyStep.nextDelayMs)

        // Switch away to non-sensitive screen -> unguards & returns to 300 ms cadence.
        val exitStep = tracker.onEventsPolled(
            hasUsageAccess = true,
            latestEvent = ScreenComponent("com.example.launcher", "Home"),
            lastEventTimestamp = 15_500L,
            nowElapsedMs = 21_000L,
        )
        assertFalse(exitStep.isGuarded)
        assertEquals(ForegroundGuardTracker.FAST_POLL_DELAY_MS, exitStep.nextDelayMs)
    }

    @Test
    fun missingPermissionOrDeactivation_clearsGuardedStateAndTimestamp() {
        val tracker = ForegroundGuardTracker()
        tracker.setMonitoringActive(true, nowElapsedMs = 1_000L)
        val guarded = tracker.onEventsPolled(
            hasUsageAccess = true,
            latestEvent = ScreenComponent("com.google.android.gm", "com.google.android.apps.gmail.libraries.mailactivity.MailActivityGmail"),
            lastEventTimestamp = 9_000L,
            nowElapsedMs = 1_100L,
        )
        assertTrue(guarded.isGuarded)

        // Revoking Usage Access clears guard state immediately and falls back to 5000 ms check.
        val revoked = tracker.onEventsPolled(
            hasUsageAccess = false,
            latestEvent = null,
            lastEventTimestamp = null,
            nowElapsedMs = 2_000L,
        )
        assertFalse(revoked.isGuarded)
        assertEquals(ForegroundGuardTracker.NO_PERMISSION_DELAY_MS, revoked.nextDelayMs)
        assertNull(tracker.currentComponent)
        assertEquals(0L, tracker.lastQueryTimestamp)

        // Re-grant & re-guard, then deactivate (screen off / lock / user switch off) -> resets everything.
        tracker.onEventsPolled(
            hasUsageAccess = true,
            latestEvent = ScreenComponent("com.google.android.gms", "SignInHubActivity"),
            lastEventTimestamp = 12_000L,
            nowElapsedMs = 7_000L,
        )
        assertTrue(tracker.isGuarded)

        assertFalse(tracker.setMonitoringActive(false, nowElapsedMs = 8_000L))
        assertFalse(tracker.monitoringActive)
        assertNull(tracker.currentComponent)
        assertEquals(0L, tracker.lastQueryTimestamp)
    }
}
