package com.victorenache.habito.domain.usecase

import com.victorenache.habito.domain.model.AppSettings
import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.domain.model.HabitEntry
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** The moments of the day when the app may send a smart notification. */
enum class CheckSlot {
    /** Comebacks, around 09:00. */
    MORNING,
    /** The weekly recap, 19:00 on the last day of the week. */
    RECAP,
    /** At-risk and near-personal-best, at the user's check time. */
    EVENING
}

/** One alarm: slots that fall on the same minute share it, so they become one notification. */
data class NotificationCheck(val minuteOfDay: Int, val slots: Set<CheckSlot>)

data class ScheduledCheck(val at: Instant, val slots: Set<CheckSlot>)

/**
 * When the checks run and what each one sends. Evaluates every active habit and
 * decides on at most one notification. Pure logic; the platform gathers inputs and posts it.
 */
class NotificationCheckUseCase(
    private val riskEvaluator: RiskEvaluator,
    private val planner: NotificationPlanner,
    private val streakCalculator: StreakCalculator = StreakCalculator()
) {

    /**
     * [comebacksNotified] maps a habit id to the missed day of the last comeback
     * sent for it, so the same broken streak is never mentioned twice.
     */
    fun plan(
        slots: Set<CheckSlot>,
        habits: List<Habit>,
        entriesByHabit: Map<Long, List<HabitEntry>>,
        settings: AppSettings,
        today: Long,
        minutesIntoDay: Int,
        sentToday: Int,
        comebacksNotified: Map<Long, Long> = emptyMap()
    ): PlannedNotification? {
        val active = habits.filterNot { it.isArchived }
        fun entriesOf(habit: Habit) = entriesByHabit[habit.id].orEmpty()

        val candidates = buildList {
            if (CheckSlot.EVENING in slots) {
                val nearBest = if (settings.nearBestEnabled) {
                    active.mapNotNull { planner.nearPersonalBest(it, entriesOf(it), today) }
                } else {
                    emptyList()
                }
                addAll(nearBest)

                if (settings.atRiskAlertsEnabled) {
                    // Near personal best replaces the at-risk message for that habit.
                    val nearBestIds = nearBest.mapNotNull { it.habit?.id }.toSet()
                    active.filterNot { it.id in nearBestIds }.forEach { habit ->
                        val risk = riskEvaluator.evaluate(
                            habit = habit,
                            entries = entriesOf(habit),
                            today = today,
                            minutesIntoDay = minutesIntoDay,
                            weekStartsOn = settings.weekStartsOn
                        )
                        planner.riskCandidate(risk)?.let { add(it) }
                    }
                }
            }

            if (CheckSlot.MORNING in slots && settings.comebackEnabled) {
                val comebacks = active.mapNotNull { habit ->
                    planner.comeback(habit, entriesOf(habit), today)
                        ?.takeIf { comebacksNotified[habit.id] != it.missedDay }
                }
                addAll(comebacks)
            }

            if (CheckSlot.RECAP in slots && settings.weeklyRecapEnabled) {
                planner.weeklyRecap(active, entriesByHabit, today, settings.weekStartsOn)?.let { add(it) }
            }
        }

        return planner.planMessages(
            candidates = candidates,
            minutesIntoDay = minutesIntoDay,
            sentToday = sentToday,
            quietHours = QuietHours(settings.quietHoursStart, settings.quietHoursEnd),
            maxPerDay = settings.maxNotificationsPerDay
        )
    }

    /** The checks due on [epochDay], earliest first. Slots at the same minute are merged. */
    fun checksOn(epochDay: Long, settings: AppSettings): List<NotificationCheck> {
        val slotsByMinute = buildMap<Int, MutableSet<CheckSlot>> {
            fun add(minute: Int, slot: CheckSlot) = getOrPut(minute) { mutableSetOf() }.add(slot)

            if (settings.comebackEnabled) add(morningMinute(settings), CheckSlot.MORNING)
            if (settings.weeklyRecapEnabled &&
                streakCalculator.weekdayOf(epochDay) == lastDayOfWeek(settings.weekStartsOn)
            ) add(RECAP_MINUTE, CheckSlot.RECAP)
            if (settings.eveningCheckEnabled) add(settings.atRiskCheckMinutes, CheckSlot.EVENING)
        }
        return slotsByMinute.entries
            .sortedBy { it.key }
            .map { (minute, slots) -> NotificationCheck(minute, slots) }
    }

    /** The first check strictly after [after], or null when every type is off. */
    fun nextCheck(settings: AppSettings, after: Instant, timeZone: TimeZone): ScheduledCheck? {
        val today = after.toLocalDateTime(timeZone).date
        // Eight days reaches the next recap even when it's the only type on.
        for (offset in 0..7) {
            val date = today.plus(DatePeriod(days = offset))
            for (check in checksOn(date.toEpochDays(), settings)) {
                val at = date.atMinute(check.minuteOfDay).toInstant(timeZone)
                if (at > after) return ScheduledCheck(at, check.slots)
            }
        }
        return null
    }

    /** 09:00, or the end of quiet hours when they cover 09:00. */
    fun morningMinute(settings: AppSettings): Int {
        val quiet = QuietHours(settings.quietHoursStart, settings.quietHoursEnd)
        return if (quiet.contains(MORNING_MINUTE)) settings.quietHoursEnd else MORNING_MINUTE
    }

    /** ISO weekday before [weekStartsOn]: Sunday for a Monday start. */
    fun lastDayOfWeek(weekStartsOn: Int): Int = (weekStartsOn + 5) % 7 + 1

    private fun LocalDate.atMinute(minuteOfDay: Int) =
        LocalDateTime(this, LocalTime(hour = minuteOfDay / 60, minute = minuteOfDay % 60))

    companion object {
        const val MORNING_MINUTE = 9 * 60
        const val RECAP_MINUTE = 19 * 60
    }
}
