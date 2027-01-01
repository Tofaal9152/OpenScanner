package io.github.chayanforyou.rescanner.feature.text

import io.github.chayanforyou.rescanner.domain.model.Page
import io.github.chayanforyou.rescanner.domain.model.PageEdits
import io.github.chayanforyou.rescanner.domain.model.PageText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TextReducerTest {
    private fun page(id: String, text: String? = null) =
        Page(id, "document", 0, "", "", "", 1, 1, PageEdits(), text = text?.let { PageText(it) })

    private val loaded = reduceText(TextState(), TextEvent.Loaded(listOf(page("a", "stored"), page("b")), emptySet()))

    @Test
    fun storedTextIsShownAtOnce() {
        assertEquals("stored", loaded.text?.text)
        assertNull(reduceText(loaded, TextEvent.PageShown(1)).text)
    }

    @Test
    fun onlyARealChangeCountsAsEdited() {
        assertFalse(reduceText(loaded, TextEvent.TextChanged("stored")).edited)
        val changed = reduceText(loaded, TextEvent.TextChanged("changed"))
        assertTrue(changed.edited)
        assertEquals("changed", changed.text?.text)
    }

    @Test
    fun anUnreadPageIsNotEditedByItsEmptyField() = assertEquals(loaded.copy(index = 1), reduceText(loaded.copy(index = 1), TextEvent.TextChanged("")))

    @Test
    fun aStoppedReadingStaysStopped() {
        val reading = reduceText(reduceText(loaded, TextEvent.ReadingStarted), TextEvent.ReadingAdvanced(40))
        assertEquals(40, reading.progress)
        assertNull(reduceText(reduceText(reading, TextEvent.ReadingStopped), TextEvent.ReadingAdvanced(50)).progress)
    }

    @Test
    fun readingAgainReplacesTheTextAndRestartsTheField() {
        val again = reduceText(loaded, TextEvent.PageRead("a", PageText("new")))
        assertEquals("new", again.text?.text)
        assertEquals(loaded.readings + 1, again.readings)
    }
}
