package io.github.chayanforyou.openscanner.feature.enhance

import io.github.chayanforyou.openscanner.domain.model.BrushMark
import io.github.chayanforyou.openscanner.domain.model.Page
import io.github.chayanforyou.openscanner.domain.model.PageEdits
import io.github.chayanforyou.openscanner.domain.model.PageMarks
import io.github.chayanforyou.openscanner.domain.model.ScanFilter
import kotlin.test.Test
import kotlin.test.assertEquals

class EnhanceReducerTest {
    private fun page(id: String) = Page(id, "d", 0, "", "", "", 1, 1, PageEdits())
    private val state = reduceEnhance(EnhanceState(), EnhanceEvent.Loaded(listOf(page("1"), page("2"))))

    @Test
    fun filterTouchesOnlyTheShownPageUntilAppliedToAll() {
        val one = reduceEnhance(state, EnhanceEvent.FilterChosen(ScanFilter.BlackWhite))
        assertEquals(listOf(ScanFilter.BlackWhite, ScanFilter.Magic), one.items.map { it.look.filter })
        val all = reduceEnhance(one, EnhanceEvent.ApplyToAll)
        assertEquals(setOf(ScanFilter.BlackWhite), all.items.map { it.look.filter }.toSet())
    }

    @Test
    fun toneStaysInRange() =
        assertEquals(100, reduceEnhance(state, EnhanceEvent.ContrastChanged(900)).item?.look?.contrast)

    @Test
    fun reloadKeepsUnsavedLooksAndDropsPreviewsOfReshapedPages() {
        val chosen = reduceEnhance(state, EnhanceEvent.FilterChosen(ScanFilter.Eco))
        val shown = listOf("1", "2").fold(chosen) { current, id ->
            reduceEnhance(current, EnhanceEvent.PreviewReady(PreviewKey(id, ScanFilter.Eco), id))
        }
        val turned = page("1").copy(edits = PageEdits(quarterTurns = 1))
        val reloaded = reduceEnhance(shown, EnhanceEvent.Loaded(listOf(turned, page("2"))))
        assertEquals(ScanFilter.Eco, reloaded.item?.look?.filter)
        assertEquals(setOf("2"), reloaded.previews.keys.map { it.pageId }.toSet())
    }

    @Test
    fun aTurnShowsBeforeItIsStoredAndKeepsTheStrip() {
        val key = PreviewKey("1", ScanFilter.Magic)
        val drawn = listOf(EnhanceEvent.PreviewReady(key, "large"), EnhanceEvent.ThumbnailReady(key, "small")).fold(state, ::reduceEnhance)
        val turned = reduceEnhance(drawn, EnhanceEvent.TurnShownPage(-1))
        assertEquals(listOf(3, 0), turned.items.map { it.page.edits.quarterTurns })
        assertEquals(emptyMap(), turned.previews)
        assertEquals(mapOf(key to "small"), turned.thumbnails)
        assertEquals(turned.items, reduceEnhance(turned, EnhanceEvent.Loaded(turned.items.map { it.page })).items)
    }

    @Test
    fun signingAPageDropsItsPreviews() {
        val unsigned = page("a")
        val signed = unsigned.copy(edits = PageEdits(marks = PageMarks(listOf(BrushMark(emptyList())))))
        val key = PreviewKey("a", ScanFilter.Original)
        val state = EnhanceState().withPages(listOf(unsigned)).copy(previews = mapOf(key to "old"))
        assertEquals(emptyMap(), state.withPages(listOf(signed)).previews)
    }
}
