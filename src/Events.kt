package com.gal.util

import com.gal.model.Media
import com.gal.model.takenOrAdded
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * Auto-albums by event: photos taken within [GAP_MS] of each other form one event.
 * Events with fewer than [MIN_ITEMS] photos are skipped. [names] overrides a default title,
 * keyed by the event's start time.
 */
object Events {
    const val GAP_MS = 6L * 60 * 60 * 1000
    const val MIN_ITEMS = 3
    const val MAX_EVENTS = 12

    fun build(
        media: List<Media>,
        names: Map<Long, String> = emptyMap(),
        zone: TimeZone = TimeZone.getDefault(),
        locale: Locale = Locale.getDefault(),
    ): List<SmartAlbum> {
        val sorted = media.sortedBy { it.takenOrAdded().time }
        val clusters = mutableListOf<List<Media>>()
        var current = mutableListOf<Media>()
        var prev = 0L
        for (m in sorted) {
            val t = m.takenOrAdded().time
            if (current.isNotEmpty() && t - prev > GAP_MS) {
                clusters += current
                current = mutableListOf()
            }
            current += m
            prev = t
        }
        if (current.isNotEmpty()) clusters += current

        val fmt = SimpleDateFormat("MMM d, yyyy", locale).apply { timeZone = zone }
        return clusters
            .filter { it.size >= MIN_ITEMS }
            .map { items ->
                val start = items.first().takenOrAdded().time
                val end = items.last().takenOrAdded().time
                SmartAlbum(
                    title = names[start] ?: "Event · ${fmt.format(start)}",
                    subtitle = "${items.size} items",
                    startMs = start,
                    endMs = end,
                    count = items.size,
                )
            }
            .sortedByDescending { it.startMs }
            .take(MAX_EVENTS)
    }
}
