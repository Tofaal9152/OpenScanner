package io.github.chayanforyou.rescanner.feature.camera

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.chayanforyou.rescanner.core.ui.BackAction
import io.github.chayanforyou.rescanner.core.ui.ProgressOverlay
import io.github.chayanforyou.rescanner.core.ui.ConfirmDialog
import io.github.chayanforyou.rescanner.core.ui.EmptyState
import io.github.chayanforyou.rescanner.core.ui.Palette
import io.github.chayanforyou.rescanner.core.ui.ReScannerTheme
import io.github.chayanforyou.rescanner.core.ui.RsButton
import io.github.chayanforyou.rescanner.core.ui.Space
import io.github.chayanforyou.rescanner.core.ui.rememberUnavailableNotice
import kotlinx.coroutines.launch

private const val PHOTO_RATIO = 3f / 4f
private val TopBarHeight = 72.dp
private val ShutterPanelMinHeight = 160.dp

internal enum class CameraMenu { Flash, Filter, Settings }

@Composable
fun CameraScreen(
    viewModel: CameraViewModel,
    onImportImages: (forText: Boolean) -> Unit,
    onImportFiles: (forText: Boolean) -> Unit,
    onReviewPages: (documentId: String, pageIds: List<String>) -> Unit,
    onExtractText: (documentId: String, pageIds: List<String>) -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val forText = state.scanMode == ScanMode.Text
    val send = viewModel::send
    val snackbar = remember { SnackbarHostState() }
    val announceUnavailable = rememberUnavailableNotice(snackbar)
    val access = rememberCameraAccess()
    var camera by remember { mutableStateOf<PhotoCamera?>(null) }
    var cameraMissing by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf<CameraMenu?>(null) }
    var afterDiscard by remember { mutableStateOf<(() -> Unit)?>(null) }
    val currentCamera by rememberUpdatedState(camera)
    val leave = { if (state.photos.isEmpty()) onBack() else afterDiscard = onBack }

    CaptureWindow()
    BackAction { if (menu != null) menu = null else if (!state.busy) leave() }
    LaunchedEffect(Unit) { if (!access.granted) access.request() }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is CameraEffect.TakePhoto -> launch {
                    send(
                        try {
                            (currentCamera ?: throw PhotoException("No camera")).takePhoto(effect.targetPath)
                            CameraEvent.PhotoTaken(effect.targetPath)
                        } catch (_: PhotoException) {
                            CameraEvent.PhotoFailed
                        },
                    )
                }
                is CameraEffect.ReviewPages ->
                    if (viewModel.state.value.scanMode == ScanMode.Text) onExtractText(effect.documentId, effect.pageIds) else onReviewPages(effect.documentId, effect.pageIds)
                is CameraEffect.Message -> launch { snackbar.showSnackbar(effect.text) }
            }
        }
    }

    ReScannerTheme(dark = true) {
        Surface(Modifier.fillMaxSize(), color = Palette.Black, contentColor = Palette.White) {
            BoxWithConstraints(Modifier.navigationBarsPadding()) {
                val topHeight = lastStatusBarHeight() + TopBarHeight
                val room = maxHeight - topHeight
                val photoHeight = min(maxWidth / PHOTO_RATIO, room - ShutterPanelMinHeight)
                val panelHeight = room - photoHeight
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    CameraTopBar(
                        state.flash, menu,
                        onToggleMenu = { menu = if (menu == it) null else it },
                        onResolution = { announceUnavailable("Choosing the resolution") },
                        onClose = leave,
                        Modifier.height(topHeight),
                    )
                    Box(Modifier.fillMaxWidth().height(photoHeight), contentAlignment = Alignment.Center) {
                        when {
                            access.granted && !cameraMissing -> {
                                val photoArea = Modifier.size(photoHeight * PHOTO_RATIO, photoHeight)
                                CameraPreview(state.flash, viewModel::checkFrame, { camera = it; cameraMissing = it == null }, photoArea)
                                if (state.scanMode == ScanMode.IdCards) state.cardSide?.let { CardGuide(state.card, it, PHOTO_RATIO, photoArea) }
                                else ViewfinderOverlay(state.tracker, state.settings.cameraGrid, state.capturing, photoArea)
                                if (state.scanMode == ScanMode.Book && !state.capturing) BookGuide(photoArea)
                            }
                            cameraMissing -> EmptyState("No camera found", "You can still import photos from your library.") {
                                RsButton("Import photos", { onImportImages(forText) })
                            }
                            access.refused -> EmptyState(
                                "Camera access is off",
                                "Allow the camera in Settings to scan paper. Photos stay on this device.",
                            ) { RsButton("Open Settings", access.openSettings) }
                        }
                        if (state.choosingCard) {
                            CardChoice(
                                state.card, { send(CameraEvent.CardSelected(it)) }, { send(CameraEvent.CardStarted) }, Modifier.fillMaxSize(),
                            )
                        } else if (state.choosing) {
                            CaptureModeSwitch(
                                state.mode, { send(CameraEvent.ModeSelected(it)) },
                                Modifier.align(Alignment.BottomCenter).padding(bottom = Space.m),
                            )
                        }
                        if (state.photos.isNotEmpty() && state.mode == CaptureMode.Batch && !state.copyingCard) {
                            BatchThumbnail(
                                state.photos, enabled = !state.busy, { send(CameraEvent.BatchFinished) },
                                Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = Space.s),
                            )
                        }
                        CameraMenus(menu, state, send) { menu = null }
                    }
                    ShutterPanel(
                        state,
                        shutterEnabled = camera != null && !state.busy,
                        actions = ShutterActions(
                            onShutter = viewModel::pressShutter,
                            onDiscardBatch = { if (state.photos.isEmpty()) viewModel.discardBatch() else afterDiscard = viewModel::discardBatch },
                            onFinishBatch = { send(CameraEvent.BatchFinished) },
                            onImportImages = { onImportImages(forText) },
                            onImportFiles = { onImportFiles(forText) },
                            onMode = { send(CameraEvent.ScanModeSelected(it)) },
                            onUnavailable = announceUnavailable,
                        ),
                        Modifier.height(panelHeight),
                    )
                }
                SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = panelHeight))
            }
        }
        state.importing?.let { ProgressOverlay(it.done, it.total) }
        afterDiscard?.let { ConfirmDialog("Discard your scans?", body = null, "Discard", it, onDismiss = { afterDiscard = null }) }
    }
}

/** The camera hides the status bar, but its room stays, so that nothing moves when the bar goes. */
@Composable
private fun lastStatusBarHeight(): Dp {
    val current = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var largest by remember { mutableStateOf(current) }
    SideEffect { if (current > largest) largest = current }
    return max(current, largest)
}
