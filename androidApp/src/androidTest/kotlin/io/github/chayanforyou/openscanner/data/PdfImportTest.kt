package io.github.chayanforyou.openscanner.data

import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import androidx.test.platform.app.InstrumentationRegistry
import io.github.chayanforyou.openscanner.domain.repository.ImageImporter
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.koin.core.context.GlobalContext
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PdfImportTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val importer: ImageImporter = GlobalContext.get().get()

    @Test
    fun everyPageOfAPdfBecomesAnImage() = runBlocking {
        val exports = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exports, "test.pdf")
        PdfDocument().apply {
            for ((number, size) in listOf(595 to 842, 842 to 595).withIndex()) {
                val page = startPage(PdfDocument.PageInfo.Builder(size.first, size.second, number + 1).create())
                page.canvas.drawRect(100f, 100f, 200f, 200f, Paint().apply { color = Color.RED })
                finishPage(page)
            }
            file.outputStream().use(::writeTo)
            close()
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file).toString()

        val copy = File(context.cacheDir, "copy.pdf")
        val pages = importer.pagesOf(uri, copy.path)
        assertEquals(2, pages.size)
        assertTrue(pages.none { it.isPhoto })

        val shapes = pages.map { page ->
            val target = File(context.cacheDir, "page.jpg")
            importer.import(page.uri, target.path)
            val image = BitmapFactory.decodeFile(target.path)
            val scale = 2900f / 842
            assertTrue(Color.green(image.getPixel((150 * scale).toInt(), (150 * scale).toInt())) < 60, "the drawing is missing")
            assertTrue(Color.green(image.getPixel(20, 20)) > 240, "the paper is not white")
            target.delete()
            image.width < image.height
        }
        assertEquals(listOf(true, false), shapes)
        listOf(file, copy).forEach(File::delete)
    }
}
