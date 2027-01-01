package io.github.chayanforyou.openscanner.feature.camera

import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import io.github.chayanforyou.openscanner.core.ui.Palette
import io.github.chayanforyou.openscanner.core.ui.on
import io.github.chayanforyou.openscanner.core.ui.polygon
import io.github.chayanforyou.openscanner.domain.model.NormPoint
import io.github.chayanforyou.openscanner.domain.model.Quad

private const val OUTLINE_MOVE_MS = 200

@Composable
internal fun ViewfinderOverlay(tracker: PageTracker, grid: Boolean, outlined: Boolean, modifier: Modifier) {
    // Without a page the whole picture is what gets scanned, so the outline goes around all of it.
    val corners = slidingCorners(tracker.outline ?: Quad.Full)
    Canvas(modifier) {
        val image = fitted(tracker.frameAspect)
        if (grid) drawThirds(image)
        if (!outlined) return@Canvas
        val outline = polygon(corners.map { it.on(image.deflate(2.dp.toPx())) })
        drawPath(outline, Palette.ToolTeal.copy(alpha = 0.1f))
        drawPath(outline, Palette.ToolTeal, style = Stroke(2.dp.toPx(), join = StrokeJoin.Miter))
    }
}

/** Detection reports a few times a second; moving the corners in between keeps the outline calm. */
@Composable
private fun slidingCorners(quad: Quad): List<NormPoint> = quad.corners.map { corner ->
    val at by animateOffsetAsState(Offset(corner.x, corner.y), tween(OUTLINE_MOVE_MS))
    NormPoint(at.x, at.y)
}

private fun DrawScope.fitted(aspect: Float): Rect {
    val fit = if (size.width / size.height > aspect) Size(size.height * aspect, size.height) else Size(size.width, size.width / aspect)
    return Rect(Offset((size.width - fit.width) / 2, (size.height - fit.height) / 2), fit)
}

private fun DrawScope.drawThirds(area: Rect) {
    val color = Palette.White.copy(alpha = 0.5f)
    for (part in 1..2) {
        val x = area.left + area.width * part / 3
        val y = area.top + area.height * part / 3
        drawLine(color, Offset(x, area.top), Offset(x, area.bottom), 1.dp.toPx())
        drawLine(color, Offset(area.left, y), Offset(area.right, y), 1.dp.toPx())
    }
}
