package io.github.chayanforyou.rescanner

import androidx.compose.ui.window.ComposeUIViewController

private val startOnce by lazy { startReScanner() }

@Suppress("FunctionName", "unused")
fun MainViewController() = ComposeUIViewController(configure = { startOnce }) { App() }
