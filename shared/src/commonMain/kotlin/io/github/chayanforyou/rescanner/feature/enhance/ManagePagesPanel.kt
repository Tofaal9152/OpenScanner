package io.github.chayanforyou.rescanner.feature.enhance

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import io.github.chayanforyou.rescanner.core.ui.BackAction
import io.github.chayanforyou.rescanner.core.ui.DeletePagesDialog
import io.github.chayanforyou.rescanner.core.ui.PageTile
import io.github.chayanforyou.rescanner.core.ui.ReorderablePage
import io.github.chayanforyou.rescanner.core.ui.RsIcons
import io.github.chayanforyou.rescanner.core.ui.SelectionBox
import io.github.chayanforyou.rescanner.core.ui.SheetTitleBar
import io.github.chayanforyou.rescanner.core.ui.Space
import io.github.chayanforyou.rescanner.core.ui.ToolButton
import io.github.chayanforyou.rescanner.core.ui.ToolSheet

/** Turning and deleting take effect at once; a new order is only kept when it is accepted. */
@Composable
internal fun ManagePagesPanel(state: EnhanceState, send: (EnhanceEvent) -> Unit, onClose: () -> Unit) {
    val pagesById = state.items.associate { it.page.id to it.page }
    var draggedOrder by remember { mutableStateOf(state.items.map { it.page.id }) }
    val order = draggedOrder.filter { it in pagesById }
    var chosen by remember { mutableStateOf(setOfNotNull(state.item?.page?.id)) }
    val selection = chosen.filterTo(mutableSetOf()) { it in pagesById }
    var confirmingDelete by remember { mutableStateOf(false) }

    BackAction(onBack = onClose)
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column {
            SelectionTitle(selection.size, allSelected = selection.size == order.size) { selectAll ->
                chosen = if (selectAll) order.toSet() else emptySet()
            }
            ReorderHint()
            val grid = rememberLazyGridState()
            LazyVerticalGrid(
                GridCells.Fixed(2), Modifier.weight(1f).fillMaxWidth(), grid,
                contentPadding = PaddingValues(start = Space.l, end = Space.l, bottom = Space.l),
                horizontalArrangement = Arrangement.spacedBy(Space.s),
                verticalArrangement = Arrangement.spacedBy(Space.l),
            ) {
                itemsIndexed(order, key = { _, id -> id }) { index, id ->
                    val selected = id in selection
                    ReorderablePage(
                        index, order, grid,
                        onMove = { moved, onto -> draggedOrder = order.moved(moved, onto) },
                        onDropped = {},
                        clickLabel = if (selected) "Deselect page" else "Select page",
                        onClick = { chosen = if (selected) selection - id else selection + id },
                    ) {
                        PageTile(pagesById.getValue(id), index, ContentScale.Crop) {
                            if (selected) Box(Modifier.matchParentSize().border(2.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.extraSmall))
                            SelectionBox(selected, Modifier.align(Alignment.TopEnd).padding(Space.s))
                        }
                    }
                }
            }
            ToolSheet {
                Row(Modifier.fillMaxWidth().padding(vertical = Space.m)) {
                    val slot = Modifier.weight(1f)
                    val anySelected = selection.isNotEmpty()
                    ToolButton(RsIcons.RotateLeft, "Left", { send(EnhanceEvent.TurnPages(selection, quarterTurns = -1)) }, slot, anySelected)
                    ToolButton(RsIcons.RotateRight, "Right", { send(EnhanceEvent.TurnPages(selection, quarterTurns = 1)) }, slot, anySelected)
                    ToolButton(RsIcons.Trash, "Delete", { confirmingDelete = true }, slot, anySelected)
                }
                SheetTitleBar("Manage Pages", onClose, { send(EnhanceEvent.PagesReordered(order)); onClose() }, acceptEnabled = true)
            }
        }
    }
    if (confirmingDelete) {
        DeletePagesDialog(selection.size, state.documentPageCount, { send(EnhanceEvent.DeletePages(selection)) }, { confirmingDelete = false })
    }
}

private fun List<String>.moved(id: String, ontoId: String) = toMutableList().apply { add(this@moved.indexOf(ontoId), removeAt(indexOf(id))) }

@Composable
private fun SelectionTitle(selectedCount: Int, allSelected: Boolean, onSelectAll: (Boolean) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth().background(scheme.surfaceContainer).statusBarsPadding().height(56.dp)) {
        Text("$selectedCount selected", Modifier.align(Alignment.Center), style = MaterialTheme.typography.titleLarge)
        TextButton({ onSelectAll(!allSelected) }, Modifier.align(Alignment.CenterEnd)) {
            Text(if (allSelected) "Deselect All" else "Select All", color = scheme.primary, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun ReorderHint() {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.padding(horizontal = Space.l, vertical = Space.m),
        horizontalArrangement = Arrangement.spacedBy(Space.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(RsIcons.Info, null, Modifier.size(16.dp), tint = color)
        Text("Hold and drag to reorder", color = color, style = MaterialTheme.typography.bodySmall)
    }
}
