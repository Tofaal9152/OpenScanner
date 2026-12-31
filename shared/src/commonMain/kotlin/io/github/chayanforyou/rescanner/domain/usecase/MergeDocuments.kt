package io.github.chayanforyou.rescanner.domain.usecase

import io.github.chayanforyou.rescanner.domain.model.Page
import io.github.chayanforyou.rescanner.domain.repository.AppClock
import io.github.chayanforyou.rescanner.domain.repository.DocumentRepository
import io.github.chayanforyou.rescanner.domain.repository.IdGenerator
import io.github.chayanforyou.rescanner.domain.repository.ImageStore
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** Copies the pages of several documents into a new one, in the given order. */
class MergeDocuments(
    private val documents: DocumentRepository,
    private val images: ImageStore,
    private val ids: IdGenerator,
    private val clock: AppClock,
) {
    suspend operator fun invoke(documentIds: List<String>, folderId: String?, keepOriginals: Boolean): String {
        val sources = documentIds.mapNotNull { documents.document(it) }
        val merged = documents.createDocument(clock.newDocumentTitle(), folderId)
        try {
            sources.flatMap { documents.pages(it.id) }.forEach { documents.appendPage(copy(it, merged)) }
            documents.setTags(merged, sources.flatMap { it.tags })
        } catch (e: Throwable) {
            withContext(NonCancellable) { documents.delete(setOf(merged)) }
            throw e
        }
        if (!keepOriginals) documents.delete(sources.mapTo(mutableSetOf()) { it.id })
        return merged
    }

    private fun copy(page: Page, documentId: String): Page {
        val id = ids.newId()
        fun copied(from: String, to: String) = to.also { images.write(it, images.read(from)) }
        return page.copy(
            id = id,
            documentId = documentId,
            originalPath = copied(page.originalPath, images.newOriginalPath(documentId, id)),
            processedPath = copied(page.processedPath, images.newRenderPath(documentId, id)),
            thumbnailPath = copied(page.thumbnailPath, images.newThumbnailPath(documentId, id)),
        )
    }
}
