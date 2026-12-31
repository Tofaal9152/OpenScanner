package io.github.chayanforyou.rescanner.feature.camera

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.chayanforyou.rescanner.core.ui.ButtonSize
import io.github.chayanforyou.rescanner.core.ui.Palette
import io.github.chayanforyou.rescanner.core.ui.RsButton
import io.github.chayanforyou.rescanner.core.ui.Space
import io.github.chayanforyou.rescanner.domain.model.CardKind

/** Shown before the first photo of a card, to choose which card it is. */
@Composable
internal fun CardChoice(selected: CardKind, onSelect: (CardKind) -> Unit, onStart: () -> Unit, modifier: Modifier) {
    Column(modifier.background(Palette.Black), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).padding(vertical = Space.xl)) { SheetExample(selected) }
        Text(
            "Put a copy of both sides on one A4 sheet, in the true size of the card.", Modifier.fillMaxWidth().padding(horizontal = Space.l),
            style = MaterialTheme.typography.bodySmall,
        )
        Row(
            Modifier.fillMaxWidth().padding(top = Space.l).horizontalScroll(rememberScrollState()).padding(horizontal = Space.l),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CardKind.entries.forEach { card ->
                val on = card == selected
                Box(
                    Modifier.width(64.dp).height(42.dp).clip(MaterialTheme.shapes.small)
                        .background(if (on) Palette.White else MaterialTheme.colorScheme.surfaceContainer)
                        .selectable(on, role = Role.RadioButton) { onSelect(card) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(card.label, color = if (on) Palette.Black else Palette.White, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                }
            }
        }
        RsButton("Make it now", onStart, Modifier.fillMaxWidth().padding(horizontal = 49.dp, vertical = Space.xl), size = ButtonSize.Tall)
    }
}

@Composable
private fun SheetExample(card: CardKind) {
    val ink = Palette.Grey3
    val tint = Palette.BrandSoft
    Canvas(Modifier.aspectRatio(210f / 297f).background(Palette.White)) {
        card.onSheet(card.sides).forEachIndexed { side, place ->
            val corner = Offset(place.left, place.top) * size.width
            val area = Size(place.width, place.height) * size.width
            drawRoundRect(tint.copy(alpha = 0.18f), corner, area, CornerRadius(3.dp.toPx()))
            val lineStart = if (side == 0) 0.45f else 0.1f
            if (side == 0) drawRect(tint, corner + Offset(area.width * 0.1f, area.height * 0.2f), Size(area.width * 0.26f, area.height * 0.55f))
            for (row in 0..2) {
                val y = corner.y + area.height * (0.28f + row * 0.2f)
                drawLine(ink, Offset(corner.x + area.width * lineStart, y), Offset(corner.x + area.width * (0.9f - row * 0.1f), y), 2.dp.toPx(), StrokeCap.Round)
            }
        }
    }
}

/** Four corners to fit the card into, and the side that comes next. */
@Composable
internal fun CardGuide(card: CardKind, side: String, photoAspect: Float, modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.TopCenter) {
        Canvas(Modifier.matchParentSize()) {
            val guide = card.guide(photoAspect)
            drawCorners(Offset(guide.topLeft.x * size.width, guide.topLeft.y * size.height), Offset(guide.bottomRight.x * size.width, guide.bottomRight.y * size.height))
        }
        Text(side, Modifier.padding(top = 36.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

private fun DrawScope.drawCorners(from: Offset, to: Offset) {
    val arm = 24.dp.toPx()
    fun corner(at: Offset, right: Int, down: Int) = Path().apply {
        moveTo(at.x + arm * right, at.y)
        lineTo(at.x, at.y)
        lineTo(at.x, at.y + arm * down)
    }
    val line = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    listOf(
        corner(from, 1, 1), corner(Offset(to.x, from.y), -1, 1), corner(to, -1, -1), corner(Offset(from.x, to.y), 1, -1),
    ).forEach { drawPath(it, Palette.White, style = line) }
}

/** The phone is held sideways over an open book: its spine lies on the dashed line. */
@Composable
internal fun BookGuide(modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val dashes = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))
            drawLine(Palette.White, Offset(0f, center.y), Offset(size.width, center.y), 1.5.dp.toPx(), pathEffect = dashes)
        }
        listOf("A" to (-120).dp, "B" to 120.dp).forEach { (name, y) ->
            Text(name, Modifier.offset(y = y).rotate(90f), color = Palette.White.copy(alpha = 0.6f), style = MaterialTheme.typography.headlineMedium)
        }
    }
}
