package io.github.chayanforyou.openscanner.feature.camera

import io.github.chayanforyou.openscanner.core.common.ImportProgress
import io.github.chayanforyou.openscanner.domain.model.AppSettings
import io.github.chayanforyou.openscanner.domain.model.BorderHabit
import io.github.chayanforyou.openscanner.domain.model.CardKind
import io.github.chayanforyou.openscanner.domain.model.CardSide
import io.github.chayanforyou.openscanner.domain.model.NormPoint
import io.github.chayanforyou.openscanner.domain.model.Quad
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CameraReducerTest {
    private fun CameraState.after(vararg events: CameraEvent) = events.fold(this, ::reduceCamera)

    @Test
    fun aSinglePhotoIsImportedAtOnce() {
        val state = CameraState().after(CameraEvent.ShutterPressed, CameraEvent.PhotoTaken("a"))
        assertEquals(ImportProgress(0, 1), state.importing)
        assertTrue(state.busy)
    }

    @Test
    fun aBatchCollectsPhotosUntilItIsFinished() {
        val batch = CameraState(mode = CaptureMode.Batch)
            .after(CameraEvent.ShutterPressed, CameraEvent.PhotoTaken("a"), CameraEvent.ShutterPressed, CameraEvent.PhotoTaken("b"))
        assertEquals(listOf("a", "b"), batch.photos)
        assertNull(batch.importing)
        assertEquals(ImportProgress(0, 2), batch.after(CameraEvent.BatchFinished).importing)
    }

    @Test
    fun theModeIsFixedOnceABatchHasPhotos() {
        val batch = CameraState(mode = CaptureMode.Batch).after(CameraEvent.PhotoTaken("a"))
        assertFalse(batch.choosing)
        assertEquals(CaptureMode.Batch, batch.after(CameraEvent.ModeSelected(CaptureMode.Single)).mode)
        assertTrue(batch.after(CameraEvent.BatchDiscarded).choosing)
    }

    @Test
    fun aFailedPhotoLeavesTheCameraReady() =
        assertFalse(CameraState().after(CameraEvent.ShutterPressed, CameraEvent.PhotoFailed).busy)

    @Test
    fun aCardIsCopiedOnceEverySideIsPhotographed() {
        val started = CameraState().after(CameraEvent.ScanModeSelected(ScanMode.IdCards), CameraEvent.CardSelected(CardKind.BankCard), CameraEvent.CardStarted)
        assertEquals("Front", started.cardSide)
        val halfway = started.after(CameraEvent.PhotoTaken("a"))
        assertEquals("Back", halfway.cardSide)
        assertFalse(halfway.busy)
        assertTrue(halfway.after(CameraEvent.PhotoTaken("b")).busy)
        assertTrue(halfway.after(CameraEvent.BatchDiscarded).choosingCard)
    }

    @Test
    fun aPassportHasOneSide() {
        val state = CameraState(ScanMode.IdCards, CardKind.Passport, copyingCard = true)
        assertTrue(state.after(CameraEvent.PhotoTaken("a")).busy)
    }

    @Test
    fun theBorderOfAPhotoForItsTextIsCheckedFirst() {
        val found = Quad.Full.withCorner(0, NormPoint(0.2f, 0.2f))
        val taken = CameraState(ScanMode.Text).after(CameraEvent.ShutterPressed, CameraEvent.PhotoTaken("a"))
        assertTrue(taken.busy)
        assertNull(taken.importing)
        val shown = taken.after(CameraEvent.BorderFound("upright", found))
        assertEquals(found, shown.border?.quad)
        assertEquals(Quad.Full, shown.after(CameraEvent.AutoCropSwitched(false)).border?.quad)
        assertEquals(found, shown.after(CameraEvent.AutoCropSwitched(false), CameraEvent.AutoCropSwitched(true)).border?.quad)
        assertTrue(shown.after(CameraEvent.PhotoRejected).choosing)
        assertEquals(ImportProgress(0, 1), shown.after(CameraEvent.BorderAccepted).importing)
    }

    @Test
    fun theBorderIsNotCheckedWhenTheUserPrefersLater() {
        val state = CameraState(ScanMode.Word, settings = AppSettings(borderHabit = BorderHabit.Later))
        assertEquals(ImportProgress(0, 1), state.after(CameraEvent.PhotoTaken("a")).importing)
    }

    @Test
    fun aBookCollectsPhotosAndErasingTakesOne() {
        assertNull(CameraState(ScanMode.Book).after(CameraEvent.PhotoTaken("a")).importing)
        assertEquals(ImportProgress(0, 1), CameraState(ScanMode.Erase, mode = CaptureMode.Batch).after(CameraEvent.PhotoTaken("a")).importing)
    }

    @Test
    fun oneSideOfASheetCanBePhotographedAgain() {
        val sides = listOf("front", "back").map { CardSide(it, Quad.Full) }
        val sheet = CameraState(ScanMode.IdCards, CardKind.IdCard, copyingCard = true, photos = listOf("a", "b")).after(CameraEvent.SheetArranged("Card", sides))
        assertTrue(sheet.showsSheet)
        assertEquals(listOf("front", "back"), sheet.photos)
        val retaking = sheet.after(CameraEvent.SideRetaken(0))
        assertEquals("Front", retaking.cardSide)
        assertFalse(retaking.busy)
        assertTrue(retaking.after(CameraEvent.RetakeCancelled).showsSheet)
        val again = retaking.after(CameraEvent.PhotoTaken("c"))
        assertEquals(ImportProgress(0, 1), again.importing)
        assertEquals("Card", again.after(CameraEvent.SheetArranged("New", sides)).sheet?.title)
    }
}
