package io.github.chayanforyou.openscanner.engine

import io.github.chayanforyou.openscanner.domain.engine.ScanEngineException
import io.github.chayanforyou.openscanner.engine.nativelib.NativeScanCore

internal actual fun readTextNatively(imagePath: String, dataFolder: String, languages: String, progress: ReadingProgress): String = try {
    NativeScanCore.readText(imagePath, dataFolder, languages, progress).decodeToString()
} catch (e: RuntimeException) {
    throw ScanEngineException(e.message ?: "The text could not be read")
}
