package io.github.chayanforyou.scanner.domain.engine

import io.github.chayanforyou.scanner.domain.model.TextLanguage
import io.github.chayanforyou.scanner.domain.model.TextLine

/** Reads the text in an image, on the device. */
interface TextReader {
    suspend fun read(imagePath: String, languages: Set<TextLanguage>, onProgress: (percent: Int) -> Unit): List<TextLine>
}
