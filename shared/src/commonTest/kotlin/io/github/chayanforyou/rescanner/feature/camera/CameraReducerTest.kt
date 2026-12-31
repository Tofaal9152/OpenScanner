package io.github.chayanforyou.rescanner.feature.camera

import io.github.chayanforyou.rescanner.core.common.ImportProgress
import io.github.chayanforyou.rescanner.domain.model.CardKind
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
}
