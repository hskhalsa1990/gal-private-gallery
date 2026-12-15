package com.gal.util

/**
 * "Auto enhance": picks brightness / contrast / saturation from a luma histogram.
 * Classic auto-levels, computed entirely on-device with no network and no ML model.
 *
 * The editor's colour matrix is `out = contrast * in + brightness * 255`, so stretching the
 * 1st..99th percentile to 0..255 means contrast = 255 / range and brightness = -low * contrast / 255.
 */
object AutoEnhance {
    data class Adjust(val brightness: Float, val contrast: Float, val saturation: Float) {
        val isNoOp: Boolean get() = brightness == 0f && contrast == 1f && saturation == 1f
    }

    private const val CLIP = 0.01          // ignore the darkest / brightest 1% (specks, blown highlights)
    private const val MAX_CONTRAST = 1.6f  // never over-stretch flat images into noise
    private const val MAX_BRIGHTNESS = 0.3f
    private const val MIN_BRIGHTNESS = -0.5f // stretching a bright, flat image needs a deeper cut than a lift
    private const val TARGET_MEAN = 110f   // lift photos whose average tone is still dark after stretching
    private const val SATURATION_BOOST = 1.1f

    /** @param hist 256-bin luma histogram (index = 0..255, value = pixel count). */
    fun fromHistogram(hist: IntArray): Adjust {
        require(hist.size == 256) { "Expected a 256-bin histogram" }
        val total = hist.sum().toLong()
        if (total == 0L) return Adjust(0f, 1f, 1f)

        fun percentile(p: Double): Int {
            val target = total * p
            var acc = 0L
            for (i in 0..255) { acc += hist[i]; if (acc >= target) return i }
            return 255
        }
        val low = percentile(CLIP)
        val high = percentile(1.0 - CLIP)
        val range = (high - low).coerceAtLeast(1)

        // Already uses (nearly) the full tonal range: only add a touch of colour.
        if (range >= 240) return Adjust(0f, 1f, SATURATION_BOOST)

        val contrast = (255f / range).coerceIn(1f, MAX_CONTRAST)
        var brightness = -low * contrast / 255f

        var sum = 0L
        for (i in 0..255) sum += i.toLong() * hist[i]
        val mean = sum.toFloat() / total
        val stretchedMean = contrast * (mean - low)
        brightness += ((TARGET_MEAN - stretchedMean).coerceIn(0f, 40f)) / 255f

        return Adjust(brightness.coerceIn(MIN_BRIGHTNESS, MAX_BRIGHTNESS), contrast, SATURATION_BOOST)
    }
}
