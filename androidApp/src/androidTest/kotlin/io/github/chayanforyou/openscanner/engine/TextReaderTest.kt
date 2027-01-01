package io.github.chayanforyou.openscanner.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.chayanforyou.openscanner.domain.engine.TextReader
import io.github.chayanforyou.openscanner.domain.model.TextLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class TextReaderTest {
    private val reader = GlobalContext.get().get<TextReader>()

    private fun page(name: String, lines: List<String>, shadow: Boolean = false): String {
        val bitmap = Bitmap.createBitmap(1400, 1900, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 42f; color = Color.BLACK }
        lines.forEachIndexed { index, line -> canvas.drawText(line, 120f, 240f + index * 90f, ink) }
        if (shadow) {
            val shade = Paint().apply { shader = LinearGradient(0f, 0f, 1400f, 0f, Color.TRANSPARENT, Color.argb(130, 0, 0, 0), Shader.TileMode.CLAMP) }
            canvas.drawRect(0f, 0f, 1400f, 1900f, shade)
        }
        val file = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "$name.jpg")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        return file.path
    }

    private fun read(path: String, vararg languages: TextLanguage) = runBlocking { reader.read(path, languages.toSet()) {} }

    private val english = listOf("The shop sold 1,248 notebooks in March.", "Please send the invoice before 15 April.")
    private val bangla = listOf("আমাদের বিদ্যালয়ে এ বছর ৩২৫ জন ছাত্র ভর্তি হয়েছে।", "গ্রামের কৃষকেরা ধান কাটা শুরু করেছেন।")

    @Test fun readsEnglish() = assertEquals(english, read(page("english", english), TextLanguage.English).map { it.text })

    @Test fun readsBangla() = assertEquals(bangla, read(page("bangla", bangla), TextLanguage.Bangla).map { it.text })

    @Test
    fun readsBothLanguagesUnderAShadow() =
        assertEquals(english + bangla, read(page("both", english + bangla, shadow = true), *TextLanguage.entries.toTypedArray()).map { it.text })

    @Test
    fun tellsWhereALineStands() {
        val area = read(page("place", english), TextLanguage.English).first().area
        assertEquals(120f / 1400, area.left, absoluteTolerance = 0.01f)
        assertTrue(240f / 1900 in area.top..area.bottom + 0.01f)
    }

    @Test fun findsNothingOnAnEmptyPage() = assertEquals(emptyList(), read(page("empty", emptyList()), TextLanguage.English))

    @Test
    fun stopsWhenCancelled() {
        assertFailsWith<CancellationException> {
            runBlocking { reader.read(page("long", List(16) { english[it % 2] }), TextLanguage.entries.toSet()) { cancel() } }
        }
    }
}
