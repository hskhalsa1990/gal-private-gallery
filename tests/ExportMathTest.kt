package com.gal.util

import org.junit.Assert.assertEquals
import org.junit.Test

class ExportMathTest {
    @Test fun originalSizeIsUnchanged() {
        assertEquals(4032 to 3024, ExportMath.scaledSize(4032, 3024, null))
    }

    @Test fun longestSideIsCappedAndAspectKept() {
        assertEquals(2048 to 1536, ExportMath.scaledSize(4032, 3024, 2048))
    }

    @Test fun smallerImagesAreNeverUpscaled() {
        assertEquals(800 to 600, ExportMath.scaledSize(800, 600, 2048))
    }

    @Test fun portraitImagesCapTheHeight() {
        assertEquals(720 to 1280, ExportMath.scaledSize(1080, 1920, 1280))
    }
}
