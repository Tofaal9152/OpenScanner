package io.github.chayanforyou.rescanner.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** In marks, positions and lengths are fractions of the page width, so they fit every size a page is drawn in. */
@Serializable
data class MarkPoint(val x: Float, val y: Float)

@Serializable
data class InkLine(val points: List<MarkPoint>, val width: Float, val color: Int = 0, val erases: Boolean = false)

/** [degrees] turn the frame clockwise around its center. */
@Serializable
data class MarkFrame(val center: MarkPoint, val width: Float, val height: Float, val degrees: Float = 0f)

@Serializable
sealed interface Mark

/** A mark that is put on the page as one piece and can be moved. */
@Serializable
sealed interface PlacedMark : Mark {
    val frame: MarkFrame
    fun placed(frame: MarkFrame): PlacedMark
}

@Serializable
@SerialName("brush")
data class BrushMark(val lines: List<InkLine>) : Mark

@Serializable
@SerialName("mosaic")
data class MosaicMark(val lines: List<InkLine>) : Mark

/** Shows bare paper where it was drawn. */
@Serializable
@SerialName("erase")
data class EraseMark(val lines: List<InkLine>) : Mark

/** [signature] is drawn in fractions of the frame width, [boldness] times as thick as it was signed. */
@Serializable
@SerialName("signature")
data class SignatureMark(
    val signature: Signature,
    override val frame: MarkFrame,
    /** Replaces the colours it was signed in. */
    val color: Int? = null,
    val boldness: Float = 1f,
) : PlacedMark {
    override fun placed(frame: MarkFrame) = copy(frame = frame)
}

@Serializable
@SerialName("text")
data class TextMark(
    val text: String,
    val color: Int,
    override val frame: MarkFrame,
    val isWatermark: Boolean = false,
) : PlacedMark {
    override fun placed(frame: MarkFrame) = copy(frame = frame)
}

@Serializable
data class Signature(val lines: List<InkLine>, val aspectRatio: Float)

/** Marks as they lie on the page after [quarterTurns]. */
@Serializable
data class PageMarks(val items: List<Mark> = emptyList(), val quarterTurns: Int = 0) {
    /** [aspectRatio] is that of the page after [turns]. */
    fun turnedTo(turns: Int, aspectRatio: Float): PageMarks {
        val steps = (turns - quarterTurns).mod(4)
        val turned = (steps - 1 downTo 0).fold(items) { marks, stepsLeft ->
            val ratio = if (stepsLeft % 2 == 0) aspectRatio else 1 / aspectRatio
            marks.map { it.turnedRight(ratio) }
        }
        return PageMarks(turned, turns.mod(4))
    }
}

/** [ratio] is width over height of the page after this turn, which is its height in widths before it. */
private fun Mark.turnedRight(ratio: Float): Mark = when (this) {
    is BrushMark -> copy(lines = lines.map { it.turnedRight(ratio) })
    is MosaicMark -> copy(lines = lines.map { it.turnedRight(ratio) })
    is EraseMark -> copy(lines = lines.map { it.turnedRight(ratio) })
    is PlacedMark -> placed(
        MarkFrame(frame.center.turnedRight(ratio), frame.width / ratio, frame.height / ratio, (frame.degrees + 90).mod(360f)),
    )
}

private fun InkLine.turnedRight(ratio: Float) = copy(points = points.map { it.turnedRight(ratio) }, width = width / ratio)

private fun MarkPoint.turnedRight(ratio: Float) = MarkPoint(1 - y / ratio, x / ratio)
