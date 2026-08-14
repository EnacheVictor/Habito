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
    val createdEpochDay: Long = 0
)

/**
 * Everything the home screen needs to render.
 */
data class HomeUiState(
    val todayLabel: String = "",
    val isLoading: Boolean = true,
    val habits: List<HabitWithStats> = emptyList(),
    val today: Long = 0,
    val selectedHabit: Habit? = null,
    val habitPendingDelete: Habit? = null
){
    val completedCount: Int get() = habits.count { it.stats.isCompletedToday }
    val totalCount: Int get() = habits.size
}