package com.aster.app.nativeui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationMotionTest {
    @Test fun dragNeverOpensPicker() {
        for (x in -10..50) for (v in -20..20) {
            assertTrue(landingSlot(x / 10f, v.toFloat()) in listOf(0, 1, 3, 4))
        }
    }

    @Test fun edgeAndCenter() {
        assertEquals(0, landingSlot(0f, -12f))
        assertEquals(4, landingSlot(4f, 12f))
        assertEquals(1, landingSlot(1.94f, 0f))
        assertEquals(3, landingSlot(1.94f, 7f))
        assertEquals(1, landingSlot(2.1f, -7f))
    }

    @Test fun stretchIsSymmetricAndBounded() {
        assertEquals(lensStretch(8f), lensStretch(-8f))
        assertEquals(0f, lensStretch(0f))
        assertEquals(1f, lensStretch(50f))
    }
}
