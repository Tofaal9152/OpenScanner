package io.github.chayanforyou.scanner.engine

import android.os.LocaleList
import io.github.chayanforyou.scanner.domain.engine.ScanEngineException
import io.github.chayanforyou.scanner.engine.nativelib.NativeScanCore

internal actual fun readTextNatively(imagePath: String, dataFolder: String, languages: String, progress: ReadingProgress): String = try {
    NativeScanCore.readText(imagePath, dataFolder, languages, progress).decodeToString()
} catch (e: RuntimeException) {
    throw ScanEngineException(e.message ?: "The text could not be read")
}

internal actual fun phoneLanguageTags(): List<String> = LocaleList.getDefault().toLanguageTags().split(',')
