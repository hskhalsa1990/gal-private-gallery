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

class MemoriesTest {
    private val utc = TimeZone.getTimeZone("UTC")
    private val uri = mockk<Uri>(relaxed = true)
    private val now = at(2026, Calendar.DECEMBER, 14)

    private fun at(y: Int, m: Int, d: Int, h: Int = 12): Long =
        Calendar.getInstance(utc).apply { clear(); set(y, m, d, h, 0, 0) }.timeInMillis

    private fun media(id: Long, ms: Long) = Media(
        id = id, uri = uri, type = MediaType.IMAGE, mimeType = "image/jpeg",
        displayName = "$id.jpg", albumId = 1, albumName = "Camera",
        dateAdded = Date(ms), dateModified = Date(ms), width = 1, height = 1,
        orientation = 0, sizeBytes = 1,
    )

    @Test fun oneCardPerEarlierYearNewestFirst() {
        val list = listOf(
            media(1, at(2025, Calendar.DECEMBER, 14)),
            media(2, at(2024, Calendar.DECEMBER, 14, 20)),
            media(3, at(2024, Calendar.DECEMBER, 14, 8)),
        )
        val cards = Memories.build(list, now, utc)
        assertEquals(listOf("1 year ago", "2 years ago"), cards.map { it.title })
        assertEquals(2, cards[1].count)
    }

    @Test fun ignoresOtherDaysAndThisYear() {
        val list = listOf(
            media(1, at(2026, Calendar.DECEMBER, 14)),
            media(2, at(2025, Calendar.DECEMBER, 13)),
            media(3, at(2025, Calendar.DECEMBER, 15)),
        )
        assertTrue(Memories.build(list, now, utc).isEmpty())
    }

    @Test fun cardWindowCoversExactlyThatDay() {
        val card = Memories.build(listOf(media(1, at(2025, Calendar.DECEMBER, 14, 9))), now, utc).single()
        assertEquals(at(2025, Calendar.DECEMBER, 14, 0), card.startMs)
        assertEquals(at(2025, Calendar.DECEMBER, 15, 0) - 1, card.endMs)
    }
}
