package io.github.chayanforyou.scanner.domain

import io.github.chayanforyou.scanner.domain.model.ScanFilter
import io.github.chayanforyou.scanner.domain.usecase.EditPage
import io.github.chayanforyou.scanner.domain.usecase.FinishDrafts
import io.github.chayanforyou.scanner.domain.usecase.ImportImages
import io.github.chayanforyou.scanner.domain.usecase.RenderPage
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class FinishDraftsTest {
    private val documents = FakeDocuments()
    private val renderPage = RenderPage(FakeEngine, FakeImages, FakePainter)
    private val editPage = EditPage(documents, renderPage)

    private fun TestScope.finishDrafts() = FinishDrafts(documents, editPage, StandardTestDispatcher(testScheduler))

    private suspend fun importPhoto(asDrafts: Boolean): String {
        val importImages = ImportImages(documents, FakeImporter, FakeImages, FakeEngine, renderPage, FakeSettings, CountingIds(), FakeClock)
        return importImages(listOf("file:///photo.jpg"), asDrafts = asDrafts).documentId!!
    }

    private suspend fun drafts(documentId: String) = documents.pages(documentId).map { it.isDraft }

    @Test fun aPhotoFromTheCameraStartsAsADraft() = runTest { assertEquals(listOf(true), drafts(importPhoto(asDrafts = true))) }

    @Test fun aPickedPhotoDoesNot() = runTest { assertEquals(listOf(false), drafts(importPhoto(asDrafts = false))) }

    @Test
    fun draftsAreFinishedInTheBackground() = runTest {
        val id = importPhoto(asDrafts = true)
        finishDrafts().inBackground()
        advanceUntilIdle()
        assertEquals(listOf(false), drafts(id))
    }

    @Test
    fun aDraftIsFinishedBeforeItsDocumentIsUsed() = runTest {
        val id = importPhoto(asDrafts = true)
        finishDrafts()(id)
        assertEquals(listOf(false), drafts(id))
    }

    @Test
    fun anotherFilterFinishesADraftWithIt() = runTest {
        val id = importPhoto(asDrafts = true)
        editPage(documents.pages(id).single().id) { it.copy(filter = ScanFilter.Invert) }
        finishDrafts()(id)
        assertEquals(listOf(ScanFilter.Invert to false), documents.pages(id).map { it.edits.filter to it.isDraft })
    }
}
