package io.github.chayanforyou.rescanner.domain

import io.github.chayanforyou.rescanner.domain.usecase.CopyCards
import io.github.chayanforyou.rescanner.domain.usecase.CopyPages
import io.github.chayanforyou.rescanner.domain.usecase.EditPage
import io.github.chayanforyou.rescanner.domain.usecase.ExportDocument
import io.github.chayanforyou.rescanner.domain.usecase.ExportText
import io.github.chayanforyou.rescanner.domain.usecase.ImportImages
import io.github.chayanforyou.rescanner.domain.usecase.MakeCollage
import io.github.chayanforyou.rescanner.domain.usecase.MergeDocuments
import io.github.chayanforyou.rescanner.domain.usecase.PageImports
import io.github.chayanforyou.rescanner.domain.usecase.ReadPageText
import io.github.chayanforyou.rescanner.domain.usecase.RenderPage
import io.github.chayanforyou.rescanner.domain.usecase.RenderPreview
import io.github.chayanforyou.rescanner.domain.usecase.ReplacePage
import org.koin.dsl.module

val domainModule = module {
    factory { RenderPage(get(), get(), get()) }
    factory { EditPage(get(), get()) }
    factory { ReplacePage(get()) }
    factory { RenderPreview(get(), get(), get()) }
    factory { ReadPageText(get(), get()) }
    factory { ExportText(get(), get()) }
    factory { ExportDocument(get(), get(), get(), get()) }
    factory { ImportImages(get(), get(), get(), get(), get(), get(), get(), get()) }
    factory { CopyCards(get(), get(), get(), get(), get()) }
    factory { MakeCollage(get(), get(), get(), get(), get()) }
    factory { CopyPages(get(), get(), get(), get()) }
    factory { MergeDocuments(get(), get()) }
    single { PageImports(get(), get(), get(), get(), get()) }
}
