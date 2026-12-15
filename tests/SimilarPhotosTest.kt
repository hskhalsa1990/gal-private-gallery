package com.gal.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SimilarPhotosTest {
    @Test fun closeHashesGroupTogetherAndOutliersAreDropped() {
        val groups = SimilarPhotos.groups(listOf(
            1L to 0b0000L,
            2L to 0b0001L,            // 1 bit away from #1
            3L to -1L,                // far away from everything
            4L to 0b0011L,            // 1 bit from #2, 2 from #1: joins the group
        ))
        assertEquals(1, groups.size)
        assertEquals(listOf(1L, 2L, 4L), groups[0].sorted())
        assertTrue(groups.none { 3L in it })
    }

    @Test fun noPairsMeansNoGroups() {
        assertTrue(SimilarPhotos.groups(listOf(1L to 0L, 2L to -1L)).isEmpty())
    }
}
