package com.gal.util

import com.gal.model.Media
import com.gal.model.takenOrAdded
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * "On this day": photos taken on today's month and day in earlier years, one card per year.
 * Returned as [SmartAlbum]s (a one-day window), so tapping a card reuses the smart-album screen.
 */
object Memories {
    const val MAX_CARDS = 6

    fun build(
        media: List<Media>,
        now: Long = System.currentTimeMillis(),
        zone: TimeZone = TimeZone.getDefault(),
        locale: Locale = Locale.getDefault(),
    ): List<SmartAlbum> {
        val today = Calendar.getInstance(zone).apply { timeInMillis = now }
        val thisYear = today.get(Calendar.YEAR)
        val month = today.get(Calendar.MONTH)
        val day = today.get(Calendar.DAY_OF_MONTH)
        val label = SimpleDateFormat("MMM d, yyyy", locale).apply { timeZone = zone }

        fun yearOf(ms: Long): Int = Calendar.getInstance(zone).apply { timeInMillis = ms }.get(Calendar.YEAR)
        fun isToday(ms: Long): Boolean {
            val c = Calendar.getInstance(zone).apply { timeInMillis = ms }
            return c.get(Calendar.MONTH) == month && c.get(Calendar.DAY_OF_MONTH) == day
        }

        return media
            .filter { isToday(it.takenOrAdded().time) }
            .groupBy { yearOf(it.takenOrAdded().time) }
            .filterKeys { it < thisYear }
            .map { (year, items) ->
                val startMs = Calendar.getInstance(zone).apply { clear(); set(year, month, day) }.timeInMillis
                val endMs = Calendar.getInstance(zone).apply { clear(); set(year, month, day + 1) }.timeInMillis - 1
                val yearsAgo = thisYear - year
                SmartAlbum(
                    title = if (yearsAgo == 1) "1 year ago" else "$yearsAgo years ago",
                    subtitle = "${label.format(Date(startMs))} · ${items.size} photos",
                    startMs = startMs,
                    endMs = endMs,
                    count = items.size,
                )
            }
            .sortedByDescending { it.startMs }
            .take(MAX_CARDS)
    }
}
