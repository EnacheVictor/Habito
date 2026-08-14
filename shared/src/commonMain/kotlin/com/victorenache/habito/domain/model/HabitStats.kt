package com.victorenache.habito.domain.model

/**
 * Everything the UI needs to know about a habit's progress.
 */
data class HabitStats(
    val currentStreak: Int,
    val longestStreak: Int,
    val isCompletedToday: Boolean,
    // Progress toward the current target, e.g. 3 of 4 this week.
    val currentProgress: Int,
    val targetProgress: Int,
    // Share of expected completions actually done, 0.0 to 1.0.
    val completionRate: Float,
    val streakUnit: StreakUnit = StreakUnit.DAY
)

enum class StreakUnit { DAY, WEEK }