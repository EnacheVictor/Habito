package com.victorenache.habito.domain.model

/**
 * A habit, as the rest of the app understands it (no database concerns).
 */

data class Habit(
    val id: Long,
    val name: String,
    val colorHex: String,
    val frequencyType: HabitFrequencyType,
    val targetCount: Int,
    val createdAt: Long
)