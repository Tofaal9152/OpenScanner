package io.github.chayanforyou.openscanner.data

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.test.platform.app.InstrumentationRegistry
import io.github.chayanforyou.openscanner.data.db.OpenScannerDatabase

internal fun inMemoryDatabase(): RoomDatabase.Builder<OpenScannerDatabase> =
    Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext)
