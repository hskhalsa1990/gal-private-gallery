package com.gal.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageStatsTest {
    private fun checker(w: Int) = IntArray(w * w) { i -> if ((i % w + i / w) % 2 == 0) 0 else 255 }
    private fun gradient(w: Int) = IntArray(w * w) { i -> (i % w) * 8 + (i / w) * 3 }

    @Test fun sharpMidtonePhotoScoresHigherThanFlatOne() {
        val sharp = ImageStats.quality(checker(16), 16, 16)
        val flat = ImageStats.quality(IntArray(256) { 128 }, 16, 16)
        assertTrue("sharp=$sharp flat=$flat", sharp > flat)
    }

    @Test fun qualityStaysWithinRange() {
        val q = ImageStats.quality(checker(16), 16, 16)
        assertTrue(q in 0..100)
    }

    @Test fun hashIsUnchangedByUniformBrightnessShift() {
        val base = ImageStats.dHash(gradient(16), 16, 16)
        val brighter = ImageStats.dHash(IntArray(256) { gradient(16)[it] + 10 }, 16, 16)
        assertEquals(0, java.lang.Long.bitCount(base xor brighter))
    }

    @Test fun differentImagesHashDifferently() {
        val a = ImageStats.dHash(gradient(16), 16, 16)
        val b = ImageStats.dHash(checker(16), 16, 16)
        assertTrue(java.lang.Long.bitCount(a xor b) > 0)
    }
}
