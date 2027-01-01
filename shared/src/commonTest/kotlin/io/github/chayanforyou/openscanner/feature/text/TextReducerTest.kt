package io.github.chayanforyou.openscanner.feature.text

import io.github.chayanforyou.openscanner.domain.model.Page
import io.github.chayanforyou.openscanner.domain.model.PageEdits
import io.github.chayanforyou.openscanner.domain.model.PageSize
import io.github.chayanforyou.openscanner.domain.model.PageText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TextReducerTest {
    private fun page(id: String, text: String? = null) =
        Page(id, "document", 0, "", "", "", 1, 1, PageEdits(), text = text?.let { PageText(it) })

    private val loaded = reduceText(TextState(), TextEvent.Loaded("Title", listOf(page("a", "stored"), page("b")), emptySet(), PageSize.A4))

    @Test
    fun storedTextIsShownAtOnce() {
        assertEquals("stored", loaded.text?.text)
        assertNull(reduceText(loaded, TextEvent.PageShown(1)).text)
    }

    @Test
    fun onlyARealChangeCountsAsEdited() {
        assertFalse(reduceText(loaded, TextEvent.TextChanged("a", "stored")).edited)
        val changed = reduceText(loaded, TextEvent.TextChanged("a", "changed"))
        assertTrue(changed.edited)
        assertEquals("changed", changed.text?.text)
        assertFalse(reduceText(changed, TextEvent.Saved).edited)
    }

    @Test
    fun anUnreadPageIsNotEditedByItsEmptyField() = assertEquals(loaded.copy(index = 1), reduceText(loaded.copy(index = 1), TextEvent.TextChanged("b", "")))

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
