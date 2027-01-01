package io.github.chayanforyou.openscanner.feature.importing

import io.github.chayanforyou.openscanner.domain.repository.PhotoAlbum
import kotlin.test.Test
import kotlin.test.assertEquals

class SelectPhotoReducerTest {
    private val albums = listOf(PhotoAlbum("all", "All Photos", listOf("a", "b", "c")), PhotoAlbum("x", "Scans", listOf("b")))
    private val loaded = SelectPhotoState().after(SelectPhotoEvent.AlbumsLoaded(albums))

    private fun SelectPhotoState.after(vararg events: SelectPhotoEvent) = events.fold(this, ::reduceSelectPhoto)

    @Test
    fun photosKeepTheOrderTheyWereChosenIn() {
        val state = loaded.after(SelectPhotoEvent.PhotoToggled("c"), SelectPhotoEvent.PhotoToggled("a"), SelectPhotoEvent.PhotoToggled("b"))
        assertEquals(listOf("c", "a", "b"), state.selection)
        assertEquals(listOf("c", "b"), state.after(SelectPhotoEvent.PhotoToggled("a")).selection)
    }

    @Test
    fun anotherAlbumKeepsTheSelection() {
        val state = loaded.after(SelectPhotoEvent.PhotoToggled("a"), SelectPhotoEvent.AlbumChosen("x"))
        assertEquals("Scans", state.album?.name)
        assertEquals(listOf("a"), state.selection)
    }

    @Test
    fun aPhotoThatIsGoneLeavesTheSelection() {
        val state = loaded.after(SelectPhotoEvent.PhotoToggled("a"), SelectPhotoEvent.PhotoToggled("b"))
            .after(SelectPhotoEvent.AlbumsLoaded(listOf(PhotoAlbum("all", "All Photos", listOf("b")))))
        assertEquals(listOf("b"), state.selection)
    }

    @Test
    fun aSweepSelectsOrClearsEveryPhotoItPasses() {
        val swept = loaded.after(SelectPhotoEvent.PhotoToggled("b"), SelectPhotoEvent.PhotosSwept(listOf("c", "b", "a"), selected = true))
        assertEquals(listOf("b", "c", "a"), swept.selection)
        assertEquals(listOf("a"), swept.after(SelectPhotoEvent.PhotosSwept(listOf("b", "c"), selected = false)).selection)
    }
}
