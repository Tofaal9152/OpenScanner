package io.github.chayanforyou.openscanner.domain.usecase

import io.github.chayanforyou.openscanner.domain.engine.TextReader
import io.github.chayanforyou.openscanner.domain.model.Page
import io.github.chayanforyou.openscanner.domain.model.PageText
import io.github.chayanforyou.openscanner.domain.model.ScanFilter
import io.github.chayanforyou.openscanner.domain.model.TextLanguage
import io.github.chayanforyou.openscanner.domain.model.TextLine

/** Reads from the page without its filter, which could have thinned or removed letters. No languages means all of them. */
class ReadPageText(private val renderPreview: RenderPreview, private val reader: TextReader) {
    suspend operator fun invoke(page: Page, languages: Set<TextLanguage>, onProgress: (percent: Int) -> Unit): PageText =
        PageText.of(lines(page, languages, onProgress))

    suspend fun lines(page: Page, languages: Set<TextLanguage>, onProgress: (percent: Int) -> Unit): List<TextLine> {
        val image = renderPreview(page, ScanFilter.Original, details = 0, READING_SIDE)
        return reader.read(image, languages.ifEmpty { TextLanguage.entries.toSet() }, onProgress)
    }

    private companion object {
        const val READING_SIDE = 3000
    }
}
