package com.gal.util

import com.gal.util.SuggestedEdits.Edit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SuggestedEditsTest {
    @Test fun noOpAdjustmentSuggestsNothing() {
        val edits = SuggestedEdits.forAdjust(AutoEnhance.Adjust(0f, 1f, 1f))
        assertTrue(edits.isEmpty())
        assertEquals("no changes", SuggestedEdits.summary(edits))
    }

    @Test fun fullAdjustmentListsEachEditInOrder() {
        val edits = SuggestedEdits.forAdjust(AutoEnhance.Adjust(0.1f, 1.2f, 1.1f))
        assertEquals(listOf(Edit.LIFT_SHADOWS, Edit.ADD_CONTRAST, Edit.BOOST_COLOUR), edits)
        assertEquals("Lift shadows, add contrast, boost colour", SuggestedEdits.summary(edits))
    }

    @Test fun colourOnlyAdjustmentSuggestsColourBoost() {
        assertEquals(listOf(Edit.BOOST_COLOUR), SuggestedEdits.forAdjust(AutoEnhance.Adjust(0f, 1f, 1.1f)))
    }
}
