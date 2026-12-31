package io.github.chayanforyou.rescanner.core.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

private const val MAX_IMAGES = 50

internal tailrec fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}

@Composable
actual fun LightStatusBarIcons(light: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    SideEffect {
        val window = view.context.activity()?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !light
            isAppearanceLightNavigationBars = !light
        }
    }
}

@Composable
actual fun rememberImagePicker(onPicked: (List<String>) -> Unit): () -> Unit {
    val callback by rememberUpdatedState(onPicked)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(MAX_IMAGES)) { uris ->
        if (uris.isNotEmpty()) callback(uris.map(Uri::toString))
    }
    return remember(launcher) {
        { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    }
}

@Composable
actual fun rememberFileSharer(): (paths: List<String>, mimeType: String) -> Unit {
    val context = LocalContext.current
    return remember(context) {
        { paths, mimeType ->
            val uris = ArrayList(paths.map { FileProvider.getUriForFile(context, "${context.packageName}.files", File(it)) })
            val send = if (uris.size == 1) {
                Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris.first())
            } else {
                Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            }
            send.type = mimeType
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            // The chooser shows a preview and hands on read access only for URIs in the clip.
            send.clipData = ClipData.newUri(context.contentResolver, "Scan", uris.first()).apply {
                uris.drop(1).forEach { addItem(ClipData.Item(it)) }
            }
            context.startActivity(Intent.createChooser(send, null))
        }
    }
}

@Composable
actual fun rememberFileSaver(onResult: (saved: Boolean?) -> Unit): (paths: List<String>, mimeType: String) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val callback by rememberUpdatedState(onResult)
    // Survives the activity being recreated while the system dialog is open.
    var pending by rememberSaveable { mutableStateOf(emptyList<String>()) }

    fun copy(target: Uri?, createChild: ((Uri, File) -> Uri?)?) {
        val files = pending.map(::File)
        if (target == null) return callback(null)
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                try {
                    files.forEach { file ->
                        val uri = if (createChild == null) target else createChild(target, file)
                        val out = uri?.let { context.contentResolver.openOutputStream(it, "w") }
                            ?: throw IOException("No output for ${file.name}")
                        out.use { o -> file.inputStream().use { it.copyTo(o) } }
                    }
                    true
                } catch (_: IOException) {
                    false
                } catch (_: SecurityException) {
                    false
                }
            }
            callback(saved)
        }
    }

    val single = rememberLauncherForActivityResult(CreateFile) { copy(it, null) }
    val folder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        copy(tree) { root, file ->
            val parent = DocumentsContract.buildDocumentUriUsingTree(root, DocumentsContract.getTreeDocumentId(root))
            DocumentsContract.createDocument(context.contentResolver, parent, "image/jpeg", file.name)
        }
    }
    return { paths, mimeType ->
        pending = paths
        try {
            if (paths.size == 1) single.launch(mimeType to File(paths.first()).name) else folder.launch(null)
        } catch (_: ActivityNotFoundException) {
            callback(false)
        }
    }
}

/** Like CreateDocument, but the MIME type can differ per launch. */
private object CreateFile : androidx.activity.result.contract.ActivityResultContract<Pair<String, String>, Uri?>() {
    override fun createIntent(context: Context, input: Pair<String, String>): Intent =
        Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType(input.first)
            .putExtra(Intent.EXTRA_TITLE, input.second)

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
        intent?.data.takeIf { resultCode == Activity.RESULT_OK }
}
