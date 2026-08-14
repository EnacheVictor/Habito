package com.victorenache.habito.data.repository

import com.victorenache.habito.data.local.HabitDao
import com.victorenache.habito.data.local.HabitEntity
import com.victorenache.habito.data.local.HabitEntryDao
import com.victorenache.habito.data.local.HabitEntryEntity
import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.domain.model.HabitEntry
import com.victorenache.habito.domain.repository.HabitRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Room-backed implementation of [HabitRepository].
 * Translates between Room entities and clean domain models.
 */
class HabitRepositoryImpl(
    private val habitDao: HabitDao,
    private val entryDao: HabitEntryDao
) : HabitRepository {

    // --- Habits ---

    override fun observeHabits(): Flow<List<Habit>> =
        habitDao.observeAll().map { entities ->
            entities.map { it.toDomain() }
        }

    override fun observeHabit(habitId: Long): Flow<Habit?> =
        habitDao.observeById(habitId).map { it?.toDomain() }

    override suspend fun createHabit(habit: Habit): Long =
        habitDao.insertHabit(habit.toEntity())

    override suspend fun updateHabit(habit: Habit) =
        habitDao.updateHabit(habit.toEntity())

    override suspend fun deleteHabit(habit: Habit) =
        habitDao.deleteHabit(habit.toEntity())

    // --- Entries ---

    override fun observeEntries(habitId: Long): Flow<List<HabitEntry>> =
        entryDao.observeForHabitEntry(habitId).map { entities ->
            entities.map { it.toDomain() }
        }

    override suspend fun checkInToday(habitId: Long, epochDay: Long, timestamp: Long) {
        val existing = entryDao.getForDayEntry(habitId, epochDay)
        if (existing == null) {
            entryDao.upsertEntry(
                HabitEntryEntity(
                    habitId = habitId,
                    epochDay = epochDay,
                    count = 1,
                    timestamp = timestamp
                )
            )
        } else {
            entryDao.upsertEntry(existing.copy(count = existing.count + 1))
        }
    }

    override suspend fun undoToday(habitId: Long, epochDay: Long) {
        val existing = entryDao.getForDayEntry(habitId, epochDay)
        if (existing != null) {
            entryDao.deleteEntry(existing)
        }
    }

    override fun observeArchivedHabits(): Flow<List<Habit>> =
        habitDao.observeArchived().map { entities ->
            entities.map { it.toDomain() }
        }

    override suspend fun setArchived(habit: Habit, archived: Boolean) =
        habitDao.updateHabit(habit.copy(isArchived = archived).toEntity())

    override suspend fun setCount(
        habitId: Long,
        epochDay: Long,
        count: Int,
        timestamp: Long
    ) {
        val existing = entryDao.getForDayEntry(habitId, epochDay)
        when {
            count <= 0 && existing != null -> entryDao.deleteEntry(existing)
            count <= 0 -> Unit
            existing == null -> entryDao.upsertEntry(
                HabitEntryEntity(
                    habitId = habitId,
                    epochDay = epochDay,
                    count = count,
                    timestamp = timestamp
                )
            )
            else -> entryDao.upsertEntry(existing.copy(count = count))
        }
    }
}

// --- Mapping helpers (entity <-> domain) ---

private fun HabitEntity.toDomain(): Habit = Habit(
    id = id,
    name = name,
    icon = icon,
    colorHex = colorHex,
    frequencyType = frequencyType,
    targetCount = targetCount,
    targetDays = targetDays,
    reminderEnabled = reminderEnabled,
    reminderTimes = reminderTimes,
    streakProtectionEnabled = streakProtectionEnabled,
    isArchived = isArchived,
    createdAt = createdAt
)

private fun Habit.toEntity(): HabitEntity = HabitEntity(
    id = id,
    name = name,
    icon = icon,
    colorHex = colorHex,
    frequencyType = frequencyType,
    targetCount = targetCount,
    targetDays = targetDays,
    reminderEnabled = reminderEnabled,
    reminderTimes = reminderTimes,
    streakProtectionEnabled = streakProtectionEnabled,
    isArchived = isArchived,
    createdAt = createdAt
)

private fun HabitEntryEntity.toDomain(): HabitEntry = HabitEntry(
    id = id,
    habitId = habitId,
    epochDay = epochDay,
    count = count,
    timestamp = timestamp
)