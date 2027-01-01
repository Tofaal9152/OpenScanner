package io.github.chayanforyou.scanner.domain.usecase

import io.github.chayanforyou.scanner.domain.engine.TextReader
import io.github.chayanforyou.scanner.domain.model.Page
import io.github.chayanforyou.scanner.domain.model.PageText
import io.github.chayanforyou.scanner.domain.model.ScanFilter
import io.github.chayanforyou.scanner.domain.model.TextLanguage
import io.github.chayanforyou.scanner.domain.model.TextLine

/** Reads from the page without its filter, which could have thinned or removed letters. No languages means those of the phone. */
class ReadPageText(
    private val renderPreview: RenderPreview,
    private val reader: TextReader,
    private val phoneLanguageTags: () -> List<String>,
) {
    suspend operator fun invoke(page: Page, languages: Set<TextLanguage>, onProgress: (percent: Int) -> Unit): PageText =
        PageText.of(lines(page, languages, onProgress))

    suspend fun lines(page: Page, languages: Set<TextLanguage>, onProgress: (percent: Int) -> Unit): List<TextLine> {
        val image = renderPreview(page, ScanFilter.Original, details = 0, READING_SIDE)
        return reader.read(image, languages.ifEmpty { TextLanguage.automatic(phoneLanguageTags()) }, onProgress)
    }

    private companion object {
        const val READING_SIDE = 3000
    }
}
