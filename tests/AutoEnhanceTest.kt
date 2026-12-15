package com.gal.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoEnhanceTest {
    private fun hist(vararg ranges: Triple<Int, Int, Int>): IntArray {
        val h = IntArray(256)
        ranges.forEach { (from, to, count) -> for (i in from..to) h[i] += count }
        return h
    }

    @Test fun emptyHistogramIsNoOp() = assertTrue(AutoEnhance.fromHistogram(IntArray(256)).isNoOp)

    @Test fun fullRangeImageOnlyGetsSaturation() {
        val a = AutoEnhance.fromHistogram(hist(Triple(0, 255, 10)))
        assertEquals(1f, a.contrast, 0f)
        assertEquals(0f, a.brightness, 0f)
        assertTrue(a.saturation > 1f)
    }

    @Test fun flatMidGreyImageIsStretched() {
        // Everything between 100 and 160: low contrast, should be stretched (capped at 1.6x).
        val a = AutoEnhance.fromHistogram(hist(Triple(100, 160, 10)))
        assertEquals(1.6f, a.contrast, 0.001f)
        // out = c*in + b*255 must send the low end near black.
        val outLow = a.contrast * 100 + a.brightness * 255
        assertTrue("low end should be pulled toward black, was $outLow", outLow < 60f)
    }

    @Test fun resultsStayWithinSafeBounds() {
        val dark = AutoEnhance.fromHistogram(hist(Triple(0, 30, 10)))
        assertTrue(dark.contrast in 1f..1.6f)
        assertTrue(dark.brightness in -0.3f..0.3f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun wrongSizeIsRejected() { AutoEnhance.fromHistogram(IntArray(10)) }
}
