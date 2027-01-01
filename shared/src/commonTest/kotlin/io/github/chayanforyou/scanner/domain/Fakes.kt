package io.github.chayanforyou.scanner.domain

import io.github.chayanforyou.scanner.domain.engine.CameraFrame
import io.github.chayanforyou.scanner.domain.engine.Detection
import io.github.chayanforyou.scanner.domain.engine.ImageSize
import io.github.chayanforyou.scanner.domain.engine.MarkPainter
import io.github.chayanforyou.scanner.domain.engine.ScanEngine
import io.github.chayanforyou.scanner.domain.model.AppSettings
import io.github.chayanforyou.scanner.domain.model.Document
import io.github.chayanforyou.scanner.domain.model.Mark
import io.github.chayanforyou.scanner.domain.model.Page
import io.github.chayanforyou.scanner.domain.model.PageEdits
import io.github.chayanforyou.scanner.domain.model.Quad
import io.github.chayanforyou.scanner.domain.repository.AppClock
import io.github.chayanforyou.scanner.domain.repository.DocumentRepository
import io.github.chayanforyou.scanner.domain.repository.IdGenerator
import io.github.chayanforyou.scanner.domain.repository.ImageImporter
import io.github.chayanforyou.scanner.domain.repository.ImageStore
import io.github.chayanforyou.scanner.domain.repository.SettingsRepository
import io.github.chayanforyou.scanner.domain.repository.SourcePage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

internal const val PAGE_MILLIS = 100L
internal const val UNREADABLE = "unreadable"

internal class CountingIds : IdGenerator {
    private var last = 0
    override fun newId() = "id${last++}"
}

internal object FakeClock : AppClock {
    override fun now() = 0L
    override fun newDocumentTitle(name: String) = "New"
}

internal class FakeDocuments : DocumentRepository {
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
    override suspend fun document(id: String) = observeDocument(id).first()
    override suspend fun page(id: String) = stored.value.values.flatten().firstOrNull { it.id == id }
    override suspend fun drafts() = stored.value.values.flatten().filter { it.isDraft }
    override suspend fun rename(id: String, title: String) = error("Not used")
    override suspend fun moveToFolder(ids: Set<String>, folderId: String?) = error("Not used")
    override suspend fun setTags(id: String, tags: List<String>) = Unit
    override suspend fun updatePage(page: Page) {
        stored.value += page.documentId to pages(page.documentId).map { if (it.id == page.id) page else it }
    }
    override suspend fun reorderPages(documentId: String, orderedIds: List<String>) = error("Not used")
    override suspend fun deletePage(id: String) = error("Not used")
}

internal object FakeImporter : ImageImporter {
    override suspend fun pdfTitle(sourceUri: String) = if (sourceUri.endsWith(".pdf")) sourceUri.removeSuffix(".pdf") else null
    override suspend fun pagesOf(sourceUri: String, workingCopy: String) = listOf(SourcePage(sourceUri, isPhoto = true))
    override suspend fun import(sourceUri: String, targetPath: String) {
        delay(PAGE_MILLIS)
        check(sourceUri != UNREADABLE)
    }
}

internal object FakeEngine : ScanEngine {
    override suspend fun detectPage(imagePath: String) = Detection(Quad.Full, 1f)
    override suspend fun detectPage(frame: CameraFrame) = error("Not used")
    override suspend fun render(sourcePath: String, targetPath: String, edits: PageEdits, maxSide: Int, jpegQuality: Int) = ImageSize(1, 1)
    override suspend fun clearPaper(sourcePath: String, targetPath: String) = Unit
    override suspend fun recompress(sourcePath: String, targetPath: String, maxSide: Int, jpegQuality: Int) = ImageSize(1, 1)
}

internal object FakeImages : ImageStore {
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

internal object FakeSettings : SettingsRepository {
    override val settings = MutableStateFlow(AppSettings())
    override fun update(transform: (AppSettings) -> AppSettings) = Unit
}

internal object FakePainter : MarkPainter {
    override suspend fun paint(imagePath: String, marks: List<Mark>, jpegQuality: Int) = Unit
}
