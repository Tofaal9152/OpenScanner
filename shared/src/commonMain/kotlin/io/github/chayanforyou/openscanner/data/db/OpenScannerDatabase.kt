package io.github.chayanforyou.openscanner.data.db

import androidx.room3.AutoMigration
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.CoroutineDispatcher

const val DATABASE_FILE = "openscanner.db"

@Database(
    entities = [
        FolderEntity::class, DocumentEntity::class, DocumentTagEntity::class, PageEntity::class, SettingEntity::class,
    ],
    version = 5,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4), AutoMigration(from = 4, to = 5)],
)
@ConstructedBy(OpenScannerDatabaseConstructor::class)
abstract class OpenScannerDatabase : RoomDatabase() {
    abstract fun documentDao(): DocumentDao
    abstract fun folderDao(): FolderDao
    abstract fun settingDao(): SettingDao
}

// Room generates the actual objects.
@Suppress("NO_ACTUAL_FOR_EXPECT", "KotlinNoActualForExpect")
expect object OpenScannerDatabaseConstructor : RoomDatabaseConstructor<OpenScannerDatabase> {
    override fun initialize(): OpenScannerDatabase
}

/** Ships its own SQLite, so Android and iOS run the same version. */
fun RoomDatabase.Builder<OpenScannerDatabase>.open(io: CoroutineDispatcher): OpenScannerDatabase =
    setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(io).build()
