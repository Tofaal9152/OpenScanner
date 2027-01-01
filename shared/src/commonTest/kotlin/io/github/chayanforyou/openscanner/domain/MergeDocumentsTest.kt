package io.github.chayanforyou.openscanner.domain

import io.github.chayanforyou.openscanner.domain.model.Page
import io.github.chayanforyou.openscanner.domain.model.PageEdits
import io.github.chayanforyou.openscanner.domain.repository.ImageStore
import io.github.chayanforyou.openscanner.domain.usecase.CopyPages
import io.github.chayanforyou.openscanner.domain.usecase.MergeDocuments
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

class MergeDocumentsTest {
    private val documents = FakeDocuments()

    private suspend fun document(title: String, vararg widths: Int): String {
        val id = documents.createDocument(title, folderId = null)
        widths.forEach { documents.appendPage(Page("$title-$it", id, 0, "o", "p", "t", it, 1, PageEdits())) }
        return id
    }

    private fun merge(images: ImageStore = FakeImages) = MergeDocuments(documents, CopyPages(documents, images, CountingIds(), FakeClock))

    @Test
    fun pagesFollowTheChosenOrderAsCopies() = runTest {
        val first = document("A", 1, 2)
        val second = document("B", 3)
        val merged = merge()(listOf(second, first), folderId = null, keepOriginals = true)
        val pages = documents.pages(merged)
        assertEquals(listOf(3, 1, 2), pages.map { it.width })
        assertEquals(listOf("id0", "id1", "id2"), pages.map { it.id })
        assertEquals(2, documents.pages(first).size)
    }

    @Test
    fun originalsGoOnlyWhenTheyAreNotKept() = runTest {
        val first = document("A", 1)
        val second = document("B", 2)
        val merged = merge()(listOf(first, second), folderId = null, keepOriginals = false)
        assertNull(documents.document(first))
        assertNull(documents.document(second))
        assertEquals(2, documents.pages(merged).size)
    }

    @Test
    fun aFailedMergeKeepsTheOriginalsAndLeavesNothingNew() = runTest {
        val first = document("A", 1)
        val second = document("B", 2)
        val fullDisk = object : ImageStore by FakeImages {
            override fun write(path: String, bytes: ByteArray) = error("No space left")
        }
        assertFails { merge(fullDisk)(listOf(first, second), folderId = null, keepOriginals = false) }
        assertEquals(1, documents.pages(first).size)
        assertEquals(1, documents.pages(second).size)
        assertNull(documents.document("document of New"))
    }
}
