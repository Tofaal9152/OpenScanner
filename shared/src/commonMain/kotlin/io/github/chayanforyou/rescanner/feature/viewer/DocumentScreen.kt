package io.github.chayanforyou.rescanner.feature.viewer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.chayanforyou.rescanner.core.ui.BusyOverlay
import io.github.chayanforyou.rescanner.core.ui.ConfirmDialog
import io.github.chayanforyou.rescanner.core.ui.ImportingPage
import io.github.chayanforyou.rescanner.core.ui.PAGE_TILE_RATIO
import io.github.chayanforyou.rescanner.core.ui.PageChip
import io.github.chayanforyou.rescanner.core.ui.PageSheet
import io.github.chayanforyou.rescanner.core.ui.PageTile
import io.github.chayanforyou.rescanner.core.ui.RenameDocumentDialog
import io.github.chayanforyou.rescanner.core.ui.ReorderablePage
import io.github.chayanforyou.rescanner.core.ui.RsIconButton
import io.github.chayanforyou.rescanner.core.ui.RsIcons
import io.github.chayanforyou.rescanner.core.ui.RsTopBar
import io.github.chayanforyou.rescanner.core.ui.Space
import io.github.chayanforyou.rescanner.core.ui.TagsDialog
import io.github.chayanforyou.rescanner.core.ui.ToolButton
import io.github.chayanforyou.rescanner.core.ui.dashes
import io.github.chayanforyou.rescanner.core.ui.rememberUnavailableNotice
import io.github.chayanforyou.rescanner.domain.model.Page
import io.github.chayanforyou.rescanner.domain.usecase.WaitingPage

private enum class PageLayout(val columns: Int) { List(1), Grid(2) }

private enum class DocumentDialog { Rename, Tags, Delete }

@Composable
fun DocumentScreen(
    viewModel: ViewerViewModel,
    startsAsGrid: Boolean,
    onOpenPage: (index: Int) -> Unit,
    onEdit: () -> Unit,
    onAddPages: () -> Unit,
    onSign: () -> Unit,
    onShare: () -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val send = viewModel::send
    val snackbar = remember { SnackbarHostState() }
    val announceUnavailable = rememberUnavailableNotice(snackbar)
    var layout by rememberSaveable { mutableStateOf(if (startsAsGrid) PageLayout.Grid else PageLayout.List) }
    var dialog by remember { mutableStateOf<DocumentDialog?>(null) }
    ViewerEffects(viewModel, snackbar, onDocumentGone = onBack)

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            RsTopBar(state.document?.title.orEmpty(), onBack, onRename = { dialog = DocumentDialog.Rename }) {
                TagsButton { dialog = DocumentDialog.Tags }
                RsIconButton(
                    if (layout == PageLayout.List) RsIcons.Grid else RsIcons.PageList,
                    if (layout == PageLayout.List) "Show as grid" else "Show as list",
                    { layout = if (layout == PageLayout.List) PageLayout.Grid else PageLayout.List },
                    Modifier.size(40.dp),
                )
                MoreMenu(onDelete = { dialog = DocumentDialog.Delete })
            }
        },
        bottomBar = {
            Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer).navigationBarsPadding().padding(horizontal = Space.m)) {
                val slot = Modifier.weight(1f)
                val hasPages = state.pages.isNotEmpty()
                ToolButton(RsIcons.AddPage, "Add", onAddPages, slot)
                ToolButton(RsIcons.EditPage, "Edit", onEdit, slot, hasPages)
                ToolButton(RsIcons.ShareNodes, "Share", onShare, slot, hasPages)
                ToolButton(RsIcons.ToWord, "To Word", { announceUnavailable("To Word") }, slot)
                ToolButton(RsIcons.Sign, "Sign", onSign, slot, hasPages)
            }
        },
    ) { padding ->
        PageGrid(state.pages, state.waiting, layout, send, onOpenPage, onAddPages, Modifier.padding(padding))
    }

    state.busy?.let { BusyOverlay(it) }
    val dismiss = { dialog = null }
    when (dialog) {
        DocumentDialog.Rename -> RenameDocumentDialog(state.document?.title.orEmpty(), { send(ViewerEvent.Rename(it)) }, dismiss)
        DocumentDialog.Tags -> TagsDialog(state.document?.tags.orEmpty(), { send(ViewerEvent.TagsChanged(it)) }, dismiss)
        DocumentDialog.Delete -> ConfirmDialog(
            "Delete this document?",
            "All its pages are removed for good. Photos in your gallery are not touched.",
            "Delete", { send(ViewerEvent.DeleteDocument) }, dismiss,
        )
        null -> Unit
    }
}

