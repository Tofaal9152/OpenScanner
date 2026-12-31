package io.github.chayanforyou.rescanner.feature.enhance

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import io.github.chayanforyou.rescanner.core.ui.AcceptButton
import io.github.chayanforyou.rescanner.core.ui.BusyOverlay
import io.github.chayanforyou.rescanner.core.ui.ButtonSize
import io.github.chayanforyou.rescanner.core.ui.DeletablePage
import io.github.chayanforyou.rescanner.core.ui.DeletePagesDialog
import io.github.chayanforyou.rescanner.core.ui.FilterChoice
import io.github.chayanforyou.rescanner.core.ui.FilterIconTile
import io.github.chayanforyou.rescanner.core.ui.PageChip
import io.github.chayanforyou.rescanner.core.ui.PageLoader
import io.github.chayanforyou.rescanner.core.ui.Palette
import io.github.chayanforyou.rescanner.core.ui.ProgressOverlay
import io.github.chayanforyou.rescanner.core.ui.ReScannerTheme
import io.github.chayanforyou.rescanner.core.ui.RenameDocumentDialog
import io.github.chayanforyou.rescanner.core.ui.RsButton
import io.github.chayanforyou.rescanner.core.ui.RsIconButton
import io.github.chayanforyou.rescanner.core.ui.RsIcons
import io.github.chayanforyou.rescanner.core.ui.RsTopBar
import io.github.chayanforyou.rescanner.core.ui.ScanSweep
import io.github.chayanforyou.rescanner.core.ui.SheetTitleBar
import io.github.chayanforyou.rescanner.core.ui.Space
import io.github.chayanforyou.rescanner.core.ui.ToolButton
import io.github.chayanforyou.rescanner.core.ui.ToolSheet
import io.github.chayanforyou.rescanner.core.ui.ZoomState
import io.github.chayanforyou.rescanner.core.ui.choice
import io.github.chayanforyou.rescanner.core.ui.fadingSides
import io.github.chayanforyou.rescanner.core.ui.rememberUnavailableNotice
import io.github.chayanforyou.rescanner.core.ui.toneFilter
import io.github.chayanforyou.rescanner.core.ui.zoomGestures
import io.github.chayanforyou.rescanner.core.ui.zoomed
import io.github.chayanforyou.rescanner.domain.model.Page
import io.github.chayanforyou.rescanner.domain.model.ScanFilter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val DOUBLE_TAP_SCALE = 2.2f
private const val SWEEP_MILLIS = 770

