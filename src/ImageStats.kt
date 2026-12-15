package com.gal.util

import kotlin.math.roundToInt

/** Per-photo numbers computed from a small luma thumbnail: an overall quality score and a perceptual hash. */
object ImageStats {

    /** 0..100. Exposure counts for 40%, sharpness for 60%. Heuristic; tune on real photos. */
    fun quality(luma: IntArray, width: Int, height: Int): Int {
        if (luma.isEmpty()) return 0
        val mean = luma.average()
        val exposure = when {
            mean < PhotoQuality.DARK_MEAN -> mean / PhotoQuality.DARK_MEAN
            mean > PhotoQuality.BRIGHT_MEAN -> (255 - mean) / (255 - PhotoQuality.BRIGHT_MEAN)
            else -> 1.0
        }.coerceIn(0.0, 1.0)
        val sharpness = (PhotoQuality.laplacianVariance(luma, width, height) /
            (PhotoQuality.BLUR_VARIANCE * 4)).coerceIn(0.0, 1.0)
        return ((exposure * 0.4 + sharpness * 0.6) * 100).roundToInt()
    }

    /**
     * 64-bit difference hash: 8 rows x 8 comparisons of neighbouring samples. Two photos that
     * look alike differ in only a few bits, even after resizing or a brightness shift.
     */
    fun dHash(luma: IntArray, width: Int, height: Int): Long {
        if (width < 2 || height < 2 || luma.size < width * height) return 0L
        var bits = 0L
        for (r in 0 until 8) {
            val y = r * (height - 1) / 7
            for (c in 0 until 8) {
                val x0 = c * (width - 1) / 8
                val x1 = (c + 1) * (width - 1) / 8
                if (luma[y * width + x0] > luma[y * width + x1]) bits = bits or (1L shl (r * 8 + c))
            }
        }
        return bits
    }
}
