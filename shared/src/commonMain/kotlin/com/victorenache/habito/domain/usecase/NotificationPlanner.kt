package com.victorenache.habito.domain.usecase

import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.domain.model.HabitEntry
import com.victorenache.habito.domain.model.HabitFrequencyType
import com.victorenache.habito.domain.model.HabitRisk
import com.victorenache.habito.domain.model.RiskLevel

/**
 * Minutes of the day during which nothing is sent. Wraps past midnight when
 * [startMinute] > [endMinute] (e.g. 22:30 to 07:30). Equal values mean no quiet hours.
 */
data class QuietHours(val startMinute: Int, val endMinute: Int) {

    fun contains(minuteOfDay: Int): Boolean = when {
        startMinute == endMinute -> false
        startMinute < endMinute -> minuteOfDay in startMinute until endMinute
        else -> minuteOfDay >= startMinute || minuteOfDay < endMinute
    }

    companion object {
        // Matches the AppSettings defaults.
        val Default = QuietHours(startMinute = 22 * 60 + 30, endMinute = 7 * 60 + 30)
    }
}

/** Notification types, most important first: declaration order is the priority. */
enum class NotificationKind {
    CRITICAL_RISK,
    NEAR_BEST,
    AT_RISK,
    COMEBACK,
    WEEKLY_RECAP
}

/** One message that could be sent now. Several are merged into one notification. */
data class NotificationCandidate(
    val kind: NotificationKind,
    /** Null for the weekly recap. */
    val habit: Habit?,
    /** Title and body when this message is sent on its own. */
    val title: String,
    val body: String,
    /** COMEBACK only: the missed day that ended the streak, so it is never sent twice. */
    val missedDay: Long? = null
)

/** One notification, ready for the platform to show. */
data class PlannedNotification(
    val title: String,
    val body: String,
    /** Habits covered, most important first. */
    val habitIds: List<Long>,
    /** The messages this notification carries, most important first. */
    val covers: List<NotificationCandidate> = emptyList()
) {
    /** Only the weekly recap: posted silently, it's a summary, not a warning. */
    val isRecapOnly: Boolean get() = covers.isNotEmpty() && covers.all { it.kind == NotificationKind.WEEKLY_RECAP }
}

/**
 * Decides which messages are due and merges them into at most one notification.
 * Pure logic: scheduling and delivery belong to the platform layer.
 *
 * Copy rules: short, specific, never guilt-tripping.
 */
