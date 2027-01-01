package io.github.chayanforyou.rescanner.feature.text

import androidx.lifecycle.viewModelScope
import io.github.chayanforyou.rescanner.core.common.MviViewModel
import io.github.chayanforyou.rescanner.core.common.attempt
import io.github.chayanforyou.rescanner.domain.model.Page
import io.github.chayanforyou.rescanner.domain.model.PageText
import io.github.chayanforyou.rescanner.domain.model.TextLanguage
import io.github.chayanforyou.rescanner.domain.repository.DocumentRepository
import io.github.chayanforyou.rescanner.domain.repository.ImageStore
import io.github.chayanforyou.rescanner.domain.repository.SettingsRepository
import io.github.chayanforyou.rescanner.domain.usecase.ReadPageText
import io.github.chayanforyou.rescanner.domain.usecase.safeFileName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class TextState(
    val pages: List<Page> = emptyList(),
    val index: Int = 0,
    val texts: Map<String, PageText> = emptyMap(),
    /** Empty when all languages are looked for. */
    val languages: Set<TextLanguage> = emptySet(),
    /** Percentage of all pages; null when nothing is being read. */
    val progress: Int? = null,
    /** Counts readings, so that the text field knows when to start over. */
    val readings: Int = 0,
    val edited: Boolean = false,
) {
    val page: Page? get() = pages.getOrNull(index)
    val text: PageText? get() = page?.let { texts[it.id] }
}

sealed interface TextEvent {
    data class Loaded(val pages: List<Page>, val languages: Set<TextLanguage>) : TextEvent
    data class PageShown(val index: Int) : TextEvent
    data class LanguagesChosen(val languages: Set<TextLanguage>) : TextEvent
    data object ReadingStarted : TextEvent
    data class ReadingAdvanced(val percent: Int) : TextEvent
    data class PageRead(val pageId: String, val text: PageText) : TextEvent
    data object ReadingEnded : TextEvent
    data object ReadingStopped : TextEvent
    data class TextChanged(val text: String) : TextEvent
    data object ShareAsFile : TextEvent
    data object Save : TextEvent
}

sealed interface TextEffect {
    data object Closed : TextEffect
    data class ShareFile(val path: String) : TextEffect
    data class Message(val text: String) : TextEffect
}

internal fun reduceText(state: TextState, event: TextEvent): TextState = when (event) {
    is TextEvent.Loaded -> state.copy(
        pages = event.pages, languages = event.languages, texts = event.pages.mapNotNull { page -> page.text?.let { page.id to it } }.toMap(),
    )
    is TextEvent.PageShown -> state.copy(index = event.index.coerceIn(0, state.pages.lastIndex.coerceAtLeast(0)))
    is TextEvent.LanguagesChosen -> state.copy(languages = event.languages)
    TextEvent.ReadingStarted -> state.copy(progress = 0)
    // A reading that was stopped can still report once.
    is TextEvent.ReadingAdvanced -> if (state.progress == null) state else state.copy(progress = event.percent)
    is TextEvent.PageRead -> state.copy(texts = state.texts + (event.pageId to event.text), readings = state.readings + 1)
    TextEvent.ReadingEnded, TextEvent.ReadingStopped -> state.copy(progress = null)
    is TextEvent.TextChanged -> {
        val page = state.page
        val text = state.text
        if (page == null || event.text == text?.text.orEmpty()) state
        else state.copy(texts = state.texts + (page.id to (text ?: PageText("")).edited(event.text)), edited = true)
    }
    TextEvent.ShareAsFile, TextEvent.Save -> state
}

class TextViewModel(
    private val documentId: String,
    private val pageIds: List<String>,
    private val documents: DocumentRepository,
    private val readPageText: ReadPageText,
    private val settings: SettingsRepository,
    private val images: ImageStore,
) : MviViewModel<TextState, TextEvent, TextEffect>(TextState(), ::reduceText) {
    private var reading: Job? = null

    init {
        viewModelScope.launch {
            val stored = documents.pages(documentId).associateBy { it.id }
            send(TextEvent.Loaded(pageIds.mapNotNull(stored::get), settings.settings.value.textLanguages))
            read(current.pages.filter { it.text == null })
        }
    }

    override fun handle(event: TextEvent) {
        when (event) {
            is TextEvent.LanguagesChosen -> {
                settings.update { it.copy(textLanguages = event.languages) }
                read(current.pages)
            }
            TextEvent.ReadingStopped -> {
                reading?.cancel()
                if (current.texts.isEmpty()) emit(TextEffect.Closed)
            }
            TextEvent.ShareAsFile -> shareAsFile()
            TextEvent.Save -> save()
            else -> Unit
        }
    }

    private fun read(pages: List<Page>) {
        if (pages.isEmpty()) return
        send(TextEvent.ReadingStarted)
        reading = viewModelScope.launch {
            attempt({
                pages.forEachIndexed { done, page ->
                    val text = readPageText(page, current.languages) { send(TextEvent.ReadingAdvanced((done * 100 + it) / pages.size)) }
                    send(TextEvent.PageRead(page.id, text))
                }
            }) {
                emit(TextEffect.Message("The text could not be read. Check free storage and try again."))
            }
            send(TextEvent.ReadingEnded)
        }
    }

    private fun shareAsFile() {
        val text = current.text?.text ?: return
        viewModelScope.launch {
            attempt({
                val title = documents.document(documentId)?.title ?: "Text"
                val path = images.exportPath("${safeFileName(title)}.txt")
                withContext(Dispatchers.IO) { images.write(path, text.encodeToByteArray()) }
                emit(TextEffect.ShareFile(path))
            }) { emit(TextEffect.Message("The file could not be written. Check free storage and try again.")) }
        }
    }

    private fun save() {
        viewModelScope.launch {
            attempt({
                current.texts.forEach { (id, text) ->
                    documents.page(id)?.takeIf { it.text != text }?.let { documents.updatePage(it.copy(text = text)) }
                }
                emit(TextEffect.Closed)
            }) { emit(TextEffect.Message("The text could not be saved. Check free storage and try again.")) }
        }
    }
}
