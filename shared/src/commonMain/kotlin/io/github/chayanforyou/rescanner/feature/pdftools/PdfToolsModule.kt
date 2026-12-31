package io.github.chayanforyou.rescanner.feature.pdftools

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val pdfToolsModule = module {
    viewModel { p -> ExtractViewModel(p.get(), get(), get()) }
}
