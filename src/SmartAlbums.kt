package com.gal.util

import com.gal.model.Media
import com.gal.model.takenOrAdded
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/** A smart album is a date window over the library; its contents are re-derived when opened. */
data class SmartAlbum(
    val title: String,
    val subtitle: String,
    val startMs: Long, // inclusive
    val endMs: Long,   // inclusive
    val count: Int,
)

/**
 * On-device "Memories & Trips". Built only from capture dates MediaStore already provides:
 * no network, no ML model, no extra permission.
 *
 *  - Trips: runs of shots taken close together (no gap longer than [MAX_GAP_DAYS]) that span
 *    [MIN_TRIP_DAYS]..[MAX_TRIP_DAYS] calendar days and hold at least [MIN_TRIP_ITEMS] items.
 *    Longer runs are everyday life (a photo a day for months), not trips, so they're dropped.
 *  - Years: one album per calendar year that has items, newest first.
 */
object SmartAlbums {
    const val MAX_GAP_DAYS = 2
    const val MIN_TRIP_ITEMS = 8
    const val MIN_TRIP_DAYS = 2
    const val MAX_TRIP_DAYS = 14
    const val MAX_TRIPS = 12

    private const val DAY_MS = 24L * 60 * 60 * 1000

    fun build(
        media: List<Media>,
        zone: TimeZone = TimeZone.getDefault(),
        locale: Locale = Locale.getDefault(),
        includeTrips: Boolean = true,
    ): List<SmartAlbum> {
        if (media.isEmpty()) return emptyList()
        val sorted = media.sortedBy { it.takenOrAdded().time }
        val trips = if (includeTrips) trips(sorted, zone, locale) else emptyList()
        return trips + years(sorted, zone)
    }

    private fun trips(sorted: List<Media>, zone: TimeZone, locale: Locale): List<SmartAlbum> {
        val clusters = mutableListOf<List<Media>>()
        var current = mutableListOf<Media>()
        var prev = 0L
        for (m in sorted) {
            val t = m.takenOrAdded().time
            if (current.isNotEmpty() && t - prev > MAX_GAP_DAYS * DAY_MS) {
                clusters += current
                current = mutableListOf()
            }
            current += m
            prev = t
        }
        if (current.isNotEmpty()) clusters += current

        return clusters.mapNotNull { c ->
            val first = c.first().takenOrAdded().time
            val last = c.last().takenOrAdded().time
            val days = dayNumber(last, zone) - dayNumber(first, zone) + 1
            if (c.size < MIN_TRIP_ITEMS || days < MIN_TRIP_DAYS || days > MAX_TRIP_DAYS) {
                null
            } else {
                SmartAlbum(
                    title = "Trip · ${range(first, last, zone, locale)}",
                    subtitle = "${c.size} items",
                    startMs = first,
                    endMs = last,
                    count = c.size,
                )
            }
        }.sortedByDescending { it.startMs }.take(MAX_TRIPS)
    }

    private fun years(sorted: List<Media>, zone: TimeZone): List<SmartAlbum> {
        val cal = Calendar.getInstance(zone)
        fun yearOf(ms: Long): Int = cal.apply { timeInMillis = ms }.get(Calendar.YEAR)
        fun yearStart(y: Int): Long =
            Calendar.getInstance(zone).apply { clear(); set(y, Calendar.JANUARY, 1) }.timeInMillis

        return sorted.groupBy { yearOf(it.takenOrAdded().time) }
            .map { (y, items) ->
                SmartAlbum(
                    title = y.toString(),
                    subtitle = "${items.size} items",
                    startMs = yearStart(y),
                    endMs = yearStart(y + 1) - 1,
                    count = items.size,
                )
            }
            .sortedByDescending { it.startMs }
    }

    /** Local calendar day index, so DST and time zones don't shift shots across days. */
    internal fun dayNumber(ms: Long, zone: TimeZone): Long = (ms + zone.getOffset(ms)) / DAY_MS

    private fun range(a: Long, b: Long, zone: TimeZone, locale: Locale): String {
        val start = SimpleDateFormat("MMM d", locale).apply { timeZone = zone }
        val end = SimpleDateFormat("MMM d, yyyy", locale).apply { timeZone = zone }
        return "${start.format(a)} – ${end.format(b)}"
    }
}
