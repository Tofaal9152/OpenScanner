package io.github.chayanforyou.scanner.feature.export

import androidx.lifecycle.viewModelScope
import io.github.chayanforyou.scanner.core.common.MviViewModel
import io.github.chayanforyou.scanner.core.common.attempt
import io.github.chayanforyou.scanner.domain.model.Destination
import io.github.chayanforyou.scanner.domain.model.Document
import io.github.chayanforyou.scanner.domain.model.ExportFormat
import io.github.chayanforyou.scanner.domain.model.ExportQuality
import io.github.chayanforyou.scanner.domain.model.ExportedFile
import io.github.chayanforyou.scanner.domain.model.Page
import io.github.chayanforyou.scanner.domain.model.PageSize
import io.github.chayanforyou.scanner.domain.repository.DocumentRepository
import io.github.chayanforyou.scanner.domain.repository.SettingsRepository
import io.github.chayanforyou.scanner.domain.repository.rememberSharedTo
import io.github.chayanforyou.scanner.domain.usecase.ExportDocument
import io.github.chayanforyou.scanner.domain.usecase.ExportRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ExportState(
    val document: Document? = null,
    val pages: List<Page> = emptyList(),
    val format: ExportFormat = ExportFormat.Pdf,
    val pageSize: PageSize = PageSize.A4,
    val quality: ExportQuality = ExportQuality.High,
    val working: Boolean = false,
    val done: Int = 0,
    val recentApps: List<String> = emptyList(),
) {
    fun progressText(): String {
        val count = document?.pageCount ?: 1
        return "Writing page ${(done + 1).coerceAtMost(count)} of $count"
    }
}

sealed interface ExportEvent {
    data class Loaded(val document: Document?) : ExportEvent
    data class PagesLoaded(val pages: List<Page>) : ExportEvent
    data class Renamed(val title: String) : ExportEvent
    data class FormatChosen(val format: ExportFormat) : ExportEvent
    data class PageSizeChosen(val size: PageSize) : ExportEvent
    data class QualityChosen(val quality: ExportQuality) : ExportEvent
    data class Export(val destination: Destination) : ExportEvent
    data class Advanced(val done: Int) : ExportEvent
    data object Ended : ExportEvent
    data class SharedTo(val app: String) : ExportEvent
}

sealed interface ExportEffect {
    data class Deliver(val files: List<ExportedFile>, val destination: Destination) : ExportEffect
    data class Message(val text: String) : ExportEffect
}

internal fun reduceExport(state: ExportState, event: ExportEvent): ExportState = when (event) {
    is ExportEvent.Loaded -> state.copy(document = event.document)
    is ExportEvent.PagesLoaded -> state.copy(pages = event.pages)
    is ExportEvent.Renamed -> state.copy(document = state.document?.copy(title = event.title))
    is ExportEvent.FormatChosen -> state.copy(format = event.format)
    is ExportEvent.PageSizeChosen -> state.copy(pageSize = event.size)
    is ExportEvent.QualityChosen -> state.copy(quality = event.quality)
    is ExportEvent.Export -> state.copy(working = true, done = 0)
    is ExportEvent.Advanced -> state.copy(done = event.done)
    ExportEvent.Ended -> state.copy(working = false)
    is ExportEvent.SharedTo -> state
}

class ExportViewModel(
    private val documentId: String,
    format: ExportFormat,
    /** Without one, the quality of the settings is used. */
    quality: ExportQuality?,
    private val documents: DocumentRepository,
    private val settings: SettingsRepository,
    private val exportDocument: ExportDocument,
) : MviViewModel<ExportState, ExportEvent, ExportEffect>(
    settings.settings.value.let { ExportState(format = format, pageSize = it.pageSize, quality = quality ?: it.quality, recentApps = it.recentShareApps) },
    ::reduceExport,
) {
    init {
        viewModelScope.launch { send(ExportEvent.Loaded(documents.document(documentId))) }
        viewModelScope.launch { send(ExportEvent.PagesLoaded(documents.pages(documentId))) }
    }

    override fun handle(event: ExportEvent) {
        if (event is ExportEvent.SharedTo) settings.rememberSharedTo(event.app)
        if (event is ExportEvent.Renamed) viewModelScope.launch { documents.rename(documentId, event.title) }
        if (event !is ExportEvent.Export) return
        val request = ExportRequest(documentId, current.format, current.pageSize, current.quality)
        viewModelScope.launch {
            try {
                attempt({
                    val files = withContext(Dispatchers.Default) { exportDocument(request) { send(ExportEvent.Advanced(it)) } }
                    emit(ExportEffect.Deliver(files, event.destination))
                }) { emit(ExportEffect.Message("The export failed. Check free storage and try again.")) }
            } finally {
                send(ExportEvent.Ended)
            }
        }
    }
}
