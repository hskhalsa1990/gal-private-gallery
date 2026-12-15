package com.gal.util

import kotlin.math.roundToInt

/** An ID photo size in millimetres. Check the current official requirements before printing. */
data class IdPreset(val label: String, val widthMm: Float, val heightMm: Float) {
    val aspect: Float get() = widthMm / heightMm
}

/** A pixel rectangle, half-open on the right and bottom edges. */
data class CropBox(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top
}

object PassportMath {
    /** Starter sizes only; these are editable in code and must be checked against official rules. */
    val PRESETS = listOf(
        IdPreset("Passport · 35×45 mm", 35f, 45f),
        IdPreset("PAN · 25×35 mm", 25f, 35f),
        IdPreset("Square · 50×50 mm", 50f, 50f),
    )

    const val DPI = 300
    const val SHEET_W = 1800 // 6 in at 300 DPI
    const val SHEET_H = 1200 // 4 in at 300 DPI
    const val SHEET_GAP = 24

    fun pixels(mm: Float): Int = (mm / 25.4f * DPI).roundToInt()

    /**
     * Largest crop with [aspect] (width / height) that fits the image, divided by [zoom] (>= 1), with its
     * centre at (cx, cy) in 0..1 and kept inside the image.
     */
    fun cropRect(imgW: Int, imgH: Int, aspect: Float, zoom: Float, cx: Float, cy: Float): CropBox {
        val z = zoom.coerceAtLeast(1f)
        val baseW: Float
        val baseH: Float
        if (imgW.toFloat() / imgH > aspect) {
            baseH = imgH.toFloat()
            baseW = baseH * aspect
        } else {
            baseW = imgW.toFloat()
            baseH = baseW / aspect
        }
        val w = baseW / z
        val h = baseH / z
        val left = (cx.coerceIn(0f, 1f) * imgW - w / 2f).coerceIn(0f, imgW - w)
        val top = (cy.coerceIn(0f, 1f) * imgH - h / 2f).coerceIn(0f, imgH - h)
        return CropBox(left.roundToInt(), top.roundToInt(), (left + w).roundToInt(), (top + h).roundToInt())
    }

    /** How many photos of size photoW x photoH fit a sheet with [gap] between them and around the edges. */
    fun sheetGrid(photoW: Int, photoH: Int, sheetW: Int = SHEET_W, sheetH: Int = SHEET_H, gap: Int = SHEET_GAP): Pair<Int, Int> =
        ((sheetW - gap) / (photoW + gap)).coerceAtLeast(0) to ((sheetH - gap) / (photoH + gap)).coerceAtLeast(0)
}
