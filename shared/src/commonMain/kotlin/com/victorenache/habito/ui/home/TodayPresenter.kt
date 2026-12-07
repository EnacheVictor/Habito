package com.victorenache.habito.ui.home

import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.domain.model.HabitFrequencyType
import com.victorenache.habito.domain.model.HabitStats
import com.victorenache.habito.domain.model.StreakUnit
import com.victorenache.habito.ui.addHabitScreen.formatTimeOfDay

/** Today's sections, by each habit's earliest reminder time. */
enum class DaySection(val label: String) {
    MORNING("Morning"),
    AFTERNOON("Afternoon"),
    EVENING("Evening"),
    THROUGH_THE_DAY("Through the day")
}

data class TodaySection(val section: DaySection, val habits: List<HabitWithStats>)

/**
 * The Today screen's words and grouping, from real data. Pure logic, no Compose.
 */
object TodayPresenter {

    private const val NOON = 12 * 60
    private const val FIVE_PM = 17 * 60

    /**
     * Today's share of the goal, 0..1. Weekly habits use the week's share, so
     * a weekly habit checked in today still fills only part of its row.
     */
    fun fraction(habit: Habit, stats: HabitStats): Float = when {
        habit.frequencyType != HabitFrequencyType.TIMES_PER_WEEK && stats.isCompletedToday -> 1f
        stats.targetProgress <= 0 -> 0f
        else -> (stats.currentProgress.toFloat() / stats.targetProgress).coerceIn(0f, 1f)
    }

    /** The goal for the current period is met: the row shows the streak. */
    fun isGoalMet(habit: Habit, stats: HabitStats): Boolean =
        if (habit.frequencyType == HabitFrequencyType.TIMES_PER_WEEK) {
            stats.currentProgress >= stats.targetProgress
        } else {
            stats.isCompletedToday
        }

    /** The next check-in will complete today's (or the week's) goal. */
    fun checkInCompletes(stats: HabitStats): Boolean =
        stats.currentProgress + 1 >= stats.targetProgress

    /** Earliest reminder time, or null without reminders. */
    fun earliestReminder(habit: Habit): Int? =
        if (habit.reminderEnabled) habit.reminderTimes.minOrNull() else null

    /** Morning before 12:00, afternoon 12:00 to 17:00, evening from 17:00. */
    fun sectionOf(habit: Habit): DaySection {
        val minute = earliestReminder(habit) ?: return DaySection.THROUGH_THE_DAY
        return when {
            minute < NOON -> DaySection.MORNING
            minute < FIVE_PM -> DaySection.AFTERNOON
            else -> DaySection.EVENING
        }
    }

    /** Sections in day order, empty ones left out, unfinished habits first in each. */
    fun group(habits: List<HabitWithStats>): List<TodaySection> =
        DaySection.entries.mapNotNull { section ->
            val inSection = habits
                .filter { it.section == section }
                .sortedBy { it.stats.isCompletedToday }
            if (inSection.isEmpty()) null else TodaySection(section, inSection)
        }

    /**
     * Completed: the streak ("13 days"). Otherwise progress in words ("5 of 8
     * glasses", "1 of 4 this week", "Every day") plus the next reminder ("· 18:30").
     */
    fun subtitle(habit: Habit, stats: HabitStats, minutesIntoDay: Int): String {
        if (isGoalMet(habit, stats)) return streakLabel(stats)

        val progress = when (habit.frequencyType) {
            HabitFrequencyType.TIMES_PER_DAY -> {
                val unit = unitFor(habit.name, habit.targetCount)
                "${stats.currentProgress} of ${stats.targetProgress}" + (unit?.let { " $it" } ?: "")
            }
            HabitFrequencyType.TIMES_PER_WEEK -> "${stats.currentProgress} of ${stats.targetProgress} this week"
            HabitFrequencyType.DAILY -> "Every day"
            HabitFrequencyType.SPECIFIC_DAYS -> dayList(habit.targetDays)
        }
        // Checked in today already (a weekly habit mid-week): no reminder to point at.
        val next = if (stats.isCompletedToday) "" else
            nextReminder(habit, minutesIntoDay)?.let { " · ${formatTimeOfDay(it)}" } ?: ""
        return progress + next
    }

    /** "13 days", "1 day", "3 weeks". */
    fun streakLabel(stats: HabitStats): String {
        val unit = if (stats.streakUnit == StreakUnit.WEEK) "week" else "day"
        val count = stats.currentStreak
        return "$count ${if (count == 1) unit else unit + "s"}"
    }

    /** The next reminder still to come today, or null. */
    fun nextReminder(habit: Habit, minutesIntoDay: Int): Int? =
        if (!habit.reminderEnabled) null
        else habit.reminderTimes.filter { it > minutesIntoDay }.minOrNull()

    /**
     * One short sentence for the header: "Three left. Water is closest.",
     * "All done for today." or "Start with one habit you want to keep."
     */
    fun headline(habits: List<HabitWithStats>): String {
        if (habits.isEmpty()) return "Start with one habit you want to keep."
        val left = habits.filterNot { it.stats.isCompletedToday }
        if (left.isEmpty()) return "All done for today."

        if (left.size == 1) return "One left: ${left.single().habit.name}."

        val count = countWord(left.size)
        // maxBy keeps the first of equal values: earliest in the list wins ties.
        val closest = left.maxBy { it.fraction }
        return if (closest.fraction > 0f) {
            "$count left. ${closest.habit.name} is closest."
        } else {
            "$count left. Start with ${left.first().habit.name}."
        }
    }

    /**
     * The habit name's unit when it's obvious: "Drink 8 glasses of water" gives
     * "glasses", "Water" gives "glasses". Null when nothing fits.
     */
    fun unitFor(name: String, target: Int): String? {
        val words = name.lowercase().split(Regex("[^a-z-]+")).filter { it.isNotEmpty() }
        val unit = UNITS.firstOrNull { (singular, plural) -> singular in words || plural in words }
            ?: if ("water" in words) UNITS.first { it.first == "glass" } else null
        return unit?.let { (singular, plural) -> if (target == 1) singular else plural }
    }

    private val UNITS = listOf(
        "glass" to "glasses",
        "cup" to "cups",
        "bottle" to "bottles",
        "page" to "pages",
        "chapter" to "chapters",
        "rep" to "reps",
        "push-up" to "push-ups",
        "pushup" to "pushups",
        "set" to "sets",
        "lap" to "laps",
        "serving" to "servings",
        "lesson" to "lessons",
        "session" to "sessions",
        "minute" to "minutes"
    )

    private fun countWord(n: Int): String = when (n) {
        2 -> "Two"; 3 -> "Three"; 4 -> "Four"; 5 -> "Five"; 6 -> "Six"
        7 -> "Seven"; 8 -> "Eight"; 9 -> "Nine"; 10 -> "Ten"
        else -> n.toString()
    }

    private val DAY_NAMES = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    /** "Mon, Wed, Fri" from ISO weekdays. */
    private fun dayList(days: List<Int>): String =
        days.sorted().mapNotNull { DAY_NAMES.getOrNull(it - 1) }.joinToString(", ")
            .ifEmpty { "No days chosen" }
}
