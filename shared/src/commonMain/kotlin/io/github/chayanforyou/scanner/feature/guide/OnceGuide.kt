package io.github.chayanforyou.scanner.feature.guide

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.chayanforyou.scanner.core.ui.BackAction
import io.github.chayanforyou.scanner.core.ui.Palette
import io.github.chayanforyou.scanner.domain.model.Guide
import io.github.chayanforyou.scanner.domain.repository.SettingsRepository
import io.github.chayanforyou.scanner.domain.repository.markSeen
import kotlinx.coroutines.delay
import org.koin.compose.koinInject

private const val COVER_ALPHA = 0.8f

/** Covers the screen once the app is [ready] for [delayMillis], until it is closed for the first time. [litArea] stays uncovered. */
@Composable
internal fun OnceGuide(guide: Guide, ready: Boolean, delayMillis: Long, litArea: Rect? = null, content: @Composable BoxScope.(close: () -> Unit) -> Unit) {
    val settings = koinInject<SettingsRepository>()
    val saved by settings.settings.collectAsStateWithLifecycle()
    var due by remember { mutableStateOf(false) }
    LaunchedEffect(ready) {
        if (ready) delay(delayMillis)
        due = ready
    }
    val close = { settings.markSeen(guide) }
    val shown = due && guide !in saved.seenGuides
    BackAction(enabled = shown, close)
    AnimatedVisibility(shown, enter = fadeIn(), exit = fadeOut()) {
        Box(
            Modifier.fillMaxSize()
                .clickable(remember { MutableInteractionSource() }, indication = null) {}
                .drawBehind {
                    val cover = Path().apply {
                        fillType = PathFillType.EvenOdd
                        addRect(Rect(0f, 0f, size.width, size.height))
                        if (litArea != null) addRoundRect(RoundRect(litArea, CornerRadius(8.dp.toPx())))
                    }
                    drawPath(cover, Palette.Black, alpha = COVER_ALPHA)
                },
        ) { CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) { content(close) } }
    }
}
