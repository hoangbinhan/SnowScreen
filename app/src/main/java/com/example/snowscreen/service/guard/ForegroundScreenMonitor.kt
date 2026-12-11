package com.hoangbinhan.snowscreen.service.guard

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock

internal data class GuardPollStep(
    val isGuarded: Boolean,
    val nextDelayMs: Long,
)

/**
 * Pure-Kotlin polling cadence and transition tracker for Google Screens Guard.
 * Holds only the current foreground component ephemerally in RAM (never persisted or logged).
 */
internal class ForegroundGuardTracker {

    var monitoringActive: Boolean = false
        private set
    var lastQueryTimestamp: Long = 0L
        private set
    var currentComponent: ScreenComponent? = null
        private set
    var lastChangeElapsedMs: Long = 0L
        private set

    val isGuarded: Boolean
        get() = monitoringActive && SensitiveScreenRules.isSensitive(currentComponent)

    fun setMonitoringActive(active: Boolean, nowElapsedMs: Long): Boolean {
        if (!active) {
            monitoringActive = false
            resetWindowAndComponent()
            return false
        }
        if (!monitoringActive) {
            monitoringActive = true
            lastChangeElapsedMs = nowElapsedMs
        }
        return isGuarded
    }

    fun queryWindowStart(nowWallMs: Long): Long {
        if (lastQueryTimestamp == 0L || lastQueryTimestamp > nowWallMs) {
            lastQueryTimestamp = nowWallMs - INITIAL_LOOKBACK_MS
        }
        return lastQueryTimestamp
    }

    fun onEventsPolled(
        hasUsageAccess: Boolean,
        latestEvent: ScreenComponent?,
        lastEventTimestamp: Long?,
        nowElapsedMs: Long,
    ): GuardPollStep {
        if (!monitoringActive) {
            resetWindowAndComponent()
            return GuardPollStep(isGuarded = false, nextDelayMs = -1L)
        }
        if (!hasUsageAccess) {
            resetWindowAndComponent()
            return GuardPollStep(isGuarded = false, nextDelayMs = NO_PERMISSION_DELAY_MS)
        }

        if (lastEventTimestamp != null) {
            lastQueryTimestamp = lastEventTimestamp + 1L
        }
        if (latestEvent != null && latestEvent != currentComponent) {
            currentComponent = latestEvent
            lastChangeElapsedMs = nowElapsedMs
        }

        val delayMs = if (nowElapsedMs - lastChangeElapsedMs < FAST_SWITCH_WINDOW_MS) {
            FAST_POLL_DELAY_MS
        } else {
            STEADY_POLL_DELAY_MS
        }
        return GuardPollStep(isGuarded = isGuarded, nextDelayMs = delayMs)
    }

    private fun resetWindowAndComponent() {
        lastQueryTimestamp = 0L
        currentComponent = null
        lastChangeElapsedMs = 0L
    }

    companion object {
        // Stable constant across API 24–37 (MOVE_TO_FOREGROUND on N–P, ACTIVITY_RESUMED on Q+).
        const val EVENT_ACTIVITY_RESUMED = 1
        const val INITIAL_LOOKBACK_MS = 86_400_000L
        const val FAST_SWITCH_WINDOW_MS = 10_000L
        const val FAST_POLL_DELAY_MS = 300L
        const val STEADY_POLL_DELAY_MS = 1_000L
        const val NO_PERMISSION_DELAY_MS = 5_000L
    }
}

/** Adaptive foreground screen monitor that toggles overlay guarding without touching analytics or storage. */
class ForegroundScreenMonitor(
    context: Context,
    private val onGuardedChanged: (Boolean) -> Unit,
) {
    private val appContext = context.applicationContext
    private val usageStatsManager = appContext.getSystemService(UsageStatsManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val tracker = ForegroundGuardTracker()
    private var lastReportedGuarded = false

    private val pollRunnable = Runnable { runPollCycle(scheduleNext = true) }

    fun updateMonitoring(
        enabled: Boolean,
        screenActiveAndUnlocked: Boolean,
        syncImmediate: Boolean = false,
    ) {
        val active = enabled && screenActiveAndUnlocked
        handler.removeCallbacks(pollRunnable)

        if (!active) {
            val guarded = tracker.setMonitoringActive(false, SystemClock.elapsedRealtime())
            emitIfChanged(guarded)
            return
        }

        tracker.setMonitoringActive(true, SystemClock.elapsedRealtime())
        if (syncImmediate) {
            runPollCycle(scheduleNext = true)
        } else {
            handler.post(pollRunnable)
        }
    }

    fun stop() {
        handler.removeCallbacks(pollRunnable)
        val guarded = tracker.setMonitoringActive(false, SystemClock.elapsedRealtime())
        emitIfChanged(guarded)
    }

    private fun runPollCycle(scheduleNext: Boolean) {
        if (!tracker.monitoringActive) return

        val nowElapsed = SystemClock.elapsedRealtime()
        val hasAccess = UsageAccessHelper.hasUsageAccess(appContext)
        var latest: ScreenComponent? = null
        var lastEventTimestamp: Long? = null

        if (hasAccess) {
            val nowWall = System.currentTimeMillis()
            val startWall = tracker.queryWindowStart(nowWall)
            val events = try {
                usageStatsManager?.queryEvents(startWall, nowWall)
            } catch (_: SecurityException) {
                null
            }
            if (events != null) {
                val event = UsageEvents.Event()
                while (events.getNextEvent(event)) {
                    lastEventTimestamp = event.timeStamp
                    if (event.eventType == ForegroundGuardTracker.EVENT_ACTIVITY_RESUMED &&
                        !event.packageName.isNullOrEmpty()
                    ) {
                        latest = ScreenComponent(
                            packageName = event.packageName,
                            className = event.className.orEmpty(),
                        )
                    }
                }
            }
        }

        val step = tracker.onEventsPolled(
            hasUsageAccess = hasAccess,
            latestEvent = latest,
            lastEventTimestamp = lastEventTimestamp,
            nowElapsedMs = nowElapsed,
        )
        emitIfChanged(step.isGuarded)

        if (scheduleNext && step.nextDelayMs > 0L) {
            handler.postDelayed(pollRunnable, step.nextDelayMs)
        }
    }

    private fun emitIfChanged(guarded: Boolean) {
        if (guarded != lastReportedGuarded) {
            lastReportedGuarded = guarded
            onGuardedChanged(guarded)
        }
    }
}
