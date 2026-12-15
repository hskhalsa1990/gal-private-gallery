package com.gal.util

/**
 * Groups photos whose perceptual hashes differ by at most [maxDistance] bits (union-find).
 * Input is capped at [MAX_ITEMS] because pairwise comparison is quadratic.
 */
object SimilarPhotos {
    const val MAX_DISTANCE = 6
    const val MAX_ITEMS = 4000

    /** @param hashes (media id, hash) pairs. Returns groups of two or more ids. */
    fun groups(hashes: List<Pair<Long, Long>>, maxDistance: Int = MAX_DISTANCE): List<List<Long>> {
        val items = hashes.take(MAX_ITEMS)
        val parent = IntArray(items.size) { it }

        fun find(x: Int): Int {
            var a = x
            while (parent[a] != a) {
                parent[a] = parent[parent[a]]
                a = parent[a]
            }
            return a
        }

        for (i in items.indices) {
            for (j in i + 1 until items.size) {
                if (java.lang.Long.bitCount(items[i].second xor items[j].second) <= maxDistance) {
                    parent[find(i)] = find(j)
                }
            }
        }
        return items.indices.groupBy { find(it) }.values
            .filter { it.size >= 2 }
            .map { group -> group.map { items[it].first } }
    }
}
