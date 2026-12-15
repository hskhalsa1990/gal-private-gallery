package com.gal.util

import android.net.Uri
import com.gal.model.Media
import com.gal.model.MediaType
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

class SmartAlbumsTest {
    private val utc = TimeZone.getTimeZone("UTC")
    private val uri = mockk<Uri>(relaxed = true)

    private fun at(y: Int, m: Int, d: Int, h: Int = 12): Long =
        Calendar.getInstance(utc).apply { clear(); set(y, m, d, h, 0, 0) }.timeInMillis

    private fun media(id: Long, ms: Long) = Media(
        id = id, uri = uri, type = MediaType.IMAGE, mimeType = "image/jpeg",
        displayName = "$id.jpg", albumId = 1, albumName = "Camera",
        dateAdded = Date(ms), dateModified = Date(ms), width = 1, height = 1,
        orientation = 0, sizeBytes = 1,
    )

    @Test fun emptyLibraryGivesNoAlbums() {
        assertTrue(SmartAlbums.build(emptyList(), utc).isEmpty())
    }

    @Test fun burstOfShotsAcrossAFewDaysBecomesATrip() {
        // 10 shots over June 1..4, never more than an hour apart within a day.
        val shots = (0 until 10).map { i -> media(i.toLong(), at(2025, 5, 1 + i / 3, 9 + i % 3)) }
        val trip = SmartAlbums.build(shots, utc).single { it.title.startsWith("Trip") }
        assertEquals(10, trip.count)
        assertEquals(at(2025, 5, 1, 9), trip.startMs)
    }

    @Test fun dailyPhotoHabitIsNotATrip() {
        // One shot a day for 40 days: continuous, but far longer than a trip.
        val shots = (0 until 40).map { i -> media(i.toLong(), at(2025, 5, 1 + i)) }
        assertTrue(SmartAlbums.build(shots, utc).none { it.title.startsWith("Trip") })
    }

    @Test fun tooFewShotsIsNotATrip() {
        val shots = (0 until 5).map { i -> media(i.toLong(), at(2025, 5, 1 + i / 2)) }
        assertTrue(SmartAlbums.build(shots, utc).none { it.title.startsWith("Trip") })
    }

    @Test fun yearsAreListedNewestFirstAndWindowsCoverTheirItems() {
        val shots = listOf(
            media(1, at(2024, 11, 31)),
            media(2, at(2025, 0, 1)),
            media(3, at(2025, 5, 1)),
        )
        val years = SmartAlbums.build(shots, utc)
        assertEquals(listOf("2025", "2024"), years.map { it.title })
        val y2025 = years[0]
        assertEquals(2, y2025.count)
        assertTrue(at(2025, 0, 1) >= y2025.startMs && at(2025, 5, 1) <= y2025.endMs)
        assertTrue(at(2024, 11, 31) < y2025.startMs)
    }
}
