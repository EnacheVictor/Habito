package com.victorenache.habito.domain.usecase

import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.domain.model.HabitEntry
import com.victorenache.habito.domain.model.HabitFrequencyType

/**
 * Pure business logic for streaks and progress.
 * No database, no UI — easy to unit test.
 */
class StreakCalculator {

    /**
     * Whether the habit's goal for a single day is met.
     * For weekly habits this only reports "was it done at all that day".
     */
    fun isDayComplete(habit: Habit, entry: HabitEntry?): Boolean {
        if (entry == null) return false
        return when (habit.frequencyType) {
            HabitFrequencyType.DAILY -> entry.count >= 1
            HabitFrequencyType.TIMES_PER_DAY -> entry.count >= habit.targetCount
            HabitFrequencyType.TIMES_PER_WEEK -> entry.count >= 1
            HabitFrequencyType.SPECIFIC_DAYS -> entry.count >= 1
        }
    }

    /**
     * Number of consecutive complete days, counting back from [today].
     *
     * If today isn't complete yet, the streak isn't broken — counting starts
     * from yesterday, since the user still has time today.
     */
    fun currentDailyStreak(
        habit: Habit,
        entries: List<HabitEntry>,
        today: Long
    ): Int {
        val byDay = entries.associateBy { it.epochDay }

        // Decide where to start counting.
        val startDay = if (isDayComplete(habit, byDay[today])) today else today - 1

        var streak = 0
        var day = startDay
        while (isDayComplete(habit, byDay[day])) {
            streak++
            day--
        }
        return streak
    }
}