package io.github.chayanforyou.scanner.data

import io.github.chayanforyou.scanner.data.db.open
import io.github.chayanforyou.scanner.domain.model.BrushMark
import io.github.chayanforyou.scanner.domain.model.DocumentSort
import io.github.chayanforyou.scanner.domain.model.Guide
import io.github.chayanforyou.scanner.domain.model.InkLine
import io.github.chayanforyou.scanner.domain.model.MarkFrame
import io.github.chayanforyou.scanner.domain.model.MarkPoint
import io.github.chayanforyou.scanner.domain.model.NormPoint
import io.github.chayanforyou.scanner.domain.model.Page
import io.github.chayanforyou.scanner.domain.model.PageEdits
import io.github.chayanforyou.scanner.domain.model.PageMarks
import io.github.chayanforyou.scanner.domain.model.PageText
import io.github.chayanforyou.scanner.domain.model.PhotoSize
import io.github.chayanforyou.scanner.domain.model.Quad
import io.github.chayanforyou.scanner.domain.model.ScanFilter
import io.github.chayanforyou.scanner.domain.model.TextArea
import io.github.chayanforyou.scanner.domain.model.TextLine
import io.github.chayanforyou.scanner.domain.model.TextMark
import io.github.chayanforyou.scanner.domain.repository.markSeen
import io.github.chayanforyou.scanner.domain.repository.rememberSharedTo
import io.github.chayanforyou.scanner.domain.repository.AppClock
import io.github.chayanforyou.scanner.domain.repository.IdGenerator
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okio.fakefilesystem.FakeFileSystem

/** Compiled into the iOS and the Android device tests: both supply [inMemoryDatabase]. */
class RepositoryTest {
    private var counter = 0
    private val ids = object : IdGenerator {
        override fun newId() = "id${(++counter).toString().padStart(6, '0')}"
    }
    private val clock = object : AppClock {
        private var t = 1000L
        override fun now() = t++
        override fun newDocumentTitle(name: String) = "stamp"
    }
    private val db = inMemoryDatabase().open(Dispatchers.Default)
    private val store = FileImageStore(StorageRoots("/files", "/cache"), FakeFileSystem(), ids)
    private val docs = RoomDocumentRepository(db.documentDao(), store, ids, clock, Dispatchers.Unconfined)
    private val folders = RoomFolderRepository(db.folderDao(), ids, clock)

    private val quad = Quad(NormPoint(.1f, .2f), NormPoint(.8f, .1f), NormPoint(.9f, .7f), NormPoint(.2f, .9f))

    private val marks = PageMarks(
        listOf(
            BrushMark(listOf(InkLine(listOf(MarkPoint(.1f, .2f)), .01f, color = -1))),
            TextMark("Paid", -1, MarkFrame(MarkPoint(.5f, .5f), .2f, .1f, 45f)),
        ),
        quarterTurns = 1,
    )

    @AfterTest
    fun close() = db.close()

    private suspend fun addPage(doc: String): Page {
        val id = ids.newId()
        val page = Page(
            id, doc, 0, store.newOriginalPath(doc, id), store.newRenderPath(doc, id),
            store.newThumbnailPath(doc, id), 10, 20, PageEdits(quad, 1, ScanFilter.BlackWhite, 5, -7, marks = marks),
        )
        listOf(page.originalPath, page.processedPath, page.thumbnailPath).forEach { store.write(it, byteArrayOf(1)) }
        docs.appendPage(page)
        return page
    }

    @Test
    fun pageSurvivesRoundTrip() = runTest {
        val doc = docs.createDocument("A", null)
        val page = addPage(doc)
        assertEquals(page, docs.page(page.id))
    }

    @Test
    fun readTextSurvivesRoundTrip() = runTest {
        val page = addPage(docs.createDocument("A", null))
        val text = PageText.of(listOf(TextLine("বার্ষিক \"প্রতিবেদন\"", TextArea(0.1f, 0.2f, 0.5f, 0.3f), startsParagraph = true)))
        docs.updatePage(page.copy(text = text))
        assertEquals(text, docs.page(page.id)?.text)
    }

