package com.gal.util

/** A pixel rectangle, half-open on the right and bottom edges. Kept free of android.graphics so it can be unit-tested. */
data class Box(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top
    fun overlaps(o: Box): Boolean = left < o.right && o.left < right && top < o.bottom && o.top < bottom
}

/** Fixed layouts for 2 to 4 photos on a square canvas, with a gap between cells. */
object CollageLayout {
    const val MIN_ITEMS = 2
    const val MAX_ITEMS = 4

    fun boxes(count: Int, width: Int, height: Int, gap: Int = 8): List<Box> {
        val midX = width / 2
        val midY = height / 2
        val g = gap / 2
        return when (count) {
            2 -> listOf(
                Box(0, 0, midX - g, height),
                Box(midX + g, 0, width, height),
            )
            3 -> listOf(
                Box(0, 0, midX - g, height),
                Box(midX + g, 0, width, midY - g),
                Box(midX + g, midY + g, width, height),
            )
            4 -> listOf(
                Box(0, 0, midX - g, midY - g),
                Box(midX + g, 0, width, midY - g),
                Box(0, midY + g, midX - g, height),
                Box(midX + g, midY + g, width, height),
            )
            else -> emptyList()
        }
    }
}
