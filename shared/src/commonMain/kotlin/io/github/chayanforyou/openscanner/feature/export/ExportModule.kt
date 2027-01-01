package io.github.chayanforyou.openscanner.feature.export

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val exportModule = module {
    viewModel { p -> ExportViewModel(p[0], p[1], p[2], get(), get(), get()) }
}
