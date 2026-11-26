package com.rojasdev.apprecconproject.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionTest {
    @Test fun staggerGrowsByStepAndIsCapped() {
        assertEquals(0, Motion.staggerDelay(0))
        assertEquals(50, Motion.staggerDelay(1))
        assertEquals(300, Motion.staggerDelay(6))
        assertEquals(300, Motion.staggerDelay(40))
    }

    @Test fun negativeIndexDoesNotDelay() = assertEquals(0, Motion.staggerDelay(-3))

    @Test fun reducedMotionOnlyWhenAnimatorScaleIsZero() {
        assertTrue(Motion.isReduced(0f))
        assertFalse(Motion.isReduced(1f))
        assertFalse(Motion.isReduced(0.5f))
    }

    @Test fun fadeInAndOutFillTheMediumDuration() = assertEquals(Motion.Medium, Motion.FadeOut + Motion.FadeIn)
}
