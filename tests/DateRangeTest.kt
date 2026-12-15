package com.gal.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Date

class DateRangeTest {
    private fun at(y: Int, m: Int, d: Int, h: Int = 12): Date =
        Calendar.getInstance().apply { clear(); set(y, m, d, h, 0) }.time

    private val now = at(2026, Calendar.DECEMBER, 13, 18)

    @Test fun anyAcceptsEverything() = assertTrue(DateRange.ANY.contains(at(1999, 0, 1), now))

    @Test fun todayStartsAtMidnight() {
        assertTrue(DateRange.TODAY.contains(at(2026, Calendar.DECEMBER, 13, 0), now))
        assertFalse(DateRange.TODAY.contains(at(2026, Calendar.DECEMBER, 12, 23), now))
    }

    @Test fun last7IncludesSevenCalendarDays() {
        assertTrue(DateRange.LAST_7.contains(at(2026, Calendar.DECEMBER, 7, 1), now))
        assertFalse(DateRange.LAST_7.contains(at(2026, Calendar.DECEMBER, 6, 23), now))
    }

    @Test fun last30AndThisYear() {
        assertTrue(DateRange.LAST_30.contains(at(2026, Calendar.NOVEMBER, 14, 1), now))
        assertFalse(DateRange.LAST_30.contains(at(2026, Calendar.NOVEMBER, 13, 23), now))
        assertTrue(DateRange.THIS_YEAR.contains(at(2026, Calendar.JANUARY, 1, 0), now))
        assertFalse(DateRange.THIS_YEAR.contains(at(2025, Calendar.DECEMBER, 31, 23), now))
    }

    @Test fun futureDatesAreExcluded() =
        assertFalse(DateRange.LAST_7.contains(at(2026, Calendar.DECEMBER, 20), now))
}
