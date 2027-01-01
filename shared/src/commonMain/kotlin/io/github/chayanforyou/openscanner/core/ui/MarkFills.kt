package io.github.chayanforyou.openscanner.core.ui

import androidx.compose.ui.graphics.ImageBitmap
import io.github.chayanforyou.openscanner.domain.engine.ScanEngine
import io.github.chayanforyou.openscanner.domain.model.EraseMark
import io.github.chayanforyou.openscanner.domain.model.Mark
import io.github.chayanforyou.openscanner.domain.model.MosaicMark
import io.github.chayanforyou.openscanner.domain.model.RewordedMark
import io.github.chayanforyou.openscanner.domain.repository.ImageStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap

/** Pictures of the whole page that show through some marks: [mosaic] in blocks, [paper] without anything written on it. */
data class MarkFills(val mosaic: ImageBitmap? = null, val paper: ImageBitmap? = null)

class MakeMarkFills(private val engine: ScanEngine, private val images: ImageStore) {
    /** Makes what the [marks] need. */
    suspend operator fun invoke(pagePath: String, marks: List<Mark>): MarkFills = MarkFills(
        mosaic = if (marks.any { it is MosaicMark }) withContext(Dispatchers.Default) { mosaicOf(load(pagePath)) } else null,
        paper = if (marks.any { it is EraseMark || it is RewordedMark }) paperOf(pagePath) else null,
    )

    private suspend fun paperOf(pagePath: String): ImageBitmap {
        val path = images.previewPath("paper_${pagePath.hashCode().toUInt()}.jpg")
        engine.clearPaper(pagePath, path)
        return withContext(Dispatchers.Default) { load(path) }.also { images.delete(path) }
    }

    private fun load(path: String) = images.read(path).decodeToImageBitmap()
}
