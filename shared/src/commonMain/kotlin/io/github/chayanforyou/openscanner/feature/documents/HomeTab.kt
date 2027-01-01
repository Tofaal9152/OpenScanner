package io.github.chayanforyou.openscanner.feature.documents

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.chayanforyou.openscanner.core.ui.AppIcons
import io.github.chayanforyou.openscanner.core.ui.SearchBox
import io.github.chayanforyou.openscanner.core.ui.Space
import io.github.chayanforyou.openscanner.domain.model.Document

private const val RECENT_LIMIT = 10

@Composable
internal fun HomeTab(
    state: DocumentsState,
    padding: PaddingValues,
    tools: List<ToolItem>,
    onSearch: () -> Unit,
    onViewAll: () -> Unit,
    onOpen: (Document) -> Unit,
    onSelect: (Document) -> Unit,
    onExport: (Document) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val recent = state.recent.take(RECENT_LIMIT)
    Column(Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding()).background(scheme.surfaceContainer)) {
        Column(Modifier.statusBarsPadding().padding(top = 10.dp, start = Space.l, end = Space.l).height(46.dp)) {
            SearchBox(
                iconSize = 24.dp, color = scheme.background,
                Modifier.fillMaxWidth().height(36.dp).clickable(role = Role.Button, onClick = onSearch),
            ) { Text("Search", color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            item(key = "tools") {
                Box(Modifier.background(Brush.verticalGradient(listOf(scheme.surfaceContainer, scheme.background)))) {
                    Column(Modifier.padding(horizontal = Space.l).padding(bottom = Space.m)) { ToolGrid(tools, ToolGridStyle.Home) }
                }
            }
            item(key = "recents") {
                Box(Modifier.background(scheme.background)) {
                    Row(
                        Modifier.fillMaxWidth().height(48.dp)
                            .background(scheme.surfaceContainer, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                            .padding(start = Space.l, top = 18.dp),
                    ) {
                        Text("Recents", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                        Row(
                            Modifier.clickable(role = Role.Button, onClick = onViewAll).padding(top = 4.dp, end = Space.l),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("View All", color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            Icon(AppIcons.ChevronRight, null, Modifier.padding(start = 2.dp).size(12.dp), tint = scheme.onSurfaceVariant)
                        }
                    }
                }
            }
            if (recent.isEmpty() && state.loaded) {
                item(key = "empty") {
                    Text(
                        "Nothing scanned yet. Import a photo of a page to start.",
                        Modifier.fillMaxWidth().padding(Space.xxl),
                        color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                    )
                }
            }
            items(recent, key = { it.id }) { doc ->
                Column {
                    DocumentRow(doc, doc.id in state.selection, { onOpen(doc) }, { onSelect(doc) })
                    if (doc.id == recent.first().id) QuickActions({ onExport(doc) }, { onOpen(doc) })
                }
            }
        }
        Column(Modifier.fillMaxWidth().height(68.dp).background(scheme.background)) {
            Row(
                Modifier.fillMaxWidth().height(48.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(AppIcons.Shield, null, Modifier.size(12.dp), tint = scheme.onSurfaceVariant)
                Text(
                    "Your files stay on this device.", Modifier.padding(start = Space.xs),
                    color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun QuickActions(onExport: () -> Unit, onView: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = Space.l)) {
        Row(Modifier.padding(top = Space.s), horizontalArrangement = Arrangement.spacedBy(Space.l)) {
            listOf("Share" to onExport, "To PDF" to onExport, "View" to onView).forEach { (label, action) ->
                Box(
                    Modifier.weight(1f).height(32.dp).background(scheme.secondaryContainer, MaterialTheme.shapes.small)
                        .clickable(role = Role.Button, onClick = action),
                    contentAlignment = Alignment.Center,
                ) { Text(label, style = MaterialTheme.typography.labelMedium) }
            }
        }
        Box(Modifier.padding(top = 11.dp).fillMaxWidth().height(1.dp).background(scheme.outlineVariant))
    }
}
