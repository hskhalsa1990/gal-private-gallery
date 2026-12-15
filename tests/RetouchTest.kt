package com.gal.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RetouchTest {
    private val black = 0xFF000000.toInt()
    private val white = 0xFFFFFFFF.toInt()

    @Test fun cloneCopiesTheSourcePixelIntoTheCentre() {
        val w = 20
        val h = 20
        val px = IntArray(w * h) { black }
        px[10 * w + 15] = white
        assertTrue(Retouch.clone(px, w, h, cx = 5f, cy = 10f, sx = 15f, sy = 10f, radius = 2f))
        assertEquals(white, px[10 * w + 5])
    }

    @Test fun cloneOutsideTheImageChangesNothing() {
        val w = 10
        val h = 10
        val px = IntArray(w * h) { black }
        assertFalse(Retouch.clone(px, w, h, cx = 5f, cy = 5f, sx = -100f, sy = -100f, radius = 2f))
        assertTrue(px.all { it == black })
    }

    @Test fun healPullsABrightBlemishTowardsSurroundingColour() {
        val w = 40
        val h = 40
        val grey = 0xFF646464.toInt() // 100 per channel
        val px = IntArray(w * h) { grey }
        px[20 * w + 20] = white
        assertTrue(Retouch.heal(px, w, h, cx = 20f, cy = 20f, radius = 3f))
        val healed = (px[20 * w + 20] shr 16) and 0xFF
        assertTrue("healed=$healed", healed < 150)
    }

    @Test fun healFailsWhenNoSourceFitsInTheImage() {
        val px = IntArray(5 * 5) { black }
        assertFalse(Retouch.heal(px, 5, 5, cx = 2f, cy = 2f, radius = 3f))
    }
}
