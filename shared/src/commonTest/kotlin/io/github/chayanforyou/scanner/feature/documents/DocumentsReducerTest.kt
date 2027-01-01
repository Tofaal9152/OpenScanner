package io.github.chayanforyou.scanner.feature.documents

import io.github.chayanforyou.scanner.domain.model.Document
import io.github.chayanforyou.scanner.domain.model.DocumentSort
import kotlin.test.Test
import kotlin.test.assertEquals

class DocumentsReducerTest {
    private fun doc(id: String, folder: String? = null, pages: Int = 1, tags: List<String> = emptyList()) =
        Document(id, "Doc $id", folder, 0, id.hashCode().toLong(), pages, null, tags)

    private val state = listOf(doc("b"), doc("a", tags = listOf("Tax")), doc("c", folder = "f"), doc("d", pages = 0))
        .let { reduceDocuments(DocumentsState(sort = DocumentSort.NameAscending), DocumentsEvent.DocumentsLoaded(it)) }

    private fun DocumentsState.ids() = visible.map { it.id }

    @Test
    fun sortsBothWays() {
        fun sorted(sort: DocumentSort) = reduceDocuments(state, DocumentsEvent.SortChosen(sort)).ids()
        assertEquals(listOf("b", "a"), sorted(DocumentSort.NameDescending))
        assertEquals(listOf("a", "b"), sorted(DocumentSort.UpdatedOldest))
        assertEquals(listOf("b", "a"), sorted(DocumentSort.UpdatedNewest))
    }

    @Test
    fun topLevelHidesFiledAndEmptyDocuments() = assertEquals(listOf("a", "b"), state.ids())

    @Test
    fun folderShowsOnlyItsOwn() = assertEquals(listOf("c"), state.copy(folderId = "f").ids())

    @Test
    fun searchCoversFoldersAndTags() {
        assertEquals(listOf("a", "b", "c"), reduceDocuments(state, DocumentsEvent.QueryChanged("doc")).ids())
        assertEquals(listOf("a"), reduceDocuments(state, DocumentsEvent.QueryChanged(" tax ")).ids())
    }

    @Test
    fun selectionForgetsDeletedDocuments() {
        val selected = listOf("a", "b").fold(state) { s, id -> reduceDocuments(s, DocumentsEvent.SelectionToggled(id)) }
        assertEquals(setOf("a"), reduceDocuments(selected, DocumentsEvent.DocumentsLoaded(listOf(doc("a")))).selection)
    }

    @Test
    fun selectingCanStartEmptyAndSelectAllTurnsAround() {
        val started = reduceDocuments(state, DocumentsEvent.SelectionStarted)
        assertEquals(true to emptySet(), started.selecting to started.selection)
        val all = reduceDocuments(started, DocumentsEvent.AllSelected)
        assertEquals(setOf("a", "b"), all.selection)
        assertEquals(emptySet(), reduceDocuments(all, DocumentsEvent.AllSelected).selection)
        assertEquals(false, reduceDocuments(all, DocumentsEvent.SelectionCleared).selecting)
    }
}
