package com.gal.util

import android.net.Uri
import com.gal.model.Media
import com.gal.model.MediaType
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.Date

class DateGroupingTest {

    private val uri = mockk<Uri>(relaxed = true)

    private fun at(year: Int, month: Int, day: Int, hour: Int = 12): Date =
        Calendar.getInstance().apply { set(year, month, day, hour, 0, 0); set(Calendar.MILLISECOND, 0) }.time

    private fun media(id: Long, added: Date) = Media(
        id = id, uri = uri, type = MediaType.IMAGE, mimeType = "image/jpeg",
        displayName = "$id.jpg", albumId = 1, albumName = "Camera",
        dateAdded = added, dateModified = added, width = 1, height = 1,
        orientation = 0, sizeBytes = 1,
    )

    @Test fun emptyListGivesNoGroups() {
        assertEquals(emptyList<Any>(), emptyList<Media>().groupedByDay())
    }

    @Test fun todayAndYesterdayAreLabelled() {
        val now = at(2026, Calendar.DECEMBER, 13, 18)
        val groups = listOf(
            media(1, at(2026, Calendar.DECEMBER, 13, 9)),
            media(2, at(2026, Calendar.DECEMBER, 12, 23)),
        ).groupedByDay(now)
        assertEquals(listOf("Today", "Yesterday"), groups.map { it.label })
    }

    @Test fun newestDayFirstAndItemsGroupedPerDay() {
        val now = at(2026, Calendar.DECEMBER, 13)
        val groups = listOf(
            media(1, at(2026, Calendar.DECEMBER, 1)),
            media(2, at(2026, Calendar.DECEMBER, 13, 8)),
            media(3, at(2026, Calendar.DECEMBER, 13, 20)),
        ).groupedByDay(now)
        assertEquals(2, groups.size)
        assertEquals("Today", groups[0].label)
        assertEquals(listOf(2L, 3L), groups[0].items.map { it.id })
    }

    @Test fun yesterdayAcrossDstChangeStillMatches() {
        // Last Sunday of March / first Sunday of November are DST days in many zones;
        // "yesterday" must be calendar-based, not "today minus 24h".
        val now = at(2026, Calendar.MARCH, 30, 12)
        val groups = listOf(media(1, at(2026, Calendar.MARCH, 29, 12))).groupedByDay(now)
        assertEquals("Yesterday", groups.single().label)
    }

    @Test fun olderYearIncludesYear() {
        val now = at(2026, Calendar.DECEMBER, 13)
        val label = listOf(media(1, at(2024, Calendar.JUNE, 5))).groupedByDay(now).single().label
        assertEquals(true, label.contains("2024"))
    }
}
