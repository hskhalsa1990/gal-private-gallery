package com.gal.util

/**
 * Turns the numbers from [AutoEnhance] into plain-language suggestions, so the one-tap
 * Auto button says what it changed instead of silently moving three sliders.
 */
object SuggestedEdits {
    enum class Edit(val label: String) {
        LIFT_SHADOWS("lift shadows"),
        ADD_CONTRAST("add contrast"),
        BOOST_COLOUR("boost colour"),
    }

    fun forAdjust(adjust: AutoEnhance.Adjust): List<Edit> {
        if (adjust.isNoOp) return emptyList()
        return buildList {
            if (adjust.brightness > 0.01f) add(Edit.LIFT_SHADOWS)
            if (adjust.contrast > 1.01f) add(Edit.ADD_CONTRAST)
            if (adjust.saturation > 1f) add(Edit.BOOST_COLOUR)
        }
    }

    fun summary(edits: List<Edit>): String =
        edits.joinToString(", ") { it.label }.replaceFirstChar { it.uppercaseChar() }
            .ifEmpty { "no changes" }
}
