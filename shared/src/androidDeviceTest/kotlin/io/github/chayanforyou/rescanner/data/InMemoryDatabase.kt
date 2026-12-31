package io.github.chayanforyou.rescanner.data

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.test.platform.app.InstrumentationRegistry
import io.github.chayanforyou.rescanner.data.db.ReScannerDatabase

internal fun inMemoryDatabase(): RoomDatabase.Builder<ReScannerDatabase> =
    Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext)
