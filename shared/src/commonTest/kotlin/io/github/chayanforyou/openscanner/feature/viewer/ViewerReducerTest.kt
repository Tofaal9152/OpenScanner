package io.github.chayanforyou.openscanner.feature.viewer

import io.github.chayanforyou.openscanner.domain.model.Page
import io.github.chayanforyou.openscanner.domain.model.PageEdits
import io.github.chayanforyou.openscanner.domain.usecase.WaitingPage
import kotlin.test.Test
import kotlin.test.assertEquals

class ViewerReducerTest {
    private fun page(id: String) = Page(id, "d", 0, "", "", "", 1, 1, PageEdits())
    private val state = ViewerState(pages = listOf("1", "2", "3").map(::page))

    private fun drag(id: String, onto: String) = reduceViewer(state, ViewerEvent.PageDragged(id, onto)).pages.map { it.id }

    @Test
    fun draggedPageTakesTheTargetPlace() {
        assertEquals(listOf("2", "3", "1"), drag("1", "3"))
        assertEquals(listOf("3", "1", "2"), drag("3", "1"))
    }

    @Test
    fun unknownPageChangesNothing() = assertEquals(listOf("1", "2", "3"), drag("9", "1"))

    @Test
    fun aStoredPageStopsWaiting() {
        val importing = reduceViewer(ViewerState(), ViewerEvent.ImportAdvanced(emptyList(), listOf("1", "2").map { WaitingPage(it, "") }))
        val stored = reduceViewer(importing, ViewerEvent.PagesLoaded(listOf(page("1"))))
        assertEquals(listOf("1"), stored.pages.map { it.id })
        assertEquals(listOf("2"), stored.waiting.map { it.id })
    }
}
