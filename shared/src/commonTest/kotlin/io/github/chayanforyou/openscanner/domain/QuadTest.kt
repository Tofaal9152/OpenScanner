package io.github.chayanforyou.openscanner.domain

import io.github.chayanforyou.openscanner.domain.model.NormPoint
import io.github.chayanforyou.openscanner.domain.model.Quad
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class QuadTest {
    private val sample = Quad(NormPoint(.1f, .2f), NormPoint(.8f, .1f), NormPoint(.9f, .7f), NormPoint(.2f, .9f))

    private fun assertClose(a: Quad, b: Quad) = a.corners.zip(b.corners).forEach { (p, q) ->
        assertEquals(p.x, q.x, 1e-5f)
        assertEquals(p.y, q.y, 1e-5f)
    }

    @Test
    fun quarterTurnMovesBottomLeftToTopLeft() =
        assertClose(
            Quad(NormPoint(.1f, .2f), NormPoint(.8f, .1f), NormPoint(.9f, .8f), NormPoint(.3f, .9f)),
            sample.rotated(1),
        )

    @Test
    fun rotationCanBeUndone() = (0..3).forEach { assertClose(sample, sample.rotated(it).rotated(-it)) }

    @Test
    fun rotationKeepsShapeValid() = (0..3).forEach { assertTrue(sample.rotated(it).isValid) }

    @Test
    fun crossedAndCollapsedShapesAreInvalid() {
        assertTrue(Quad.Full.isValid)
        assertFalse(Quad.fromCorners(listOf(sample.topRight, sample.topLeft, sample.bottomRight, sample.bottomLeft)).isValid)
        assertFalse(Quad.fromCorners(List(4) { NormPoint(.5f, .5f) }).isValid)
    }

    @Test
    fun cornersStayInsideTheImage() =
        assertEquals(NormPoint(0f, 1f), sample.withCorner(0, NormPoint(-3f, 4f)).topLeft)
}
