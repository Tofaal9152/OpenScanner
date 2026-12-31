package io.github.chayanforyou.rescanner.feature.export

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.chayanforyou.rescanner.core.common.formatSize
import io.github.chayanforyou.rescanner.core.ui.BusyOverlay
import io.github.chayanforyou.rescanner.core.ui.PageSheet
import io.github.chayanforyou.rescanner.core.ui.RsButton
import io.github.chayanforyou.rescanner.core.ui.RsIcons
import io.github.chayanforyou.rescanner.core.ui.RsTopBar
import io.github.chayanforyou.rescanner.core.ui.SegmentedChoice
import io.github.chayanforyou.rescanner.core.ui.Space
import io.github.chayanforyou.rescanner.core.ui.rememberFileSaver
import io.github.chayanforyou.rescanner.core.ui.rememberFileSharer
import io.github.chayanforyou.rescanner.domain.model.ExportFormat
import io.github.chayanforyou.rescanner.domain.model.ExportQuality
import io.github.chayanforyou.rescanner.domain.model.Page
import io.github.chayanforyou.rescanner.domain.model.PageSize
import kotlinx.coroutines.launch

@Composable
fun ExportScreen(viewModel: ExportViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val send = viewModel::send
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val share = rememberFileSharer()
    val save = rememberFileSaver { saved ->
        if (saved != null) scope.launch { snackbar.showSnackbar(if (saved) "Saved" else "The file could not be saved there") }
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ExportEffect.Deliver -> {
                    val paths = effect.files.map { it.path }
                    val type = effect.files.first().mimeType
                    if (effect.destination == Destination.Share) share(paths, type) else save(paths, type)
                    scope.launch { snackbar.showSnackbar("Ready, ${formatSize(effect.files.sumOf { it.sizeBytes })}") }
                }
                is ExportEffect.Message -> snackbar.showSnackbar(effect.text)
            }
        }
    }

    Scaffold(
        topBar = { RsTopBar("Share", onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                Row(
                    Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = Space.l, vertical = Space.m),
                    horizontalArrangement = Arrangement.spacedBy(Space.m),
                ) {
                    val ready = state.document != null && !state.working
                    RsButton("Save", { send(ExportEvent.Export(Destination.Save)) }, Modifier.weight(1f), RsIcons.Save, outlined = true, enabled = ready)
                    RsButton("Share", { send(ExportEvent.Export(Destination.Share)) }, Modifier.weight(1f), RsIcons.Share, accent = true, enabled = ready)
                }
            }
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.xl),
        ) {
            state.document?.let { doc ->
                Row(horizontalArrangement = Arrangement.spacedBy(Space.l), verticalAlignment = Alignment.CenterVertically) {
                    PageSheet(doc.coverPath, null, Modifier.width(72.dp).height(94.dp))
                    Column {
                        Text(doc.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (doc.pageCount == 1) "1 page" else "${doc.pageCount} pages",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            Choice("Format") {
                SegmentedChoice(
                    listOf(ExportFormat.Pdf to "PDF", ExportFormat.Jpeg to "Images", ExportFormat.LongImage to "Long image"), state.format,
                    { send(ExportEvent.FormatChosen(it)) },
                )
            }
            if (state.format == ExportFormat.Pdf) {
                Choice("Page size", if (state.pageSize == PageSize.Auto) "Each page keeps the shape of its scan." else null) {
                    SegmentedChoice(PageSize.entries.map { it to it.name }, state.pageSize, { send(ExportEvent.PageSizeChosen(it)) })
                }
            }
            if (state.format != ExportFormat.LongImage) Choice("Quality", state.quality.note()) {
                SegmentedChoice(ExportQuality.entries.map { it to it.name }, state.quality, { send(ExportEvent.QualityChosen(it)) })
            }
        }
    }
    if (state.working) BusyOverlay("Writing page ${(state.done + 1).coerceAtMost(state.document?.pageCount ?: 1)} of ${state.document?.pageCount ?: 1}")
}

private fun ExportQuality.note() = when (this) {
    ExportQuality.High -> "Full resolution, best for printing."
    ExportQuality.Medium -> "Sharp on screen, smaller file."
    ExportQuality.Small -> "Smallest file, good for sending."
}

@Composable
private fun Choice(title: String, note: String? = null, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        content()
        if (note != null) Text(note, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
}