@Composable
fun EnhanceScreen(
    viewModel: EnhanceViewModel,
    afterImport: Boolean,
    fromCamera: Boolean,
    onAdd: () -> Unit,
    onImportImages: () -> Unit,
    onRetake: (pageId: String) -> Unit,
    onCrop: (pageId: String) -> Unit,
    onSaved: () -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val send = viewModel::send
    val snackbar = remember { SnackbarHostState() }
    val announceUnavailable = rememberUnavailableNotice(snackbar)
    val pager = rememberPagerState { state.items.size }
    val density = LocalDensity.current
    var controlsHeight by remember { mutableStateOf(47.dp) }
    val zoom = remember(state.item?.page?.id, state.item?.look?.filter, state.item?.page?.edits?.quarterTurns) { ZoomState() }
    LaunchedEffect(zoom.zoomed) { if (zoom.zoomed) send(EnhanceEvent.ZoomedIn) }
    LaunchedEffect(Unit) { if (!afterImport) send(EnhanceEvent.Revealed) }
    var showingOriginal by remember { mutableStateOf(false) }
    var adjustingTone by remember { mutableStateOf(false) }
    var managingPages by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var confirmingDelete by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                EnhanceEffect.Saved -> onSaved()
                is EnhanceEffect.ShowPage -> {
                    snapshotFlow { pager.pageCount }.first { it > effect.index }
                    pager.scrollToPage(effect.index)
                }
                EnhanceEffect.NoPagesLeft -> onBack()
                is EnhanceEffect.Message -> snackbar.showSnackbar(effect.text)
            }
        }
    }
    LaunchedEffect(pager) { snapshotFlow { pager.settledPage }.collect { send(EnhanceEvent.PageShown(it)) } }

    ReScannerTheme(dark = true) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column {
                if (afterImport) {
                    RsTopBar(state.title, onBack, onRename = { renaming = true }, background = MaterialTheme.colorScheme.background) {
                        if (fromCamera) TextButton(onAdd) { Text("Add", style = MaterialTheme.typography.bodyLarge) }
                    }
                } else {
                    Spacer(Modifier.statusBarsPadding())
                }
                Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                    HorizontalPager(
                        pager, Modifier.fillMaxSize(),
                        // A zoomed page also covers the room of the controls, which hide then.
                        contentPadding = (if (afterImport) 34.dp else 0.dp).let { PaddingValues(start = it, end = it, bottom = controlsHeight) },
                        userScrollEnabled = !zoom.zoomed,
                        key = { state.items[it].page.id },
                    ) { index ->
                        val current = index == pager.currentPage
                        Box(Modifier.fillMaxSize().alpha(if (current || !zoom.zoomed) 1f else 0f).then(if (current) Modifier.zoomGestures(zoom, DOUBLE_TAP_SCALE) else Modifier)) {
                            PagePreview(
                                state.items[index], state, showingOriginal,
                                current = current,
                                revealing = current && afterImport && !state.revealed,
                                deletable = !zoom.zoomed,
                                onRevealed = { send(EnhanceEvent.Revealed) },
                                onDelete = { confirmingDelete = true },
                                modifier = if (current) Modifier.zoomed(zoom) else Modifier,
                            )
                        }
                    }
                    Column(Modifier.align(Alignment.BottomCenter)) {
                        SnackbarHost(snackbar)
                        if (!zoom.zoomed) Box(Modifier.onSizeChanged { controlsHeight = with(density) { it.height.toDp() } }) {
                            state.item?.takeIf { adjustingTone && !afterImport }?.let { item ->
                                ToneCard(item.look, send, { adjustingTone = false }, Modifier.padding(horizontal = Space.m).padding(bottom = Space.m))
                            } ?: PreviewControls(
                                pager, state.items.size.coerceAtLeast(1),
                                showStepper = afterImport || state.items.size > 1,
                                stepperOnly = adjustingTone,
                                onApplyToAll = { send(EnhanceEvent.ApplyToAll) },
                                onShowOriginal = { showingOriginal = it },
                            )
                        }
                    }
                }
                ToolSheet {
                    val item = state.item
                    FilterStrip(
                        state, showIcons = fromCamera, Modifier.padding(top = if (afterImport) 10.dp else 22.dp, bottom = Space.l),
                        onChoose = { send(EnhanceEvent.FilterChosen(it)) },
                        onAdjust = { adjustingTone = !adjustingTone },
                    )
                    if (afterImport) {
                        ImportTools(state, send, announceUnavailable, onImportImages, onRetake.takeIf { fromCamera }, onCrop, onManagePages = { managingPages = true })
                    } else {
                        SheetTitleBar("Filter", onBack, { send(EnhanceEvent.Save) }, acceptEnabled = item != null)
                    }
                }
            }
            state.item?.takeIf { adjustingTone && afterImport }?.let { item ->
                Box(contentAlignment = Alignment.BottomCenter) {
                    key(item.page.id) { TonePanel(item.look, send, announceUnavailable, onClose = { adjustingTone = false }) }
                }
            }
            if (managingPages) {
                ManagePagesPanel(state, send, onClose = { managingPages = false })
            }
            state.busyMessage?.let { BusyOverlay(it, delayMillis = 500) }
            state.importing?.let { ProgressOverlay(it.done, it.total) }
        }
        if (renaming) RenameDocumentDialog(state.title, { send(EnhanceEvent.Rename(it)) }, { renaming = false })
        if (confirmingDelete) {
            DeletePagesDialog(
                count = 1, state.documentPageCount,
                { state.item?.let { send(EnhanceEvent.DeletePages(setOf(it.page.id))) } }, { confirmingDelete = false },
            )
        }
    }
}

