package io.github.chayanforyou.rescanner.feature.collage

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import io.github.chayanforyou.rescanner.core.ui.AcceptButton
import io.github.chayanforyou.rescanner.core.ui.BackAction
import io.github.chayanforyou.rescanner.core.ui.BusyOverlay
import io.github.chayanforyou.rescanner.core.ui.PageChip
import io.github.chayanforyou.rescanner.core.ui.Palette
import io.github.chayanforyou.rescanner.core.ui.ReScannerTheme
import io.github.chayanforyou.rescanner.core.ui.RsTopBar
import io.github.chayanforyou.rescanner.core.ui.Space
import io.github.chayanforyou.rescanner.core.ui.ToolSheet
import io.github.chayanforyou.rescanner.domain.model.A4_ASPECT
import io.github.chayanforyou.rescanner.domain.model.CollageLayout
import io.github.chayanforyou.rescanner.domain.model.PlacedImage

@Composable
fun CollageScreen(viewModel: CollageViewModel, onSaved: (documentId: String) -> Unit, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is CollageEffect.Saved -> onSaved(effect.documentId)
                is CollageEffect.Message -> snackbar.showSnackbar(effect.text)
            }
        }
    }
    ReScannerTheme(dark = true) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column {
                RsTopBar("Collage", onBack)
                Box(Modifier.weight(1f)) {
                    LazyColumn(contentPadding = PaddingValues(6.dp), verticalArrangement = Arrangement.spacedBy(Space.m)) {
                        itemsIndexed(state.sheets) { index, placed -> Sheet(placed, "${index + 1}/${state.sheets.size}") }
                    }
                    SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
                }
                ToolSheet {
                    Row(Modifier.fillMaxWidth().padding(end = Space.l), verticalAlignment = Alignment.CenterVertically) {
                        LazyRow(
                            Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(horizontal = Space.l, vertical = Space.s),
                        ) {
                            items(CollageLayout.entries) { layout -> LayoutTile(layout, layout == state.layout) { viewModel.send(CollageEvent.LayoutChosen(layout)) } }
                        }
                        AcceptButton("Save", { viewModel.send(CollageEvent.Save) }, Modifier.padding(start = Space.m), enabled = state.pages.isNotEmpty() && !state.saving)
                    }
                }
            }
            if (state.saving) {
                BackAction {}
                BusyOverlay("Saving…")
            }
        }
    }
}

@Composable
private fun Sheet(placed: List<PlacedImage>, position: String) {
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(A4_ASPECT).background(Palette.White)) {
        placed.forEach {
            AsyncImage(
                it.path, null, Modifier.offset(maxWidth * it.left, maxWidth * it.top).size(maxWidth * it.width, maxWidth * it.height),
                contentScale = ContentScale.FillBounds,
            )
        }
        PageChip(Modifier.offset(Space.s, Space.s), height = 22.dp) { Text(position, style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
private fun LayoutTile(layout: CollageLayout, selected: Boolean, onSelect: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    val cell = if (selected) primary else Palette.Grey2
    Column(Modifier.selectable(selected, role = Role.RadioButton, onClick = onSelect), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(
            Modifier.size(60.dp).background(Palette.White, MaterialTheme.shapes.small)
                .border(2.dp, if (selected) primary else Color.Transparent, MaterialTheme.shapes.small).padding(6.dp),
        ) {
            val gap = 3.dp.toPx()
            val part = Size((size.width - gap * (layout.columns - 1)) / layout.columns, (size.height - gap * (layout.rows - 1)) / layout.rows)
            repeat(layout.rows) { row ->
                repeat(layout.columns) { column -> drawRect(cell, Offset(column * (part.width + gap), row * (part.height + gap)), part) }
            }
        }
        Text("${layout.rows}x${layout.columns}", style = MaterialTheme.typography.labelSmall)
    }
}
