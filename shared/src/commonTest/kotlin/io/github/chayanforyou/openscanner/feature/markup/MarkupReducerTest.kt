package io.github.chayanforyou.openscanner.feature.markup

import androidx.compose.ui.geometry.Offset
import io.github.chayanforyou.openscanner.domain.model.BrushMark
import io.github.chayanforyou.openscanner.domain.model.InkLine
import io.github.chayanforyou.openscanner.domain.model.Mark
import io.github.chayanforyou.openscanner.domain.model.MarkFrame
import io.github.chayanforyou.openscanner.domain.model.MarkPoint
import io.github.chayanforyou.openscanner.domain.model.Page
import io.github.chayanforyou.openscanner.domain.model.PageEdits
import io.github.chayanforyou.openscanner.domain.model.TextMark
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MarkupReducerTest {
    private val frame = MarkFrame(MarkPoint(0.5f, 0.5f), 0.2f, 0.1f)
    private val text = TextMark("Paid", 0, frame)

    private fun page(id: String, vararg marks: Mark) = MarkedPage(Page(id, "doc", 0, "o", "p", "t", 1, 1, PageEdits()), marks.toList())
    private fun line(width: Float) = InkLine(listOf(MarkPoint(0f, 0f)), width)
    private fun MarkupState.after(vararg events: MarkupEvent) = events.fold(this, ::reduceMarkup)
    private fun brushState(vararg marks: Mark) = MarkupState(MarkupTool.Brush, pages = listOf(page("a", *marks)))

    @Test
    fun linesDrawnTogetherFormOneMarkAfterTheOldOnes() {
        val old = BrushMark(listOf(line(1f)))
        val state = brushState(old).after(MarkupEvent.LineDrawn("a", line(2f)), MarkupEvent.LineDrawn("a", line(3f)))
        assertEquals(listOf<Mark>(old, BrushMark(listOf(line(2f), line(3f)))), state.pages[0].marks)
    }

    @Test
    fun undoStopsAtLinesOfAnEarlierVisit() {
        val old = BrushMark(listOf(line(1f)))
        val state = brushState(old).after(MarkupEvent.LineDrawn("a", line(2f)), MarkupEvent.LineUndone, MarkupEvent.LineUndone)
        assertEquals(listOf<Mark>(old), state.pages[0].marks)
        assertEquals(listOf(line(2f)), state.undoneLines)
    }

    @Test
    fun redoBringsLinesBackInOrder() {
        val drawn = brushState().after(MarkupEvent.LineDrawn("a", line(1f)), MarkupEvent.LineDrawn("a", line(2f)))
        val again = drawn.after(MarkupEvent.LineUndone, MarkupEvent.LineUndone, MarkupEvent.LineRedone, MarkupEvent.LineRedone)
        assertEquals(drawn.pages, again.pages)
        assertTrue(again.undoneLines.isEmpty())
    }

    @Test
    fun aNewMarkIsSelectedAndCanBeRemoved() {
        val state = MarkupState(MarkupTool.Sign, pages = listOf(page("a"), page("b", text))).after(MarkupEvent.MarkAdded("b", text.copy(text = "New")))
        assertEquals("New", (state.selectedMark as TextMark).text)
        val removed = state.after(MarkupEvent.SelectedRemoved)
        assertEquals(listOf<Mark>(text), removed.pages[1].marks)
        assertNull(removed.selected)
    }

    @Test
    fun applyingToAllPagesLeavesTheOwnPageAlone() {
        val state = MarkupState(MarkupTool.Sign, pages = listOf(page("a", text), page("b")), selected = MarkPlace("a", 0)).after(MarkupEvent.SelectedCopiedToAllPages)
        assertEquals(listOf(1, 1), state.pages.map { it.marks.size })
    }

    @Test
    fun resizingKeepsShapeAndTopLeftCorner() {
        val resized = frame.resized(Offset(0.2f, 0.1f))
        assertEquals(2f, resized.width / resized.height, 0.001f)
        assertEquals(0.4f, resized.width, 0.001f)
        assertEquals(frame.center.x - frame.width / 2, resized.center.x - resized.width / 2, 0.001f)
        assertEquals(frame.center.y - frame.height / 2, resized.center.y - resized.height / 2, 0.001f)
    }

    @Test
    fun aSignatureLosesTheSpaceAroundIt() {
        val signature = listOf(InkLine(listOf(MarkPoint(0.2f, 0.1f), MarkPoint(0.6f, 0.3f)), 0f)).trimmed()!!
        assertEquals(2f, signature.aspectRatio, 0.001f)
        assertEquals(MarkPoint(0f, 0f), signature.lines[0].points[0])
        assertEquals(1f, signature.lines[0].points[1].x, 0.001f)
    }

    @Test
    fun aWatermarkIsSavedOnEveryOpenPageInPlaceOfAnOlderOne() {
        val old = text.copy(text = "Old", isWatermark = true)
        val new = old.copy(text = "New")
        val state = MarkupState(MarkupTool.Watermark).after(MarkupEvent.Loaded("Doc", listOf(page("a", old), page("b", text, old))), MarkupEvent.SelectedChanged(new), MarkupEvent.Save)
        assertEquals(listOf(listOf<Mark>(new), listOf(text, new)), state.pages.map { it.marks })
    }

    @Test
    fun aWatermarkOnAnotherPageIsNotTakenForOneOnThePageInSight() {
        val watermark = text.copy(isWatermark = true)
        val state = MarkupState(MarkupTool.Watermark).after(MarkupEvent.Loaded("Doc", listOf(page("a", text), page("b", watermark))))
        assertNull(state.selected)
        assertEquals(listOf<Mark>(watermark), state.after(MarkupEvent.Save).pages[1].marks)
    }
}