@Composable
private fun PagePreview(
    item: EnhanceItem,
    state: EnhanceState,
    showingOriginal: Boolean,
    current: Boolean,
    revealing: Boolean,
    deletable: Boolean,
    onRevealed: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shownFilter = if (showingOriginal) ScanFilter.Original else item.look.filter
    val ready = state.previews[PreviewKey(item.page.id, shownFilter)]?.let {
        ShownPreview(it, item.page.edits.quarterTurns, if (showingOriginal) null else toneFilter(item.look.brightness, item.look.contrast))
    }
    // Until the new look is ready the page keeps the one before, so nothing flashes empty.
    var last by remember { mutableStateOf(ShownPreview(item.page.processedPath, item.page.edits.quarterTurns)) }
    LaunchedEffect(ready) { if (ready != null) last = ready }

    val cropped = state.previews[PreviewKey(item.page.id, ScanFilter.Original)]
    var swept by remember { mutableFloatStateOf(0f) }
    if (revealing) {
        LaunchedEffect(cropped != null) {
            if (cropped != null) animate(0f, 1f, animationSpec = tween(SWEEP_MILLIS, easing = LinearEasing)) { value, _ -> swept = value }
        }
        LaunchedEffect(swept == 1f && ready != null) { if (swept == 1f && ready != null) onRevealed() }
    }

    val shown = if (revealing) ShownPreview(cropped ?: item.page.originalPath, item.page.edits.quarterTurns) else ready ?: last
    val sweeping = revealing && cropped != null && swept < 1f
    DeletablePage(
        path = shown.path,
        description = "Page preview",
        onDelete = onDelete,
        modifier = modifier,
        colorFilter = shown.tone,
        deletable = deletable,
        quarterTurns = shown.quarterTurns,
    ) {
        PageLoader(loading = current && (ready == null || swept == 1f && revealing) && !sweeping, atOnce = revealing && swept == 1f)
        if (sweeping) ScanSweep { swept }
    }
}

private data class ShownPreview(val path: String, val quarterTurns: Int, val tone: ColorFilter? = null)

