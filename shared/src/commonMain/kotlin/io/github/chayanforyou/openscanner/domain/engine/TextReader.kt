package io.github.chayanforyou.openscanner.domain.engine

import io.github.chayanforyou.openscanner.domain.model.TextLanguage
import io.github.chayanforyou.openscanner.domain.model.TextLine

/** Reads the text in an image, on the device. */
interface TextReader {
    suspend fun read(imagePath: String, languages: Set<TextLanguage>, onProgress: (percent: Int) -> Unit): List<TextLine>
}
