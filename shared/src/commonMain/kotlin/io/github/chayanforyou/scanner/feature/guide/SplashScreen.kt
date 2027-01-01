package io.github.chayanforyou.scanner.feature.guide

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import io.github.chayanforyou.scanner.core.common.APP_NAME
import io.github.chayanforyou.scanner.core.ui.AppIcons
import io.github.chayanforyou.scanner.core.ui.AppLogo
import io.github.chayanforyou.scanner.core.ui.brandName
import kotlinx.coroutines.delay

private const val FADE_IN_MILLIS = 150
private const val SHOWN_MILLIS = 350L

/** A little above the middle. */
private val LogoPlace = BiasAlignment(0f, -0.216f)
private const val LOGO_CORNER_PERCENT = 22

@Composable
internal fun SplashScreen(onShown: () -> Unit) {
    val end by rememberUpdatedState(onShown)
    val presence = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        presence.animateTo(1f, tween(FADE_IN_MILLIS))
        delay(SHOWN_MILLIS)
        end()
    }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).graphicsLayer { alpha = presence.value }) {
        IconPattern(Modifier.align(LogoPlace))
        Column(Modifier.align(LogoPlace), Arrangement.spacedBy(7.dp), Alignment.CenterHorizontally) {
            Image(AppLogo, null, Modifier.size(96.dp).clip(RoundedCornerShape(LOGO_CORNER_PERCENT)))
            Text(APP_NAME, color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.brandName, maxLines = 1)
        }
    }
}

private val PatternSize = 400.dp
private val PatternStep = 32.dp
private val PatternIcon = 24.dp
private const val PATTERN_ALPHA = 0.09f

/** Faint icons in staggered rows, which vanish towards the rim of a circle. */
@Composable
private fun IconPattern(modifier: Modifier) {
    val icons = with(AppIcons) { listOf(Edit, Crop, TextScan, Sign, Brush, Pages, Eraser, AddText, Filter, ToWord, Merge, Collage) }
        .map { rememberVectorPainter(it) }
    val tint = ColorFilter.tint(MaterialTheme.colorScheme.onBackground)
    Canvas(modifier.size(PatternSize)) {
        val step = PatternStep.toPx()
        val iconSize = PatternIcon.toPx()
        val reach = (size.width / 2 / step).toInt()
        for (row in -reach..reach) for (column in -reach..reach) {
            val fromCenter = Offset(column * step, row * step)
            val nearness = 1f - (fromCenter.getDistance() / (size.width / 2)).let { it * it }
            if (nearness <= 0f) continue
            val at = center + fromCenter
            if ((row + column) % 2 == 0) {
                val icon = icons[(row * 5 + column).mod(icons.size)]
                translate(at.x - iconSize / 2, at.y - iconSize / 2) {
                    with(icon) { draw(Size(iconSize, iconSize), PATTERN_ALPHA * nearness, tint) }
                }
            }
        }
    }
}
