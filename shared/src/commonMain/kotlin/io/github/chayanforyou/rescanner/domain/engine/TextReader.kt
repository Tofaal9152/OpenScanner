package io.github.chayanforyou.rescanner.domain.engine

import io.github.chayanforyou.rescanner.domain.model.TextLanguage
import io.github.chayanforyou.rescanner.domain.model.TextLine

/** Reads the text in an image, on the device. */
interface TextReader {
    suspend fun read(imagePath: String, languages: Set<TextLanguage>, onProgress: (percent: Int) -> Unit): List<TextLine>
}
