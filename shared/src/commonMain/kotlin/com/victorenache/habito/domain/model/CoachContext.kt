package com.victorenache.habito.domain.model

import kotlin.math.roundToInt

/**
 * A compact summary of the user's habits, written for the coach model.
 * Deliberately excludes raw entries: only the numbers a coach would reason about.
 */
data class CoachContext(
    val habits: List<CoachHabitSummary>,
    val totalHabits: Int,
    val doneToday: Int,
    /** ISO weekday (1 = Monday ... 7 = Sunday), or null with under 14 days of data. */
    val weakestWeekday: Int? = null,
    /** Completion rate on [weakestWeekday], 0.0 to 1.0. */
    val weakestWeekdayRate: Float? = null
) {
    /** Renders the context as short plain text for a prompt. */
    fun toPromptText(): String = buildString {
        appendLine("Habits: $totalHabits active, $doneToday done today.")
        if (weakestWeekday != null && weakestWeekdayRate != null) {
            appendLine(
                "Weakest weekday: ${weekdayName(weakestWeekday)} " +
                    "(${percent(weakestWeekdayRate)} completion)."
            )
        }
        habits.forEach { habit ->
            append("- ${habit.name}: ${habit.frequencyDescription}; ")
            append("streak ${habit.currentStreak} ${unitLabel(habit.streakUnit, habit.currentStreak)}")
            append(" (best ${habit.bestStreak}); ")
            append("last 30 days ${percent(habit.completionRate30d)}; ")
            append("this week ${habit.weekProgress}/${habit.weekTarget}")
            appendLine(if (habit.isDoneToday) "; done today." else ".")
        }
    }.trimEnd()

    companion object {
        fun weekdayName(isoWeekday: Int): String = when (isoWeekday) {
            1 -> "Monday"
            2 -> "Tuesday"
            3 -> "Wednesday"
            4 -> "Thursday"
            5 -> "Friday"
            6 -> "Saturday"
            7 -> "Sunday"
            else -> "Unknown"
        }

        private fun percent(rate: Float) = "${(rate * 100).roundToInt()}%"

        private fun unitLabel(unit: StreakUnit, count: Int): String {
            val base = if (unit == StreakUnit.WEEK) "week" else "day"
            return if (count == 1) base else "${base}s"
        }
    }
}

/** What the coach sees about one active habit. */
data class CoachHabitSummary(
    val name: String,
    /** Human-readable frequency, e.g. "every day" or "3 times a week". */
    val frequencyDescription: String,
    val currentStreak: Int,
    val bestStreak: Int,
    val streakUnit: StreakUnit,
    /** Share of expected completions over the last 30 days, 0.0 to 1.0. */
    val completionRate30d: Float,
    /** Completions this week so far, against [weekTarget]. */
    val weekProgress: Int,
    val weekTarget: Int,
    val isDoneToday: Boolean
)
