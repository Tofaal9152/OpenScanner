package io.github.chayanforyou.rescanner.domain.usecase

import io.github.chayanforyou.rescanner.domain.engine.SheetPainter
import io.github.chayanforyou.rescanner.domain.model.CollageLayout
import io.github.chayanforyou.rescanner.domain.repository.DocumentRepository
import io.github.chayanforyou.rescanner.domain.repository.IdGenerator
import io.github.chayanforyou.rescanner.domain.repository.ImageStore

/** Puts the pages of a document on A4 sheets, several to a sheet, and stores the sheets as a new document. */
class MakeCollage(
    private val documents: DocumentRepository,
    private val images: ImageStore,
    private val painter: SheetPainter,
    private val importImages: ImportImages,
    private val ids: IdGenerator,
) {
    suspend operator fun invoke(documentId: String, layout: CollageLayout): String? {
        val sheets = layout.sheets(documents.pages(documentId)).map { images.previewPath("sheet_${ids.newId()}.jpg") to it }
        try {
            sheets.forEach { (path, placed) -> painter.paintSheet(path, placed) }
            val folderId = documents.document(documentId)?.folderId
            return importImages(sheets.map { "file://${it.first}" }, folderId = folderId, content = PhotoContent.FinishedSheet).documentId
        } finally {
            sheets.forEach { images.delete(it.first) }
        }
    }
}