    @Test
    fun reorderChangesCoverAndOrder() = runTest {
        val doc = docs.createDocument("A", null)
        val (a, b, c) = List(3) { addPage(doc) }
        docs.reorderPages(doc, listOf(c.id, a.id, b.id))
        assertEquals(listOf(c.id, a.id, b.id), docs.pages(doc).map { it.id })
        assertEquals(c.thumbnailPath, docs.document(doc)?.coverPath)
    }

    @Test
    fun updateRemovesReplacedRendersButKeepsOriginal() = runTest {
        val doc = docs.createDocument("A", null)
        val old = addPage(doc)
        val new = old.copy(
            processedPath = store.newRenderPath(doc, old.id),
            thumbnailPath = store.newThumbnailPath(doc, old.id),
        )
        docs.updatePage(new)
        assertEquals(-1, store.size(old.processedPath))
        assertEquals(-1, store.size(old.thumbnailPath))
        assertEquals(1, store.size(old.originalPath))
    }

    @Test
    fun deleteRemovesRowsAndFiles() = runTest {
        val doc = docs.createDocument("A", null)
        val page = addPage(doc)
        docs.delete(setOf(doc))
        assertNull(docs.document(doc))
        assertTrue(docs.pages(doc).isEmpty())
        assertEquals(-1, store.size(page.originalPath))
    }

    @Test
    fun appendingAfterDeleteNeverReusesAPosition() = runTest {
        val doc = docs.createDocument("A", null)
        val pages = List(3) { addPage(doc) }
        docs.deletePage(pages[0].id)
        val last = addPage(doc)
        assertEquals(listOf(pages[1].id, pages[2].id, last.id), docs.pages(doc).map { it.id })
    }

    @Test
    fun tagsAreTrimmedAndDeduplicated() = runTest {
        val doc = docs.createDocument("A", null)
        docs.setTags(doc, listOf(" Tax ", "tax", "", "2026, Q1"))
        assertEquals(setOf("Tax", "2026, Q1"), docs.document(doc)?.tags?.toSet())
    }

    @Test
    fun deletingFolderKeepsItsDocuments() = runTest {
        val folder = folders.create("Receipts")
        val doc = docs.createDocument("A", folder)
        assertEquals(1, folders.observeFolders().first().single().documentCount)
        folders.delete(folder)
        assertNull(docs.document(doc)?.folderId)
        assertTrue(folders.observeFolders().first().isEmpty())
    }

    @Test
    fun settingsPersist() {
        RoomSettingsRepository(db.settingDao()).update { it.copy(defaultFilter = ScanFilter.NoShadow, sort = DocumentSort.NameAscending, photoSize = PhotoSize(3264, 2448)) }
        val reloaded = RoomSettingsRepository(db.settingDao()).settings.value
        assertEquals(ScanFilter.NoShadow, reloaded.defaultFilter)
        assertEquals(DocumentSort.NameAscending, reloaded.sort)
        assertEquals(PhotoSize(3264, 2448), reloaded.photoSize)
    }

    @Test
    fun seenGuidesStaySeen() {
        val settings = RoomSettingsRepository(db.settingDao())
        settings.markSeen(Guide.ImportFiles)
        settings.markSeen(Guide.EditText)
        assertEquals(setOf(Guide.ImportFiles, Guide.EditText), RoomSettingsRepository(db.settingDao()).settings.value.seenGuides)
    }

    @Test
    fun appsSharedToAreRememberedNewestFirst() {
        val settings = RoomSettingsRepository(db.settingDao())
        assertEquals(emptyList(), settings.settings.value.recentShareApps)
        listOf("a", "b", "c", "d", "b", "e").forEach(settings::rememberSharedTo)
        assertEquals(listOf("e", "b", "d", "c"), RoomSettingsRepository(db.settingDao()).settings.value.recentShareApps)
    }

    @Test
    fun flowsReportChanges() = runTest {
        val doc = docs.createDocument("A", null)
        docs.observeDocuments().first { it.single().pageCount == 0 }
        addPage(doc)
        docs.observeDocuments().first { it.single().pageCount == 1 }
        docs.observeDocument(doc).first { it?.coverPath != null }
        assertEquals(1, docs.observePages(doc).first().size)
    }
}
