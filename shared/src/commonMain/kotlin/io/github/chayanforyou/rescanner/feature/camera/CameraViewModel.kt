package io.github.chayanforyou.rescanner.feature.camera

import androidx.lifecycle.viewModelScope
import io.github.chayanforyou.rescanner.core.common.ImportProgress
import io.github.chayanforyou.rescanner.core.common.MviViewModel
import io.github.chayanforyou.rescanner.core.common.importFailure
import io.github.chayanforyou.rescanner.domain.engine.CameraFrame
import io.github.chayanforyou.rescanner.domain.engine.ScanEngine
import io.github.chayanforyou.rescanner.domain.engine.ScanEngineException
import io.github.chayanforyou.rescanner.domain.model.AppSettings
import io.github.chayanforyou.rescanner.domain.model.CardKind
import io.github.chayanforyou.rescanner.domain.model.Quad
import io.github.chayanforyou.rescanner.domain.repository.IdGenerator
import io.github.chayanforyou.rescanner.domain.repository.ImageStore
import io.github.chayanforyou.rescanner.domain.repository.SettingsRepository
import io.github.chayanforyou.rescanner.domain.usecase.CopyCards
import io.github.chayanforyou.rescanner.domain.usecase.ImportImages
import io.github.chayanforyou.rescanner.domain.usecase.PhotoContent
import io.github.chayanforyou.rescanner.domain.usecase.ReplacePage
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex

enum class CaptureMode(val label: String) { Single("Single"), Batch("Batch") }

/** What is photographed. */
enum class ScanMode(val label: String) { Document("Scan"), IdCards("ID Cards"), Book("Book") }

enum class FlashMode(val label: String) { On("On"), Off("Off"), Auto("Auto"), Torch("Stay On") }

/** Where scanned pages go. Without a document, a new one is made in the folder. */
data class ScanTarget(val documentId: String? = null, val folderId: String? = null, val replacesPage: String? = null, val mode: ScanMode = ScanMode.Document)

data class CameraState(
    val scanMode: ScanMode = ScanMode.Document,
    val card: CardKind = CardKind.IdCard,
    /** The kind of card is settled and its sides are being photographed. */
    val copyingCard: Boolean = false,
    val mode: CaptureMode = CaptureMode.Single,
    val flash: FlashMode = FlashMode.Off,
    val settings: AppSettings = AppSettings(),
    val tracker: PageTracker = PageTracker(),
    val photos: List<String> = emptyList(),
    val capturing: Boolean = false,
    val importing: ImportProgress? = null,
) {
    val busy: Boolean get() = capturing || importing != null

    /** Until the first photo the way of scanning can still be changed. */
    val choosing: Boolean get() = photos.isEmpty() && !busy && !copyingCard

    val choosingCard: Boolean get() = scanMode == ScanMode.IdCards && !copyingCard

    /** The side of the card that is photographed next. */
    val cardSide: String? get() = card.sides.getOrNull(photos.size).takeIf { copyingCard }

    fun isComplete(photoCount: Int): Boolean = if (scanMode == ScanMode.IdCards) photoCount == card.sides.size else mode == CaptureMode.Single
}

sealed interface CameraEvent {
    data class SettingsLoaded(val settings: AppSettings) : CameraEvent
    data class SettingsChanged(val settings: AppSettings) : CameraEvent
    data class ModeSelected(val mode: CaptureMode) : CameraEvent
    data class ScanModeSelected(val mode: ScanMode) : CameraEvent
    data class CardSelected(val card: CardKind) : CameraEvent
    data object CardStarted : CameraEvent
    data class FlashSelected(val flash: FlashMode) : CameraEvent
    data class FrameChecked(val page: Quad?, val aspect: Float) : CameraEvent
    data object ShutterPressed : CameraEvent
    data class PhotoTaken(val path: String) : CameraEvent
    data object PhotoFailed : CameraEvent
    data object BatchFinished : CameraEvent
    data object BatchDiscarded : CameraEvent
    data class ImagesPicked(val uris: List<String>) : CameraEvent
    data class ImportAdvanced(val progress: ImportProgress) : CameraEvent
    data object ImportFailed : CameraEvent
}

sealed interface CameraEffect {
    data class TakePhoto(val targetPath: String) : CameraEffect
    data class ReviewPages(val documentId: String, val pageIds: List<String>) : CameraEffect
    data class Message(val text: String) : CameraEffect
}