@Composable
private fun PreviewControls(
    pager: PagerState,
    pageCount: Int,
    showStepper: Boolean,
    stepperOnly: Boolean,
    onApplyToAll: () -> Unit,
    onShowOriginal: (Boolean) -> Unit,
) {
    val scope = rememberCoroutineScope()
    fun showPage(index: Int) = scope.launch { pager.animateScrollToPage(index) }
    Row(
        Modifier.fillMaxWidth().padding(start = Space.l, end = Space.l, bottom = Space.l).heightIn(min = 31.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp, if (stepperOnly) Alignment.CenterHorizontally else Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (pageCount > 1 && !stepperOnly) {
            RsButton("Use on all", onApplyToAll, outlined = true, size = ButtonSize.Bar)
            Spacer(Modifier.weight(1f))
        }
        if (showStepper) {
            PageChip(Modifier.width(114.dp)) {
                val step = Modifier.size(28.dp)
                RsIconButton(RsIcons.Previous, "Previous page", { showPage(pager.currentPage - 1) }, step, pager.currentPage > 0)
                Text(
                    "${pager.currentPage + 1}/$pageCount", Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                )
                RsIconButton(RsIcons.Next, "Next page", { showPage(pager.currentPage + 1) }, step, pager.currentPage < pageCount - 1)
            }
        }
        if (!stepperOnly) PageChip(
            Modifier.pointerInput(Unit) {
                detectTapGestures(onPress = {
                    onShowOriginal(true)
                    tryAwaitRelease()
                    onShowOriginal(false)
                })
            },
        ) {
            Icon(RsIcons.Compare, null)
            Text("Compare", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun ImportTools(
    state: EnhanceState,
    send: (EnhanceEvent) -> Unit,
    announceUnavailable: (String) -> Unit,
    onImportImages: () -> Unit,
    onRetake: ((pageId: String) -> Unit)?,
    onCrop: (pageId: String) -> Unit,
    onManagePages: () -> Unit,
) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    val scroll = rememberScrollState()
    // Cropping reads the stored page, so a turn still being stored has to end first.
    var cropWaiting by remember { mutableStateOf(false) }
    LaunchedEffect(cropWaiting, state.turning) {
        if (cropWaiting && !state.turning) {
            cropWaiting = false
            state.item?.let { onCrop(it.page.id) }
        }
    }
    Row(Modifier.fillMaxWidth().height(67.dp).padding(start = Space.m, end = Space.l)) {
        Row(Modifier.weight(1f).fadingSides(scroll).horizontalScroll(scroll)) {
            val slot = Modifier.width(68.dp)
            val hasPage = state.item != null
            if (onRetake == null) {
                ToolButton(RsIcons.Images, "Import", onImportImages, slot)
            } else {
                ToolButton(RsIcons.Retake, "Retake", { state.item?.let { onRetake(it.page.id) } }, slot, hasPage)
            }
            ToolButton(RsIcons.RotateLeft, "Left", { send(EnhanceEvent.TurnShownPage(quarterTurns = -1)) }, slot, hasPage)
            ToolButton(RsIcons.Crop, "Crop", { cropWaiting = true }, slot, hasPage)
            ToolButton(RsIcons.TextScan, "Extract Text", { announceUnavailable("Extract Text") }, slot)
            ToolButton(RsIcons.Sign, "Sign", { announceUnavailable("Sign") }, slot)
            ToolButton(RsIcons.ManagePages, "Manage Pages", onManagePages, slot, hasPage, maxLines = 2)
        }
        AcceptButton(
            "Save", { send(EnhanceEvent.Save) },
            Modifier.align(Alignment.CenterVertically).padding(start = Space.xs), enabled = state.item != null,
        )
    }
}

/** Choosing the selected filter again opens its tone sliders. */
@Composable
private fun FilterStrip(
    state: EnhanceState,
    showIcons: Boolean,
    modifier: Modifier,
    onChoose: (ScanFilter) -> Unit,
    onAdjust: () -> Unit,
) {
    val item = state.item
    val list = rememberLazyListState()
    // The end of the filter before stays in sight, which shows that the strip goes on to both sides.
    val peek = with(LocalDensity.current) { if (showIcons) 12.dp.roundToPx() else 0 }
    LaunchedEffect(item?.page?.id) { item?.let { list.scrollToItem(it.look.filter.choice().ordinal, -peek) } }
    LazyRow(
        modifier.fillMaxWidth().height(if (showIcons) 80.dp else 60.dp), list,
        contentPadding = PaddingValues(horizontal = Space.l), horizontalArrangement = Arrangement.spacedBy(if (showIcons) Space.m else Space.s),
    ) {
        items(FilterChoice.entries, key = { it.name }) { choice ->
            val filter = choice.filter
            val chosen = filter == item?.look?.filter
            val onClick = { if (chosen) onAdjust() else onChoose(filter) }
            if (showIcons) {
                FilterIconTile(choice, chosen, onClick)
            } else {
                val thumbnail = item?.let { state.thumbnails[PreviewKey(it.page.id, filter)] }
                FilterTile(choice.label, thumbnail, chosen, onClick)
            }
        }
    }
}

@Composable
private fun FilterTile(label: String, thumbnail: String?, chosen: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val labelColor by animateColorAsState(if (chosen) scheme.primary else Palette.Black.copy(alpha = 0.5f))
    val shape = MaterialTheme.shapes.small
    Box(
        Modifier.size(60.dp).clip(shape).background(scheme.secondaryContainer)
            .then(if (chosen) Modifier.border(1.dp, scheme.primary, shape) else Modifier)
            .selectable(chosen, role = Role.RadioButton, onClick = onClick),
    ) {
        if (thumbnail == null) {
            Box(Modifier.fillMaxWidth().height(40.dp).background(Palette.Grey1), contentAlignment = Alignment.Center) {
                Icon(RsIcons.Images, null, tint = Palette.Grey3)
            }
        }
        AsyncImage(thumbnail, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.TopCenter)
        AnimatedVisibility(chosen, enter = fadeIn(), exit = fadeOut()) {
            Box(Modifier.fillMaxWidth().height(40.dp).background(scheme.primary.copy(alpha = 0.13f)), contentAlignment = Alignment.Center) {
                Icon(RsIcons.Tone, "Adjust", tint = scheme.primary)
            }
        }
        Text(
            label,
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(20.dp)
                .background(labelColor).wrapContentHeight(),
            color = Palette.White, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}
