package com.victorenache.habito.domain.model

/**
 * A single day's check-in for a habit.
 */

data class HabitEntry(
    val id: Long,
    val habitId: Long,
    val epochDay: Long,
    val count: Int,
    val timestamp: Long
)