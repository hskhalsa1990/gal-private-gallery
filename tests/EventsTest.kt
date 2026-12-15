package com.gal.util

import android.net.Uri
import com.gal.model.Media
import com.gal.model.MediaType
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date
import java.util.TimeZone

class EventsTest {
    private val uri = mockk<Uri>(relaxed = true)
    private val hour = 3_600_000L
    private val base = 1_750_000_000_000L

    private fun media(id: Long, ms: Long) = Media(
        id = id, uri = uri, type = MediaType.IMAGE, mimeType = "image/jpeg",
        displayName = "$id.jpg", albumId = 1, albumName = "Camera",
        dateAdded = Date(ms), dateModified = Date(ms), width = 1, height = 1,
        orientation = 0, sizeBytes = 1,
    )

    @Test fun shotsWithinSixHoursFormOneEvent() {
        val shots = (0 until 4).map { media(it.toLong(), base + it * hour) }
        val events = Events.build(shots, zone = TimeZone.getTimeZone("UTC"))
        assertEquals(1, events.size)
        assertEquals(4, events[0].count)
    }

    @Test fun longGapSplitsEvents() {
        val a = (0 until 3).map { media(it.toLong(), base + it * hour) }
        val b = (0 until 3).map { media(10L + it, base + 24 * hour + it * hour) }
        assertEquals(2, Events.build(a + b, zone = TimeZone.getTimeZone("UTC")).size)
    }

    @Test fun tooFewShotsIsNotAnEvent() {
        val shots = listOf(media(1, base), media(2, base + hour))
        assertTrue(Events.build(shots).isEmpty())
    }

    @Test fun customNameOverridesDefaultTitle() {
        val shots = (0 until 3).map { media(it.toLong(), base + it * hour) }
        val named = Events.build(shots, names = mapOf(base to "Wedding"), zone = TimeZone.getTimeZone("UTC"))
        assertEquals("Wedding", named[0].title)
    }
}
