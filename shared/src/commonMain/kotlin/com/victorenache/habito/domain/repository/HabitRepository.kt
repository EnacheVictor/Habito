package com.victorenache.habito.domain.repository

import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.domain.model.HabitEntry
import kotlinx.coroutines.flow.Flow

/**
 * The single entry point for habit data. UI and domain depend only on this,
 * never on Room directly.
 */
interface HabitRepository {

    fun observeHabits(): Flow<List<Habit>>

    fun observeHabit(habitId: Long): Flow<Habit?>

    suspend fun createHabit(habit: Habit): Long

    suspend fun updateHabit(habit: Habit)

    suspend fun deleteHabit(habit: Habit)

    fun observeEntries(habitId: Long): Flow<List<HabitEntry>>

    /** Record one more completion for a habit today (creates or increments). */
    suspend fun checkInToday(habitId: Long, epochDay: Long, timestamp: Long)
    /** Remove today's check-in entirely. */
    suspend fun undoToday(habitId: Long, epochDay: Long)

    fun observeArchivedHabits(): Flow<List<Habit>>

    /** Archive or restore a habit. */
    suspend fun setArchived(habit: Habit, archived: Boolean)

    /** Set the exact count for a habit on a given day. Zero removes the entry. */
    suspend fun setCount(habitId: Long, epochDay: Long, count: Int, timestamp: Long)

    /** Removes every habit and check-in. Reminders must be cancelled first. */
    suspend fun deleteAll()
}