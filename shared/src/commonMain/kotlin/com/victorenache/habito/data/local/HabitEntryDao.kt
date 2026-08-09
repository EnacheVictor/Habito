package com.victorenache.habito.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitEntryDao {

    @Upsert
    suspend fun upsertEntry(entry: HabitEntryEntity)

    @Delete
    suspend fun deleteEntry(entry: HabitEntryEntity)

    @Query(
        "SELECT * FROM habit_entries " +
                "WHERE habitId = :habitId " +
                "ORDER BY epochDay ASC"
    )
    fun observeForHabitEntry(habitId: Long): Flow<List<HabitEntryEntity>>

    @Query(
        "SELECT * FROM habit_entries " +
                "WHERE habitId = :habitId AND epochDay = :epochDay " +
                "LIMIT 1"
    )
    suspend fun getForDayEntry(habitId: Long, epochDay: Long): HabitEntryEntity?
}