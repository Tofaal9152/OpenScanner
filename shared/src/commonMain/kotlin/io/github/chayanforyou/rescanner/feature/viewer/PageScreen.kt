package io.github.chayanforyou.rescanner.feature.viewer

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.chayanforyou.rescanner.core.ui.PageChip
import io.github.chayanforyou.rescanner.core.ui.Palette
import io.github.chayanforyou.rescanner.core.ui.ReScannerTheme
import io.github.chayanforyou.rescanner.core.ui.RoundToolButton
import io.github.chayanforyou.rescanner.core.ui.RsIconButton
import io.github.chayanforyou.rescanner.core.ui.RsIcons
import io.github.chayanforyou.rescanner.core.ui.Space
import io.github.chayanforyou.rescanner.core.ui.ZoomableImage
import io.github.chayanforyou.rescanner.core.ui.rememberFileSaver
import io.github.chayanforyou.rescanner.core.ui.rememberUnavailableNotice
import io.github.chayanforyou.rescanner.domain.model.Page

@Composable
fun PageScreen(
    viewModel: ViewerViewModel,
    startIndex: Int,
    onEdit: (index: Int) -> Unit,
    onShare: () -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val announceUnavailable = rememberUnavailableNotice(snackbar)
    val savePage = rememberFileSaver { saved -> if (saved == false) viewModel.send(ViewerEvent.SavingPageFailed) }
    ViewerEffects(viewModel, snackbar, onDocumentGone = onBack)

    ReScannerTheme(dark = true) {
        // The pager reads its start page once, so it must not exist before the pages do.
        if (state.pages.isEmpty()) return@ReScannerTheme
        val pager = rememberPagerState(startIndex.coerceIn(state.pages.indices)) { state.pages.size }
        val page = state.pages.getOrNull(pager.currentPage)
        Surface(Modifier.fillMaxSize(), color = Palette.Black, contentColor = MaterialTheme.colorScheme.onBackground) {
            Box {
                HorizontalPager(pager, Modifier.fillMaxSize(), key = { state.pages[it].id }) { index ->
                    ZoomableImage(state.pages[index].processedPath, "Page ${index + 1}", Modifier.fillMaxSize())
                }
                RsIconButton(RsIcons.Back, "Back", onBack, Modifier.statusBarsPadding().padding(Space.xs))
                Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
                    SnackbarHost(snackbar)
                    PageChip(height = 22.dp) { Text("${pager.currentPage + 1}/${state.pages.size}", style = MaterialTheme.typography.bodySmall) }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 20.dp, bottom = Space.l)) {
                        val slot = Modifier.weight(1f)
                        RoundToolButton(RsIcons.EditPage, "Edit", { onEdit(pager.currentPage) }, slot)
                        RoundToolButton(RsIcons.ToWord, "To Word", { announceUnavailable("To Word") }, slot)
                        RoundToolButton(RsIcons.Save, "Save to Gallery", { page?.let { savePage(listOf(it.processedPath), "image/jpeg") } }, slot)
                        RoundToolButton(RsIcons.Share, "Share", onShare, slot)
                    }
                }
            }
        }
    }
}
