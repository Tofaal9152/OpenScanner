package io.github.chayanforyou.rescanner.engine

import io.github.chayanforyou.rescanner.domain.engine.ScanEngine
import org.koin.dsl.module

expect fun createScanEngine(): ScanEngine

val engineModule = module {
    single<ScanEngine> { createScanEngine() }
}
