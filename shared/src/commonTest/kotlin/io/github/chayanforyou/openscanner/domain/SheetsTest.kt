package io.github.chayanforyou.openscanner.domain

import io.github.chayanforyou.openscanner.domain.model.CardKind
import io.github.chayanforyou.openscanner.domain.model.CollageLayout
import io.github.chayanforyou.openscanner.domain.model.NormPoint
import io.github.chayanforyou.openscanner.domain.model.Page
import io.github.chayanforyou.openscanner.domain.model.PageEdits
import io.github.chayanforyou.openscanner.domain.model.Quad
import io.github.chayanforyou.openscanner.domain.model.longImage
import io.github.chayanforyou.openscanner.domain.usecase.bookPages
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SheetsTest {
    private val photoAspect = 3f / 4f

    @Test
    fun aFarOutlineIsNotTakenForTheCard() {
        val guide = CardKind.IdCard.guide(photoAspect)
        assertEquals(guide, CardKind.IdCard.cut(null, photoAspect))
        assertEquals(guide, CardKind.IdCard.cut(Quad.Full, photoAspect))
        val near = guide.withCorner(0, NormPoint(guide.topLeft.x + 0.03f, guide.topLeft.y))
        assertEquals(near, CardKind.IdCard.cut(near, photoAspect))
    }

    @Test
    fun cardsKeepTheirTrueSizeAndDoNotOverlap() {
        val (front, back) = CardKind.IdCard.onSheet(listOf("a", "b"))
        assertEquals(85.6f / 210, front.width, 0.0001f)
        assertTrue(front.top + front.height < back.top)
        assertEquals(front.top, 297f / 210 - back.top - back.height, 0.0001f)
    }

    @Test
    fun aBookSeenAtAnAngleIsHalvedAtItsSpine() {
        // The right edge is nearer and so twice as high: the spine lies left of the middle of the outline.
        val quad = Quad(NormPoint(0f, 0.25f), NormPoint(0.9f, 0f), NormPoint(0.9f, 1f), NormPoint(0f, 0.75f))
        val (left, right) = quad.halves()
        assertEquals(0.3f, left.topRight.x, 0.001f)
        assertEquals(left.topRight, right.topLeft)
        assertEquals(left.bottomRight, right.bottomLeft)
    }

    @Test
    fun aBookLyingSidewaysStartsAtTheTopAndIsTurnedUpright() {
        val (first, second) = PageEdits().bookPages(photoAspect)
        assertEquals(3, first.quarterTurns)
        assertEquals(Quad(NormPoint(0f, 0f), NormPoint(1f, 0f), NormPoint(1f, 0.5f), NormPoint(0f, 0.5f)), first.quad)
        assertEquals(0.5f, second.quad.topLeft.y)
    }

    @Test
    fun aWideBookStartsAtTheLeft() {
        val (first, second) = PageEdits().bookPages(4f / 3f)
        assertEquals(0, first.quarterTurns)
        assertEquals(0.5f, first.quad.topRight.x)
        assertEquals(0.5f, second.quad.topLeft.x)
    }

    @Test
    fun collagePagesFillTheirPartOfTheSheetInOrder() {
        val pages = List(3) { Page("$it", "doc", it, "o", "p$it", "t", 210, 297, PageEdits()) }
        val sheets = CollageLayout.TwoColumns.sheets(pages)
        assertEquals(listOf(listOf("p0", "p1"), listOf("p2")), sheets.map { sheet -> sheet.map { it.path } })
        val (first, second) = sheets[0]
        assertEquals(0.03f, first.left, 0.0001f)
        assertEquals(0.53f, second.left, 0.0001f)
        assertEquals(297f / 210, first.height / first.width, 0.001f)
    }

    @Test
    fun aLongImageStacksThePagesInFullWidth() {
        val pages = listOf(100 to 200, 200 to 100).mapIndexed { i, (w, h) -> Page("$i", "doc", i, "o", "p", "t", w, h, PageEdits()) }
        val (placed, height) = longImage(pages)
        assertEquals(listOf(0f, 2f), placed.map { it.top })
        assertEquals(2.5f, height)
    }
}
