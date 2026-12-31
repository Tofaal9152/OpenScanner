package io.github.chayanforyou.rescanner.data

import androidx.room3.Room
import androidx.room3.RoomDatabase
import io.github.chayanforyou.rescanner.data.db.ReScannerDatabase

internal fun inMemoryDatabase(): RoomDatabase.Builder<ReScannerDatabase> = Room.inMemoryDatabaseBuilder()
