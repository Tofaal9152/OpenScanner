package io.github.chayanforyou.openscanner.feature.camera

import io.github.chayanforyou.openscanner.domain.model.NormPoint
import io.github.chayanforyou.openscanner.domain.model.Quad
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PageTrackerTest {
    private fun page(shift: Float = 0f) = Quad.fromCorners(
        listOf(NormPoint(0.2f + shift, 0.2f), NormPoint(0.7f + shift, 0.2f), NormPoint(0.7f + shift, 0.8f), NormPoint(0.2f + shift, 0.8f)),
    )

    private fun PageTracker.seen(quad: Quad?, times: Int) = (1..times).fold(this) { tracker, _ -> tracker.seen(quad, 0.75f) }

    @Test
    fun aPageHeldStillIsReady() = assertTrue(PageTracker().seen(page(), times = 10).readyToCapture)

    @Test
    fun aMovingPageIsNeverReady() {
        val tracker = (1..20).fold(PageTracker()) { tracker, i -> tracker.seen(page(shift = i % 2 * 0.1f), 0.75f) }
        assertFalse(tracker.readyToCapture)
    }

    @Test
    fun oneMissedFrameKeepsTheOutlineButManyRemoveIt() {
        val tracker = PageTracker().seen(page(), 0.75f)
        assertEquals(page(), tracker.seen(null, 0.75f).outline)
        assertNull(tracker.seen(null, times = 5).outline)
    }

    @Test
    fun theSamePageIsNotTakenTwice() {
        val captured = PageTracker().seen(page(), times = 10).captured()
        assertFalse(captured.seen(page(), times = 20).readyToCapture)
        assertTrue(captured.seen(page(shift = 0.2f), times = 10).readyToCapture)
        assertTrue(captured.seen(null, times = 5).seen(page(), times = 10).readyToCapture)
    }
}
