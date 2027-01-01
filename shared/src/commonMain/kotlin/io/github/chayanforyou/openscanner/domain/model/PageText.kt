package io.github.chayanforyou.openscanner.domain.model

import kotlinx.serialization.Serializable

/** Languages text can be read in. [code] names the file of its data. */
enum class TextLanguage(val code: String, val tag: String, val label: String) {
    English("eng", "en", "English"), Bangla("ben", "bn", "Bangla")
}

/** A rectangle in normalised image space. */
@Serializable
data class TextArea(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    /** Where the area is after its image was turned clockwise. */
    fun turned(quarterTurns: Int): TextArea {
        var area = this
        repeat(quarterTurns.mod(4)) { area = area.run { TextArea(1f - bottom, left, 1f - top, right) } }
        return area
    }

    /** The same area with room around it, for a finger. */
    fun grown(byX: Float, byY: Float) = TextArea(left - byX, top - byY, right + byX, bottom + byY)

    fun distanceTo(y: Float): Float = maxOf(top - y, y - bottom, 0f)

    operator fun contains(point: NormPoint) = point.x in left..right && point.y in top..bottom
}

data class TextLine(val text: String, val area: TextArea, val startsParagraph: Boolean)

/** Where on the page the characters from [start] until [end] were read. */
@Serializable
data class TextSpot(val start: Int, val end: Int, val area: TextArea)

@Serializable
data class PageText(val text: String, val spots: List<TextSpot> = emptyList()) {
    fun spotAt(position: Int): TextSpot? = spots.firstOrNull { position in it.start..it.end }

    fun turned(quarterTurns: Int) = copy(spots = spots.map { it.copy(area = it.area.turned(quarterTurns)) })

    /** Takes over changed text and moves the spots along with what is left of theirs. */
    fun edited(newText: String): PageText {
        val same = text.commonPrefixWith(newText).length
        val changedUntil = text.length - text.substring(same).commonSuffixWith(newText.substring(same)).length
        fun moved(position: Int) = when {
            position <= same -> position
            position >= changedUntil -> position + newText.length - text.length
            else -> same
        }
        return PageText(newText, spots.map { it.copy(start = moved(it.start), end = moved(it.end)) }.filter { it.start < it.end })
    }

    companion object {
        /** Lines of one paragraph run on; each paragraph starts on a line of its own. */
        fun of(lines: List<TextLine>): PageText {
            val text = StringBuilder()
            val spots = lines.map { line ->
                if (text.isNotEmpty()) text.append(if (line.startsParagraph) '\n' else ' ')
                val start = text.length
                text.append(line.text)
                TextSpot(start, text.length, line.area)
            }
            return PageText(text.toString(), spots)
        }
    }
}
