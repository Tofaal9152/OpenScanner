package io.github.chayanforyou.openscanner.engine.nativelib

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.runner.RunWith
import java.io.File
import java.util.Random
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** Drives the real native core with drawn scenes whose page corners are known exactly. */
@RunWith(AndroidJUnit4::class)
class ScanCoreTest {
    private val dir = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir

    private val frontal = floatArrayOf(200f, 250f, 1000f, 250f, 1000f, 1381f, 200f, 1381f)
    private val skewed = floatArrayOf(260f, 330f, 930f, 250f, 1090f, 1330f, 130f, 1240f)
    private val turned = floatArrayOf(560f, 180f, 1100f, 720f, 640f, 1400f, 90f, 830f)

    private fun scene(name: String, desk: Int, corners: FloatArray, paper: Int = Color.WHITE, shadow: Boolean = false, block: Boolean = false, ink: Int = Color.rgb(30, 30, 40), paleMark: Boolean = false): File {
        val bitmap = Bitmap.createBitmap(1200, 1600, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(desk)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        canvas.save()
        canvas.concat(Matrix().apply { setPolyToPoly(floatArrayOf(0f, 0f, 1000f, 0f, 1000f, 1414f, 0f, 1414f), 0, corners, 0, 4) })
        canvas.drawRect(0f, 0f, 1000f, 1414f, paint.apply { color = paper })
        paint.color = ink
        for (line in 0 until 28) canvas.drawRect(100f, 120f + line * 42, 860f - (line * 97) % 300, 132f + line * 42, paint)
        if (paleMark) canvas.drawRect(900f, 200f, 960f, 1200f, paint.apply { color = Color.rgb(200, 200, 200) })
        if (block) canvas.drawRect(350f, 900f, 650f, 1200f, paint.apply { color = Color.rgb(60, 60, 60) })
        canvas.restore()
        if (shadow) {
            paint.shader = LinearGradient(0f, 0f, 1200f, 1600f, Color.TRANSPARENT, Color.argb(150, 0, 0, 0), Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, 1200f, 1600f, paint)
        }
        val random = Random(7)
        val pixels = IntArray(1200 * 1600)
        bitmap.getPixels(pixels, 0, 1200, 0, 0, 1200, 1600)
        for (i in pixels.indices) {
            val n = (random.nextGaussian() * 4).toInt()
            val c = pixels[i]
            pixels[i] = Color.rgb(
                (Color.red(c) + n).coerceIn(0, 255), (Color.green(c) + n).coerceIn(0, 255), (Color.blue(c) + n).coerceIn(0, 255),
            )
        }
        bitmap.setPixels(pixels, 0, 1200, 0, 0, 1200, 1600)
        return File(dir, "$name.jpg").also { f -> f.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) } }
    }

    private fun assertFinds(file: File, corners: FloatArray) = assertMatches(NativeScanCore.detect(file.path), corners, file.name)

    private fun assertMatches(found: FloatArray, corners: FloatArray, name: String) {
        assertTrue(found[8] > 0f, "nothing detected in $name")
        for (i in 0 until 4) {
            val x = found[i * 2] * 1199
            val y = found[i * 2 + 1] * 1599
            val nearest = (0 until 4).minOf { hypot(x - corners[it * 2], y - corners[it * 2 + 1]) }
            assertTrue(nearest < 24f, "$name: corner $i is $nearest px off")
        }
    }

    private fun render(file: File, filter: Int, quad: FloatArray, turns: Int = 0, maxSide: Int = 0, details: Int = 0): Bitmap {
        val out = File(dir, "out_$filter.jpg")
        val size = NativeScanCore.render(file.path, out.path, quad, turns, filter, 0, 0, details, maxSide, 92)
        return BitmapFactory.decodeFile(out.path).also {
            assertEquals(it.width, (size ushr 32).toInt())
            assertEquals(it.height, size.toInt())
        }
    }

    private fun normalised(c: FloatArray) = FloatArray(8) { if (it % 2 == 0) c[it] / 1199 else c[it] / 1599 }

    private fun Bitmap.luma(fx: Float, fy: Float): Int {
        var sum = 0
        for (dy in -4..4) for (dx in -4..4) {
            val p = getPixel((fx * width).toInt() + dx, (fy * height).toInt() + dy)
            sum += (Color.red(p) * 299 + Color.green(p) * 587 + Color.blue(p) * 114) / 1000
        }
        return sum / 81
    }

    @Test fun findsPageOnDarkDesk() = assertFinds(scene("dark", Color.rgb(60, 45, 35), frontal), frontal)

    @Test fun findsPageInPerspective() = assertFinds(scene("skewed", Color.rgb(90, 110, 130), skewed), skewed)

    @Test fun findsStronglyRotatedPage() = assertFinds(scene("turned", Color.rgb(50, 60, 70), turned), turned)

    @Test fun findsWhitePageOnPaleDesk() = assertFinds(scene("pale", Color.rgb(222, 214, 200), skewed), skewed)

    @Test fun findsPageUnderShadow() = assertFinds(scene("shadow", Color.rgb(110, 85, 60), skewed, shadow = true), skewed)

    /** Every way a sensor can be mounted, with rows padded the way camera buffers are. */
    @Test
    fun findsPageInTurnedCameraFrames() {
        val upright = BitmapFactory.decodeFile(scene("frame", Color.rgb(60, 45, 35), skewed).path)
        for (turns in 0..3) {
            val sensor = Bitmap.createBitmap(upright, 0, 0, 1200, 1600, Matrix().apply { postRotate(-90f * turns) }, true)
            val rowBytes = sensor.width * 4 + 64
            val rgba = ByteArray(rowBytes * sensor.height)
            for (y in 0 until sensor.height) for (x in 0 until sensor.width) {
                val pixel = sensor.getPixel(x, y)
                val at = y * rowBytes + x * 4
                rgba[at] = Color.red(pixel).toByte()
                rgba[at + 1] = Color.green(pixel).toByte()
                rgba[at + 2] = Color.blue(pixel).toByte()
            }
            assertMatches(NativeScanCore.detectFrame(rgba, sensor.width, sensor.height, rowBytes, turns, false), skewed, "$turns turns")
        }
    }

    @Test
    fun rejectsFrameSmallerThanItsStatedSize() {
        assertFailsWith<RuntimeException> { NativeScanCore.detectFrame(ByteArray(100), 640, 480, 2560, 0, false) }
    }

    @Test
    fun reportsNothingOnPlainSurface() {
        val b = Bitmap.createBitmap(800, 600, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.GRAY) }
        val f = File(dir, "plain.jpg").also { o -> o.outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 90, it) } }
        val found = NativeScanCore.detect(f.path)
        assertEquals(0f, found[8])
        assertEquals(listOf(0f, 0f, 1f, 0f, 1f, 1f, 0f, 1f), found.take(8))
    }

    /** Sky over a dark hill, alone or printed on a page with writing below it. */
    private fun picture(name: String, onPage: Boolean): File {
        val bitmap = Bitmap.createBitmap(1200, if (onPage) 1600 else 600, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        if (onPage) canvas.translate(100f, 150f)
        val width = if (onPage) 1000f else 1200f
        val paint = Paint().apply { shader = LinearGradient(0f, 0f, width, 600f, Color.rgb(60, 120, 200), Color.rgb(160, 200, 70), Shader.TileMode.CLAMP) }
        canvas.drawRect(0f, 0f, width, 600f, paint)
        paint.shader = null
        canvas.drawRect(0f, 400f, width / 2, 600f, paint.apply { color = Color.rgb(50, 90, 60) })
        if (onPage) for (row in 0 until 4) for (letter in 0 until 30) {
            canvas.drawRect(letter * 28f, 680f + row * 60, letter * 28f + 16, 704f + row * 60, paint.apply { color = Color.BLACK })
        }
        return File(dir, "$name.jpg").also { f -> f.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) } }
    }

    @Test
    fun aPictureOnAWrittenPageIsNotTakenForThePage() {
        assertEquals(listOf(0f, 0f, 1f, 0f, 1f, 1f, 0f, 1f), NativeScanCore.detect(picture("picturePage", onPage = true).path).take(8))
    }

    @Test
    fun enhanceKeepsTheColoursOfAPicture() {
        val page = render(picture("picture", onPage = false), 1, floatArrayOf(0f, 0f, 1f, 0f, 1f, 1f, 0f, 1f))
        val sky = page.getPixel(page.width / 10, page.height / 10)
        val hill = page.getPixel(page.width / 10, page.height * 9 / 10)
        assertTrue(Color.blue(sky) > Color.red(sky) + 60, "sky lost its blue")
        assertTrue(Color.green(hill) < 170 && Color.green(hill) > Color.red(hill), "hill was washed out")
    }

    @Test
    fun noWatermarkLeavesAPictureAlone() {
        val whole = floatArrayOf(0f, 0f, 1f, 0f, 1f, 1f, 0f, 1f)
        val file = picture("unmarked", onPage = true)
        val (before, after) = render(file, 0, whole) to render(file, 9, whole)
        for ((x, y) in listOf(.15f to .15f, .5f to .2f, .2f to .42f, .85f to .4f)) {
            val (old, new) = listOf(before, after).map { it.getPixel((it.width * x).toInt(), (it.height * y).toInt()) }
            assertTrue(abs(Color.red(old) - Color.red(new)) < 6 && abs(Color.blue(old) - Color.blue(new)) < 6, "picture changed at $x, $y")
        }
    }

    @Test
    fun flattenRecoversPaperProportions() {
        val page = render(scene("aspect", Color.DKGRAY, frontal), 0, normalised(frontal))
        assertEquals(1.414f, page.height.toFloat() / page.width, 0.03f)
    }

    @Test
    fun flattenRecoversProportionsWhenTheCameraTilts() {
        // Pinhole projection of an A4 sheet tipped 32 degrees away from a phone camera.
        val tilt = Math.toRadians(32.0)
        val f = 0.75 * 1600
        val corners = FloatArray(8)
        listOf(-1.0 to -1.4142, 1.0 to -1.4142, 1.0 to 1.4142, -1.0 to 1.4142).forEachIndexed { i, (x, y) ->
            val depth = 4.0 - y * Math.sin(tilt)
            corners[i * 2] = (600 + f * x / depth).toFloat()
            corners[i * 2 + 1] = (800 + f * y * Math.cos(tilt) / depth).toFloat()
        }
        val page = render(scene("tilt", Color.DKGRAY, corners), 0, normalised(corners))
        assertEquals(1.414f, page.height.toFloat() / page.width, 0.05f)
    }

    @Test
    fun noShadowLeavesPaperBright() {
        val page = render(scene("bright", Color.DKGRAY, frontal, shadow = true), 2, normalised(frontal))
        assertTrue(page.luma(.95f, .97f) > 220)
    }

    @Test
    fun shadowFiltersRemoveTheShadow() {
        val file = scene("shade", Color.DKGRAY, frontal, shadow = true)
        val q = normalised(frontal)
        val before = render(file, 0, q)
        assertTrue(before.luma(.95f, .03f) - before.luma(.95f, .97f) > 30, "scene has no shadow to remove")
        for (filter in listOf(2, 6, 8)) {
            val after = render(file, filter, q)
            assertTrue(abs(after.luma(.95f, .03f) - after.luma(.95f, .97f)) < 14, "filter $filter left a shadow")
        }
    }

    @Test
    fun paperFiltersWhitenEvenlyLitPaper() {
        val file = scene("lit", Color.DKGRAY, frontal, paper = Color.rgb(205, 195, 178))
        for (filter in listOf(1, 5, 8)) assertTrue(render(file, filter, normalised(frontal)).luma(.95f, .97f) > 245, "filter $filter is not white")
    }

    @Test
    fun blackAndWhiteKeepsInkDark() {
        val page = render(scene("ink", Color.DKGRAY, frontal, shadow = true), 5, normalised(frontal))
        val x = (page.width * .15f).toInt()
        val darkest = (0 until page.height).minOf { Color.red(page.getPixel(x, it)) }
        assertTrue(darkest < 40, "ink faded to $darkest")
    }

    @Test
    fun magicProDarkensFaintInkAndKeepsItsColour() {
        val faintBlue = Color.rgb(165, 175, 215)
        val file = scene("faint", Color.DKGRAY, frontal, ink = faintBlue)
        val q = normalised(frontal)
        fun ink(filter: Int): Int {
            val page = render(file, filter, q)
            val x = (page.width * .15f).toInt()
            val margin = page.height / 20  // the desk may show at the edge
            return (margin until page.height - margin).map { page.getPixel(x, it) }.minBy { Color.red(it) }
        }
        val pro = ink(8)
        assertTrue(Color.red(pro) < Color.red(ink(2)) - 25, "no darker than No Shadow: ${Color.red(pro)} and ${Color.red(ink(2))}")
        assertTrue(Color.blue(pro) > Color.red(pro) + 40, "blue ink lost its colour")
    }

    @Test
    fun noWatermarkRemovesThePaleMarkAndKeepsTheText() {
        val q = normalised(frontal)
        val marked = scene("marked", Color.DKGRAY, frontal, paleMark = true)
        assertTrue(render(marked, 0, q).luma(.93f, .5f) < 215, "scene has no watermark to remove")
        val page = render(marked, 9, q)
        assertTrue(page.luma(.93f, .5f) > 235, "watermark left: ${page.luma(.93f, .5f)}")
        assertTrue(page.darkestInColumn(.15f) < 70, "text faded")
    }

    @Test
    fun noHandwritingRemovesColouredInkAndKeepsBlack() {
        val q = normalised(frontal)
        for (pen in listOf(Color.rgb(40, 60, 170), Color.rgb(200, 40, 40))) {
            val left = render(scene("pen", Color.DKGRAY, frontal, ink = pen), 10, q).darkestInColumn(.15f)
            assertTrue(left > 200, "ink left: $left")
        }
        assertTrue(render(scene("print", Color.DKGRAY, frontal), 10, q).darkestInColumn(.15f) < 60, "print faded")
    }

    private fun Bitmap.darkestInColumn(fx: Float): Int {
        val margin = height / 20
        return (margin until height - margin).minOf { luma(fx, it / (height - 1f)) }.toInt()
    }

    @Test
    fun solidAreasStaySolidExceptInEco() {
        val file = scene("solid", Color.DKGRAY, frontal, shadow = true, block = true)
        val q = normalised(frontal)
        val fy = 1050f / 1414
        for (filter in listOf(1, 2, 4, 5, 8)) {
            val middle = render(file, filter, q).luma(.5f, fy)
            assertTrue(middle < 110, "filter $filter washed the block out: $middle")
        }
        val eco = render(file, 6, q)
        assertTrue(eco.luma(.5f, fy) > 200, "Eco filled the block: ${eco.luma(.5f, fy)}")
    }

    @Test
    fun invertSwapsPaperAndInk() {
        val page = render(scene("invert", Color.DKGRAY, frontal), 7, normalised(frontal))
        assertTrue(page.luma(.95f, .5f) < 20)
        val x = (page.width * .15f).toInt()
        assertTrue((0 until page.height).maxOf { Color.red(page.getPixel(x, it)) } > 200)
    }

    @Test
    fun rotationAndSizeCapApply() {
        val page = render(scene("rot", Color.DKGRAY, frontal), 4, normalised(frontal), turns = 1, maxSide = 400)
        assertEquals(400, page.width)
        assertTrue(page.height < page.width)
    }

    @Test
    fun unreadableFileThrowsInsteadOfCrashing() {
        val junk = File(dir, "junk.jpg").apply { writeText("nope") }
        assertFailsWith<RuntimeException> { NativeScanCore.detect(junk.path) }
    }

    @Test
    fun detailsSharpenOrSoftenThePrint() {
        val file = scene("details", Color.DKGRAY, frontal, ink = Color.GRAY)
        val (soft, plain, sharp) = listOf(-100, 0, 100).map { render(file, 0, normalised(frontal), details = it).darkestInColumn(.15f) }
        assertTrue(soft > plain + 5 && sharp < plain - 5, "soft $soft, plain $plain, sharp $sharp")
    }
}
