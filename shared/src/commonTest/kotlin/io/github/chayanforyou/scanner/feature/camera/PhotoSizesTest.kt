package io.github.chayanforyou.scanner.feature.camera

import io.github.chayanforyou.scanner.domain.model.PhotoSize
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PhotoSizesTest {
    private fun sizes(vararg names: String) = names.mapNotNull(PhotoSize::parse)

    private val pixel5 = sizes(
        "4032x3024", "4000x3000", "4032x2268", "3840x2160", "3264x2448", "3264x1836", "2592x1944", "2688x1512", "2048x1536",
    )

    @Test
    fun quickChoicesAreTheLargestAndThenTheEverydayOnes() {
        assertEquals(sizes("4032x3024", "3264x2448", "3264x1836", "2592x1944"), pixel5.quickChoices(pixel5[0]))
    }

    @Test
    fun theSelectedSizeIsAlwaysAQuickChoice() {
        pixel5.forEach { selected ->
            val quick = pixel5.quickChoices(selected)
            assertEquals(4, quick.size)
            assertEquals(1, quick.count { it == selected })
        }
        assertEquals(sizes("4032x3024", "3264x2448", "3264x1836", "2048x1536"), pixel5.quickChoices(pixel5.last()))
    }

    @Test
    fun squareTinyAndHugeSizesAreLeftOut() {
        val all = sizes("640x480", "2592x1944", "3024x3024", "8000x6000", "4032x3024", "4032x3024")
        assertEquals(sizes("4032x3024", "2592x1944"), all.usable())
    }

    @Test
    fun aSizeTheCameraLacksFallsBackToTheLargest() {
        assertEquals(pixel5[0], pixel5.chosen(PhotoSize(1, 1)))
        assertEquals(pixel5[5], pixel5.chosen(pixel5[5]))
        assertNull(emptyList<PhotoSize>().chosen(null))
    }

    @Test
    fun savedNamesAreReadBack() {
        assertEquals(pixel5[0], PhotoSize.parse(pixel5[0].toString()))
        assertNull(PhotoSize.parse(""))
    }
}
