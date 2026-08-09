package com.victorenache.habito.data.local

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import java.io.File

/**
 * Builds the Room database on desktop, storing the file in the user's home dir.
 */
fun getDatabaseBuilder(): HabitDatabase {
    val dbFile = File(System.getProperty("java.io.tmpdir"), "habito.db")
    return Room.databaseBuilder<HabitDatabase>(
        name = dbFile.absolutePath
    )
        .setDriver(BundledSQLiteDriver())
        .build()
}