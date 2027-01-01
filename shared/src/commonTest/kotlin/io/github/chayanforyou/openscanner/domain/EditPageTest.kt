package io.github.chayanforyou.openscanner.domain

import io.github.chayanforyou.openscanner.domain.model.NormPoint
import io.github.chayanforyou.openscanner.domain.model.Page
import io.github.chayanforyou.openscanner.domain.model.PageEdits
import io.github.chayanforyou.openscanner.domain.model.PageText
import io.github.chayanforyou.openscanner.domain.model.Quad
import io.github.chayanforyou.openscanner.domain.model.ScanFilter
import io.github.chayanforyou.openscanner.domain.model.TextArea
import io.github.chayanforyou.openscanner.domain.model.TextLine
import io.github.chayanforyou.openscanner.domain.usecase.EditPage
import io.github.chayanforyou.openscanner.domain.usecase.RenderPage
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EditPageTest {
    private val text = PageText.of(listOf(TextLine("Title", TextArea(0.1f, 0.2f, 0.5f, 0.3f), startsParagraph = true)))

    private suspend fun textAfter(change: (PageEdits) -> PageEdits): PageText? {
        val documents = FakeDocuments()
        documents.appendPage(Page("page", documents.createDocument("New", null), 0, "original", "", "", 1, 1, PageEdits(), text = text))
        EditPage(documents, RenderPage(FakeEngine, FakeImages, FakePainter))("page", change)
        return documents.page("page")?.text
    }

    @Test fun aFilterKeepsTheText() = runTest { assertEquals(text, textAfter { it.copy(filter = ScanFilter.Invert) }) }

    @Test fun aTurnMovesTheText() = runTest { assertEquals(text.turned(1), textAfter { it.copy(quarterTurns = 1) }) }

    @Test
    fun anotherCutDropsTheText() = runTest {
        assertNull(textAfter { it.copy(quad = Quad.Full.copy(topLeft = NormPoint(0.2f, 0.2f))) })
    }
}
