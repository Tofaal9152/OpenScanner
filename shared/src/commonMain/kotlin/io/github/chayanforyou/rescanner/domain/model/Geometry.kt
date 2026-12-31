package io.github.chayanforyou.rescanner.domain.model

import kotlin.math.abs

/** A point in normalised image space: (0,0) is top-left, (1,1) bottom-right. */
data class NormPoint(val x: Float, val y: Float) {
    fun clamped() = NormPoint(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f))
}

/** Page corners in clockwise order starting at the top-left. */
data class Quad(
    val topLeft: NormPoint,
    val topRight: NormPoint,
    val bottomRight: NormPoint,
    val bottomLeft: NormPoint,
) {
    val corners: List<NormPoint> get() = listOf(topLeft, topRight, bottomRight, bottomLeft)

    fun withCorner(index: Int, point: NormPoint): Quad =
        fromCorners(corners.toMutableList().also { it[index] = point.clamped() })

    /** Moves the edge between corner [index] and the next one by the given delta. */
    fun withEdgeMoved(index: Int, dx: Float, dy: Float): Quad {
        val next = (index + 1) % 4
        return fromCorners(
            corners.mapIndexed { i, p ->
                if (i == index || i == next) NormPoint(p.x + dx, p.y + dy).clamped() else p
            },
        )
    }

    /** Turns the quad with its image by [quarterTurns] clockwise. */
    fun rotated(quarterTurns: Int): Quad {
        var pts = corners
        repeat(quarterTurns.mod(4)) {
            // (x, y) -> (1 - y, x); the old bottom-left becomes the new top-left.
            val turned = pts.map { NormPoint(1f - it.y, it.x) }
            pts = listOf(turned[3], turned[0], turned[1], turned[2])
        }
        return fromCorners(pts)
    }

    val area: Float
        get() {
            val c = corners
            var sum = 0f
            for (i in c.indices) {
                val a = c[i]
                val b = c[(i + 1) % 4]
                sum += a.x * b.y - b.x * a.y
            }
            return abs(sum) / 2f
        }

    /** True when the shape can be flattened into a page: convex, clockwise and not degenerate. */
    val isValid: Boolean
        get() {
            val c = corners
            val convex = c.indices.all { i ->
                val a = c[i]
                val b = c[(i + 1) % 4]
                val d = c[(i + 2) % 4]
                (b.x - a.x) * (d.y - b.y) - (b.y - a.y) * (d.x - b.x) > 1e-5f
            }
            return convex && area > MIN_AREA
        }

    companion object {
        private const val MIN_AREA = 0.002f

        val Full = Quad(NormPoint(0f, 0f), NormPoint(1f, 0f), NormPoint(1f, 1f), NormPoint(0f, 1f))

        fun fromCorners(c: List<NormPoint>): Quad {
            require(c.size == 4) { "A quad needs 4 corners, got ${c.size}" }
            return Quad(c[0], c[1], c[2], c[3])
        }
    }
}
