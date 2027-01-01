package io.github.chayanforyou.openscanner.domain

import io.github.chayanforyou.openscanner.domain.model.PageText
import io.github.chayanforyou.openscanner.domain.model.TextArea
import io.github.chayanforyou.openscanner.domain.model.TextLine
import io.github.chayanforyou.openscanner.engine.parseTextLine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PageTextTest {
    private val area = TextArea(0.1f, 0.2f, 0.5f, 0.3f)
    private val read = PageText.of(
        listOf(TextLine("Title", area, true), TextLine("first line", area, true), TextLine("goes on", area, false)),
    )

    private fun PageText.pieces() = spots.map { text.substring(it.start, it.end) }

    @Test fun linesOfAParagraphRunOn() = assertEquals("Title\nfirst line goes on", read.text)

    @Test fun spotsCoverTheirLines() = assertEquals(listOf("Title", "first line", "goes on"), read.pieces())

    @Test fun editingMovesTheSpotsBehindIt() =
        assertEquals(listOf("Title", "first long line", "goes on"), read.edited("Title\nfirst long line goes on").pieces())

    @Test fun removingALineRemovesItsSpot() = assertEquals(listOf("Title", "goes on"), read.edited("Title\ngoes on").pieces())

    @Test fun clearingRemovesAllSpots() = assertEquals(emptyList(), read.edited("").pieces())

    @Test
    fun areasTurnWithThePage() {
        val turned = area.turned(1)
        listOf(0.7f to turned.left, 0.1f to turned.top, 0.8f to turned.right, 0.5f to turned.bottom)
            .forEach { (expected, actual) -> assertEquals(expected, actual, absoluteTolerance = 0.001f) }
        assertEquals(area, area.turned(4))
    }

    @Test
    fun parsesWhatTheEngineWrites() {
        assertEquals(TextLine("আমার সোনার বাংলা", area, startsParagraph = true), parseTextLine("0.1\t0.2\t0.5\t0.3\t1\tআমার সোনার বাংলা"))
        assertNull(parseTextLine(""))
    }
}
