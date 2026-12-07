package com.victorenache.habito.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {

    @Insert
    suspend fun insertHabit(habit: HabitEntity): Long

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Delete
    suspend fun deleteHabit(habit: HabitEntity)

    /** Observe active (non-archived) habits, newest first. */
    @Query("SELECT * FROM habits WHERE isArchived = 0 ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<HabitEntity>>

    /** Observe archived habits, for a restore/manage screen. */
    @Query("SELECT * FROM habits WHERE isArchived = 1 ORDER BY createdAt DESC")
    fun observeArchived(): Flow<List<HabitEntity>>

    /** Every habit, archived included. Their entries go with them (ON DELETE CASCADE). */
    @Query("DELETE FROM habits")
    suspend fun deleteAll()

    @Query("SELECT * FROM habits WHERE id = :habitId ")
    fun observeById(habitId: Long): Flow<HabitEntity?>
}