package io.github.chayanforyou.rescanner.domain.model

import kotlin.math.hypot

private const val A4_WIDTH_MM = 210f
private const val A4_HEIGHT_MM = 297f
private const val CARD_GAP_MM = 16f
private const val GUIDE_WIDTH = 0.88f
private const val LARGEST_GUIDE_MISS = 0.12f

/** An image on a sheet of paper. Lengths are fractions of the sheet's width. */
data class PlacedImage(val path: String, val left: Float, val top: Float, val width: Float, val height: Float)

/** Cards that are copied onto a sheet in their true size. Each of the [sides] is photographed once. */
enum class CardKind(val label: String, val sides: List<String>, private val widthMm: Float, private val heightMm: Float) {
    General("General", listOf("Front", "Back"), 85.6f, 54f),
    DriverLicense("Driver License", listOf("Front", "Back"), 85.6f, 54f),
    IdCard("ID Card", listOf("Front", "Back"), 85.6f, 54f),
    Passport("Passport", listOf("Photo page"), 125f, 88f),
    BankCard("Bank Card", listOf("Front", "Back"), 85.6f, 54f);

    /** Where the card belongs in a photo of the given shape. */
    fun guide(photoAspect: Float): Quad {
        val height = GUIDE_WIDTH * photoAspect * heightMm / widthMm
        val left = (1 - GUIDE_WIDTH) / 2
        val top = (1 - height) / 2
        return Quad(NormPoint(left, top), NormPoint(1 - left, top), NormPoint(1 - left, 1 - top), NormPoint(left, 1 - top))
    }

    /** The [found] outline when it is the card in the guide, and the guide itself for anything else. */
    fun cut(found: Quad?, photoAspect: Float): Quad {
        val guide = guide(photoAspect)
        val fits = found != null && found.corners.zip(guide.corners).all { (a, b) -> hypot(a.x - b.x, a.y - b.y) < LARGEST_GUIDE_MISS }
        return if (fits) found else guide
    }

    fun onSheet(paths: List<String>): List<PlacedImage> {
        val used = paths.size * heightMm + (paths.size - 1) * CARD_GAP_MM
        return paths.mapIndexed { index, path ->
            PlacedImage(
                path,
                left = (A4_WIDTH_MM - widthMm) / 2 / A4_WIDTH_MM,
                top = ((A4_HEIGHT_MM - used) / 2 + index * (heightMm + CARD_GAP_MM)) / A4_WIDTH_MM,
                width = widthMm / A4_WIDTH_MM,
                height = heightMm / A4_WIDTH_MM,
            )
        }
    }
}
