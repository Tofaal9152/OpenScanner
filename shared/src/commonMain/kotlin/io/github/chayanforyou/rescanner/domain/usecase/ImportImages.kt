package io.github.chayanforyou.rescanner.domain.usecase

import io.github.chayanforyou.rescanner.domain.engine.ScanEngine
import io.github.chayanforyou.rescanner.domain.model.Page
import io.github.chayanforyou.rescanner.domain.model.PageEdits
import io.github.chayanforyou.rescanner.domain.model.Quad
import io.github.chayanforyou.rescanner.domain.model.ScanFilter
import io.github.chayanforyou.rescanner.domain.repository.AppClock
import io.github.chayanforyou.rescanner.domain.repository.DocumentRepository
import io.github.chayanforyou.rescanner.domain.repository.IdGenerator
import io.github.chayanforyou.rescanner.domain.repository.ImageImporter
import io.github.chayanforyou.rescanner.domain.repository.ImageStore
import io.github.chayanforyou.rescanner.domain.repository.SettingsRepository
import io.github.chayanforyou.rescanner.domain.repository.SourcePage
import kotlinx.coroutines.CancellationException

/** A page still to be imported. It keeps [id] once it is stored. */
data class WaitingPage(val id: String, val source: String)

data class ImportResult(val documentId: String?, val pageIds: List<String>, val failed: Int, val total: Int)

class ImportImages(
    private val documents: DocumentRepository,
    private val importer: ImageImporter,
    private val images: ImageStore,
    private val engine: ScanEngine,
    private val renderPage: RenderPage,
    private val settings: SettingsRepository,
    private val ids: IdGenerator,
    private val clock: AppClock,
) {
    suspend operator fun invoke(
        sources: List<String>,
        intoDocument: String? = null,
        folderId: String? = null,
        onWaiting: (List<WaitingPage>) -> Unit = {},
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): ImportResult {
        val workingCopies = sources.map { images.previewPath("import_${ids.newId()}.pdf") }
        try {
            return importPages(sources.zip(workingCopies).flatMap { (source, copy) -> pagesOf(source, copy) }, intoDocument, folderId, onWaiting, onProgress)
        } finally {
            workingCopies.forEach(images::delete)
        }
    }

    private suspend fun pagesOf(source: String, workingCopy: String): List<SourcePage> = try {
        importer.pagesOf(source, workingCopy)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        listOf(SourcePage(source, isPhoto = true))  // Fails again below, where it is counted.
    }

    private suspend fun importPages(
        sources: List<SourcePage>,
        intoDocument: String?,
        folderId: String?,
        onWaiting: (List<WaitingPage>) -> Unit,
        onProgress: (done: Int, total: Int) -> Unit,
    ): ImportResult {
        var documentId = intoDocument
        val imported = mutableListOf<String>()
        val waiting = sources.map { WaitingPage(ids.newId(), it.uri) }
        onWaiting(waiting)
        sources.forEachIndexed { index, source ->
            // A new document is only created once a first image decodes, so a failed import leaves nothing behind.
            val pageId = waiting[index].id
            val staged = images.previewPath("import_$pageId.jpg")
            try {
                importer.import(source.uri, staged)
                val prefs = settings.settings.value
                val quad = if (prefs.autoCrop && source.isPhoto) engine.detectPage(staged).quad else Quad.Full
                val target = documentId
                    ?: documents.createDocument(clock.newDocumentTitle(), folderId).also { documentId = it }
                val original = images.newOriginalPath(target, pageId)
                images.write(original, images.read(staged))
                val page = renderPage(
                    Page(
                        id = pageId,
                        documentId = target,
                        position = 0,
                        originalPath = original,
                        processedPath = "",
                        thumbnailPath = "",
                        width = 0,
                        height = 0,
                        edits = PageEdits(quad = quad, filter = if (source.isPhoto) prefs.defaultFilter else ScanFilter.Original),
                    ),
                )
                documents.appendPage(page)
                imported += pageId
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Counted below as failed; one unreadable image must not lose the others.
            } finally {
                images.delete(staged)
            }
            onWaiting(waiting.drop(index + 1))
            onProgress(index + 1, sources.size)
        }
        if (imported.isEmpty() && intoDocument == null) {
            documentId?.let { documents.delete(setOf(it)) }
            documentId = null
        }
        return ImportResult(documentId, imported, sources.size - imported.size, sources.size)
    }
}
