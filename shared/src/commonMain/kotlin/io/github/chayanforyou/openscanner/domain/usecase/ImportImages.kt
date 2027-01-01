package io.github.chayanforyou.openscanner.domain.usecase

import io.github.chayanforyou.openscanner.domain.engine.ScanEngine
import io.github.chayanforyou.openscanner.domain.model.NormPoint
import io.github.chayanforyou.openscanner.domain.model.Page
import io.github.chayanforyou.openscanner.domain.model.PageEdits
import io.github.chayanforyou.openscanner.domain.model.Quad
import io.github.chayanforyou.openscanner.domain.model.ScanFilter
import io.github.chayanforyou.openscanner.domain.pdf.readJpegInfo
import io.github.chayanforyou.openscanner.domain.repository.AppClock
import io.github.chayanforyou.openscanner.domain.repository.DocumentRepository
import io.github.chayanforyou.openscanner.domain.repository.IdGenerator
import io.github.chayanforyou.openscanner.domain.repository.ImageImporter
import io.github.chayanforyou.openscanner.domain.repository.ImageStore
import io.github.chayanforyou.openscanner.domain.repository.SettingsRepository
import io.github.chayanforyou.openscanner.domain.repository.SourcePage
import kotlin.math.hypot
import kotlinx.coroutines.CancellationException

/** A page still to be imported. It keeps [id] once it is stored. */
data class WaitingPage(val id: String, val source: String)

/** What a photo shows, and so how it is cut. */
enum class PhotoContent { Page, OpenBook, AsItIs }

/** What the user or the task already settled; the rest is found or comes from the settings. */
data class PhotoCut(val quad: Quad? = null, val filter: ScanFilter? = null)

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
        content: PhotoContent = PhotoContent.Page,
        cut: PhotoCut = PhotoCut(),
        title: String? = null,
        onWaiting: (List<WaitingPage>) -> Unit = {},
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): ImportResult {
        val workingCopies = sources.map { images.previewPath("import_${ids.newId()}.pdf") }
        try {
            return importPages(sources.zip(workingCopies).flatMap { (source, copy) -> pagesOf(source, copy) }, intoDocument, folderId, content, cut, title, onWaiting, onProgress)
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
        content: PhotoContent,
        cut: PhotoCut,
        title: String?,
        onWaiting: (List<WaitingPage>) -> Unit,
        onProgress: (done: Int, total: Int) -> Unit,
    ): ImportResult {
        var documentId = intoDocument
        var failed = 0
        val imported = mutableListOf<String>()
        val waiting = sources.map { WaitingPage(ids.newId(), it.uri) }
        onWaiting(waiting)
        sources.forEachIndexed { index, source ->
            // A new document is only created once a first image decodes, so a failed import leaves nothing behind.
            val pageId = waiting[index].id
            val staged = images.previewPath("import_$pageId.jpg")
            try {
                importer.import(source.uri, staged)
                val cuts = if (source.isPhoto && content != PhotoContent.AsItIs) cutPhoto(staged, content, cut) else listOf(PageEdits(filter = ScanFilter.Original))
                val target = documentId
                    ?: documents.createDocument(title ?: clock.newDocumentTitle(), folderId).also { documentId = it }
                cuts.forEachIndexed { part, edits ->
                    val id = if (part == 0) pageId else ids.newId()
                    documents.appendPage(newPage(id, target, staged, edits))
                    imported += id
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // One unreadable image must not lose the others.
                failed++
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
        return ImportResult(documentId, imported, failed, sources.size)
    }

    private suspend fun cutPhoto(path: String, content: PhotoContent, cut: PhotoCut): List<PageEdits> {
        val prefs = settings.settings.value
        val quad = cut.quad ?: if (prefs.autoCrop) engine.detectPage(path).quad else Quad.Full
        val whole = PageEdits(quad = quad, filter = cut.filter ?: prefs.defaultFilter)
        return if (content == PhotoContent.OpenBook) whole.bookPages(readJpegInfo(images.read(path)).run { width.toFloat() / height }) else listOf(whole)
    }

    private suspend fun newPage(id: String, documentId: String, source: String, edits: PageEdits): Page {
        val original = images.newOriginalPath(documentId, id)
        images.write(original, images.read(source))
        return renderPage(Page(id, documentId, position = 0, original, processedPath = "", thumbnailPath = "", width = 0, height = 0, edits))
    }
}

/** An open book is wider than high. If it is not in the photo, the phone was held sideways with its top to the left. */
internal fun PageEdits.bookPages(photoAspect: Float): List<PageEdits> {
    fun length(a: NormPoint, b: NormPoint) = hypot((a.x - b.x) * photoAspect, a.y - b.y)
    val sideways = quad.run { length(topLeft, topRight) + length(bottomLeft, bottomRight) < length(topLeft, bottomLeft) + length(topRight, bottomRight) }
    if (!sideways) return quad.halves().toList().map { copy(quad = it) }
    val upright = quad.rotated(SIDEWAYS_TURNS).halves()
    return upright.toList().map { copy(quad = it.rotated(4 - SIDEWAYS_TURNS), quarterTurns = SIDEWAYS_TURNS) }
}

private const val SIDEWAYS_TURNS = 3
