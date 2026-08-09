package com.victorenache.habito.data.local

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver

/**
 * Builds the Room database on Android, using the app's private storage.
 */
fun getDatabaseBuilder(context: Context): HabitDatabase {
    val dbFile = context.getDatabasePath("habito.db")
    return Room.databaseBuilder<HabitDatabase>(
        context = context.applicationContext,
        name = dbFile.absolutePath
    )
        .setDriver(BundledSQLiteDriver())
        .build()
}