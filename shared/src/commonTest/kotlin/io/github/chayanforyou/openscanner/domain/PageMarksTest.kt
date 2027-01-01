package io.github.chayanforyou.openscanner.domain

import io.github.chayanforyou.openscanner.domain.model.BrushMark
import io.github.chayanforyou.openscanner.domain.model.InkLine
import io.github.chayanforyou.openscanner.domain.model.MarkFrame
import io.github.chayanforyou.openscanner.domain.model.MarkPoint
import io.github.chayanforyou.openscanner.domain.model.PageMarks
import io.github.chayanforyou.openscanner.domain.model.TextMark
import kotlin.test.Test
import kotlin.test.assertEquals

/** On a page 100 wide and 200 high. */
class PageMarksTest {
    private val upright = PageMarks(
        listOf(
            BrushMark(listOf(InkLine(listOf(MarkPoint(0f, 0f), MarkPoint(1f, 2f)), width = 0.1f))),
            TextMark("Paid", 0, MarkFrame(MarkPoint(0.25f, 0.5f), 0.4f, 0.2f)),
        ),
    )

    @Test
    fun aRightTurnMovesTheTopLeftCornerToTheTopRight() {
        val (brush, text) = upright.turnedTo(1, aspectRatio = 2f).items
        assertEquals(listOf(MarkPoint(1f, 0f), MarkPoint(0f, 0.5f)), (brush as BrushMark).lines[0].points)
        assertEquals(0.05f, brush.lines[0].width)
        assertEquals(MarkFrame(MarkPoint(0.75f, 0.125f), 0.2f, 0.1f, 90f), (text as TextMark).frame)
    }

    @Test
    fun fourTurnsEndWhereTheyBegan() {
        val turned = (1..4).fold(upright) { marks, turns -> marks.turnedTo(turns, aspectRatio = if (turns % 2 == 1) 2f else 0.5f) }
        assertEquals(upright, turned)
    }

    @Test
    fun severalTurnsAtOnceEqualSingleOnes() {
        val oneByOne = upright.turnedTo(1, aspectRatio = 2f).turnedTo(2, aspectRatio = 0.5f).turnedTo(3, aspectRatio = 2f)
        assertEquals(oneByOne, upright.turnedTo(3, aspectRatio = 2f))
    }
}
