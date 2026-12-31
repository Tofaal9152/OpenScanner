package io.github.chayanforyou.rescanner.data

import androidx.room3.Room
import androidx.room3.RoomDatabase
import io.github.chayanforyou.rescanner.data.db.DATABASE_FILE
import io.github.chayanforyou.rescanner.data.db.ReScannerDatabase
import io.github.chayanforyou.rescanner.domain.repository.ImageImporter
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.IOException
import okio.Path.Companion.toPath
import okio.SYSTEM
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSSearchPathDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.Foundation.writeToFile
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import kotlin.math.max

private const val MAX_SIDE = 4608.0

actual val platformDataModule: Module = module {
    single<RoomDatabase.Builder<ReScannerDatabase>> {
        val folder = directory(NSApplicationSupportDirectory) + "/databases"
        FileSystem.SYSTEM.createDirectories(folder.toPath())
        Room.databaseBuilder("$folder/$DATABASE_FILE")
    }
    single { StorageRoots(directory(NSApplicationSupportDirectory), directory(NSCachesDirectory)) }
    single<ImageImporter> { IosImageImporter(get()) }
}

private fun directory(kind: NSSearchPathDirectory): String =
    NSSearchPathForDirectoriesInDomains(kind, NSUserDomainMask, true).first() as String

@OptIn(ExperimentalForeignApi::class)
internal class IosImageImporter(private val io: CoroutineDispatcher) : ImageImporter {
    override suspend fun import(sourceUri: String, targetPath: String): Unit = withContext(io) {
        val path = NSURL.URLWithString(sourceUri)?.path ?: sourceUri
        val image = UIImage.imageWithContentsOfFile(path) ?: throw IOException("Unsupported image")
        val (w, h) = image.size.useContents { width * image.scale to height * image.scale }
        val s = minOf(1.0, MAX_SIDE / max(w, h))
        val format = UIGraphicsImageRendererFormat().apply {
            scale = 1.0
            opaque = true
        }
        // Drawing bakes the EXIF orientation into the pixels.
        val upright = UIGraphicsImageRenderer(CGSizeMake(w * s, h * s), format).imageWithActions {
            image.drawInRect(CGRectMake(0.0, 0.0, w * s, h * s))
        }
        val data = UIImageJPEGRepresentation(upright, 0.95) ?: throw IOException("Could not encode image")
        if (!data.writeToFile(targetPath, atomically = true)) throw IOException("Could not store image")
    }
}
