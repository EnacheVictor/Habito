package com.victorenache.habito.domain.usecase

import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.domain.model.HabitEntry
import com.victorenache.habito.domain.model.HabitFrequencyType
import com.victorenache.habito.domain.model.StreakUnit

/** Text for a reminder notification. */
data class ReminderContent(val title: String, val body: String)

/**
 * Decides at fire time whether a reminder is still worth showing, and what it says.
 * Pure logic: the caller re-reads the habit and its entries first.
 */
class ReminderContentBuilder(
    private val streakCalculator: StreakCalculator
) {

    /**
     * Null when the reminder should be skipped: the habit is gone, archived or has
     * reminders off, isn't scheduled today, or today's (or this week's) goal is met.
     */
    fun build(
        habit: Habit?,
        entries: List<HabitEntry>,
        today: Long,
        weekStartsOn: Int = 1
    ): ReminderContent? {
        if (habit == null || habit.isArchived || !habit.reminderEnabled) return null

        if (habit.frequencyType == HabitFrequencyType.SPECIFIC_DAYS &&
            streakCalculator.weekdayOf(today) !in habit.targetDays
        ) return null

        val stats = streakCalculator.calculate(habit, entries, today, weekStartsOn)
        if (stats.isCompletedToday) return null
        if (habit.frequencyType == HabitFrequencyType.TIMES_PER_WEEK &&
            stats.currentProgress >= stats.targetProgress
        ) return null

        val body = when (habit.frequencyType) {
            HabitFrequencyType.TIMES_PER_WEEK ->
                "${stats.currentProgress} of ${stats.targetProgress} this week"
            HabitFrequencyType.TIMES_PER_DAY ->
                if (stats.currentProgress == 0) TIME_FOR_TODAY
                else "${stats.currentProgress} of ${stats.targetProgress} done today"
            else -> TIME_FOR_TODAY
        }
        return ReminderContent(title(habit, stats.currentStreak, stats.streakUnit), body)
    }

    /** Text after a check-in from the notification's "Done" action. */
    fun buildDone(
        habit: Habit,
        entries: List<HabitEntry>,
        today: Long,
        weekStartsOn: Int = 1
    ): ReminderContent {
        val stats = streakCalculator.calculate(habit, entries, today, weekStartsOn)
        val body = when (habit.frequencyType) {
            HabitFrequencyType.TIMES_PER_WEEK ->
                "${stats.currentProgress} of ${stats.targetProgress} this week"
            HabitFrequencyType.TIMES_PER_DAY ->
                if (stats.isCompletedToday) DONE_FOR_TODAY
                else "${stats.currentProgress} of ${stats.targetProgress} done today"
            else -> DONE_FOR_TODAY
        }
        return ReminderContent(title(habit, stats.currentStreak, stats.streakUnit), body)
    }

    /** "Read · 12-day streak", or just the name with no streak. */
    private fun title(habit: Habit, streak: Int, unit: StreakUnit): String {
        if (streak <= 0) return habit.name
        val unitLabel = if (unit == StreakUnit.WEEK) "week" else "day"
        return "${habit.name} · $streak-$unitLabel streak"
    }

    private companion object {
        const val TIME_FOR_TODAY = "Time for today's session"
        const val DONE_FOR_TODAY = "Done for today"
    }
}
