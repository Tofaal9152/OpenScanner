package io.github.chayanforyou.scanner

import io.github.chayanforyou.scanner.data.dataModule
import io.github.chayanforyou.scanner.domain.domainModule
import io.github.chayanforyou.scanner.domain.repository.ImageStore
import io.github.chayanforyou.scanner.engine.engineModule
import io.github.chayanforyou.scanner.feature.camera.cameraModule
import io.github.chayanforyou.scanner.feature.collage.collageModule
import io.github.chayanforyou.scanner.feature.crop.cropModule
import io.github.chayanforyou.scanner.feature.documents.documentsModule
import io.github.chayanforyou.scanner.feature.enhance.enhanceModule
import io.github.chayanforyou.scanner.feature.export.exportModule
import io.github.chayanforyou.scanner.feature.importing.importModule
import io.github.chayanforyou.scanner.feature.markup.markupModule
import io.github.chayanforyou.scanner.feature.pdftools.pdfToolsModule
import io.github.chayanforyou.scanner.feature.settings.settingsModule
import io.github.chayanforyou.scanner.feature.text.textModule
import io.github.chayanforyou.scanner.feature.viewer.viewerModule
import kotlinx.coroutines.CoroutineDispatcher
import io.github.chayanforyou.scanner.domain.usecase.FinishDrafts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration

/** Starts dependency injection once per process and drops previews and exports left by the last run. */
fun startApp(platform: KoinAppDeclaration = {}) {
    val koin = startKoin {
        platform()
        modules(
            domainModule, dataModule, engineModule,
            documentsModule, cameraModule, cropModule, enhanceModule, viewerModule, markupModule, textModule, collageModule, pdfToolsModule, exportModule, settingsModule, importModule,
        )
    }.koin
    val images = koin.get<ImageStore>()
    CoroutineScope(koin.get<CoroutineDispatcher>()).launch {
        images.clearPreviews()
        images.clearExports()
        koin.get<FinishDrafts>().inBackground()
    }
}
