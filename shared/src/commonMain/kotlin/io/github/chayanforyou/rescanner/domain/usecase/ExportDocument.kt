package io.github.chayanforyou.rescanner.domain.usecase

import io.github.chayanforyou.rescanner.domain.engine.ScanEngine
import io.github.chayanforyou.rescanner.domain.model.ExportFormat
import io.github.chayanforyou.rescanner.domain.model.ExportQuality
import io.github.chayanforyou.rescanner.domain.model.ExportedFile
import io.github.chayanforyou.rescanner.domain.model.PageSize
import io.github.chayanforyou.rescanner.domain.pdf.PdfWriter
import io.github.chayanforyou.rescanner.domain.repository.DocumentRepository
import io.github.chayanforyou.rescanner.domain.repository.ImageStore

data class ExportRequest(
    val documentId: String,
    val format: ExportFormat,
    val pageSize: PageSize,
    val quality: ExportQuality,
)

class ExportDocument(
    private val documents: DocumentRepository,
    private val images: ImageStore,
    private val engine: ScanEngine,
) {
    suspend operator fun invoke(request: ExportRequest, onProgress: (done: Int) -> Unit = {}): List<ExportedFile> {
        val document = requireNotNull(documents.document(request.documentId)) { "Document no longer exists" }
        val pages = documents.pages(request.documentId)
        require(pages.isNotEmpty()) { "Document has no pages" }
        val name = safeFileName(document.title)
        images.clearExports()

        return when (request.format) {
            ExportFormat.Pdf -> {
                val writer = PdfWriter(document.title)
                pages.forEachIndexed { i, page ->
                    writer.addJpegPage(images.read(sized(page.processedPath, page.id, request.quality)), request.pageSize)
                    onProgress(i + 1)
                }
                val path = images.exportPath("$name.pdf")
                images.write(path, writer.finish())
                listOf(ExportedFile(path, "application/pdf", images.size(path)))
            }

            ExportFormat.Jpeg -> pages.mapIndexed { i, page ->
                val suffix = if (pages.size > 1) "_${(i + 1).toString().padStart(2, '0')}" else ""
                val path = images.exportPath("$name$suffix.jpg")
                images.write(path, images.read(sized(page.processedPath, page.id, request.quality)))
                onProgress(i + 1)
                ExportedFile(path, "image/jpeg", images.size(path))
            }
        }
    }

    /** High quality embeds the page JPEG untouched, so nothing is lost to a second compression. */
    private suspend fun sized(path: String, pageId: String, quality: ExportQuality): String {
        if (quality.maxSide == 0) return path
        val target = images.previewPath("export_$pageId.jpg")
        engine.recompress(path, target, quality.maxSide, quality.jpegQuality)
        return target
    }
}

internal fun safeFileName(title: String): String =
    title.map { if (it in "\\/:*?\"<>|" || it < ' ') '_' else it }
        .joinToString("")
        .trim(' ', '.')
        .take(80)
        .ifEmpty { "Scan" }
