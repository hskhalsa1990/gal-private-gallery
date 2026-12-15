package com.gal.util

import kotlin.math.roundToInt

/** Sharpness and exposure as separate 0..100 scores, so cleanup can tell blurry from dark. */
object ImageScores {
    fun sharpness(luma: IntArray, width: Int, height: Int): Int =
        (PhotoQuality.laplacianVariance(luma, width, height) / (PhotoQuality.BLUR_VARIANCE * 4))
            .coerceIn(0.0, 1.0)
            .times(100)
            .roundToInt()

    fun exposure(luma: IntArray): Int {
        if (luma.isEmpty()) return 0
        val mean = luma.average()
        val score = when {
            mean < PhotoQuality.DARK_MEAN -> mean / PhotoQuality.DARK_MEAN
            mean > PhotoQuality.BRIGHT_MEAN -> (255 - mean) / (255 - PhotoQuality.BRIGHT_MEAN)
            else -> 1.0
        }
        return (score.coerceIn(0.0, 1.0) * 100).roundToInt()
    }
}
