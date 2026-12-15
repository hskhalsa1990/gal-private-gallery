package com.gal.util

import android.net.Uri
import com.gal.model.Media
import com.gal.model.MediaType
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

class StorageStatsTest {
    private val utc = TimeZone.getTimeZone("UTC")
    private val uri = mockk<Uri>(relaxed = true)

    private fun ms(y: Int) = Calendar.getInstance(utc).apply { clear(); set(y, 5, 1) }.timeInMillis

    private fun media(id: Long, size: Long, type: MediaType, year: Int, album: String = "Camera") = Media(
        id = id, uri = uri, type = type, mimeType = "image/jpeg",
        displayName = "$id", albumId = 1, albumName = album,
        dateAdded = Date(ms(year)), dateModified = Date(ms(year)), width = 1, height = 1,
        orientation = 0, sizeBytes = size,
    )

    @Test fun totalsTypesYearsAndLargestFiles() {
        val list = listOf(
            media(1, 500, MediaType.IMAGE, 2024),
            media(2, 2000, MediaType.VIDEO, 2025),
            media(3, 100, MediaType.IMAGE, 2025),
        )
        val r = StorageStats.build(list, utc, topN = 2)

        assertEquals(2600L, r.totalBytes)
        assertEquals(3, r.count)
        assertEquals(listOf("2025", "2024"), r.byYear.map { it.label })
        assertEquals(600L, r.byType.first { it.label == "Photos" }.bytes)
        assertEquals(2000L, r.byType.first { it.label == "Videos" }.bytes)
        assertEquals(listOf(2000L, 500L), r.largest.map { it.sizeBytes })
    }

    @Test fun albumsAreRankedBySize() {
        val list = listOf(
            media(1, 10, MediaType.IMAGE, 2025, album = "Small"),
            media(2, 900, MediaType.IMAGE, 2025, album = "Big"),
        )
        assertEquals(listOf("Big", "Small"), StorageStats.build(list, utc).byAlbum.map { it.label })
    }
}
