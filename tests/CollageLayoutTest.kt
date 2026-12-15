package com.gal.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CollageLayoutTest {
    @Test fun eachCountGetsOneBoxPerPhoto() {
        for (n in 2..4) assertEquals(n, CollageLayout.boxes(n, 2048, 2048).size)
    }

    @Test fun boxesStayInsideTheCanvas() {
        for (n in 2..4) {
            CollageLayout.boxes(n, 2048, 2048).forEach { b ->
                assertTrue(b.left >= 0 && b.top >= 0 && b.right <= 2048 && b.bottom <= 2048)
                assertTrue(b.width > 0 && b.height > 0)
            }
        }
    }

    @Test fun cellsNeverOverlap() {
        for (n in 2..4) {
            val boxes = CollageLayout.boxes(n, 2048, 2048)
            for (i in boxes.indices) for (j in i + 1 until boxes.size) {
                assertFalse("cells $i and $j overlap for $n photos", boxes[i].overlaps(boxes[j]))
            }
        }
    }

    @Test fun unsupportedCountsGiveNoLayout() {
        assertTrue(CollageLayout.boxes(1, 2048, 2048).isEmpty())
        assertTrue(CollageLayout.boxes(5, 2048, 2048).isEmpty())
    }
}
