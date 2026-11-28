package com.rojasdev.apprecconproject.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CocoLoadingTimelineTest {
    private val eps = 1e-3f

    @Test
    fun cherryIsHiddenBeforeItsStartAndFallsFromTheTop() {
        assertNull(CocoLoadingTimeline.cherry(1, 0.49f))
        val start = CocoLoadingTimeline.cherry(1, 0.50f)!!
        assertEquals(-16f, start.y, eps)
        assertEquals(10f, start.rotation, eps)
        assertEquals(66f, start.x, eps)
    }

    @Test
    fun cherryLandsOnItsRestHeightWithFullRotation() {
        val first = CocoLoadingTimeline.cherry(0, 0.38f)!!
        assertEquals(70f, first.y, eps)
        assertEquals(15f, first.rotation, eps)
        val third = CocoLoadingTimeline.cherry(2, 1.38f)!!
        assertEquals(63f, third.y, eps)
        assertEquals(25f, third.rotation, eps)
        assertEquals(70f, CocoLoadingTimeline.cherry(0, 1.0f)!!.y, eps)
    }

    @Test
    fun fallAcceleratesSoItIsBelowHalfwayAtHalfTime() {
        val mid = CocoLoadingTimeline.cherry(0, 0.19f)!!
        assertTrue(mid.y < (-16f + 70f) / 2f)
        assertTrue(mid.y > -16f)
    }

    @Test
    fun sinkMovesEveryCherryDownEighteenUnitsAndStaysThere() {
        assertEquals(70f, CocoLoadingTimeline.cherry(0, 1.65f)!!.y, eps)
        assertEquals(88f, CocoLoadingTimeline.cherry(0, 1.9f)!!.y, eps)
        assertEquals(81f, CocoLoadingTimeline.cherry(2, 1.99f)!!.y, eps)
    }

    @Test
    fun squashHitsTheLandingFramesAndIsFlatAtRest() {
        val s = CocoLoadingTimeline.squash(0.44f)
        assertEquals(1.06f, s.scaleX, eps)
        assertEquals(0.88f, s.scaleY, eps)
        val third = CocoLoadingTimeline.squash(1.44f)
        assertEquals(1.06f, third.scaleX, eps)
        assertEquals(0.88f, third.scaleY, eps)
        val rest = CocoLoadingTimeline.squash(0.88f)
        assertEquals(1f, rest.scaleX, eps)
        assertEquals(1f, rest.scaleY, eps)
        val between = CocoLoadingTimeline.squash(0.41f)
        assertTrue(between.scaleY < 1f && between.scaleY > 0.88f)
    }

    @Test
    fun loopIsContinuousAtTheWrap() {
        assertEquals(CocoLoadingTimeline.squash(0f), CocoLoadingTimeline.squash(CocoLoadingTimeline.LOOP))
        // After the sink every cherry is behind the coco front (lip is y = 69), so t = 0 and t = 2.0 look the same: no cherry drawn at t = 0.
        assertNotNull(CocoLoadingTimeline.cherry(0, 0f))
        assertEquals(-16f, CocoLoadingTimeline.cherry(0, 0f)!!.y, eps)
        assertTrue(CocoLoadingTimeline.cherry(0, CocoLoadingTimeline.LOOP)!!.y >= 88f)
    }

    @Test
    fun stillFrameShowsThePile() {
        val t = CocoLoadingTimeline.STILL_T
        assertEquals(3, (0..2).count { CocoLoadingTimeline.cherry(it, t) != null })
        assertEquals(70f, CocoLoadingTimeline.cherry(0, t)!!.y, eps)
    }
}
