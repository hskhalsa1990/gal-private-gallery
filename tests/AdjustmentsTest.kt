package com.gal.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdjustmentsTest {
    @Test fun zeroStrengthCurveIsIdentity() {
        val lut = Adjustments.sCurveLut(0f)
        for (x in 0..255) assertEquals(x, lut[x])
    }

    @Test fun unitGammaIsIdentity() {
        val lut = Adjustments.gammaLut(1f)
        for (x in 0..255) assertEquals(x, lut[x])
    }

    @Test fun gammaAboveOneBrightensMidtones() {
        assertTrue(Adjustments.gammaLut(2f)[128] > 128)
    }

    @Test fun positiveCurveStrengthAddsContrast() {
        // Darks get darker and lights lighter under an S-curve.
        val lut = Adjustments.sCurveLut(1f)
        assertTrue(lut[64] < 64)
        assertTrue(lut[192] > 192)
    }

    @Test fun vignetteLeavesCentreAloneAndDarkensCorners() {
        val centre = 0xFF804020.toInt()
        assertEquals(centre, Adjustments.vignette(centre, 2, 2, 5, 5, 1f))
        val corner = Adjustments.vignette(0xFFFFFFFF.toInt(), 0, 0, 5, 5, 1f)
        assertEquals(0, (corner shr 16) and 0xFF)
    }

    @Test fun hueShiftOfRedByOneTwentyIsGreen() {
        val green = Adjustments.shiftHue(0xFFFF0000.toInt(), 120f)
        val r = (green shr 16) and 0xFF
        val g = (green shr 8) and 0xFF
        val b = green and 0xFF
        assertTrue(g > 250 && r < 5 && b < 5)
    }

    @Test fun greyIsUnchangedByHueShift() {
        val grey = 0xFF808080.toInt()
        assertEquals(grey, Adjustments.shiftHue(grey, 77f))
    }

    @Test fun unsharpOfFlatImageIsUnchanged() {
        val flat = IntArray(9) { 0xFF102030.toInt() }
        assertTrue(Adjustments.unsharp(flat, 3, 3, 1f).all { it == 0xFF102030.toInt() })
    }

    @Test fun unsharpIncreasesContrastAtAnEdge() {
        // A dark pixel next to bright ones should get darker under sharpening.
        val px = IntArray(9) { 0xFFC8C8C8.toInt() }
        px[4] = 0xFF646464.toInt()
        val out = Adjustments.unsharp(px, 3, 3, 1f)
        assertTrue(((out[4] shr 16) and 0xFF) < 0x64)
    }
}
