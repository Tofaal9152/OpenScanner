package io.github.chayanforyou.rescanner.domain.usecase

import io.github.chayanforyou.rescanner.domain.engine.TextReader
import io.github.chayanforyou.rescanner.domain.model.Page
import io.github.chayanforyou.rescanner.domain.model.PageText
import io.github.chayanforyou.rescanner.domain.model.ScanFilter
import io.github.chayanforyou.rescanner.domain.model.TextLanguage

/** Reads from the page without its filter, which could have thinned or removed letters. No languages means all of them. */
class ReadPageText(private val renderPreview: RenderPreview, private val reader: TextReader) {
    suspend operator fun invoke(page: Page, languages: Set<TextLanguage>, onProgress: (percent: Int) -> Unit): PageText {
        val image = renderPreview(page, ScanFilter.Original, details = 0, READING_SIDE)
        return PageText.of(reader.read(image, languages.ifEmpty { TextLanguage.entries.toSet() }, onProgress))
    }

    private companion object {
        const val READING_SIDE = 3000
    }
}
