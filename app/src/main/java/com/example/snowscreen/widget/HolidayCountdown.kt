package com.hoangbinhan.snowscreen.widget

/** The holidays the home screen widget can count down to. */
enum class CountdownHoliday { CHRISTMAS, NEW_YEAR, TET }

/** A calendar day without time or time zone, so the math stays pure and testable. */
data class SimpleDate(val year: Int, val month: Int, val day: Int) : Comparable<SimpleDate> {
    val epochDay: Long get() = HolidayCountdown.daysFromCivil(year, month, day)
    override fun compareTo(other: SimpleDate): Int = epochDay.compareTo(other.epochDay)
}

data class Countdown(val holiday: CountdownHoliday, val target: SimpleDate, val daysLeft: Int) {
    val isToday: Boolean get() = daysLeft == 0
}

object HolidayCountdown {

    /**
     * First day of Vietnamese Tết (Tết Nguyên Đán). Vietnam's calendar can differ from China's
     * (2030 is Feb 2 in Vietnam). Extend this list before 2036 runs out.
     */
    val TET_DATES: List<SimpleDate> = listOf(
        SimpleDate(2026, 2, 17),
        SimpleDate(2027, 2, 6),
        SimpleDate(2028, 1, 26),
        SimpleDate(2029, 2, 13),
        SimpleDate(2030, 2, 2),
        SimpleDate(2031, 1, 23),
        SimpleDate(2032, 2, 11),
        SimpleDate(2033, 1, 31),
        SimpleDate(2034, 2, 19),
        SimpleDate(2035, 2, 8),
        SimpleDate(2036, 1, 28)
    )

    /** The next day the holiday falls on, counting [today] itself. Null only for Tết past the table. */
    fun nextDate(holiday: CountdownHoliday, today: SimpleDate): SimpleDate? = when (holiday) {
        CountdownHoliday.CHRISTMAS -> {
            val thisYear = SimpleDate(today.year, 12, 25)
            if (today <= thisYear) thisYear else SimpleDate(today.year + 1, 12, 25)
        }
        CountdownHoliday.NEW_YEAR ->
            if (today.month == 1 && today.day == 1) today else SimpleDate(today.year + 1, 1, 1)
        CountdownHoliday.TET -> TET_DATES.firstOrNull { it >= today }
    }

    fun countdown(holiday: CountdownHoliday, today: SimpleDate): Countdown? {
        val target = nextDate(holiday, today) ?: return null
        return Countdown(holiday, target, (target.epochDay - today.epochDay).toInt())
    }

    /** The holiday coming up soonest (today counts as soonest). */
    fun nearest(today: SimpleDate): Countdown =
        CountdownHoliday.entries
            .mapNotNull { countdown(it, today) }
            .minBy { it.daysLeft }

    /** Days since 1970-01-01 for a proleptic Gregorian date (Howard Hinnant's algorithm). */
    fun daysFromCivil(year: Int, month: Int, day: Int): Long {
        val y = (if (month <= 2) year - 1 else year).toLong()
        val era = (if (y >= 0) y else y - 399) / 400
        val yoe = y - era * 400
        val mp = (month + 9) % 12
        val doy = (153 * mp + 2) / 5 + day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097 + doe - 719468
    }
}
