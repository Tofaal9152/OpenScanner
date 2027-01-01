package io.github.chayanforyou.scanner.feature.export

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.chayanforyou.scanner.core.ui.AppIcons
import io.github.chayanforyou.scanner.core.ui.AppSheet
import io.github.chayanforyou.scanner.core.ui.BusyCard
import io.github.chayanforyou.scanner.core.ui.LimitTextScale
import io.github.chayanforyou.scanner.core.ui.PageSheet
import io.github.chayanforyou.scanner.core.ui.Palette
import io.github.chayanforyou.scanner.core.ui.RenameDocumentDialog
import io.github.chayanforyou.scanner.core.ui.ShareTarget
import io.github.chayanforyou.scanner.core.ui.SheetAction
import io.github.chayanforyou.scanner.core.ui.SheetDivider
import io.github.chayanforyou.scanner.core.ui.Space
import io.github.chayanforyou.scanner.core.ui.rememberFileSaver
import io.github.chayanforyou.scanner.core.ui.rememberShareTargets
import io.github.chayanforyou.scanner.domain.model.Destination
import io.github.chayanforyou.scanner.domain.model.ExportFormat
import io.github.chayanforyou.scanner.domain.model.ExportedFile
import io.github.chayanforyou.scanner.domain.model.Page
import kotlinx.coroutines.launch

private const val QUICK_APPS = 4

@Composable
fun ShareSheet(viewModel: ExportViewModel, onSharePdf: () -> Unit, onShareWord: () -> Unit, onDismiss: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scheme = MaterialTheme.colorScheme
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val savePages = rememberFileSaver { saved ->
        if (saved != null) scope.launch { snackbar.showSnackbar(if (saved) "Saved" else "The file could not be saved there") }
    }
    val quickApps = rememberShareTargets("application/pdf", severalFiles = false).orEmpty()
        .distinctBy { it.packageName }.inShareOrder(state.recentApps) { it.packageName }.take(QUICK_APPS)
    var receiver by remember { mutableStateOf<ShareTarget?>(null) }
    var finished by remember { mutableStateOf(emptyList<ExportedFile>()) }
    var renaming by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ExportEffect.Deliver -> {
                    val app = receiver
                    if (app == null) finished = effect.files else {
                        viewModel.send(ExportEvent.SharedTo(app.packageName))
                        app.send(effect.files.map(ExportedFile::path))
                        onDismiss()
                    }
                }
                is ExportEffect.Message -> snackbar.showSnackbar(effect.text)
            }
        }
    }

    fun share(format: ExportFormat, app: ShareTarget? = null) {
        if (state.working || state.pages.isEmpty()) return
        receiver = app
        viewModel.send(ExportEvent.FormatChosen(format))
        viewModel.send(ExportEvent.Export(Destination.Share))
    }

    if (finished.isNotEmpty()) return ShareViaSheet(finished, state.recentApps, { viewModel.send(ExportEvent.SharedTo(it)) }, onDismiss)
    AppSheet(
        state.document?.title.orEmpty(), onDismiss, opensFully = true, bodyColor = scheme.background,
        onRename = { renaming = true }, snackbar = snackbar,
    ) { closeThen ->
        PagePreviews(state.pages)
        Surface(Modifier.padding(horizontal = Space.l).fillMaxWidth(), MaterialTheme.shapes.large, scheme.surfaceContainer) {
            Column(Modifier.height(119.dp)) {
                Text("Share", Modifier.padding(start = 18.dp, top = Space.s), color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                Row(Modifier.padding(top = Space.l)) {
                    val slot = Modifier.weight(1f)
                    quickApps.forEach { app ->
                        ShareTile(app.appName, { share(ExportFormat.Pdf, app) }, slot) { Image(app.icon, null, Modifier.size(28.dp)) }
                    }
                    ShareTile("More", { share(ExportFormat.Pdf) }, slot) { Icon(AppIcons.MoreSideways, null, Modifier.size(24.dp), tint = Palette.Grey4) }
                    repeat(QUICK_APPS - quickApps.size) { Spacer(slot) }
                }
            }
        }
        Text(
            "More Sharing Options", Modifier.padding(start = Space.xl, top = 17.dp, bottom = Space.s),
            color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
        )
        Surface(Modifier.padding(start = Space.l, end = Space.l, bottom = Space.xl).fillMaxWidth(), MaterialTheme.shapes.large, scheme.surfaceContainer) {
            Column {
                listOf(
                    SheetAction(AppIcons.ToPdf, "Share as PDF") { closeThen(onSharePdf) },
                    SheetAction(AppIcons.ToWord, "Share as Word") { closeThen(onShareWord) },
                    SheetAction(AppIcons.Images, "Share as Images") { share(ExportFormat.Jpeg) },
                    SheetAction(AppIcons.LongImage, "Share as Long Image") { share(ExportFormat.LongImage) },
                    SheetAction(AppIcons.Save, "Save to Gallery") { savePages(state.pages.map { it.processedPath }, "image/jpeg") },
                ).forEachIndexed { index, action ->
                    if (index > 0) SheetDivider(18.dp)
                    ShareRow(action, enabled = state.pages.isNotEmpty())
                }
            }
        }
    }
    if (renaming) RenameDocumentDialog(state.document?.title.orEmpty(), { viewModel.send(ExportEvent.Renamed(it)) }, { renaming = false })
    if (state.working) Dialog({}) { LimitTextScale { BusyCard(state.progressText()) } }
}

@Composable
private fun PagePreviews(pages: List<Page>) = Box(Modifier.fillMaxWidth().padding(top = Space.s, bottom = Space.m).height(233.dp), contentAlignment = Alignment.Center) {
    LazyRow(contentPadding = PaddingValues(horizontal = Space.l), horizontalArrangement = Arrangement.spacedBy(Space.m)) {
        items(pages, key = { it.id }) { page ->
            PageSheet(page.processedPath, "Page ${page.position + 1}", Modifier.size(181.dp, 233.dp), ContentScale.Fit)
        }
    }
}

@Composable
private fun ShareTile(label: String, onClick: () -> Unit, modifier: Modifier, icon: @Composable () -> Unit) = Column(
    modifier.clickable(role = Role.Button, onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally,
) {
    Box(Modifier.size(40.dp).background(Palette.Grey1, MaterialTheme.shapes.small), contentAlignment = Alignment.Center) { icon() }
    Text(label, Modifier.padding(top = Space.s), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun ShareRow(action: SheetAction, enabled: Boolean) = Row(
    Modifier.fillMaxWidth().height(55.dp).clickable(enabled, role = Role.Button, onClick = action.onClick).padding(horizontal = Space.xl),
    horizontalArrangement = Arrangement.spacedBy(Space.l), verticalAlignment = Alignment.CenterVertically,
) {
    Icon(action.icon, null, Modifier.size(24.dp))
    Text(action.label, style = MaterialTheme.typography.bodyLarge)
}
