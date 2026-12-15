package com.gal.util

import org.junit.Assert.assertEquals
import org.junit.Test

class PlacesTest {
    @Test fun nearbyPointsShareACluster() {
        val clusters = Places.cluster(listOf(
            Places.Geo(1, 48.8584, 2.2945),
            Places.Geo(2, 48.8590, 2.2950),
            Places.Geo(3, 51.5007, -0.1246),
        ))
        assertEquals(2, clusters.size)
        assertEquals(listOf(1L, 2L), clusters[0].ids.sorted())
    }

    @Test fun labelIsCoordinateBasedAndLowercase() {
        assertEquals(true, Places.labelFor(48.86, 2.35).startsWith("near 48."))
    }
}
