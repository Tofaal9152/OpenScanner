package io.github.chayanforyou.rescanner.data.db

import androidx.room3.AutoMigration
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.CoroutineDispatcher

const val DATABASE_FILE = "rescanner.db"

@Database(
    entities = [
        FolderEntity::class, DocumentEntity::class, DocumentTagEntity::class, PageEntity::class, SettingEntity::class,
    ],
    version = 5,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4), AutoMigration(from = 4, to = 5)],
)
@ConstructedBy(ReScannerDatabaseConstructor::class)
abstract class ReScannerDatabase : RoomDatabase() {
    abstract fun documentDao(): DocumentDao
    abstract fun folderDao(): FolderDao
    abstract fun settingDao(): SettingDao
}

// Room generates the actual objects.
@Suppress("NO_ACTUAL_FOR_EXPECT", "KotlinNoActualForExpect")
expect object ReScannerDatabaseConstructor : RoomDatabaseConstructor<ReScannerDatabase> {
    override fun initialize(): ReScannerDatabase
}

/** Ships its own SQLite, so Android and iOS run the same version. */
fun RoomDatabase.Builder<ReScannerDatabase>.open(io: CoroutineDispatcher): ReScannerDatabase =
    setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(io).build()
