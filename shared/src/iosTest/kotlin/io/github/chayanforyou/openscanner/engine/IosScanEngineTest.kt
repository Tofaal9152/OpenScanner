package io.github.chayanforyou.openscanner.engine

import io.github.chayanforyou.openscanner.domain.engine.CameraFrame
import io.github.chayanforyou.openscanner.domain.engine.Detection
import io.github.chayanforyou.openscanner.domain.engine.ScanEngineException
import io.github.chayanforyou.openscanner.domain.model.NormPoint
import io.github.chayanforyou.openscanner.domain.model.PageEdits
import io.github.chayanforyou.openscanner.domain.model.Quad
import io.github.chayanforyou.openscanner.domain.model.ScanFilter
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.UByteVar
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.get
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.readBytes
import kotlinx.coroutines.test.runTest
import platform.CoreGraphics.CGBitmapContextCreate
import platform.CoreGraphics.CGBitmapContextCreateImage
import platform.CoreGraphics.CGColorSpaceCreateDeviceRGB
import platform.CoreGraphics.CGContextAddLineToPoint
import platform.CoreGraphics.CGContextClosePath
import platform.CoreGraphics.CGContextDrawImage
import platform.CoreGraphics.CGContextFillPath
import platform.CoreGraphics.CGContextFillRect
import platform.CoreGraphics.CGContextMoveToPoint
import platform.CoreGraphics.CGContextSetRGBFillColor
import platform.CoreGraphics.CGContextTranslateCTM
import platform.CoreGraphics.CGContextScaleCTM
import platform.CoreGraphics.CGImageAlphaInfo
import platform.CoreGraphics.CGImageGetHeight
import platform.CoreGraphics.CGImageGetWidth
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.writeToFile
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** Runs the real C++ core on the simulator, with drawn pages whose corners are known. */
@OptIn(ExperimentalForeignApi::class)
class IosScanEngineTest {
    private val engine = createScanEngine()
    private val skewed = listOf(260.0, 330.0, 930.0, 250.0, 1090.0, 1330.0, 130.0, 1240.0)
    private val frontal = listOf(200.0, 250.0, 1000.0, 250.0, 1000.0, 1381.0, 200.0, 1381.0)

    private fun path(name: String) = NSTemporaryDirectory() + name

    /** White page on a [desk] coloured background, 1200 x 1600, with a dark bar across its middle and optionally a solid [block] below it. */
    private fun scene(name: String, desk: Double, c: List<Double>, block: Boolean = false): String {
        val ctx = CGBitmapContextCreate(
            null, 1200u, 1600u, 8u, 0u, CGColorSpaceCreateDeviceRGB(), CGImageAlphaInfo.kCGImageAlphaPremultipliedLast.value,
        )
        CGContextTranslateCTM(ctx, 0.0, 1600.0)
        CGContextScaleCTM(ctx, 1.0, -1.0)
        CGContextSetRGBFillColor(ctx, desk, desk * .95, desk * .88, 1.0)
        CGContextFillRect(ctx, CGRectMake(0.0, 0.0, 1200.0, 1600.0))
        CGContextSetRGBFillColor(ctx, 1.0, 1.0, 1.0, 1.0)
        CGContextMoveToPoint(ctx, c[0], c[1])
        for (i in 1..3) CGContextAddLineToPoint(ctx, c[i * 2], c[i * 2 + 1])
        CGContextClosePath(ctx)
        CGContextFillPath(ctx)
        CGContextSetRGBFillColor(ctx, .1, .1, .15, 1.0)
        CGContextFillRect(ctx, CGRectMake(400.0, 780.0, 400.0, 30.0))
        if (block) {
            CGContextSetRGBFillColor(ctx, .24, .24, .24, 1.0)
            CGContextFillRect(ctx, CGRectMake(450.0, 950.0, 300.0, 300.0))
        }
        val file = path("$name.jpg")
        val image = UIImage.imageWithCGImage(CGBitmapContextCreateImage(ctx)!!)
        assertTrue(UIImageJPEGRepresentation(image, .92)!!.writeToFile(file, true))
        return file
    }

    private fun quad(c: List<Double>) =
        Quad.fromCorners(List(4) { NormPoint((c[it * 2] / 1199).toFloat(), (c[it * 2 + 1] / 1599).toFloat()) })

    /** Red, green, blue and alpha of every pixel, row by row. */
    private fun pixels(file: String): ByteArray = memScoped {
        val cg = UIImage.imageWithContentsOfFile(file)!!.CGImage!!
        val w = CGImageGetWidth(cg).toInt()
        val h = CGImageGetHeight(cg).toInt()
        val px = allocArray<ByteVar>(w * h * 4)
        val ctx = CGBitmapContextCreate(
            px, w.toULong(), h.toULong(), 8u, (w * 4).toULong(), CGColorSpaceCreateDeviceRGB(),
            CGImageAlphaInfo.kCGImageAlphaPremultipliedLast.value,
        )
        CGContextDrawImage(ctx, CGRectMake(0.0, 0.0, w.toDouble(), h.toDouble()), cg)
        px.readBytes(w * h * 4)
    }

