package io.github.chayanforyou.rescanner.core.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.IntSize
import coil3.compose.AsyncImage

private const val MAX_ZOOM = 5f

/** Pinch or double-tap to zoom. One-finger drags reach the pager until the image is zoomed in. */
@Composable
fun ZoomableImage(path: String, description: String, modifier: Modifier = Modifier, onTap: () -> Unit = {}) {
    var zoom by remember(path) { mutableStateOf(1f) }
    val currentOnTap by rememberUpdatedState(onTap)
    var pan by remember(path) { mutableStateOf(Offset.Zero) }

    fun apply(factor: Float, move: Offset, around: Offset, size: IntSize) {
        val next = (zoom * factor).coerceIn(1f, MAX_ZOOM)
        val center = Offset(size.width / 2f, size.height / 2f)
        // Keeps the point between the fingers where it is while the scale changes.
        val moved = (pan - (around - center)) * (next / zoom) + (around - center) + move
        val limitX = size.width * (next - 1) / 2
        val limitY = size.height * (next - 1) / 2
        pan = Offset(moved.x.coerceIn(-limitX, limitX), moved.y.coerceIn(-limitY, limitY))
        zoom = next
    }

    AsyncImage(
        model = path,
        contentDescription = description,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .clipToBounds()
            .pointerInput(path) {
                detectTapGestures(onTap = { currentOnTap() }, onDoubleTap = { apply(if (zoom > 1f) 1f / zoom else 2.5f, Offset.Zero, it, size) })
            }
            .pointerInput(path) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val fingers = event.changes.count { it.pressed }
                        if (fingers > 1 || (fingers == 1 && zoom > 1f)) {
                            apply(event.calculateZoom(), event.calculatePan(), event.calculateCentroid(), size)
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .graphicsLayer {
                scaleX = zoom
                scaleY = zoom
                translationX = pan.x
                translationY = pan.y
            }
    )
}
