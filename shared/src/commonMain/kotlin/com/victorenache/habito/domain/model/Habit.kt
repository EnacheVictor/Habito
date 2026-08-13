package com.victorenache.habito.domain.model

/**
 * A habit, as the rest of the app understands it (no database concerns).
 */
data class Habit(
    val id: Long,
    val name: String,
    val icon: String,
    val colorHex: String,
    val frequencyType: HabitFrequencyType,
    val targetCount: Int,
    val targetDays: List<Int> = emptyList(),
    val reminderEnabled: Boolean = false,
    val reminderTimes: List<Int> = emptyList(),
    val streakProtectionEnabled: Boolean = false,
    val isArchived: Boolean = false,
    val createdAt: Long
)