@Composable
private fun PageGrid(
    pages: List<Page>,
    waiting: List<WaitingPage>,
    layout: PageLayout,
    send: (ViewerEvent) -> Unit,
    onOpen: (Int) -> Unit,
    onAddPages: () -> Unit,
    modifier: Modifier,
) {
    val grid = rememberLazyGridState()
    LazyVerticalGrid(
        GridCells.Fixed(layout.columns),
        modifier.fillMaxSize(),
        state = grid,
        contentPadding = PaddingValues(horizontal = if (layout == PageLayout.List) Space.m else Space.l, vertical = Space.m),
        horizontalArrangement = Arrangement.spacedBy(Space.s),
        verticalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        itemsIndexed(pages, key = { _, page -> page.id }) { index, page ->
            ReorderablePage(
                index, pages.map { it.id }, grid,
                onMove = { id, onto -> send(ViewerEvent.PageDragged(id, onto)) },
                onDropped = { send(ViewerEvent.DragEnded) },
                clickLabel = "Open page",
                onClick = { onOpen(index) },
            ) {
                if (layout == PageLayout.List) PageInList(page, index, pages.size + waiting.size) else PageTile(page, index, ContentScale.Crop)
            }
        }
        itemsIndexed(waiting, key = { _, page -> page.id }) { index, page ->
            if (layout == PageLayout.List) {
                Box(Modifier.fillMaxWidth().aspectRatio(PAGE_TILE_RATIO)) {
                    PageSheet(null, null, Modifier.fillMaxSize())
                    ImportingPage(page.source)
                }
            } else PageTile(path = null, pages.size + index) { ImportingPage(page.source) }
        }
        // Shown alone first, this tile would keep its place and leave the list scrolled past the pages.
        if (pages.isNotEmpty()) item(key = "add") { AddPagesTile(layout, onAddPages) }
    }
}

@Composable
private fun PageInList(page: Page, index: Int, pageCount: Int) {
    Box {
        PageSheet(page.processedPath, "Page ${index + 1}", Modifier.fillMaxWidth().aspectRatio(page.aspectRatio), ContentScale.Fit)
        PageChip(Modifier.offset(x = -Space.xs).padding(top = Space.xs), height = 22.dp) { Text("${index + 1}/$pageCount", style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
private fun AddPagesTile(layout: PageLayout, onAddPages: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val tile = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).background(scheme.surfaceContainer)
        .clickable(role = Role.Button, onClick = onAddPages)
    if (layout == PageLayout.List) {
        Row(
            tile.height(56.dp).dashedBorder(scheme.outline),
            horizontalArrangement = Arrangement.spacedBy(Space.s, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(RsIcons.AddPage, null, tint = scheme.onSurfaceVariant)
            Text("Add", color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
    } else {
        Column(
            tile.aspectRatio(PAGE_TILE_RATIO),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.s, Alignment.CenterVertically),
        ) {
            Icon(RsIcons.AddPage, null, Modifier.size(48.dp), tint = scheme.onSurfaceVariant)
            Text(
                "Add Pages",
                Modifier.background(scheme.secondaryContainer, MaterialTheme.shapes.small).padding(horizontal = Space.s, vertical = Space.xs),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

private fun Modifier.dashedBorder(color: Color) = drawBehind {
    drawRoundRect(color, cornerRadius = CornerRadius(4.dp.toPx()), style = Stroke(1.dp.toPx(), pathEffect = dashes()))
}

@Composable
private fun TagsButton(onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(onClick, shape = MaterialTheme.shapes.medium, color = Color.Transparent, border = BorderStroke(1.dp, scheme.secondaryContainer)) {
        Row(Modifier.height(20.dp).padding(horizontal = Space.xs), verticalAlignment = Alignment.CenterVertically) {
            Text("Tags", style = MaterialTheme.typography.labelSmall)
            Icon(RsIcons.Plus, null, Modifier.padding(start = Space.xs).size(10.dp))
        }
    }
}

@Composable
private fun MoreMenu(onDelete: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        RsIconButton(RsIcons.More, "More", { open = true }, Modifier.size(40.dp))
        DropdownMenu(open, { open = false }) {
            DropdownMenuItem(
                text = { Text("Delete document") },
                onClick = { open = false; onDelete() },
                leadingIcon = { Icon(RsIcons.Trash, null) },
            )
        }
    }
}
