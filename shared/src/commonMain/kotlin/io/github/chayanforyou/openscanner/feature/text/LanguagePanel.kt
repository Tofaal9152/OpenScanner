package io.github.chayanforyou.openscanner.feature.text

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.chayanforyou.openscanner.core.ui.AppButton
import io.github.chayanforyou.openscanner.core.ui.AppTopBar
import io.github.chayanforyou.openscanner.core.ui.BackAction
import io.github.chayanforyou.openscanner.core.ui.ButtonSize
import io.github.chayanforyou.openscanner.core.ui.SelectionBox
import io.github.chayanforyou.openscanner.core.ui.Space
import io.github.chayanforyou.openscanner.domain.model.TextLanguage

private const val AUTO_DETECT = "Auto Detect"

internal val Set<TextLanguage>.title get() = "Language:" + if (isEmpty()) AUTO_DETECT else joinToString(", ") { it.label }

@Composable
internal fun LanguagePanel(languages: Set<TextLanguage>, action: String, onChoose: (Set<TextLanguage>) -> Unit, onClose: () -> Unit) {
    var chosen by remember { mutableStateOf(languages) }
    BackAction(onBack = onClose)
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column {
            AppTopBar("Select Language", onClose)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Text(
                    "Languages Supported", Modifier.padding(start = Space.l, top = 20.dp, bottom = Space.l),
                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall,
                )
                LanguageRow("$AUTO_DETECT - auto", chosen.isEmpty()) { chosen = emptySet() }
                TextLanguage.entries.forEach { language ->
                    LanguageRow("${language.label} - ${language.tag}", language in chosen) { on -> chosen = if (on) chosen + language else chosen - language }
                }
            }
            Box(Modifier.navigationBarsPadding().padding(Space.l)) {
                AppButton(action, { onChoose(chosen) }, Modifier.fillMaxWidth(), size = ButtonSize.Tall)
            }
        }
    }
}

@Composable
private fun LanguageRow(name: String, selected: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(69.5.dp).toggleable(selected, role = Role.Checkbox, onValueChange = onChange).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        SelectionBox(selected, size = 20.dp)
    }
}
