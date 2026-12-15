package com.gal.util

import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.floor

/**
 * Groups geotagged photos into ~2 km cells and labels each cell by its centre coordinates.
 * No reverse geocoding: the app stays offline, so places are named by coordinates.
 */
object Places {
    data class Geo(val id: Long, val lat: Double, val lon: Double)
    data class Cluster(val label: String, val lat: Double, val lon: Double, val ids: List<Long>)

    const val CELL_DEG = 0.02

    /** Labels are cached per cell, because search asks for them once per photo on every keystroke. */
    private val labelCache = ConcurrentHashMap<Pair<Long, Long>, String>()

    fun cluster(points: List<Geo>): List<Cluster> =
        points.groupBy { cellOf(it.lat) to cellOf(it.lon) }
            .map { (cell, items) ->
                val lat = (cell.first + 0.5) * CELL_DEG
                val lon = (cell.second + 0.5) * CELL_DEG
                Cluster(labelFor(lat, lon), lat, lon, items.map { it.id })
            }
            .sortedByDescending { it.ids.size }

    /** The label for a coordinate; also used so search can match "48.86" and similar. */
    fun labelFor(lat: Double, lon: Double): String {
        val cellKey = cellOf(lat) to cellOf(lon)
        return labelCache.getOrPut(cellKey) {
            val cellLat = (cellKey.first + 0.5) * CELL_DEG
            val cellLon = (cellKey.second + 0.5) * CELL_DEG
            String.format(Locale.ROOT, "near %.2f, %.2f", cellLat, cellLon)
        }
    }

    private fun cellOf(deg: Double): Long = floor(deg / CELL_DEG).toLong()
}
