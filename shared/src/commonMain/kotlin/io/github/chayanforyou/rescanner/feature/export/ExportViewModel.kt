package io.github.chayanforyou.rescanner.feature.export

import androidx.lifecycle.viewModelScope
import io.github.chayanforyou.rescanner.core.common.MviViewModel
import io.github.chayanforyou.rescanner.domain.model.Document
import io.github.chayanforyou.rescanner.domain.model.ExportFormat
import io.github.chayanforyou.rescanner.domain.model.ExportQuality
import io.github.chayanforyou.rescanner.domain.model.ExportedFile
import io.github.chayanforyou.rescanner.domain.model.PageSize
import io.github.chayanforyou.rescanner.domain.repository.DocumentRepository
import io.github.chayanforyou.rescanner.domain.repository.SettingsRepository
import io.github.chayanforyou.rescanner.domain.usecase.ExportDocument
import io.github.chayanforyou.rescanner.domain.usecase.ExportRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Destination { Share, Save }

data class ExportState(
    val document: Document? = null,
    val format: ExportFormat = ExportFormat.Pdf,
    val pageSize: PageSize = PageSize.A4,
    val quality: ExportQuality = ExportQuality.High,
    val working: Boolean = false,
    val done: Int = 0,
)

sealed interface ExportEvent {
    data class Loaded(val document: Document?) : ExportEvent
    data class FormatChosen(val format: ExportFormat) : ExportEvent
    data class PageSizeChosen(val size: PageSize) : ExportEvent
    data class QualityChosen(val quality: ExportQuality) : ExportEvent
    data class Export(val destination: Destination) : ExportEvent
    data class Advanced(val done: Int) : ExportEvent
    data object Ended : ExportEvent
}

sealed interface ExportEffect {
    data class Deliver(val files: List<ExportedFile>, val destination: Destination) : ExportEffect
    data class Message(val text: String) : ExportEffect
}

internal fun reduceExport(state: ExportState, event: ExportEvent): ExportState = when (event) {
    is ExportEvent.Loaded -> state.copy(document = event.document)
    is ExportEvent.FormatChosen -> state.copy(format = event.format)
    is ExportEvent.PageSizeChosen -> state.copy(pageSize = event.size)
    is ExportEvent.QualityChosen -> state.copy(quality = event.quality)
    is ExportEvent.Export -> state.copy(working = true, done = 0)
    is ExportEvent.Advanced -> state.copy(done = event.done)
    ExportEvent.Ended -> state.copy(working = false)
}

class ExportViewModel(
    private val documentId: String,
    format: ExportFormat,
    /** Without one, the quality of the settings is used. */
    quality: ExportQuality?,
    documents: DocumentRepository,
    settings: SettingsRepository,
    private val exportDocument: ExportDocument,
) : MviViewModel<ExportState, ExportEvent, ExportEffect>(
    settings.settings.value.let { ExportState(format = format, pageSize = it.pageSize, quality = quality ?: it.quality) },
    ::reduceExport,
) {
    init {
        viewModelScope.launch { send(ExportEvent.Loaded(documents.document(documentId))) }
    }

    override fun handle(event: ExportEvent) {
        if (event !is ExportEvent.Export) return
        val request = ExportRequest(documentId, current.format, current.pageSize, current.quality)
        viewModelScope.launch {
            try {
                val files = withContext(Dispatchers.Default) { exportDocument(request) { send(ExportEvent.Advanced(it)) } }
                emit(ExportEffect.Deliver(files, event.destination))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                emit(ExportEffect.Message("The export failed. Check free storage and try again."))
            } finally {
                send(ExportEvent.Ended)
            }
        }
    }
}
