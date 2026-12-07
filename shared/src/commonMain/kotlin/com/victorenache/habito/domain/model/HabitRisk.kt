package com.victorenache.habito.domain.model

/** How close a habit is to missing its goal for the current period. */
enum class RiskLevel {
    /** Not scheduled, or still plenty of time. */
    NONE,
    /** Getting late, but still recoverable. */
    AT_RISK,
    /** About to be missed, or can no longer be met. */
    CRITICAL,
    /** The goal for the current period is already met. */
    COMPLETED
}

/** A habit's risk right now, with a short user-facing [reason]. */
data class HabitRisk(
    val habit: Habit,
    val level: RiskLevel,
    val reason: String
)
