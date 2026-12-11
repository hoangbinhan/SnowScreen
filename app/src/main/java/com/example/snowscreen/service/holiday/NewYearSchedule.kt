package com.hoangbinhan.snowscreen.service.holiday

/**
 * Decides how wild the fireworks are, from the phone's local date and time.
 * Pure Kotlin so the midnight logic can be unit tested.
 */
object NewYearSchedule {

    enum class Mode {
        /** Occasional fireworks, any day of the year. */
        NORMAL,
        /** Dec 31, 23:59:00 to 23:59:49: the show builds up. */
        WARM_UP,
        /** Dec 31, 23:59:50 to 23:59:59: big countdown digits on screen. */
        COUNTDOWN,
        /** Jan 1, 00:00:00 to 00:04:59: the big show. */
        CELEBRATION
    }

    data class State(
        val mode: Mode,
        /** 10..1 during [Mode.COUNTDOWN], otherwise 0. */
        val countdown: Int = 0,
        /** True during the first minute of the new year, when the greeting is shown. */
        val showGreeting: Boolean = false
    )

    /**
     * @param month 1..12
     * @param day day of month
     * @param hour 0..23
     */
    fun stateAt(month: Int, day: Int, hour: Int, minute: Int, second: Int): State {
        if (month == 12 && day == 31 && hour == 23 && minute == 59) {
            return if (second >= 50) {
                State(Mode.COUNTDOWN, countdown = 60 - second)
            } else {
                State(Mode.WARM_UP)
            }
        }
        if (month == 1 && day == 1 && hour == 0 && minute < 5) {
            return State(Mode.CELEBRATION, showGreeting = minute == 0)
        }
        return State(Mode.NORMAL)
    }

    /** Seconds between rocket launches for a mode: [min, max]. */
    fun launchInterval(mode: Mode): Pair<Float, Float> = when (mode) {
        Mode.NORMAL -> 2.6f to 5.5f
        Mode.WARM_UP -> 1.0f to 2.0f
        Mode.COUNTDOWN -> 1.6f to 2.4f
        Mode.CELEBRATION -> 0.25f to 0.6f
    }
}
