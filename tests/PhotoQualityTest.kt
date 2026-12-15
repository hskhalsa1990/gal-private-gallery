package com.gal.util

import com.gal.util.PhotoQuality.Issue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoQualityTest {
    private fun checker(w: Int) = IntArray(w * w) { i -> if ((i % w + i / w) % 2 == 0) 0 else 255 }

    @Test fun uniformImageHasZeroSharpness() {
        assertEquals(0.0, PhotoQuality.laplacianVariance(IntArray(64) { 128 }, 8, 8), 1e-9)
    }

    @Test fun hardEdgesAreSharp() {
        assertTrue(PhotoQuality.laplacianVariance(checker(8), 8, 8) > PhotoQuality.BLUR_VARIANCE)
    }

    @Test fun darkImageIsFlagged() {
        assertTrue(Issue.TOO_DARK in PhotoQuality.issues(IntArray(64) { 20 }, 8, 8))
    }

    @Test fun brightImageIsFlagged() {
        assertTrue(Issue.OVEREXPOSED in PhotoQuality.issues(IntArray(64) { 250 }, 8, 8))
    }

    @Test fun sharpMidtoneImageHasNoIssues() {
        assertTrue(PhotoQuality.issues(checker(8), 8, 8).isEmpty())
    }

    @Test fun lumaOfWhiteIsMaximal() {
        assertEquals(255, PhotoQuality.luma(intArrayOf(0xFFFFFFFF.toInt()))[0])
    }
}
