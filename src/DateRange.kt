package com.gal.util

import java.util.Calendar
import java.util.Date

/** Quick date windows for search, measured in calendar days (not 24h blocks) so DST can't skew them. */
enum class DateRange(val label: String) {
    ANY("Any time"),
    TODAY("Today"),
    LAST_7("Last 7 days"),
    LAST_30("Last 30 days"),
    THIS_YEAR("This year");

    /** Start of the window (local midnight), or null for [ANY]. */
    fun start(now: Date = Date()): Date? {
        val cal = Calendar.getInstance().apply {
            time = now
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        return when (this) {
            ANY -> null
            TODAY -> cal.time
            LAST_7 -> cal.apply { add(Calendar.DAY_OF_YEAR, -6) }.time   // today + previous 6 days
            LAST_30 -> cal.apply { add(Calendar.DAY_OF_YEAR, -29) }.time
            THIS_YEAR -> cal.apply { set(Calendar.DAY_OF_YEAR, 1) }.time
        }
    }

    fun contains(date: Date, now: Date = Date()): Boolean {
        val s = start(now) ?: return true
        return !date.before(s) && !date.after(now)
    }
}
