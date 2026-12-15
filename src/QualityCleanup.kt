package com.gal.util

/**
 * Decides which photos count as "blurry or badly exposed" for cleanup. Scores are 0..100 from
 * [ImageStats]; a null score means the photo has not been indexed, so it is never flagged.
 */
object QualityCleanup {
    /** Sharpness below this is treated as blurry. */
    const val BLUR_MAX = 25

    /** Exposure below this is treated as too dark or too bright. */
    const val EXPOSURE_MIN = 40

    fun isLowQuality(sharpness: Int?, exposure: Int?): Boolean =
        (sharpness != null && sharpness < BLUR_MAX) || (exposure != null && exposure < EXPOSURE_MIN)
}
