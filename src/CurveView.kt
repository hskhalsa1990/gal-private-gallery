package com.gal.ui.screens.editor

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PointF
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot

/**
 * Draggable tone curve. Points are kept in 0..1 on both axes. The first and last points stay at
 * the left and right edges; the middle points can move freely. Tap an empty area to add a point.
 */
class CurveView(context: Context) : View(context) {

    private val points = mutableListOf(PointF(0f, 0f), PointF(1f, 1f))
    private var dragging: PointF? = null
    private val pad = 48f
    private val maxPoints = 12
    private val grid = Paint().apply { color = 0x33FFFFFF; strokeWidth = 1f }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; strokeWidth = 4f }
    private val identity = Paint().apply { color = 0x55FFFFFF; strokeWidth = 2f }
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 180, 0) }
    var onChange: ((List<Pair<Float, Float>>) -> Unit)? = null

    fun setPoints(list: List<Pair<Float, Float>>) {
        points.clear()
        points += list.map { PointF(it.first.coerceIn(0f, 1f), it.second.coerceIn(0f, 1f)) }
        if (points.size < 2) {
            points.clear()
            points += listOf(PointF(0f, 0f), PointF(1f, 1f))
        }
        points.sortBy { it.x }
        invalidate()
    }

    /** Current points sorted by x, as (x, y) pairs in 0..1. */
    fun current(): List<Pair<Float, Float>> = points.sortedBy { it.x }.map { it.x to it.y }

    private fun toView(p: PointF) = PointF(
        pad + p.x * (width - 2 * pad),
        height - pad - p.y * (height - 2 * pad),
    )

    private fun toNorm(x: Float, y: Float) = PointF(
        ((x - pad) / (width - 2 * pad)).coerceIn(0f, 1f),
        ((height - pad - y) / (height - 2 * pad)).coerceIn(0f, 1f),
    )

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width == 0 || height == 0) return
        val left = pad
        val right = width - pad
        val top = pad
        val bottom = height - pad
        for (i in 1..3) {
            val gx = left + (right - left) * i / 4f
            val gy = top + (bottom - top) * i / 4f
            canvas.drawLine(gx, top, gx, bottom, grid)
            canvas.drawLine(left, gy, right, gy, grid)
        }
        canvas.drawLine(toView(PointF(0f, 0f)).x, toView(PointF(0f, 0f)).y,
            toView(PointF(1f, 1f)).x, toView(PointF(1f, 1f)).y, identity)
        val sorted = points.sortedBy { it.x }
        for (k in 0 until sorted.size - 1) {
            val a = toView(sorted[k])
            val b = toView(sorted[k + 1])
            canvas.drawLine(a.x, a.y, b.x, b.y, line)
        }
        for (p in sorted) {
            val v = toView(p)
            canvas.drawCircle(v.x, v.y, 14f, dot)
        }
    }

    /** -1 when dragging the left edge point, 1 for the right edge, 0 for a free point. */
    private var dragEdge = 0

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val nearest = points.minByOrNull { p ->
                    val v = toView(p)
                    hypot(v.x - event.x, v.y - event.y)
                }
                val hit = nearest?.takeIf {
                    val v = toView(it)
                    hypot(v.x - event.x, v.y - event.y) < 60f
                }
                if (hit != null) {
                    dragging = hit
                    dragEdge = when {
                        hit === points.minByOrNull { it.x } -> -1
                        hit === points.maxByOrNull { it.x } -> 1
                        else -> 0
                    }
                } else if (points.size < maxPoints) {
                    val n = toNorm(event.x, event.y)
                    dragging = PointF(n.x, n.y).also { points += it }
                    dragEdge = 0
                }
                invalidate()
            }
            MotionEvent.ACTION_MOVE -> {
                val d = dragging ?: return true
                val n = toNorm(event.x, event.y)
                d.x = when (dragEdge) {
                    -1 -> 0f
                    1 -> 1f
                    else -> n.x
                }
                d.y = n.y
                invalidate()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                dragging = null
                dragEdge = 0
                onChange?.invoke(current())
                invalidate()
            }
        }
        return true
    }
}
