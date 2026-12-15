package com.gal.util

/**
 * Flags photos that are likely too dark, overexposed, or blurry. Works on a small luma
 * thumbnail, fully on-device. Thresholds are heuristics: tune them on real photos.
 * Known trade-off: a plain, uniform image (clear sky, a white wall) has no edges, so it can
 * be flagged as blurry even when it is sharp.
 */
object PhotoQuality {
    enum class Issue(val label: String) {
        TOO_DARK("Too dark"),
        OVEREXPOSED("Overexposed"),
        BLURRY("Blurry"),
    }

    const val DARK_MEAN = 50.0
    const val BRIGHT_MEAN = 205.0
    /** Variance of the Laplacian on a ~256px thumbnail; below this the image lacks sharp edges. */
    const val BLUR_VARIANCE = 25.0

    fun luma(argb: IntArray): IntArray = IntArray(argb.size) { i ->
        val c = argb[i]
        val r = (c shr 16) and 0xFF
        val g = (c shr 8) and 0xFF
        val b = c and 0xFF
        (0.299 * r + 0.587 * g + 0.114 * b).toInt().coerceIn(0, 255)
    }

    fun issues(luma: IntArray, width: Int, height: Int): List<Issue> {
        if (luma.isEmpty()) return emptyList()
        val mean = luma.sumOf { it.toLong() }.toDouble() / luma.size
        return buildList {
            if (mean < DARK_MEAN) add(Issue.TOO_DARK)
            if (mean > BRIGHT_MEAN) add(Issue.OVEREXPOSED)
            if (laplacianVariance(luma, width, height) < BLUR_VARIANCE) add(Issue.BLURRY)
        }
    }

    /** Variance of the 4-neighbour Laplacian over the image interior. Higher means sharper. */
    fun laplacianVariance(luma: IntArray, width: Int, height: Int): Double {
        if (width < 3 || height < 3 || luma.size < width * height) return 0.0
        var n = 0
        var sum = 0.0
        var sumSq = 0.0
        for (y in 1 until height - 1) {
            for (x in 1 until width - 1) {
                val i = y * width + x
                val lap = 4.0 * luma[i] - luma[i - 1] - luma[i + 1] - luma[i - width] - luma[i + width]
                sum += lap
                sumSq += lap * lap
                n++
            }
        }
        val mean = sum / n
        return sumSq / n - mean * mean
    }
}