    /** Red channel at a fraction of the page, plus the page size. */
    private fun red(file: String, fx: Double, fy: Double): Int = memScoped {
        val cg = UIImage.imageWithContentsOfFile(file)!!.CGImage!!
        val w = CGImageGetWidth(cg).toInt()
        val h = CGImageGetHeight(cg).toInt()
        val px = allocArray<UByteVar>(w * h * 4)
        val ctx = CGBitmapContextCreate(
            px, w.toULong(), h.toULong(), 8u, (w * 4).toULong(), CGColorSpaceCreateDeviceRGB(),
            CGImageAlphaInfo.kCGImageAlphaPremultipliedLast.value,
        )
        CGContextDrawImage(ctx, CGRectMake(0.0, 0.0, w.toDouble(), h.toDouble()), cg)
        px[((fy * h).toInt() * w + (fx * w).toInt()) * 4].toInt()
    }

    private suspend fun assertFinds(name: String, desk: Double, c: List<Double>) =
        assertMatches(engine.detectPage(scene(name, desk, c)), name, c)

    private fun assertMatches(found: Detection, name: String, c: List<Double>) {
        assertTrue(found.found, "nothing detected in $name")
        found.quad.corners.forEachIndexed { i, p ->
            val off = (0..3).minOf { hypot(p.x * 1199 - c[it * 2], p.y * 1599 - c[it * 2 + 1]) }
            assertTrue(off < 24, "$name: corner $i is $off px off")
        }
    }

    @Test
    fun findsPageOnDarkDesk() = runTest { assertFinds("dark", .3, skewed) }

    @Test
    fun findsPageOnPaleDesk() = runTest { assertFinds("pale", .86, skewed) }

    /** Every way a sensor can be mounted, with rows padded the way camera buffers are. */
    @Test
    fun findsPageInTurnedCameraFrames() = runTest {
        val upright = pixels(scene("frame", .3, skewed))
        for (turns in 0..3) {
            val width = if (turns % 2 == 0) 1200 else 1600
            val height = 2800 - width
            val rowBytes = width * 4 + 64
            val frame = ByteArray(rowBytes * height)
            for (y in 0 until 1600) for (x in 0 until 1200) {
                val (sensorX, sensorY) = when (turns) {
                    0 -> x to y
                    1 -> y to 1199 - x
                    2 -> 1199 - x to 1599 - y
                    else -> 1599 - y to x
                }
                upright.copyInto(frame, sensorY * rowBytes + sensorX * 4, (y * 1200 + x) * 4, (y * 1200 + x) * 4 + 4)
            }
            assertMatches(engine.detectPage(CameraFrame(frame, width, height, rowBytes, turns, blueFirst = false)), "$turns turns", skewed)
        }
    }

    @Test
    fun rendersEveryFilterWithRightProportions() = runTest {
        val source = scene("filters", .3, frontal)
        for (filter in ScanFilter.entries) {
            val out = path("out_${filter.name}.jpg")
            val size = engine.render(source, out, PageEdits(quad(frontal), filter = filter))
            assertEquals(1.414f, size.height.toFloat() / size.width, 0.03f, "$filter")
            val paper = red(out, .5, .1)
            val ink = red(out, .5, .482)
            if (filter == ScanFilter.Invert) {
                assertTrue(paper < 35 && ink > 165, "Invert: paper $paper, ink $ink")
            } else {
                assertTrue(paper > 220, "$filter: paper is not bright")
                // Eco draws the thick bar as an outline, so its ink is on the edge, not in the middle.
                val edge = (470..484).minOf { red(out, .5, it / 1000.0) }
                assertTrue((if (filter == ScanFilter.Eco) edge else ink) < 90, "$filter: ink faded")
            }
        }
    }

    @Test
    fun solidAreasStaySolidExceptInEco() = runTest {
        val source = scene("solid", .3, frontal, block = true)
        for (filter in listOf(ScanFilter.Magic, ScanFilter.MagicPro, ScanFilter.NoShadow, ScanFilter.Grayscale, ScanFilter.BlackWhite, ScanFilter.Eco)) {
            val out = path("solid_${filter.name}.jpg")
            engine.render(source, out, PageEdits(quad(frontal), filter = filter))
            val middle = red(out, .5, .75)
            if (filter == ScanFilter.Eco) assertTrue(middle > 200, "Eco filled the block: $middle")
            else assertTrue(middle < 110, "$filter washed the block out: $middle")
        }
    }

    @Test
    fun rotationAndSizeCapApply() = runTest {
        val size = engine.render(
            scene("rot", .3, frontal), path("rot_out.jpg"), PageEdits(quad(frontal), quarterTurns = 1), maxSide = 400,
        )
        assertEquals(400, size.width)
        assertTrue(size.height < size.width)
        assertEquals(200, engine.recompress(path("rot_out.jpg"), path("small.jpg"), 200, 80).width)
    }

    @Test
    fun unreadableFileThrowsInsteadOfCrashing() = runTest {
        assertFailsWith<ScanEngineException> { engine.detectPage(path("missing.jpg")) }
    }
}
