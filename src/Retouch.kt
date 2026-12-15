package com.gal.util

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Spot healing and clone stamping on packed ARGB pixels. Edges are feathered so a stamp blends
 * into its surroundings. Pure Kotlin, so the maths can be unit-tested without a device.
 */
object Retouch {

    /** 1 inside 70% of the radius, falling smoothly to 0 at the edge. */
    private fun feather(d: Float, r: Float): Float {
        val t = (d / r).coerceIn(0f, 1f)
        if (t <= 0.7f) return 1f
        val u = (t - 0.7f) / 0.3f
        return 1f - u * u * (3f - 2f * u)
    }

    private fun lerp(a: Int, b: Int, f: Float): Int = (a + (b - a) * f).roundToInt().coerceIn(0, 255)

    private fun blend(orig: Int, src: Int, f: Float): Int = (orig and 0xFF000000.toInt()) or
        (lerp((orig shr 16) and 0xFF, (src shr 16) and 0xFF, f) shl 16) or
        (lerp((orig shr 8) and 0xFF, (src shr 8) and 0xFF, f) shl 8) or
        lerp(orig and 0xFF, src and 0xFF, f)

    private fun shiftChannel(c: Int, delta: Float): Int = (c + delta).roundToInt().coerceIn(0, 255)

    /**
     * Copies the disk of radius [r] around the source point (sx, sy) onto the disk around (cx, cy).
     * Source pixels are read before any writes, so overlapping source and destination are safe.
     * Returns false if no source pixel is inside the image.
     */
    private fun stamp(
        px: IntArray, w: Int, h: Int,
        cx: Float, cy: Float, r: Float,
        sx: Float, sy: Float,
        correction: FloatArray?,
    ): Boolean {
        val reach = ceil(r).toInt()
        val dim = 2 * reach + 1
        val patch = IntArray(dim * dim)
        val valid = BooleanArray(dim * dim)
        for (j in -reach..reach) {
            for (i in -reach..reach) {
                val spx = (sx + i).roundToInt()
                val spy = (sy + j).roundToInt()
                if (spx in 0 until w && spy in 0 until h) {
                    val k = (j + reach) * dim + (i + reach)
                    patch[k] = px[spy * w + spx]
                    valid[k] = true
                }
            }
        }
        val icx = cx.roundToInt()
        val icy = cy.roundToInt()
        var changed = false
        for (j in -reach..reach) {
            for (i in -reach..reach) {
                val x = icx + i
                val y = icy + j
                if (x !in 0 until w || y !in 0 until h) continue
                val d = hypot(i.toFloat(), j.toFloat())
                if (d > r) continue
                val k = (j + reach) * dim + (i + reach)
                if (!valid[k]) continue
                var s = patch[k]
                if (correction != null) {
                    s = (s and 0xFF000000.toInt()) or
                        (shiftChannel((s shr 16) and 0xFF, correction[0]) shl 16) or
                        (shiftChannel((s shr 8) and 0xFF, correction[1]) shl 8) or
                        shiftChannel(s and 0xFF, correction[2])
                }
                val idx = y * w + x
                px[idx] = blend(px[idx], s, feather(d, r))
                changed = true
            }
        }
        return changed
    }

    /** Clone stamp: copies from (sx, sy) to (cx, cy) with a feathered edge. */
    fun clone(px: IntArray, w: Int, h: Int, cx: Float, cy: Float, sx: Float, sy: Float, radius: Float): Boolean {
        if (radius <= 0f) return false
        return stamp(px, w, h, cx, cy, radius, sx, sy, null)
    }

    /**
     * Spot heal: searches eight spots around the blemish for the texture whose colour is closest to
     * the surrounding ring, copies it in, and shifts its colour to match that ring.
     */
    fun heal(px: IntArray, w: Int, h: Int, cx: Float, cy: Float, radius: Float): Boolean {
        if (radius <= 0f) return false
        val ring = meanRgb(px, w, h, cx, cy, radius * 1.2f, radius * 2f) ?: return false
        var best: Pair<Float, Float>? = null
        var bestMean: FloatArray? = null
        var bestScore = Float.MAX_VALUE
        for (k in 0 until 8) {
            val angle = k * (Math.PI / 4).toFloat()
            val dist = radius * 2.5f
            val sx = cx + cos(angle) * dist
            val sy = sin(angle) * dist + cy
            // The whole source disk must sit inside the image.
            if (sx - radius < 0f || sy - radius < 0f || sx + radius >= w || sy + radius >= h) continue
            val mean = meanRgb(px, w, h, sx, sy, 0f, radius) ?: continue
            val score = abs(mean[0] - ring[0]) + abs(mean[1] - ring[1]) + abs(mean[2] - ring[2])
            if (score < bestScore) {
                bestScore = score
                best = sx to sy
                bestMean = mean
            }
        }
        val source = best ?: return false
        val mean = bestMean ?: return false
        val correction = floatArrayOf(ring[0] - mean[0], ring[1] - mean[1], ring[2] - mean[2])
        return stamp(px, w, h, cx, cy, radius, source.first, source.second, correction)
    }

    /** Mean R, G, B of pixels whose distance from (cx, cy) lies in [rIn, rOut]. Null if none. */
    private fun meanRgb(px: IntArray, w: Int, h: Int, cx: Float, cy: Float, rIn: Float, rOut: Float): FloatArray? {
        val reach = ceil(rOut).toInt()
        var n = 0
        var r = 0f
        var g = 0f
        var b = 0f
        val x0 = max(0, cx.toInt() - reach)
        val x1 = min(w - 1, cx.toInt() + reach)
        val y0 = max(0, cy.toInt() - reach)
        val y1 = min(h - 1, cy.toInt() + reach)
        for (y in y0..y1) {
            for (x in x0..x1) {
                val d = hypot(x - cx, y - cy)
                if (d < rIn || d > rOut) continue
                val c = px[y * w + x]
                r += (c shr 16) and 0xFF
                g += (c shr 8) and 0xFF
                b += c and 0xFF
                n++
            }
        }
        return if (n == 0) null else floatArrayOf(r / n, g / n, b / n)
    }
}
