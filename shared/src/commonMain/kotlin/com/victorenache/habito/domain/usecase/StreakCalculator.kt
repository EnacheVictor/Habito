package com.victorenache.habito.domain.usecase

import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.domain.model.HabitEntry
import com.victorenache.habito.domain.model.HabitFrequencyType
import com.victorenache.habito.domain.model.HabitStats
import com.victorenache.habito.domain.model.StreakUnit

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

    /**
     * The epoch day on which the week containing [epochDay] starts.
     *
     * [weekStartsOn] uses ISO weekday numbers: 1 = Monday ... 7 = Sunday.
     * Epoch day 0 (1970-01-01) was a Thursday, which anchors the arithmetic.
     */

    fun startOfWeek(epochDay: Long, weekStartsOn: Int = 1): Long {
        val weekday = weekdayOf(epochDay)
        val daysSinceStart = (weekday - weekStartsOn + 7) % 7
        return epochDay - daysSinceStart
    }

    /**
     * Number of consecutive weeks where the weekly target was met,
     * counting back from the week containing [today].
     *
     * The current week doesn't break the streak while it's still in progress.
     */
    fun currentWeeklyStreak(
        habit: Habit,
        entries: List<HabitEntry>,
        today: Long,
        weekStartsOn: Int = 1
    ): Int {
        // Total completions per week.
        val countByWeek = entries
            .groupBy { startOfWeek(it.epochDay, weekStartsOn) }
            .mapValues { (_, weekEntries) -> weekEntries.sumOf { it.count } }

        val thisWeek = startOfWeek(today, weekStartsOn)
        val isThisWeekMet = (countByWeek[thisWeek] ?: 0) >= habit.targetCount

        // The current week is still in progress, so only count it if already met.
        val startWeek = if (isThisWeekMet) thisWeek else thisWeek - 7

        var streak = 0
        var week = startWeek
        while ((countByWeek[week] ?: 0) >= habit.targetCount) {
            streak++
            week -= 7
        }
        return streak
    }

    /** ISO weekday for an epoch day: 1 = Monday ... 7 = Sunday. */
    fun weekdayOf(epochDay: Long): Int =
        ((epochDay + 3).mod(7L) + 1).toInt()

    /**
     * Number of consecutive scheduled days completed, counting back from [today].
     * Days that aren't scheduled are skipped, not treated as misses.
     */
    fun currentScheduledStreak(
        habit: Habit,
        entries: List<HabitEntry>,
        today: Long
    ): Int {
        if (habit.targetDays.isEmpty()) return 0

        val byDay = entries.associateBy { it.epochDay }

        // Today is still in progress: if it's scheduled but not done, start yesterday.
        val todayIsScheduled = weekdayOf(today) in habit.targetDays
        val startDay = if (todayIsScheduled && !isDayComplete(habit, byDay[today])) {
            today - 1
        } else {
            today
        }

        var streak = 0
        var day = startDay
        // Stop after a full week without a scheduled day, as a safety bound.
        var skipped = 0

        while (skipped < 7) {
            if (weekdayOf(day) in habit.targetDays) {
                if (!isDayComplete(habit, byDay[day])) break
                streak++
                skipped = 0
            } else {
                skipped++
            }
            day--
        }
        return streak
    }

    /**
     * The longest run of complete days in the habit's history.
     * Only meaningful for day-based habits (DAILY, TIMES_PER_DAY).
     */
    fun longestDailyStreak(habit: Habit, entries: List<HabitEntry>): Int {
        if (entries.isEmpty()) return 0

        val byDay = entries.associateBy { it.epochDay }
        val firstDay = entries.minOf { it.epochDay }
        val lastDay = entries.maxOf { it.epochDay }

        var longest = 0
        var current = 0

        for (day in firstDay..lastDay) {
            if (isDayComplete(habit, byDay[day])) {
                current++
                if (current > longest) longest = current
            } else {
                current = 0
            }
        }
        return longest
    }

    /** The longest run of weeks that met the weekly target. */
    fun longestWeeklyStreak(
        habit: Habit,
        entries: List<HabitEntry>,
        weekStartsOn: Int = 1
    ): Int {
        if (entries.isEmpty()) return 0

        val countByWeek = entries
            .groupBy { startOfWeek(it.epochDay, weekStartsOn) }
            .mapValues { (_, weekEntries) -> weekEntries.sumOf { it.count } }

        val firstWeek = countByWeek.keys.min()
        val lastWeek = countByWeek.keys.max()

        var longest = 0
        var current = 0
        var week = firstWeek
        while (week <= lastWeek) {
            if ((countByWeek[week] ?: 0) >= habit.targetCount) {
                current++
                if (current > longest) longest = current
            } else {
                current = 0
            }
            week += 7
        }
        return longest
    }

    /**
     * Everything the UI needs about a habit's progress, in one pass.
     * Picks the right streak algorithm for the habit's frequency type.
     */
    fun calculate(
        habit: Habit,
        entries: List<HabitEntry>,
        today: Long,
        weekStartsOn: Int = 1
    ): HabitStats {
        val byDay = entries.associateBy { it.epochDay }
        val todayEntry = byDay[today]

        val currentStreak = when (habit.frequencyType) {
            HabitFrequencyType.DAILY,
            HabitFrequencyType.TIMES_PER_DAY ->
                currentDailyStreak(habit, entries, today)

            HabitFrequencyType.TIMES_PER_WEEK ->
                currentWeeklyStreak(habit, entries, today, weekStartsOn)

            HabitFrequencyType.SPECIFIC_DAYS ->
                currentScheduledStreak(habit, entries, today)
        }

        val (progress, target) = when (habit.frequencyType) {
            HabitFrequencyType.TIMES_PER_WEEK -> {
                val weekStart = startOfWeek(today, weekStartsOn)
                val doneThisWeek = entries
                    .filter { startOfWeek(it.epochDay, weekStartsOn) == weekStart }
                    .sumOf { it.count }
                doneThisWeek to habit.targetCount
            }

            HabitFrequencyType.TIMES_PER_DAY ->
                (todayEntry?.count ?: 0) to habit.targetCount

            else ->
                (if (todayEntry != null) 1 else 0) to 1
        }

        return HabitStats(
            currentStreak = currentStreak,
            longestStreak = when (habit.frequencyType) {
                HabitFrequencyType.TIMES_PER_WEEK ->
                    longestWeeklyStreak(habit, entries, weekStartsOn)
                else ->
                    longestDailyStreak(habit, entries)
            },            isCompletedToday = isDayComplete(habit, todayEntry),
            currentProgress = progress,
            targetProgress = target,
            completionRate = completionRate(habit, entries, today),
            streakUnit = if (habit.frequencyType == HabitFrequencyType.TIMES_PER_WEEK) {
                StreakUnit.WEEK
            } else {
                StreakUnit.DAY
            }
        )
    }

    /**
     * Share of days completed since the habit was created, 0.0 to 1.0.
     */
    fun completionRate(habit: Habit, entries: List<HabitEntry>, today: Long): Float {
        if (entries.isEmpty()) return 0f

        val byDay = entries.associateBy { it.epochDay }
        val firstDay = entries.minOf { it.epochDay }
        val totalDays = (today - firstDay + 1).toInt()
        if (totalDays <= 0) return 0f

        val completedDays = (firstDay..today).count { isDayComplete(habit, byDay[it]) }
        return completedDays.toFloat() / totalDays
    }
}