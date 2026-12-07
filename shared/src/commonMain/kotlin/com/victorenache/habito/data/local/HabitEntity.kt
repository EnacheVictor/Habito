package com.victorenache.habito.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.victorenache.habito.domain.model.HabitFrequencyType

/**
 * A habit the user wants to track. One row in the "habits" table.
 */
@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val name: String,

    // Icon key from HabitIconKeys, e.g. "book". Older rows may hold an emoji; the mapper converts it.
    val icon: String,

    val colorHex: String,

    val frequencyType: HabitFrequencyType,

    // TIMES_PER_WEEK: times per week. TIMES_PER_DAY: times per day.
    // DAILY and SPECIFIC_DAYS: always 1.
    val targetCount: Int,

    // Only for SPECIFIC_DAYS: weekdays 1 (Mon) to 7 (Sun). Empty otherwise.
    val targetDays: List<Int> = emptyList(),

    val reminderEnabled: Boolean = false,

    // Reminder times as minutes from midnight, e.g. 21:00 -> 1260.
    val reminderTimes: List<Int> = emptyList(),

    val streakProtectionEnabled: Boolean = false,

    // Archived habits stay in the database but are hidden from the main list.
    val isArchived: Boolean = false,

    // When the habit was created (epoch milliseconds).
    val createdAt: Long
)