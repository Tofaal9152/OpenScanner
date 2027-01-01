package io.github.chayanforyou.openscanner.feature.documents

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.chayanforyou.openscanner.core.ui.AppIcons
import io.github.chayanforyou.openscanner.core.ui.Space
import io.github.chayanforyou.openscanner.domain.model.Folder
import io.github.chayanforyou.openscanner.domain.model.Page

@Composable
internal fun MoveDialog(state: DocumentsState, onMove: (String?) -> Unit, onNewFolder: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Move to") },
        text = {
            LazyColumn {
                if (state.folderId != null) item { Target(AppIcons.Page, "No folder") { onMove(null) } }
                items(state.folders.filter { it.id != state.folderId }, key = { it.id }) { folder ->
                    Target(AppIcons.Folder, folder.name) { onMove(folder.id) }
                }
                item { Target(AppIcons.FolderPlus, "New folder", onNewFolder) }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun Target(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 52.dp),
        horizontalArrangement = Arrangement.spacedBy(Space.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null)
        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
