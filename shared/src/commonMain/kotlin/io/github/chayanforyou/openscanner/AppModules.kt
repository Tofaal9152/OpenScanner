package io.github.chayanforyou.openscanner

import io.github.chayanforyou.openscanner.data.dataModule
import io.github.chayanforyou.openscanner.domain.domainModule
import io.github.chayanforyou.openscanner.domain.repository.ImageStore
import io.github.chayanforyou.openscanner.engine.engineModule
import io.github.chayanforyou.openscanner.feature.camera.cameraModule
import io.github.chayanforyou.openscanner.feature.collage.collageModule
import io.github.chayanforyou.openscanner.feature.crop.cropModule
import io.github.chayanforyou.openscanner.feature.documents.documentsModule
import io.github.chayanforyou.openscanner.feature.enhance.enhanceModule
import io.github.chayanforyou.openscanner.feature.export.exportModule
import io.github.chayanforyou.openscanner.feature.importing.importModule
import io.github.chayanforyou.openscanner.feature.markup.markupModule
import io.github.chayanforyou.openscanner.feature.pdftools.pdfToolsModule
import io.github.chayanforyou.openscanner.feature.settings.settingsModule
import io.github.chayanforyou.openscanner.feature.text.textModule
import io.github.chayanforyou.openscanner.feature.viewer.viewerModule
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration

/** Starts dependency injection once per process and drops previews and exports left by the last run. */
fun startOpenScanner(platform: KoinAppDeclaration = {}) {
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
