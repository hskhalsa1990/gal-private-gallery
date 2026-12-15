package com.gal.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PassportMathTest {
    @Test fun thirtyFiveMillimetresIsAbout413PixelsAt300Dpi() {
        assertEquals(413, PassportMath.pixels(35f))
        assertEquals(531, PassportMath.pixels(45f))
    }

    @Test fun cropStaysInsideTheImageAndKeepsAspect() {
        for (zoom in listOf(1f, 2f, 4f)) for (cx in listOf(0f, 0.5f, 1f)) for (cy in listOf(0f, 0.5f, 1f)) {
            val r = PassportMath.cropRect(3000, 2000, 35f / 45f, zoom, cx, cy)
            assertTrue(r.left >= 0 && r.top >= 0 && r.right <= 3000 && r.bottom <= 2000)
            assertEquals(35f / 45f, r.width.toFloat() / r.height, 0.02f)
        }
    }

    @Test fun zoomTwiceHalvesTheCrop() {
        val one = PassportMath.cropRect(3000, 2000, 1f, 1f, 0.5f, 0.5f)
        val two = PassportMath.cropRect(3000, 2000, 1f, 2f, 0.5f, 0.5f)
        assertEquals((one.height / 2).toDouble(), two.height.toDouble(), 2.0)
    }

    @Test fun fourBySixSheetFitsEightPassportPhotos() {
        val (cols, rows) = PassportMath.sheetGrid(413, 531)
        assertEquals(4, cols)
        assertEquals(2, rows)
        assertTrue(PassportMath.SHEET_GAP + cols * (413 + PassportMath.SHEET_GAP) <= PassportMath.SHEET_W)
        assertTrue(PassportMath.SHEET_GAP + rows * (531 + PassportMath.SHEET_GAP) <= PassportMath.SHEET_H)
    }
}
