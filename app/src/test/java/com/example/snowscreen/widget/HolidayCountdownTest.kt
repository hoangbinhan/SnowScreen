package com.hoangbinhan.snowscreen.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HolidayCountdownTest {

    private fun d(y: Int, m: Int, day: Int) = SimpleDate(y, m, day)

    @Test
    fun epochDayMatchesKnownValues() {
        assertEquals(0L, HolidayCountdown.daysFromCivil(1970, 1, 1))
        assertEquals(11016L, HolidayCountdown.daysFromCivil(2000, 2, 29))
        assertEquals(1L, d(2027, 1, 1).epochDay - d(2026, 12, 31).epochDay)
    }

    @Test
    fun christmasCountsDownThenRollsToNextYear() {
        assertEquals(14, HolidayCountdown.countdown(CountdownHoliday.CHRISTMAS, d(2026, 12, 11))!!.daysLeft)
        assertTrue(HolidayCountdown.countdown(CountdownHoliday.CHRISTMAS, d(2026, 12, 25))!!.isToday)
        assertEquals(d(2027, 12, 25), HolidayCountdown.nextDate(CountdownHoliday.CHRISTMAS, d(2026, 12, 26)))
    }

    @Test
    fun newYearIsTodayOnJanFirstOnly() {
        assertEquals(21, HolidayCountdown.countdown(CountdownHoliday.NEW_YEAR, d(2026, 12, 11))!!.daysLeft)
        assertTrue(HolidayCountdown.countdown(CountdownHoliday.NEW_YEAR, d(2027, 1, 1))!!.isToday)
        assertEquals(d(2028, 1, 1), HolidayCountdown.nextDate(CountdownHoliday.NEW_YEAR, d(2027, 1, 2)))
    }

    @Test
    fun tetUsesVietnameseTable() {
        // 2026-12-11 to 2027-02-06
        assertEquals(57, HolidayCountdown.countdown(CountdownHoliday.TET, d(2026, 12, 11))!!.daysLeft)
        assertEquals(d(2030, 2, 2), HolidayCountdown.nextDate(CountdownHoliday.TET, d(2029, 2, 14)))
        assertNull(HolidayCountdown.nextDate(CountdownHoliday.TET, d(2036, 1, 29)))
    }

    @Test
    fun nearestPicksSoonest() {
        assertEquals(CountdownHoliday.CHRISTMAS, HolidayCountdown.nearest(d(2026, 12, 11)).holiday)
        assertEquals(CountdownHoliday.NEW_YEAR, HolidayCountdown.nearest(d(2026, 12, 26)).holiday)
        assertEquals(CountdownHoliday.TET, HolidayCountdown.nearest(d(2027, 1, 2)).holiday)
        // After Tết the table still has later years, but Christmas comes first.
        assertEquals(CountdownHoliday.CHRISTMAS, HolidayCountdown.nearest(d(2027, 3, 1)).holiday)
    }

    @Test
    fun nearestStillWorksAfterTetTableEnds() {
        assertEquals(CountdownHoliday.CHRISTMAS, HolidayCountdown.nearest(d(2040, 6, 1)).holiday)
    }
}
