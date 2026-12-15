package com.gal.util

/**
 * Which preferences are backed up and how imported values are validated.
 *
 * Security-related settings (biometric lock, secure delete, EXIF stripping, screenshot blocking,
 * touch filtering, secure thumbnail cache) are deliberately NOT in the schema: a settings file
 * must never be able to silently weaken them, and they are never written to a backup.
 * Anything not in [schema] is ignored on import.
 */
object SettingsBackup {
    sealed interface Spec
    data class IntSpec(val range: IntRange) : Spec
    data object BoolSpec : Spec
    data object StringSpec : Spec
    data object IdSetSpec : Spec

    val schema: Map<String, Spec> = mapOf(
        "grid_columns" to IntSpec(2..6),
        "timeline_use_date_taken" to BoolSpec,
        "show_video_duration" to BoolSpec,
        "haptic_feedback" to BoolSpec,
        "keep_screen_on" to BoolSpec,
        "viewer_max_brightness" to BoolSpec,
        "slideshow_interval_sec" to IntSpec(2..10),
        "slideshow_loop" to BoolSpec,
        "trash_soon_days" to IntSpec(1..14),
        "sort_order" to IntSpec(0..10),
        "filter_type" to IntSpec(0..10),
        "album_sort" to StringSpec,
        "theme_mode" to StringSpec,
        "catppuccin_accent" to StringSpec,
        "dracula_accent" to StringSpec,
        "ptyxis_palette" to StringSpec,
        "app_font" to StringSpec,
        "pinned_album_ids" to IdSetSpec,
        "timeline_hidden_ids" to IdSetSpec,
    )

    const val FORMAT_VERSION = 1
    private const val MAX_IDS = 100_000

    fun cleanInt(name: String, value: Int): Int? =
        (schema[name] as? IntSpec)?.let { value.coerceIn(it.range) }

    fun isBool(name: String): Boolean = schema[name] == BoolSpec

    fun cleanString(name: String, value: String): String? =
        value.takeIf {
            schema[name] == StringSpec && it.length in 1..40 &&
                it.all { c -> c.isLetterOrDigit() || c == '_' || c == '-' }
        }

    fun cleanIdSet(name: String, values: Collection<String>): Set<String>? =
        if (schema[name] == IdSetSpec)
            values.filter { it.toLongOrNull() != null }.take(MAX_IDS).toSet()
        else null
}
