package com.gal.util

import kotlin.math.roundToInt

/**
 * Per-pixel and neighbourhood adjustments for the editor. Pure Kotlin on packed ARGB ints, so the
 * maths can be unit-tested without an Android device.
 */
object Adjustments {

    fun pack(a: Int, r: Int, g: Int, b: Int): Int = (a shl 24) or (r shl 16) or (g shl 8) or b

    private fun clamp255(v: Float): Int = v.roundToInt().coerceIn(0, 255)

    /** Parametric S-curve. strength 0 is identity; positive adds contrast, negative flattens. Range -1..1. */
    fun sCurveLut(strength: Float): IntArray = IntArray(256) { x ->
        val t = x / 255f
        val smooth = t * t * (3 - 2 * t)
        clamp255(255f * (t + strength * (smooth - t)))
    }

    /**
     * Lookup table from control points (x, y in 0..1), joined by straight segments. Points are
     * sorted by x, and the ends extend flat. Fewer than two points gives identity.
     */
    fun curveLut(points: List<Pair<Float, Float>>): IntArray {
        val pts = points.sortedBy { it.first }
        if (pts.size < 2) return IntArray(256) { it }
        return IntArray(256) { i ->
            clamp255(curveValue(pts, i / 255f) * 255f)
        }
    }

    private fun curveValue(pts: List<Pair<Float, Float>>, x: Float): Float {
        if (x <= pts.first().first) return pts.first().second
        if (x >= pts.last().first) return pts.last().second
        for (k in 0 until pts.size - 1) {
            val a = pts[k]
            val b = pts[k + 1]
            if (x >= a.first && x <= b.first) {
                val span = b.first - a.first
                if (span <= 0f) return b.second
                return a.second + (x - a.first) / span * (b.second - a.second)
            }
        }
        return x
    }

    /** Gamma correction. gamma above 1 brightens midtones; 1 is identity. */
    fun gammaLut(gamma: Float): IntArray = IntArray(256) { x ->
        clamp255(255f * Math.pow(x / 255.0, 1.0 / gamma).toFloat())
    }

    /** Applies a 256-entry lookup table to each of R, G and B; alpha is kept. */
    fun mapRgb(argb: Int, lut: IntArray): Int = pack(
        argb ushr 24,
        lut[(argb shr 16) and 0xFF],
        lut[(argb shr 8) and 0xFF],
        lut[argb and 0xFF],
    )

    /** Rotates the hue by [degrees] while keeping saturation and value. */
    fun shiftHue(argb: Int, degrees: Float): Int {
        if (degrees == 0f) return argb
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        val (h, s, v) = rgbToHsv(r, g, b)
        val h2 = ((h + degrees) % 360f + 360f) % 360f
        val (r2, g2, b2) = hsvToRgb(h2, s, v)
        return pack(argb ushr 24, clamp255(r2 * 255f), clamp255(g2 * 255f), clamp255(b2 * 255f))
    }

    /** Darkens towards the corners. strength 0 is identity, 1 turns the corners black. */
    fun vignette(argb: Int, x: Int, y: Int, w: Int, h: Int, strength: Float): Int {
        if (strength <= 0f) return argb
        val dx = (x - (w - 1) / 2f) / ((w - 1) / 2f).coerceAtLeast(0.5f)
        val dy = (y - (h - 1) / 2f) / ((h - 1) / 2f).coerceAtLeast(0.5f)
        val r2 = (dx * dx + dy * dy) / 2f
        val gain = (1f - strength * r2).coerceIn(0f, 1f)
        return pack(
            argb ushr 24,
            clamp255(((argb shr 16) and 0xFF) * gain),
            clamp255(((argb shr 8) and 0xFF) * gain),
            clamp255((argb and 0xFF) * gain),
        )
    }

    /**
     * Unsharp mask: adds back the difference from a 3x3 box blur. amount 0 is identity; about
     * 0.5 to 1.0 is a typical sharpen. Edge pixels reuse the nearest in-image neighbour.
     */
    fun unsharp(px: IntArray, w: Int, h: Int, amount: Float): IntArray {
        if (amount <= 0f || w < 1 || h < 1) return px.copyOf()
        val out = IntArray(px.size)
        for (y in 0 until h) {
            for (x in 0 until w) {
                var sr = 0
                var sg = 0
                var sb = 0
                for (ky in -1..1) {
                    val ny = (y + ky).coerceIn(0, h - 1)
                    for (kx in -1..1) {
                        val nx = (x + kx).coerceIn(0, w - 1)
                        val c = px[ny * w + nx]
                        sr += (c shr 16) and 0xFF
                        sg += (c shr 8) and 0xFF
                        sb += c and 0xFF
                    }
                }
                val orig = px[y * w + x]
                val br = sr / 9f
                val bg = sg / 9f
                val bb = sb / 9f
                val or = (orig shr 16) and 0xFF
                val og = (orig shr 8) and 0xFF
                val ob = orig and 0xFF
                out[y * w + x] = pack(
                    orig ushr 24,
                    clamp255(or + amount * (or - br)),
                    clamp255(og + amount * (og - bg)),
                    clamp255(ob + amount * (ob - bb)),
                )
            }
        }
        return out
    }

    private fun rgbToHsv(r: Float, g: Float, b: Float): Triple<Float, Float, Float> {
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val d = max - min
        val h = when {
            d == 0f -> 0f
            max == r -> 60f * (((g - b) / d) % 6f)
            max == g -> 60f * ((b - r) / d + 2f)
            else -> 60f * ((r - g) / d + 4f)
        }
        val s = if (max == 0f) 0f else d / max
        return Triple((h + 360f) % 360f, s, max)
    }

    private fun hsvToRgb(h: Float, s: Float, v: Float): Triple<Float, Float, Float> {
        val c = v * s
        val x = c * (1f - kotlin.math.abs((h / 60f) % 2f - 1f))
        val m = v - c
        val (r, g, b) = when ((h / 60f).toInt() % 6) {
            0 -> Triple(c, x, 0f)
            1 -> Triple(x, c, 0f)
            2 -> Triple(0f, c, x)
            3 -> Triple(0f, x, c)
            4 -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return Triple(r + m, g + m, b + m)
    }
}
