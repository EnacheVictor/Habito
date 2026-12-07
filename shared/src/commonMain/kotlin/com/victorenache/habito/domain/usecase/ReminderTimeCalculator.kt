package com.victorenache.habito.domain.usecase

import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.domain.model.HabitFrequencyType
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * Works out when a reminder should next fire. Pure logic.
 */
class ReminderTimeCalculator(
    private val streakCalculator: StreakCalculator
) {

    /**
     * The first moment strictly after [now] at [minuteOfDay] local time on a day
     * the habit is scheduled. Null when a SPECIFIC_DAYS habit has no days chosen.
     */
    fun nextOccurrence(
        habit: Habit,
        minuteOfDay: Int,
        now: Instant,
        timeZone: TimeZone
    ): Instant? {
        val time = LocalTime(hour = minuteOfDay / 60, minute = minuteOfDay % 60)
        val today = now.toLocalDateTime(timeZone).date

        // Eight days covers "later today" plus a full week of weekdays.
        for (offset in 0..7) {
            val date = today.plus(DatePeriod(days = offset))
            if (!isScheduledOn(habit, date.toEpochDays())) continue
            val candidate = LocalDateTime(date, time).toInstant(timeZone)
            if (candidate > now) return candidate
        }
        return null
    }

    /** The next [minuteOfDay] local time strictly after [now], ignoring habit schedules. */
    fun nextDaily(minuteOfDay: Int, now: Instant, timeZone: TimeZone): Instant {
        val time = LocalTime(hour = minuteOfDay / 60, minute = minuteOfDay % 60)
        val today = now.toLocalDateTime(timeZone).date
        val todayAt = LocalDateTime(today, time).toInstant(timeZone)
        if (todayAt > now) return todayAt
        return LocalDateTime(today.plus(DatePeriod(days = 1)), time).toInstant(timeZone)
    }

    private fun isScheduledOn(habit: Habit, epochDay: Long): Boolean =
        habit.frequencyType != HabitFrequencyType.SPECIFIC_DAYS ||
            streakCalculator.weekdayOf(epochDay) in habit.targetDays
}
