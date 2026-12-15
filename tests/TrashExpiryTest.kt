package com.gal.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Date

class TrashExpiryTest {
    private val now = Date(1_000_000_000_000L)
    private fun inHours(h: Long) = Date(now.time + h * 60 * 60 * 1000)

    @Test fun noExpiryGivesNull() = assertNull(daysUntilExpiry(null, now))

    @Test fun roundsUpPartialDays() {
        assertEquals(1, daysUntilExpiry(inHours(1), now))
        assertEquals(2, daysUntilExpiry(inHours(25), now))
        assertEquals(30, daysUntilExpiry(inHours(30 * 24), now))
    }

    @Test fun pastExpiryClampsToZero() = assertEquals(0, daysUntilExpiry(inHours(-5), now))
}
