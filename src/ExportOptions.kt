package com.gal.util

import kotlin.math.max
import kotlin.math.roundToInt

/** Longest-side limits for exported copies. ORIGINAL keeps the full size. */
enum class ExportSize(val label: String, val maxSide: Int?) {
    ORIGINAL("Original size", null),
    LARGE("Large · 2048 px", 2048),
    MEDIUM("Medium · 1280 px", 1280),
    SMALL("Small · 720 px", 720),
}

/** JPEG quality for exported copies. */
enum class ExportQuality(val label: String, val percent: Int) {
    HIGH("High · 95%", 95),
    STANDARD("Standard · 85%", 85),
    SMALLEST("Smallest · 70%", 70),
}

object ExportMath {
    /** Fits (w, h) inside [maxSide] on the longest edge, keeping the aspect ratio. Never upscales. */
    fun scaledSize(w: Int, h: Int, maxSide: Int?): Pair<Int, Int> {
        if (maxSide == null || max(w, h) <= maxSide) return w to h
        val s = maxSide.toDouble() / max(w, h)
        return (w * s).roundToInt().coerceAtLeast(1) to (h * s).roundToInt().coerceAtLeast(1)
    }
}