internal fun reduceCamera(state: CameraState, event: CameraEvent): CameraState = when (event) {
    is CameraEvent.SettingsLoaded -> state.copy(settings = event.settings)
    is CameraEvent.ModeSelected -> if (state.choosing) state.copy(mode = event.mode) else state
    is CameraEvent.ScanModeSelected -> if (state.choosing) state.copy(scanMode = event.mode) else state
    is CameraEvent.CardSelected -> state.copy(card = event.card)
    CameraEvent.CardStarted -> state.copy(copyingCard = true)
    is CameraEvent.FlashSelected -> state.copy(flash = event.flash)
    is CameraEvent.FrameChecked -> state.copy(tracker = state.tracker.seen(event.page, event.aspect))
    CameraEvent.ShutterPressed -> state.copy(capturing = true, tracker = state.tracker.captured())
    is CameraEvent.PhotoTaken -> state.copy(
        capturing = false,
        photos = state.photos + event.path,
        importing = if (state.isComplete(state.photos.size + 1)) ImportProgress(0, 1) else null,
    )
    CameraEvent.PhotoFailed -> state.copy(capturing = false)
    CameraEvent.BatchFinished -> state.copy(importing = ImportProgress(0, state.photos.size))
    CameraEvent.BatchDiscarded -> state.copy(photos = emptyList(), copyingCard = false)
    is CameraEvent.ImagesPicked -> state.copy(importing = ImportProgress(0, event.uris.size))
    is CameraEvent.ImportAdvanced -> state.copy(importing = event.progress)
    CameraEvent.ImportFailed -> state.copy(importing = null, photos = emptyList(), copyingCard = false)
    is CameraEvent.SettingsChanged -> state
}

class CameraViewModel(
    private val target: ScanTarget,
    private val engine: ScanEngine,
    private val importImages: ImportImages,
    private val copyCards: CopyCards,
    private val replacePage: ReplacePage,
    private val images: ImageStore,
    private val settings: SettingsRepository,
    private val ids: IdGenerator,
) : MviViewModel<CameraState, CameraEvent, CameraEffect>(
    CameraState(target.mode, mode = if (target.documentId == null || target.replacesPage != null) CaptureMode.Single else CaptureMode.Batch), ::reduceCamera,
) {
    private val frameCheck = Mutex()

    init {
        settings.settings.onEach { send(CameraEvent.SettingsLoaded(it)) }.launchIn(viewModelScope)
    }

    fun pressShutter() {
        if (!current.busy && !current.choosingCard) send(CameraEvent.ShutterPressed)
    }

    /** Called on the camera's thread for every frame. Frames that arrive during a check are skipped without being read. */
    fun checkFrame(read: () -> CameraFrame) {
        if (current.busy || !frameCheck.tryLock()) return
        val frame = try {
            read()
        } catch (e: RuntimeException) {
            frameCheck.unlock()
            throw e
        }
        viewModelScope.launch {
            try {
                val page = engine.detectPage(frame).takeIf { it.found }?.quad
                send(CameraEvent.FrameChecked(page, frame.uprightAspect))
                if (current.settings.autoCapture && current.scanMode != ScanMode.IdCards && current.tracker.readyToCapture) pressShutter()
            } catch (_: ScanEngineException) {
                send(CameraEvent.FrameChecked(null, frame.uprightAspect))
            } finally {
                frameCheck.unlock()
            }
        }
    }

    override fun handle(event: CameraEvent) {
        when (event) {
            is CameraEvent.SettingsChanged -> settings.update { event.settings }
            CameraEvent.ShutterPressed -> emit(CameraEffect.TakePhoto(images.previewPath("photo_${ids.newId()}.jpg")))
            is CameraEvent.PhotoTaken -> if (current.importing != null) importPhotos()
            CameraEvent.PhotoFailed -> emit(CameraEffect.Message("The photo could not be taken"))
            CameraEvent.BatchFinished -> importPhotos()
            is CameraEvent.ImagesPicked -> viewModelScope.launch { import(event.uris, PhotoContent.Page) }
            else -> Unit
        }
    }

    fun discardBatch() {
        deletePhotos()
        send(CameraEvent.BatchDiscarded)
    }

    private fun importPhotos() {
        val photos = current.photos.map { "file://$it" }
        viewModelScope.launch {
            when (current.scanMode) {
                ScanMode.Document -> import(photos, PhotoContent.Page)
                ScanMode.Book -> import(photos, PhotoContent.OpenBook)
                ScanMode.IdCards -> importCard(photos)
            }
        }
    }

    private suspend fun importCard(photos: List<String>) {
        val sheet = try {
            copyCards(photos, current.card)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emit(CameraEffect.Message("The card could not be copied. Try again."))
            giveUp()
            return
        }
        import(listOf("file://$sheet"), PhotoContent.FinishedSheet)
        images.delete(sheet)
    }

    private suspend fun import(sources: List<String>, content: PhotoContent) {
        val result = importImages(sources, target.documentId, target.folderId, content) { done, total -> send(CameraEvent.ImportAdvanced(ImportProgress(done, total))) }
        if (result.failed > 0) emit(CameraEffect.Message(importFailure(result.failed, result.total)))
        val documentId = result.documentId
        if (documentId != null && result.pageIds.isNotEmpty()) {
            target.replacesPage?.let { replacePage(documentId, it, result.pageIds) }
            emit(CameraEffect.ReviewPages(documentId, result.pageIds))
        } else {
            giveUp()
        }
    }

    private fun giveUp() {
        deletePhotos()
        send(CameraEvent.ImportFailed)
    }

    private fun deletePhotos() = current.photos.forEach(images::delete)

    override fun onCleared() = deletePhotos()
}
