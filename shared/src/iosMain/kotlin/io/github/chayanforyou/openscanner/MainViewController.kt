package io.github.chayanforyou.openscanner

import androidx.compose.ui.window.ComposeUIViewController

private val startOnce by lazy { startOpenScanner() }

@Suppress("FunctionName", "unused")
fun MainViewController() = ComposeUIViewController(configure = { startOnce }) { App() }
