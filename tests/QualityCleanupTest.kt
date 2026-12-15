package com.gal.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QualityCleanupTest {
    @Test fun blurryPhotoIsFlagged() = assertTrue(QualityCleanup.isLowQuality(sharpness = 10, exposure = 90))

    @Test fun darkPhotoIsFlagged() = assertTrue(QualityCleanup.isLowQuality(sharpness = 80, exposure = 20))

    @Test fun goodPhotoIsNotFlagged() = assertFalse(QualityCleanup.isLowQuality(sharpness = 80, exposure = 90))

    @Test fun unindexedPhotoIsNeverFlagged() = assertFalse(QualityCleanup.isLowQuality(sharpness = null, exposure = null))
}
