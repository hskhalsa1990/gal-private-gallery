package com.gal.util

import android.net.Uri
import com.gal.model.Media
import com.gal.model.MediaType
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

class SmartSearchTest {
    private val utc = TimeZone.getTimeZone("UTC")
    private val uri = mockk<Uri>(relaxed = true)

    private fun at(y: Int, m: Int, d: Int): Date =
        Calendar.getInstance(utc).apply { clear(); set(y, m, d, 12, 0, 0) }.time

    private fun media(
        name: String, album: String, date: Date,
        type: MediaType = MediaType.IMAGE, favourite: Boolean = false,
    ) = Media(
        id = name.hashCode().toLong(), uri = uri, type = type, mimeType = "image/jpeg",
        displayName = name, albumId = 1, albumName = album,
        dateAdded = date, dateModified = date, width = 1, height = 1,
        orientation = 0, sizeBytes = 1, isFavourite = favourite,
    )

    private val paris = media("paris_0412.jpg", "Camera", at(2023, 3, 12))           // April 2023, spring
    private val beach = media("beach.mp4", "Holidays", at(2024, 6, 4), MediaType.VIDEO, favourite = true) // July 2024, summer
    private val receipt = media("receipt.jpg", "Downloads", at(2025, 11, 20))       // Dec 2025, winter

    private fun hits(query: String) =
        listOf(paris, beach, receipt).filter { SmartSearch.matches(it, query, utc) }.map { it.displayName }

    @Test fun emptyQueryMatchesEverything() = assertEquals(3, hits("").size)

    @Test fun nameMatches() = assertEquals(listOf("paris_0412.jpg"), hits("paris"))

    @Test fun albumMatches() = assertEquals(listOf("beach.mp4"), hits("holidays"))

    @Test fun yearMatches() = assertEquals(listOf("receipt.jpg"), hits("2025"))

    @Test fun wordsAreAndedTogether() {
        assertEquals(listOf("paris_0412.jpg"), hits("paris 2023"))
        assertTrue(hits("paris 2024").isEmpty())
    }

    @Test fun monthMatchesEnglishNameOrAbbreviation() {
        assertEquals(listOf("paris_0412.jpg"), hits("april"))
        assertEquals(listOf("paris_0412.jpg"), hits("apr"))
    }

    @Test fun seasonMatchesTakenMonth() {
        assertEquals(listOf("beach.mp4"), hits("summer"))
        assertEquals(listOf("receipt.jpg"), hits("winter"))
    }

    @Test fun typeWords() {
        assertEquals(listOf("beach.mp4"), hits("video"))
        assertEquals(listOf("paris_0412.jpg", "receipt.jpg"), hits("photos"))
    }

    @Test fun favouriteWord() {
        assertEquals(listOf("beach.mp4"), hits("favourite"))
        assertFalse(SmartSearch.matches(paris, "favorite", utc))
    }
}
