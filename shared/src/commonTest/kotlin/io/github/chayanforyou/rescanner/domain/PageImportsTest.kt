package io.github.chayanforyou.rescanner.domain

import io.github.chayanforyou.rescanner.domain.engine.CameraFrame
import io.github.chayanforyou.rescanner.domain.engine.Detection
import io.github.chayanforyou.rescanner.domain.engine.ImageSize
import io.github.chayanforyou.rescanner.domain.engine.ScanEngine
import io.github.chayanforyou.rescanner.domain.model.AppSettings
import io.github.chayanforyou.rescanner.domain.model.Document
import io.github.chayanforyou.rescanner.domain.model.Page
import io.github.chayanforyou.rescanner.domain.model.PageEdits
import io.github.chayanforyou.rescanner.domain.model.Quad
import io.github.chayanforyou.rescanner.domain.repository.AppClock
import io.github.chayanforyou.rescanner.domain.repository.DocumentRepository
import io.github.chayanforyou.rescanner.domain.repository.IdGenerator
import io.github.chayanforyou.rescanner.domain.repository.ImageImporter
import io.github.chayanforyou.rescanner.domain.repository.ImageStore
import io.github.chayanforyou.rescanner.domain.repository.SettingsRepository
import io.github.chayanforyou.rescanner.domain.repository.SourcePage
import io.github.chayanforyou.rescanner.domain.usecase.ImportImages
import io.github.chayanforyou.rescanner.domain.usecase.OpenedImport
import io.github.chayanforyou.rescanner.domain.usecase.PageImports
import io.github.chayanforyou.rescanner.domain.usecase.RenderPage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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

private const val PAGE_MILLIS = 100L
private const val UNREADABLE = "unreadable"

class PageImportsTest {
    private val documents = FakeDocuments()

    private fun TestScope.pageImports(): PageImports {
        var lastId = 0
        val ids = object : IdGenerator {
            override fun newId() = "id${lastId++}"
        }
        val clock = object : AppClock {
            override fun now() = 0L
            override fun newDocumentTitle() = "New"
        }
        val importImages = ImportImages(documents, FakeImporter, FakeImages, FakeEngine, RenderPage(FakeEngine, FakeImages), FakeSettings, ids, clock)
        return PageImports(documents, importImages, FakeImporter, clock, StandardTestDispatcher(testScheduler))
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

private class FakeDocuments : DocumentRepository {
    private val stored = MutableStateFlow<Map<String, List<Page>>>(emptyMap())
    var appended = 0
        private set

    override fun observeDocument(id: String): Flow<Document?> =
        stored.map { all -> all[id]?.let { Document(id, "New", null, 0, 0, it.size, null, emptyList()) } }
    override fun observePages(documentId: String) = stored.map { it[documentId].orEmpty() }
    override suspend fun pages(documentId: String) = stored.value[documentId].orEmpty()
    override suspend fun createDocument(title: String, folderId: String?): String = "document of $title".also { stored.value += it to emptyList() }
    override suspend fun delete(ids: Set<String>) { stored.value -= ids }
    override suspend fun appendPage(page: Page) {
        appended++
        stored.value += page.documentId to pages(page.documentId) + page
    }

    override fun observeDocuments() = error("Not used")
    override suspend fun document(id: String) = error("Not used")
    override suspend fun page(id: String) = error("Not used")
    override suspend fun rename(id: String, title: String) = error("Not used")
    override suspend fun moveToFolder(ids: Set<String>, folderId: String?) = error("Not used")
    override suspend fun setTags(id: String, tags: List<String>) = error("Not used")
    override suspend fun updatePage(page: Page) = error("Not used")
    override suspend fun reorderPages(documentId: String, orderedIds: List<String>) = error("Not used")
    override suspend fun deletePage(id: String) = error("Not used")
}

private object FakeImporter : ImageImporter {
    override suspend fun pdfTitle(sourceUri: String) = if (sourceUri.endsWith(".pdf")) sourceUri.removeSuffix(".pdf") else null
    override suspend fun pagesOf(sourceUri: String, workingCopy: String) = listOf(SourcePage(sourceUri, isPhoto = true))
    override suspend fun import(sourceUri: String, targetPath: String) {
        delay(PAGE_MILLIS)
        check(sourceUri != UNREADABLE)
    }
}

private object FakeEngine : ScanEngine {
    override suspend fun detectPage(imagePath: String) = Detection(Quad.Full, 1f)
    override suspend fun detectPage(frame: CameraFrame) = error("Not used")
    override suspend fun render(sourcePath: String, targetPath: String, edits: PageEdits, maxSide: Int, jpegQuality: Int) = ImageSize(1, 1)
    override suspend fun recompress(sourcePath: String, targetPath: String, maxSide: Int, jpegQuality: Int) = ImageSize(1, 1)
}

private object FakeImages : ImageStore {
    override fun newOriginalPath(documentId: String, pageId: String) = "$pageId-original"
    override fun newRenderPath(documentId: String, pageId: String) = "$pageId-render"
    override fun newThumbnailPath(documentId: String, pageId: String) = "$pageId-thumbnail"
    override fun previewPath(name: String) = name
    override fun exportPath(fileName: String) = fileName
    override fun read(path: String) = ByteArray(0)
    override fun write(path: String, bytes: ByteArray) = Unit
    override fun size(path: String) = 0L
    override fun delete(path: String) = Unit
    override fun clearPreviews() = Unit
    override fun clearExports() = Unit
}

private object FakeSettings : SettingsRepository {
    override val settings = MutableStateFlow(AppSettings())
    override fun update(transform: (AppSettings) -> AppSettings) = Unit
}
