package com.hoangbinhan.snowscreen.service.holiday

import com.hoangbinhan.snowscreen.service.holiday.NewYearSchedule.Mode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NewYearScheduleTest {

    @Test
    fun ordinaryDay_isNormal() {
        val state = NewYearSchedule.stateAt(month = 12, day = 24, hour = 23, minute = 59, second = 55)
        assertEquals(Mode.NORMAL, state.mode)
        assertEquals(0, state.countdown)
        assertFalse(state.showGreeting)
    }

    @Test
    fun lastMinuteBeforeCountdown_isWarmUp() {
        assertEquals(Mode.NORMAL, NewYearSchedule.stateAt(12, 31, 23, 58, 59).mode)
        assertEquals(Mode.WARM_UP, NewYearSchedule.stateAt(12, 31, 23, 59, 0).mode)
        assertEquals(Mode.WARM_UP, NewYearSchedule.stateAt(12, 31, 23, 59, 49).mode)
    }

    @Test
    fun finalTenSeconds_countDownFromTenToOne() {
        for (second in 50..59) {
            val state = NewYearSchedule.stateAt(12, 31, 23, 59, second)
            assertEquals(Mode.COUNTDOWN, state.mode)
            assertEquals(60 - second, state.countdown)
        }
        assertEquals(10, NewYearSchedule.stateAt(12, 31, 23, 59, 50).countdown)
        assertEquals(1, NewYearSchedule.stateAt(12, 31, 23, 59, 59).countdown)
    }

    @Test
    fun firstFiveMinutesOfNewYear_areCelebration_greetingOnlyInFirstMinute() {
        val first = NewYearSchedule.stateAt(1, 1, 0, 0, 0)
        assertEquals(Mode.CELEBRATION, first.mode)
        assertTrue(first.showGreeting)

        val later = NewYearSchedule.stateAt(1, 1, 0, 4, 59)
        assertEquals(Mode.CELEBRATION, later.mode)
        assertFalse(later.showGreeting)

        assertEquals(Mode.NORMAL, NewYearSchedule.stateAt(1, 1, 0, 5, 0).mode)
    }

    @Test
    fun launchIntervals_areValidAndCelebrationIsFastest() {
        Mode.entries.forEach { mode ->
            val (min, max) = NewYearSchedule.launchInterval(mode)
            assertTrue(min > 0f)
            assertTrue(max >= min)
        }
        val celebrationMax = NewYearSchedule.launchInterval(Mode.CELEBRATION).second
        val normalMin = NewYearSchedule.launchInterval(Mode.NORMAL).first
        assertTrue(celebrationMax < normalMin)
    }
}
