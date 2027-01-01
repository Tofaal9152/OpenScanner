package io.github.chayanforyou.rescanner.engine

import io.github.chayanforyou.rescanner.domain.engine.ScanEngineException
import io.github.chayanforyou.rescanner.engine.nativelib.NativeScanCore

internal actual fun readTextNatively(imagePath: String, dataFolder: String, languages: String, progress: ReadingProgress): String = try {
    NativeScanCore.readText(imagePath, dataFolder, languages, progress).decodeToString()
} catch (e: RuntimeException) {
    throw ScanEngineException(e.message ?: "The text could not be read")
}
