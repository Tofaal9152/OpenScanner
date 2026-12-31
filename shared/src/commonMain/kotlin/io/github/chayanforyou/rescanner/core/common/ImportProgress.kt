package io.github.chayanforyou.rescanner.core.common

data class ImportProgress(val done: Int, val total: Int) {
    val message: String get() = if (total == 1) "Finding the page" else "Finding pages, $done of $total"
}

internal fun importFailure(failed: Int, total: Int): String = when {
    total == 1 -> "That file could not be read"
    failed == total -> "None of the pages could be read"
    else -> "$failed of $total pages could not be read"
}
