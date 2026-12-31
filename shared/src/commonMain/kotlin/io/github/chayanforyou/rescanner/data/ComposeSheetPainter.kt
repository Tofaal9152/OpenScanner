package io.github.chayanforyou.rescanner.data

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import io.github.chayanforyou.rescanner.domain.engine.SheetPainter
import io.github.chayanforyou.rescanner.domain.model.PlacedImage
import io.github.chayanforyou.rescanner.domain.repository.ImageStore
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap

// A4 at 300 dpi.
private const val SHEET_WIDTH = 2480
private const val SHEET_HEIGHT = 3508

class ComposeSheetPainter(private val images: ImageStore, private val io: CoroutineDispatcher) : SheetPainter {
    override suspend fun paintSheet(targetPath: String, placed: List<PlacedImage>) = withContext(io) {
        val sheet = ImageBitmap(SHEET_WIDTH, SHEET_HEIGHT)
        val canvas = Canvas(sheet)
        canvas.drawRect(Rect(Offset.Zero, Size(SHEET_WIDTH.toFloat(), SHEET_HEIGHT.toFloat())), Paint().apply { color = Color.White })
        val smooth = Paint().apply { filterQuality = FilterQuality.High }
        fun Float.px() = (this * SHEET_WIDTH).roundToInt()
        placed.forEach {
            canvas.drawImageRect(
                images.read(it.path).decodeToImageBitmap(),
                dstOffset = IntOffset(it.left.px(), it.top.px()), dstSize = IntSize(it.width.px(), it.height.px()), paint = smooth,
            )
        }
        images.write(targetPath, sheet.toJpeg(95))
    }
}
