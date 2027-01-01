package io.github.chayanforyou.openscanner.engine

import io.github.chayanforyou.openscanner.domain.engine.ScanEngine
import io.github.chayanforyou.openscanner.domain.engine.TextReader
import okio.FileSystem
import okio.SYSTEM
import org.koin.dsl.module

expect fun createScanEngine(): ScanEngine

val engineModule = module {
    single<ScanEngine> { createScanEngine() }
    single<TextReader> { TesseractReader(LanguageData(get(), FileSystem.SYSTEM)) }
}