class NotificationPlanner(
    private val streakCalculator: StreakCalculator = StreakCalculator()
) {

    /** At-risk only, kept for the evening check's original call shape. */
    fun plan(
        risks: List<HabitRisk>,
        minutesIntoDay: Int,
        sentToday: Int,
        quietHours: QuietHours = QuietHours.Default,
        maxPerDay: Int = DEFAULT_MAX_PER_DAY
    ): PlannedNotification? = planMessages(
        candidates = risks.mapNotNull(::riskCandidate),
        minutesIntoDay = minutesIntoDay,
        sentToday = sentToday,
        quietHours = quietHours,
        maxPerDay = maxPerDay
    )

    /**
     * Merges [candidates] into one notification. Returns null when there is
     * nothing to send, during [quietHours], or once [sentToday] reaches [maxPerDay].
     *
     * Priority: CRITICAL at-risk > near personal best > at-risk > comeback > weekly recap.
     * The top message leads; the others are listed by type underneath. The
     * weekly recap is only sent on its own, so it is dropped when anything else is due.
     */
    fun planMessages(
        candidates: List<NotificationCandidate>,
        minutesIntoDay: Int,
        sentToday: Int,
        quietHours: QuietHours = QuietHours.Default,
        maxPerDay: Int = DEFAULT_MAX_PER_DAY
    ): PlannedNotification? {
        if (sentToday >= maxPerDay) return null
        if (quietHours.contains(minutesIntoDay)) return null

        // Stable sort by priority, then one message per habit (its most important).
        val sorted = candidates
            .sortedBy { it.kind.ordinal }
            .distinctBy { it.habit?.id }

        val habitMessages = sorted.filter { it.habit != null }
        val chosen = habitMessages.ifEmpty { sorted }
        if (chosen.isEmpty()) return null

        val top = chosen.first()
        val habitIds = chosen.mapNotNull { it.habit?.id }

        if (chosen.size == 1) {
            return PlannedNotification(top.title, top.body, habitIds, chosen)
        }

        if (chosen.all { it.kind == NotificationKind.COMEBACK }) {
            return PlannedNotification(
                title = "Fresh start today",
                body = "You missed ${joinNames(chosen)} yesterday. One session today starts a new streak.",
                habitIds = habitIds,
                covers = chosen
            )
        }

        // groupBy keeps first-seen order, which is already priority order.
        val lines = chosen.drop(1)
            .groupBy { groupLabel(it.kind) }
            .map { (label, items) -> "$label: " + items.joinToString(", ") { it.habit?.name.orEmpty() } }

        return PlannedNotification(
            title = "${top.title}: ${top.body}",
            body = lines.joinToString("\n"),
            habitIds = habitIds,
            covers = chosen
        )
    }

    /** An at-risk message, or null when the habit isn't at risk. */
    fun riskCandidate(risk: HabitRisk): NotificationCandidate? {
        val kind = when (risk.level) {
            RiskLevel.CRITICAL -> NotificationKind.CRITICAL_RISK
            RiskLevel.AT_RISK -> NotificationKind.AT_RISK
            else -> return null
        }
        return NotificationCandidate(kind, risk.habit, risk.habit.name, risk.reason)
    }

    /**
     * Not done today and the current streak is exactly one short of the best
     * (best of [NEAR_BEST_MIN_STREAK] or more). Day-based habits only: scheduled
     * and weekly habits have no comparable "best" in days.
     */
    fun nearPersonalBest(habit: Habit, entries: List<HabitEntry>, today: Long): NotificationCandidate? {
        if (habit.isArchived) return null
        if (habit.frequencyType != HabitFrequencyType.DAILY &&
            habit.frequencyType != HabitFrequencyType.TIMES_PER_DAY
        ) return null

        val todayEntry = entries.firstOrNull { it.epochDay == today }
        if (streakCalculator.isDayComplete(habit, todayEntry)) return null

        val best = streakCalculator.longestDailyStreak(habit, entries)
        if (best < NEAR_BEST_MIN_STREAK) return null
        // Today isn't done, so this is the streak up to yesterday.
        val current = streakCalculator.currentDailyStreak(habit, entries, today)
        if (current != best - 1) return null

        return NotificationCandidate(
            kind = NotificationKind.NEAR_BEST,
            habit = habit,
            title = habit.name,
            body = "One more day and you match your best streak ($best days)"
        )
    }

    /**
     * The morning after a streak of [COMEBACK_MIN_STREAK] or more ended: yesterday
     * was missed and today isn't done yet. Weekly habits are left out: their
     * streak ends with the week, not on a day.
     */
    fun comeback(habit: Habit, entries: List<HabitEntry>, today: Long): NotificationCandidate? {
        if (habit.isArchived) return null
        val yesterday = today - 1
        val byDay = entries.associateBy { it.epochDay }
        if (streakCalculator.isDayComplete(habit, byDay[today])) return null
        if (streakCalculator.isDayComplete(habit, byDay[yesterday])) return null

        var scheduledToday = true
        val streakBefore = when (habit.frequencyType) {
            HabitFrequencyType.DAILY,
            HabitFrequencyType.TIMES_PER_DAY ->
                // Yesterday is incomplete, so counting starts the day before.
                streakCalculator.currentDailyStreak(habit, entries, yesterday)

            HabitFrequencyType.SPECIFIC_DAYS -> {
                if (streakCalculator.weekdayOf(yesterday) !in habit.targetDays) return null
                scheduledToday = streakCalculator.weekdayOf(today) in habit.targetDays
                streakCalculator.currentScheduledStreak(habit, entries, yesterday)
            }

            HabitFrequencyType.TIMES_PER_WEEK -> return null
        }
        if (streakBefore < COMEBACK_MIN_STREAK) return null

        val next = if (scheduledToday) "One session today" else "Your next session"
        return NotificationCandidate(
            kind = NotificationKind.COMEBACK,
            habit = habit,
            title = habit.name,
            body = "Missed yesterday. $next starts a new streak.",
            missedDay = yesterday
        )
    }

    /**
     * Check-ins against what was possible in the week containing [today].
     * Mentions earlier weeks only when this one is better. A weak week stays
     * neutral and looks ahead. Null when there is nothing to count.
     */
    fun weeklyRecap(
        habits: List<Habit>,
        entriesByHabit: Map<Long, List<HabitEntry>>,
        today: Long,
        weekStartsOn: Int = 1
    ): NotificationCandidate? {
        val active = habits.filterNot { it.isArchived }
        val weekStart = streakCalculator.startOfWeek(today, weekStartsOn)
        val thisWeek = weekScore(active, entriesByHabit, weekStart)
        if (thisWeek.possible == 0) return null

        // Up to three earlier weeks: "this month".
        val earlier = (1..3)
            .map { weekScore(active, entriesByHabit, weekStart - 7L * it) }
            .filter { it.possible > 0 }
        val lastWeek = weekScore(active, entriesByHabit, weekStart - 7)

        val count = "${thisWeek.done} of ${thisWeek.possible} check-ins"
        val body = when {
            thisWeek.done == thisWeek.possible -> "$count. A perfect week."
            thisWeek.rate < STRONG_WEEK_RATE ->
                if (thisWeek.done == 0) "A new week starts tomorrow. One check-in is a good start."
                else "$count this week. A new week starts tomorrow."
            earlier.size >= 2 && earlier.all { thisWeek.rate > it.rate } -> "$count. Best week this month."
            lastWeek.possible > 0 && thisWeek.rate > lastWeek.rate -> "$count. Up from last week."
            else -> "$count this week."
        }
        return NotificationCandidate(NotificationKind.WEEKLY_RECAP, habit = null, title = "Your week", body = body)
    }

    /** Goals met and goals possible in the week starting [weekStart], from each habit's creation day. */
    internal fun weekScore(
        habits: List<Habit>,
        entriesByHabit: Map<Long, List<HabitEntry>>,
        weekStart: Long
    ): WeekScore {
        var done = 0
        var possible = 0
        for (habit in habits) {
            val firstDay = maxOf(weekStart, habit.createdAt.floorDiv(MILLIS_PER_DAY))
            val days = firstDay..(weekStart + 6)
            if (days.isEmpty()) continue

            val byDay = entriesByHabit[habit.id].orEmpty().associateBy { it.epochDay }
            when (habit.frequencyType) {
                HabitFrequencyType.DAILY,
                HabitFrequencyType.TIMES_PER_DAY -> {
                    possible += days.count()
                    done += days.count { streakCalculator.isDayComplete(habit, byDay[it]) }
                }

                HabitFrequencyType.SPECIFIC_DAYS -> {
                    val scheduled = days.filter { streakCalculator.weekdayOf(it) in habit.targetDays }
                    possible += scheduled.size
                    done += scheduled.count { streakCalculator.isDayComplete(habit, byDay[it]) }
                }

                HabitFrequencyType.TIMES_PER_WEEK -> {
                    val sessions = (weekStart..weekStart + 6).sumOf { byDay[it]?.count ?: 0 }
                    possible += habit.targetCount
                    done += minOf(sessions, habit.targetCount)
                }
            }
        }
        return WeekScore(done, possible)
    }

    internal data class WeekScore(val done: Int, val possible: Int) {
        val rate: Float get() = if (possible == 0) 0f else done.toFloat() / possible
    }

    private fun groupLabel(kind: NotificationKind): String = when (kind) {
        NotificationKind.CRITICAL_RISK, NotificationKind.AT_RISK -> "Also at risk"
        NotificationKind.NEAR_BEST -> "Close to a best streak"
        NotificationKind.COMEBACK -> "Fresh start today"
        NotificationKind.WEEKLY_RECAP -> "Your week"
    }

    /** "Read", "Read and Walk", "Read, Walk and Gym". */
    private fun joinNames(candidates: List<NotificationCandidate>): String {
        val names = candidates.mapNotNull { it.habit?.name }
        return if (names.size <= 1) names.joinToString()
        else names.dropLast(1).joinToString(", ") + " and " + names.last()
    }

    companion object {
        const val DEFAULT_MAX_PER_DAY = 3
        const val NEAR_BEST_MIN_STREAK = 7
        const val COMEBACK_MIN_STREAK = 3
        /** Below this share of possible check-ins, the recap stays neutral. */
        const val STRONG_WEEK_RATE = 0.5f
        private const val MILLIS_PER_DAY = 86_400_000L
    }
}
