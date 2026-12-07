package com.victorenache.habito.ui.home

import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.domain.model.HabitStats

/**
 * A habit together with its computed progress, ready to display.
 */
data class HabitWithStats(
    val habit: Habit,
    val stats: HabitStats,
    val completedDays: Set<Long> = emptySet(),
    val createdEpochDay: Long = 0,
    /** Today's share of the goal, 0..1 (the week's share for weekly habits). */
    val fraction: Float = 0f,
    /** "5 of 8 glasses · 18:30" while unfinished, the streak ("13 days") once done. */
    val subtitle: String = "",
    val section: DaySection = DaySection.THROUGH_THE_DAY
)

/** A streak milestone just reached on this screen, shown briefly in the habit's colour. */
data class MilestoneMessage(
    /** Changes on every celebration, so the same milestone twice still animates. */
    val id: Long,
    val habitName: String,
    val iconKey: String,
    val colorHex: String,
    val title: String,
    val note: String
)

/**
 * Everything the home screen needs to render.
 */
data class HomeUiState(
    val todayLabel: String = "",
    val isLoading: Boolean = true,
    val habits: List<HabitWithStats> = emptyList(),
    /** [habits] grouped by time of day; empty sections are left out. */
    val sections: List<TodaySection> = emptyList(),
    /** One short sentence under the count, e.g. "Three left. Water is closest." */
    val headline: String = "",
    val today: Long = 0,
    val selectedHabit: Habit? = null,
    val habitPendingDelete: Habit? = null,
    val milestone: MilestoneMessage? = null
){
    val completedCount: Int get() = habits.count { it.stats.isCompletedToday }
    val totalCount: Int get() = habits.size
}