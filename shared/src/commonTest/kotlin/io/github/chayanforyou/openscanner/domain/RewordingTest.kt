package io.github.chayanforyou.openscanner.domain

import io.github.chayanforyou.openscanner.domain.model.BrushMark
import io.github.chayanforyou.openscanner.domain.model.Mark
import io.github.chayanforyou.openscanner.domain.model.MarkFrame
import io.github.chayanforyou.openscanner.domain.model.MarkPoint
import io.github.chayanforyou.openscanner.domain.model.PageMarks
import io.github.chayanforyou.openscanner.domain.model.PageText
import io.github.chayanforyou.openscanner.domain.model.PrintedLine
import io.github.chayanforyou.openscanner.domain.model.RewordedMark
import io.github.chayanforyou.openscanner.domain.model.TextArea
import io.github.chayanforyou.openscanner.domain.model.TextSpot
import io.github.chayanforyou.openscanner.domain.model.reworded
import io.github.chayanforyou.openscanner.domain.model.rewordedFrom
import io.github.chayanforyou.openscanner.domain.model.wordingOf
import kotlin.test.Test
import kotlin.test.assertEquals

class RewordingTest {
    private fun line(text: String, y: Float, startsParagraph: Boolean) =
        PrintedLine(text, MarkFrame(MarkPoint(0.5f, y), 0.8f, 0.04f), 0.03f, 0.03f, 0.8f, 0, startsParagraph = startsParagraph)

    private val first = line("one two", 0.1f, startsParagraph = true)
    private val second = line("three", 0.2f, startsParagraph = false)
    private val third = line("four", 0.3f, startsParagraph = true)
    private val lines = listOf(first, second, third)

    private fun reword(index: Int, text: String) = lines.rewordedFrom(index, text, PrintedLine::text) { _, words -> words.length <= 8 }

    @Test
    fun wordsThatDoNotFitMoveOnWithinTheParagraph() {
        assertEquals(mapOf(first to "one new", second to "two three"), reword(0, "one new two"))
    }

    @Test
    fun aTextThatFitsLeavesTheOtherLinesAlone() {
        assertEquals(mapOf(first to "one"), reword(0, "one"))
        assertEquals(mapOf(third to "much longer than before"), reword(2, "much longer than before"))
    }

    @Test
    fun rewordingsLieBelowDrawingsAndVanishWithTheOldText() {
        val drawing = BrushMark(emptyList())
        val marks = listOf<Mark>(drawing).reworded(mapOf(first to "new"))
        assertEquals(listOf(RewordedMark(first, "new"), drawing), marks)
        assertEquals("new", marks.wordingOf(first))
        assertEquals(listOf<Mark>(drawing), marks.reworded(mapOf(first to first.text)))
    }

    @Test
    fun storedTextFollowsTheRewording() {
        val text = PageText("one two three", listOf(TextSpot(0, 7, TextArea(0f, 0.04f, 1f, 0.06f)), TextSpot(8, 13, TextArea(0f, 0.09f, 1f, 0.11f))))
        assertEquals("new three", text.reworded(emptyList(), listOf(RewordedMark(first, "new")), aspectRatio = 0.5f).text)
    }

    @Test
    fun fourTurnsBringARewordedLineBack() {
        val marks = PageMarks(listOf(RewordedMark(first, "new")))
        val turned = (1..4).fold(marks) { page, turn -> page.turnedTo(turn, if (turn % 2 == 0) 0.5f else 2f) }
        assertEquals(0.1f, (turned.items.single() as RewordedMark).line.frame.center.y, 0.001f)
    }
}
