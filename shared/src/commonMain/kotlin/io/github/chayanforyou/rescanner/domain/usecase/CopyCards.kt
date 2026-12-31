package io.github.chayanforyou.rescanner.domain.usecase

import io.github.chayanforyou.rescanner.domain.engine.ScanEngine
import io.github.chayanforyou.rescanner.domain.engine.SheetPainter
import io.github.chayanforyou.rescanner.domain.model.CardKind
import io.github.chayanforyou.rescanner.domain.model.PageEdits
import io.github.chayanforyou.rescanner.domain.model.ScanFilter
import io.github.chayanforyou.rescanner.domain.pdf.readJpegInfo
import io.github.chayanforyou.rescanner.domain.repository.IdGenerator
import io.github.chayanforyou.rescanner.domain.repository.ImageImporter
import io.github.chayanforyou.rescanner.domain.repository.ImageStore

private const val CARD_SIDE = 1800

/** Cuts the card out of each photo and puts all sides on one A4 sheet. Returns the image of the sheet. */
class CopyCards(
    private val importer: ImageImporter,
    private val engine: ScanEngine,
    private val images: ImageStore,
    private val painter: SheetPainter,
    private val ids: IdGenerator,
) {
    suspend operator fun invoke(photos: List<String>, card: CardKind): String {
        val working = mutableListOf<String>()
        fun workingPath() = images.previewPath("card_${ids.newId()}.jpg").also { working += it }
        try {
            val cards = photos.map { photo ->
                val upright = workingPath()
                importer.import(photo, upright)
                val aspect = readJpegInfo(images.read(upright)).run { width.toFloat() / height }
                val quad = card.cut(engine.detectPage(upright).takeIf { it.found }?.quad, aspect)
                workingPath().also { engine.render(upright, it, PageEdits(quad = quad, filter = ScanFilter.Original), CARD_SIDE, 95) }
            }
            return images.previewPath("sheet_${ids.newId()}.jpg").also { painter.paintSheet(it, card.onSheet(cards)) }
        } finally {
            working.forEach(images::delete)
        }
    }
}
