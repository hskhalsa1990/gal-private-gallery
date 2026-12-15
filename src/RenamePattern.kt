package com.gal.util

import com.gal.model.Media
import com.gal.model.takenOrAdded
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Batch-rename patterns. Tokens:
 *   {date}   capture date and time, e.g. 20250601_140309
 *   {n}      1-based position in the selection, zero-padded to the selection's size
 *   {album}  album name
 *   {name}   original file name without its extension
 *   {ext}    original extension (added automatically when the pattern has no {ext})
 * {n} is required so every file in a batch gets a distinct name.
 */
object RenamePattern {
    const val EXAMPLE = "Trip-{date}-{n}"

    fun validate(pattern: String): String? = when {
        pattern.isBlank() -> "Enter a pattern"
        "{n}" !in pattern -> "Include {n} so every file gets a unique name"
        else -> null
    }

    fun render(
        pattern: String,
        media: Media,
        index: Int,
        total: Int,
        zone: TimeZone = TimeZone.getDefault(),
    ): String {
        val original = media.displayName ?: "untitled"
        val stem = original.substringBeforeLast('.', original)
        val ext = if ('.' in original) original.substringAfterLast('.') else ""

        val width = total.toString().length.coerceAtLeast(1)
        val number = index.toString().padStart(width, '0')

        val c = Calendar.getInstance(zone).apply { timeInMillis = media.takenOrAdded().time }
        val date = String.format(
            Locale.ROOT, "%04d%02d%02d_%02d%02d%02d",
            c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH),
            c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), c.get(Calendar.SECOND),
        )

        val rendered = pattern
            .replace("{date}", date)
            .replace("{n}", number)
            .replace("{album}", media.albumName)
            .replace("{name}", stem)
            .replace("{ext}", ext)
        return if ("{ext}" !in pattern && ext.isNotEmpty()) "$rendered.$ext" else rendered
    }
}
