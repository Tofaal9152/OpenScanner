package io.github.chayanforyou.rescanner.core.ui

import androidx.compose.runtime.Composable

/** Status bar icon colour. The scan workspace is dark even when the system theme is light. */
@Composable
expect fun LightStatusBarIcons(light: Boolean)

/** Returns a launcher for the system photo picker; nothing is reported when the user cancels. */
@Composable
expect fun rememberImagePicker(onPicked: (List<String>) -> Unit): () -> Unit

@Composable
expect fun rememberFileSharer(): (paths: List<String>, mimeType: String) -> Unit

/** Lets the user choose where to keep copies. [onResult] gets null when cancelled. */
@Composable
expect fun rememberFileSaver(onResult: (saved: Boolean?) -> Unit): (paths: List<String>, mimeType: String) -> Unit
