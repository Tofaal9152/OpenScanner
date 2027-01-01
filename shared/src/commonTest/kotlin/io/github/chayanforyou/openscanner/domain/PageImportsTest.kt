package io.github.chayanforyou.openscanner.domain

import io.github.chayanforyou.openscanner.domain.usecase.ImportImages
import io.github.chayanforyou.openscanner.domain.usecase.OpenedImport
import io.github.chayanforyou.openscanner.domain.usecase.PageImports
import io.github.chayanforyou.openscanner.domain.usecase.RenderPage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PageImportsTest {
    private val documents = FakeDocuments()

    private fun TestScope.pageImports(): PageImports {
        val importImages = ImportImages(documents, FakeImporter, FakeImages, FakeEngine, RenderPage(FakeEngine, FakeImages, FakePainter), FakeSettings, CountingIds(), FakeClock)
        return PageImports(documents, importImages, FakeImporter, FakeClock, StandardTestDispatcher(testScheduler))
    }

    @Test
    fun pagesStopWaitingOneByOne() = runTest {
        val imports = pageImports()
        val id = imports.start(listOf("a", "b"), folderId = null)!!.documentId
        assertEquals(listOf("a", "b"), imports.observe(id).first()?.waiting?.map { it.source })
        advanceTimeBy(PAGE_MILLIS)
        runCurrent()
        assertEquals(listOf("b"), imports.observe(id).first()?.waiting?.map { it.source })
        advanceUntilIdle()
        assertNull(imports.observe(id).first())
        assertEquals(2, documents.pages(id).size)
    }

    @Test
    fun aPdfOpensAsAListNamedAfterItsFile() = runTest {
        val opened = pageImports().start(listOf("Contract.pdf"), folderId = null)
        assertEquals(OpenedImport("document of Contract", asGrid = false), opened)
    }

    @Test
    fun aSinglePhotoIsNotOpened() = runTest { assertNull(pageImports().start(listOf("a"), folderId = null)) }

    @Test
    fun leavingDuringAnImportKeepsItsPages() = runTest {
        val imports = pageImports()
        val id = imports.start(listOf("a", "b"), folderId = null)!!.documentId
        imports.discardIfEmpty(id)
        advanceUntilIdle()
        assertEquals(2, documents.pages(id).size)
    }

    @Test
    fun deletingTheDocumentStopsItsImport() = runTest {
        val imports = pageImports()
        val id = imports.start(listOf("a", "b", "c"), folderId = null)!!.documentId
        advanceTimeBy(PAGE_MILLIS)
        runCurrent()
        documents.delete(setOf(id))
        advanceUntilIdle()
        assertEquals(1, documents.appended)
        assertNull(imports.observe(id).first())
    }

    @Test
    fun aDocumentThatGotNoPageGoesWhenItIsLeft() = runTest {
        val imports = pageImports()
        val id = imports.start(listOf(UNREADABLE, UNREADABLE), folderId = null)!!.documentId
        advanceUntilIdle()
        assertEquals(2, imports.observe(id).first()?.failure?.failed)
        imports.discardIfEmpty(id)
        advanceUntilIdle()
        assertNull(documents.observeDocument(id).first())
    }
}
