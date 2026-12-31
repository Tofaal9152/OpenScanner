package io.github.chayanforyou.rescanner.data

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.exifinterface.media.ExifInterface
import androidx.room3.Room
import androidx.room3.RoomDatabase
import io.github.chayanforyou.rescanner.data.db.DATABASE_FILE
import io.github.chayanforyou.rescanner.data.db.ReScannerDatabase
import io.github.chayanforyou.rescanner.domain.repository.ImageImporter
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module
import java.io.File
import java.io.IOException
import kotlin.math.max
import kotlin.math.roundToInt

/** Long-edge cap for stored originals: about 16 MP, sharper than a phone resolves on an A4 page. */
private const val MAX_SIDE = 4608

actual val platformDataModule: Module = module {
    single<RoomDatabase.Builder<ReScannerDatabase>> { Room.databaseBuilder(androidContext(), DATABASE_FILE) }
    single { StorageRoots(androidContext().filesDir.path, androidContext().cacheDir.path) }
    single<ImageImporter> { AndroidImageImporter(androidContext(), get()) }
}

internal class AndroidImageImporter(context: Context, private val io: CoroutineDispatcher) : ImageImporter {
    private val resolver: ContentResolver = context.contentResolver

    override suspend fun import(sourceUri: String, targetPath: String): Unit = withContext(io) {
        val uri = Uri.parse(sourceUri)
        // ImageDecoder also reads HEIC and applies orientation itself; older versions need both steps by hand.
        val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) decodeModern(uri) else decodeLegacy(uri)
        try {
            File(targetPath).outputStream().use {
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it)) throw IOException("Could not store image")
            }
        } finally {
            bitmap.recycle()
        }
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun decodeModern(uri: Uri): Bitmap =
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val side = max(info.size.width, info.size.height)
            if (side > MAX_SIDE) {
                val s = MAX_SIDE.toFloat() / side
                decoder.setTargetSize(
                    (info.size.width * s).roundToInt().coerceAtLeast(1),
                    (info.size.height * s).roundToInt().coerceAtLeast(1),
                )
            }
        }

    private fun decodeLegacy(uri: Uri): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open(uri).use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > MAX_SIDE) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val raw = open(uri).use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IOException("Unsupported image")

        val exif = open(uri).use { ExifInterface(it) }
        if (exif.rotationDegrees == 0 && !exif.isFlipped) return raw
        val matrix = Matrix().apply {
            if (exif.isFlipped) postScale(-1f, 1f)
            postRotate(exif.rotationDegrees.toFloat())
        }
        val upright = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (upright !== raw) raw.recycle()
        return upright
    }

    private fun open(uri: Uri) = resolver.openInputStream(uri) ?: throw IOException("Could not open image")
}
