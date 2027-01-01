package io.github.chayanforyou.openscanner.feature.camera

import io.github.chayanforyou.openscanner.domain.model.Quad
import kotlin.math.hypot

private const val STEADY_DISTANCE = 0.02f
private const val STEADY_FRAMES = 6
private const val FRAMES_TO_FORGET = 3

/** Follows the page through the live frames and tells when it has been held still long enough to photograph. */
data class PageTracker(
    val outline: Quad? = null,
    val frameAspect: Float = 3f / 4f,
    private val steadyFrames: Int = 0,
    private val missedFrames: Int = 0,
    private val waitingForMovement: Boolean = false,
) {
    val readyToCapture: Boolean get() = !waitingForMovement && steadyFrames >= STEADY_FRAMES

    fun seen(quad: Quad?, aspect: Float): PageTracker {
        if (quad == null) {
            val missed = missedFrames + 1
            // One missed frame is common, so the outline stays for a moment instead of flickering.
            return copy(
                outline = outline.takeIf { missed < FRAMES_TO_FORGET },
                frameAspect = aspect,
                steadyFrames = 0,
                missedFrames = missed,
                waitingForMovement = waitingForMovement && missed < FRAMES_TO_FORGET,
            )
        }
        val still = outline != null && outline.distanceTo(quad) < STEADY_DISTANCE
        return PageTracker(
            outline = quad,
            frameAspect = aspect,
            steadyFrames = if (still) steadyFrames + 1 else 0,
            waitingForMovement = waitingForMovement && still,
        )
    }

    /** Without this, automatic capture would photograph the same page again and again. */
    fun captured(): PageTracker = copy(steadyFrames = 0, waitingForMovement = true)
}

private fun Quad.distanceTo(other: Quad): Float =
    corners.zip(other.corners).maxOf { (a, b) -> hypot(a.x - b.x, a.y - b.y) }
