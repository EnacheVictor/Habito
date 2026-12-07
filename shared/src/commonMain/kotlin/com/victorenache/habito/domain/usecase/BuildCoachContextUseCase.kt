package com.victorenache.habito.domain.usecase

import com.victorenache.habito.domain.model.CoachContext
import com.victorenache.habito.domain.model.CoachHabitSummary
import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.domain.model.HabitEntry
import com.victorenache.habito.domain.model.HabitFrequencyType
import com.victorenache.habito.domain.repository.HabitRepository
import com.victorenache.habito.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlin.math.min

/**
 * Builds the compact [CoachContext] the coach model sees.
 *
 * [invoke] takes a one-off snapshot from the repository; [build] holds all the
 * logic and is pure, so it can be tested without coroutines or a database.
 */
class BuildCoachContextUseCase(
    private val habitRepository: HabitRepository,
    private val streakCalculator: StreakCalculator,
    private val settingsRepository: SettingsRepository
) {

    suspend operator fun invoke(today: Long): CoachContext {
        val habits = habitRepository.observeHabits().first()
        val entries = habits.associate { habit ->
            habit.id to habitRepository.observeEntries(habit.id).first()
        }
        val weekStartsOn = settingsRepository.settings.first().weekStartsOn
        return build(habits, entries, today, weekStartsOn)
    }

    /**
     * [habits] should be the active habits; archived ones are skipped anyway.
     * [entriesByHabit] maps habit id to all of that habit's entries.
     */
    fun build(
        habits: List<Habit>,
        entriesByHabit: Map<Long, List<HabitEntry>>,
        today: Long,
        weekStartsOn: Int = 1
    ): CoachContext {
        val active = habits.filterNot { it.isArchived }

        val summaries = active.map { habit ->
            summarize(habit, entriesByHabit[habit.id].orEmpty(), today, weekStartsOn)
        }

        val weakest = weakestWeekday(active, entriesByHabit, today)

        return CoachContext(
            habits = summaries,
            totalHabits = active.size,
            doneToday = summaries.count { it.isDoneToday },
            weakestWeekday = weakest?.first,
            weakestWeekdayRate = weakest?.second
        )
    }

    private fun summarize(
        habit: Habit,
        entries: List<HabitEntry>,
        today: Long,
        weekStartsOn: Int
    ): CoachHabitSummary {
        val stats = streakCalculator.calculate(habit, entries, today, weekStartsOn)
        val start = startDay(habit, entries)
        val (weekProgress, weekTarget) = weekProgress(habit, entries, today, start, weekStartsOn)

        return CoachHabitSummary(
            name = habit.name,
            frequencyDescription = describeFrequency(habit),
            currentStreak = stats.currentStreak,
            bestStreak = stats.longestStreak,
            streakUnit = stats.streakUnit,
            completionRate30d = completionRate30d(habit, entries, today, start),
            weekProgress = weekProgress,
            weekTarget = weekTarget,
            isDoneToday = stats.isCompletedToday
        )
    }

    /**
     * The first day the habit could have been done: its creation day (UTC) or
     * its earliest entry, whichever is earlier. Windows are clipped to this so
     * a new habit isn't penalised for days before it existed.
     */
    private fun startDay(habit: Habit, entries: List<HabitEntry>): Long {
        val createdDay = habit.createdAt.floorDiv(MILLIS_PER_DAY)
        val firstEntryDay = entries.minOfOrNull { it.epochDay } ?: createdDay
        return min(createdDay, firstEntryDay)
    }

    /** Whether the habit is expected to be done on [day] (day-based habits only). */
    private fun isScheduled(habit: Habit, day: Long): Boolean = when (habit.frequencyType) {
        HabitFrequencyType.DAILY,
        HabitFrequencyType.TIMES_PER_DAY -> true
        HabitFrequencyType.SPECIFIC_DAYS -> streakCalculator.weekdayOf(day) in habit.targetDays
        HabitFrequencyType.TIMES_PER_WEEK -> false
    }

    /**
     * Share of expected completions over the last 30 days, 0.0 to 1.0.
     * Today only counts once it's done, since the user still has time.
     */
    private fun completionRate30d(
        habit: Habit,
        entries: List<HabitEntry>,
        today: Long,
        start: Long
    ): Float {
        val from = maxOf(today - (RATE_WINDOW_DAYS - 1), start)
        if (from > today) return 0f
        val byDay = entries.associateBy { it.epochDay }

        if (habit.frequencyType == HabitFrequencyType.TIMES_PER_WEEK) {
            val done = entries.filter { it.epochDay in from..today }.sumOf { it.count }
            val windowDays = (today - from + 1).toFloat()
            val expected = habit.targetCount * windowDays / 7f
            if (expected <= 0f) return 0f
            return min(1f, done / expected)
        }

        val todayDone = streakCalculator.isDayComplete(habit, byDay[today])
        val days = (from until today).filter { isScheduled(habit, it) } +
            if (todayDone && isScheduled(habit, today)) listOf(today) else emptyList()
        if (days.isEmpty()) return 0f

        val done = days.count { streakCalculator.isDayComplete(habit, byDay[it]) }
        return done.toFloat() / days.size
    }

    /** Progress this week as (done, target). */
    private fun weekProgress(
        habit: Habit,
        entries: List<HabitEntry>,
        today: Long,
        start: Long,
        weekStartsOn: Int
    ): Pair<Int, Int> {
        val weekStart = streakCalculator.startOfWeek(today, weekStartsOn)

        if (habit.frequencyType == HabitFrequencyType.TIMES_PER_WEEK) {
            val done = entries.filter { it.epochDay in weekStart..today }.sumOf { it.count }
            return done to habit.targetCount
        }

        val byDay = entries.associateBy { it.epochDay }
        val days = (maxOf(weekStart, start)..today).filter { isScheduled(habit, it) }
        val done = days.count { streakCalculator.isDayComplete(habit, byDay[it]) }
        return done to days.size
    }

    /**
     * The ISO weekday with the lowest completion rate across day-based habits,
     * over the last 8 weeks. Null with under 14 days of data, or when every
     * weekday scores the same (there is no "weakest" then).
     */
    private fun weakestWeekday(
        habits: List<Habit>,
        entriesByHabit: Map<Long, List<HabitEntry>>,
        today: Long
    ): Pair<Int, Float>? {
        val firstDataDay = habits
            .flatMap { entriesByHabit[it.id].orEmpty() }
            .minOfOrNull { it.epochDay } ?: return null
        if (today - firstDataDay < MIN_DAYS_FOR_WEEKDAY) return null

        val expected = IntArray(8)
        val done = IntArray(8)

        habits.filter { it.frequencyType != HabitFrequencyType.TIMES_PER_WEEK }.forEach { habit ->
            val entries = entriesByHabit[habit.id].orEmpty()
            val byDay = entries.associateBy { it.epochDay }
            val from = maxOf(today - WEEKDAY_WINDOW_DAYS, startDay(habit, entries))
            // Today is still in progress, so it's left out.
            for (day in from until today) {
                if (!isScheduled(habit, day)) continue
                val weekday = streakCalculator.weekdayOf(day)
                expected[weekday]++
                if (streakCalculator.isDayComplete(habit, byDay[day])) done[weekday]++
            }
        }

        val rates = (1..7)
            .filter { expected[it] > 0 }
            .map { it to done[it].toFloat() / expected[it] }
        if (rates.isEmpty()) return null
        if (rates.all { it.second == rates.first().second }) return null

        return rates.minBy { it.second }
    }

    private fun describeFrequency(habit: Habit): String = when (habit.frequencyType) {
        HabitFrequencyType.DAILY -> "every day"
        HabitFrequencyType.TIMES_PER_DAY -> "${times(habit.targetCount)} a day"
        HabitFrequencyType.TIMES_PER_WEEK -> "${times(habit.targetCount)} a week"
        HabitFrequencyType.SPECIFIC_DAYS ->
            if (habit.targetDays.isEmpty()) "on selected days"
            else "on " + habit.targetDays.sorted().joinToString(", ") {
                CoachContext.weekdayName(it).take(3)
            }
    }

    private fun times(count: Int) = when (count) {
        1 -> "once"
        2 -> "twice"
        else -> "$count times"
    }

    private companion object {
        const val MILLIS_PER_DAY = 86_400_000L
        const val RATE_WINDOW_DAYS = 30L
        const val WEEKDAY_WINDOW_DAYS = 56L
        const val MIN_DAYS_FOR_WEEKDAY = 14L
    }
}
