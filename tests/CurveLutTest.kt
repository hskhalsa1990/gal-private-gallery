package com.gal.util

import com.gal.util.Adjustments.curveLut
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CurveLutTest {
    @Test fun identityCurveGivesIdentityLut() {
        val lut = curveLut(listOf(0f to 0f, 1f to 1f))
        for (x in 0..255) assertEquals(x, lut[x])
    }

    @Test fun liftedMidpointBrightensMidtones() {
        val lut = curveLut(listOf(0f to 0f, 0.5f to 0.8f, 1f to 1f))
        assertTrue(lut[128] > 180)
        assertEquals(0, lut[0])
        assertEquals(255, lut[255])
    }

    @Test fun fewerThanTwoPointsIsIdentity() {
        val lut = curveLut(listOf(0.5f to 0.2f))
        for (x in 0..255) assertEquals(x, lut[x])
    }
}
