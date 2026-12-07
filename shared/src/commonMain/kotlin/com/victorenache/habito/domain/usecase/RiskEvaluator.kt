package com.victorenache.habito.domain.usecase

import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.domain.model.HabitEntry
import com.victorenache.habito.domain.model.HabitFrequencyType
import com.victorenache.habito.domain.model.HabitRisk
import com.victorenache.habito.domain.model.RiskLevel

/**
 * Decides how close a habit is to missing its goal right now.
 * Pure logic: the caller supplies the day and the time of day.
 */
class RiskEvaluator(
    private val streakCalculator: StreakCalculator
) {

    /**
     * [today] is an epoch day, [minutesIntoDay] is 0..1439 in local time and
     * [weekStartsOn] is an ISO weekday (1 = Monday).
     */
    fun evaluate(
        habit: Habit,
        entries: List<HabitEntry>,
        today: Long,
        minutesIntoDay: Int,
        weekStartsOn: Int = 1
    ): HabitRisk = when (habit.frequencyType) {
        HabitFrequencyType.TIMES_PER_WEEK -> evaluateWeekly(habit, entries, today, weekStartsOn)
        else -> evaluateDaily(habit, entries, today, minutesIntoDay)
    }

    /** DAILY, TIMES_PER_DAY and SPECIFIC_DAYS: risk rises through the evening. */
    private fun evaluateDaily(
        habit: Habit,
        entries: List<HabitEntry>,
        today: Long,
        minutesIntoDay: Int
    ): HabitRisk {
        if (habit.frequencyType == HabitFrequencyType.SPECIFIC_DAYS &&
            streakCalculator.weekdayOf(today) !in habit.targetDays
        ) {
            return HabitRisk(habit, RiskLevel.NONE, "Not scheduled today")
        }

        val todayEntry = entries.firstOrNull { it.epochDay == today }
        if (streakCalculator.isDayComplete(habit, todayEntry)) {
            return HabitRisk(habit, RiskLevel.COMPLETED, "Done for today")
        }

        val level = when {
            minutesIntoDay >= CRITICAL_FROM -> RiskLevel.CRITICAL
            minutesIntoDay >= AT_RISK_FROM -> RiskLevel.AT_RISK
            else -> RiskLevel.NONE
        }

        // Today isn't done, so this is the streak up to yesterday: what's at stake.
        val streak = when (habit.frequencyType) {
            HabitFrequencyType.SPECIFIC_DAYS ->
                streakCalculator.currentScheduledStreak(habit, entries, today)
            else -> streakCalculator.currentDailyStreak(habit, entries, today)
        }

        val reason = when {
            streak > 0 && level == RiskLevel.CRITICAL -> "Your $streak-day streak ends tonight"
            streak > 0 -> "Keep your $streak-day streak going today"
            habit.frequencyType == HabitFrequencyType.TIMES_PER_DAY -> {
                val left = habit.targetCount - (todayEntry?.count ?: 0)
                "$left more to go today"
            }
            else -> "Not done yet today"
        }
        return HabitRisk(habit, level, reason)
    }

    /**
     * TIMES_PER_WEEK: compares check-ins still needed with days still available.
     * At most one check-in counts per day, so a day already checked in is used up.
     */
    private fun evaluateWeekly(
        habit: Habit,
        entries: List<HabitEntry>,
        today: Long,
        weekStartsOn: Int
    ): HabitRisk {
        val weekStart = streakCalculator.startOfWeek(today, weekStartsOn)
        val weekEnd = weekStart + 6
        val doneThisWeek = entries.filter { it.epochDay in weekStart..today }.sumOf { it.count }

        if (doneThisWeek >= habit.targetCount) {
            return HabitRisk(habit, RiskLevel.COMPLETED, "Weekly goal reached")
        }

        val checkedInToday = entries.any { it.epochDay == today && it.count > 0 }
        val daysLeft = (weekEnd - today + 1).toInt() - if (checkedInToday) 1 else 0
        val needed = habit.targetCount - doneThisWeek

        val level = when {
            needed > daysLeft -> RiskLevel.CRITICAL
            needed == daysLeft -> RiskLevel.AT_RISK
            else -> RiskLevel.NONE
        }

        val streak = streakCalculator.currentWeeklyStreak(habit, entries, today, weekStartsOn)
        val sessions = "${plural(needed, "more session")} needed, ${plural(daysLeft, "day")} left"
        val reason = when {
            streak > 0 && level == RiskLevel.CRITICAL -> "Your $streak-week streak ends this week"
            streak > 0 && level == RiskLevel.AT_RISK -> "$sessions to keep your $streak-week streak"
            else -> sessions
        }
        return HabitRisk(habit, level, reason)
    }

    private fun plural(count: Int, noun: String) =
        if (count == 1) "$count $noun" else "$count ${noun}s"

    private companion object {
        const val AT_RISK_FROM = 18 * 60
        const val CRITICAL_FROM = 21 * 60
    }
}
