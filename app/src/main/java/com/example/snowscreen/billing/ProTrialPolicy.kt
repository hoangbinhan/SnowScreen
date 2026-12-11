package com.hoangbinhan.snowscreen.billing

/**
 * Rules for the "watch an ad, try every Pro feature for 1 hour" trial.
 * Pure Kotlin so it can be unit tested without Android.
 */
object ProTrialPolicy {

    const val DURATION_MS: Long = 60L * 60L * 1000L

    /** End time for a trial that starts at [nowMs]. */
    fun endFor(nowMs: Long): Long = nowMs + DURATION_MS

    /**
     * True while the trial that ends at [untilMs] is still running.
     * A stored end more than one trial away is ignored, so moving the phone clock back
     * cannot stretch the trial past one hour.
     */
    fun isActive(untilMs: Long, nowMs: Long): Boolean =
        untilMs > 0L && nowMs < untilMs && untilMs - nowMs <= DURATION_MS

    /** Milliseconds left, or 0 when the trial is not running. */
    fun remainingMs(untilMs: Long, nowMs: Long): Long =
        if (isActive(untilMs, nowMs)) untilMs - nowMs else 0L

    /** Whole minutes left, rounded up, so "1 min" shows until the very end. */
    fun remainingMinutes(untilMs: Long, nowMs: Long): Int {
        val ms = remainingMs(untilMs, nowMs)
        return if (ms <= 0L) 0 else ((ms + 59_999L) / 60_000L).toInt()
    }
}
