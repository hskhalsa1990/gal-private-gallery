package com.gal.util

import android.net.Uri
import com.gal.model.Media
import com.gal.model.MediaType
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

class RenamePatternTest {
    private val utc = TimeZone.getTimeZone("UTC")
    private val uri = mockk<Uri>(relaxed = true)

    private fun media(name: String, album: String = "Camera") = Media(
        id = 1, uri = uri, type = MediaType.IMAGE, mimeType = "image/jpeg",
        displayName = name, albumId = 1, albumName = album,
        dateAdded = Date(0),
        dateModified = Date(0), width = 1, height = 1, orientation = 0, sizeBytes = 1,
        dateTaken = Calendar.getInstance(utc).apply { clear(); set(2025, Calendar.JUNE, 1, 14, 3, 9) }.time,
    )

    @Test fun patternNeedsCounter() {
        assertNull(RenamePattern.validate("Trip-{n}"))
        assertNotNull(RenamePattern.validate("Trip"))
        assertNotNull(RenamePattern.validate("   "))
    }

    @Test fun dateAndPaddedCounter() {
        assertEquals(
            "Trip-20250601_140309-03.jpg",
            RenamePattern.render("Trip-{date}-{n}", media("IMG_1.jpg"), index = 3, total = 12, zone = utc),
        )
    }

    @Test fun extensionIsKeptWhenPatternOmitsIt() {
        assertEquals("Photo-1.HEIC", RenamePattern.render("Photo-{n}", media("IMG_9.HEIC"), 1, 5, utc))
    }

    @Test fun nameAlbumAndExtTokens() {
        assertEquals(
            "IMG_9-Camera.HEIC",
            RenamePattern.render("{name}-{album}.{ext}", media("IMG_9.HEIC", "Camera"), 1, 1, utc),
        )
    }
}
