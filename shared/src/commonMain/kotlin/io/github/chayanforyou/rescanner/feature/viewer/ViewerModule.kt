package io.github.chayanforyou.rescanner.feature.viewer

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val viewerModule = module {
    viewModel { p -> ViewerViewModel(p[0], get(), get(), get()) }
}
