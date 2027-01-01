package io.github.chayanforyou.openscanner.core.ui

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import io.github.chayanforyou.openscanner.core.common.formatSize
import io.github.chayanforyou.openscanner.domain.model.Destination
import io.github.chayanforyou.openscanner.domain.model.ExportedFile
import kotlinx.coroutines.launch

/** Hands finished files to the share sheet or to a folder the user picks, and says how that went. */
@Composable
fun rememberFileDelivery(snackbar: SnackbarHostState): (files: List<ExportedFile>, destination: Destination) -> Unit {
    val scope = rememberCoroutineScope()
    val share = rememberFileSharer()
    val save = rememberFileSaver { saved ->
        if (saved != null) scope.launch { snackbar.showSnackbar(if (saved) "Saved" else "The file could not be saved there") }
    }
    return { files, destination ->
        val paths = files.map { it.path }
        val type = files.first().mimeType
        if (destination == Destination.Share) share(paths, type) else save(paths, type)
        scope.launch { snackbar.showSnackbar("Ready, ${formatSize(files.sumOf { it.sizeBytes })}") }
    }
}
