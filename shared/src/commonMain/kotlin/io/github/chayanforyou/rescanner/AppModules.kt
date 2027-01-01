package io.github.chayanforyou.rescanner

import io.github.chayanforyou.rescanner.data.dataModule
import io.github.chayanforyou.rescanner.domain.domainModule
import io.github.chayanforyou.rescanner.domain.repository.ImageStore
import io.github.chayanforyou.rescanner.engine.engineModule
import io.github.chayanforyou.rescanner.feature.camera.cameraModule
import io.github.chayanforyou.rescanner.feature.collage.collageModule
import io.github.chayanforyou.rescanner.feature.crop.cropModule
import io.github.chayanforyou.rescanner.feature.documents.documentsModule
import io.github.chayanforyou.rescanner.feature.enhance.enhanceModule
import io.github.chayanforyou.rescanner.feature.export.exportModule
import io.github.chayanforyou.rescanner.feature.importing.importModule
import io.github.chayanforyou.rescanner.feature.markup.markupModule
import io.github.chayanforyou.rescanner.feature.pdftools.pdfToolsModule
import io.github.chayanforyou.rescanner.feature.settings.settingsModule
import io.github.chayanforyou.rescanner.feature.text.textModule
import io.github.chayanforyou.rescanner.feature.viewer.viewerModule
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration

/** Starts dependency injection once per process and drops previews and exports left by the last run. */
fun startReScanner(platform: KoinAppDeclaration = {}) {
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
    }
}
