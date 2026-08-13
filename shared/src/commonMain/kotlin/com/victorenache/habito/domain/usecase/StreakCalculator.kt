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
}