package com.gal.util

import com.gal.model.Media
import com.gal.model.MediaType
import com.gal.model.takenOrAdded
import java.util.Calendar
import java.util.TimeZone

/** Where the library's bytes go: by year, type and album, plus the biggest individual files. */
object StorageStats {
    data class Bucket(val label: String, val bytes: Long, val count: Int)

    data class Report(
        val totalBytes: Long,
        val count: Int,
        val byYear: List<Bucket>,
        val byType: List<Bucket>,
        val byAlbum: List<Bucket>,
        val largest: List<Media>,
    )

    fun build(
        media: List<Media>,
        zone: TimeZone = TimeZone.getDefault(),
        topN: Int = 20,
        topAlbums: Int = 10,
    ): Report {
        fun yearOf(m: Media): String =
            Calendar.getInstance(zone).apply { timeInMillis = m.takenOrAdded().time }.get(Calendar.YEAR).toString()
        fun bucket(label: String, items: List<Media>) = Bucket(label, items.sumOf { it.sizeBytes }, items.size)

        return Report(
            totalBytes = media.sumOf { it.sizeBytes },
            count = media.size,
            byYear = media.groupBy(::yearOf).map { (y, v) -> bucket(y, v) }.sortedByDescending { it.label },
            byType = listOf(
                bucket("Photos", media.filter { it.type == MediaType.IMAGE }),
                bucket("Videos", media.filter { it.type == MediaType.VIDEO }),
            ),
            byAlbum = media.groupBy { it.albumName }
                .map { (name, v) -> bucket(name, v) }
                .sortedByDescending { it.bytes }
                .take(topAlbums),
            largest = media.sortedByDescending { it.sizeBytes }.take(topN),
        )
    }
}
