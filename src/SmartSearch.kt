package com.gal.util

import com.gal.model.Media
import com.gal.model.MediaType
import com.gal.model.takenOrAdded
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Metadata-aware search. Every word in the query must match. A word matches if it appears in
 * the file or album name, or if it describes the item:
 *   "2023"             year taken
 *   "march" / "mar"    month taken (English names)
 *   "summer", "winter" season taken (northern hemisphere)
 *   "photo", "video"   media type
 *   "favourite"        starred
 * So "paris 2023" finds Paris-named files from 2023, and "video summer" finds summer videos.
 */
object SmartSearch {
    private val monthNames: Map<String, Int> = buildMap {
        listOf(
            "january", "february", "march", "april", "may", "june",
            "july", "august", "september", "october", "november", "december",
        ).forEachIndexed { i, name -> put(name, i); put(name.take(3), i) }
    }
    private val seasonMonths: Map<String, Set<Int>> = mapOf(
        "spring" to setOf(2, 3, 4),
        "summer" to setOf(5, 6, 7),
        "autumn" to setOf(8, 9, 10),
        "fall" to setOf(8, 9, 10),
        "winter" to setOf(11, 0, 1),
    )
    private val photoWords = setOf("photo", "photos", "picture", "pictures", "image", "images")
    private val videoWords = setOf("video", "videos", "clip", "clips")
    private val favouriteWords = setOf("favourite", "favourites", "favorite", "favorites", "fav", "favs")
    private val yearRegex = Regex("\\d{4}")

    fun tokenize(query: String): List<String> =
        query.lowercase(Locale.ROOT).split(Regex("\\s+")).filter { it.isNotEmpty() }

    /** [metadata] is optional extra text (camera, lens, place) from the library index, lower-cased. */
    fun matches(media: Media, query: String, zone: TimeZone = TimeZone.getDefault(), metadata: String? = null): Boolean {
        val tokens = tokenize(query)
        if (tokens.isEmpty()) return true

        val cal = Calendar.getInstance(zone).apply { timeInMillis = media.takenOrAdded().time }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) // 0-based, same as monthNames / seasonMonths
        val name = (media.displayName ?: "").lowercase(Locale.ROOT)
        val album = media.albumName.lowercase(Locale.ROOT)
        val isVideo = media.type == MediaType.VIDEO

        return tokens.all { token ->
            name.contains(token) || album.contains(token) ||
                (yearRegex.matches(token) && token.toInt() == year) ||
                monthNames[token] == month ||
                seasonMonths[token]?.contains(month) == true ||
                (token in photoWords && !isVideo) ||
                (token in videoWords && isVideo) ||
                (token in favouriteWords && media.isFavourite) ||
                metadata?.contains(token) == true
        }
    }
}
