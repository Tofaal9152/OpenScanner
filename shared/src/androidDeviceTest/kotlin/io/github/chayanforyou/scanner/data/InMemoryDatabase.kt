package io.github.chayanforyou.scanner.data

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.test.platform.app.InstrumentationRegistry
import io.github.chayanforyou.scanner.data.db.AppDatabase

internal fun inMemoryDatabase(): RoomDatabase.Builder<AppDatabase> =
    Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext)
