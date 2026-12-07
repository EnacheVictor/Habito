package com.victorenache.habito.ui.details

import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.domain.model.HabitEntry
import com.victorenache.habito.domain.model.HabitStats

data class HabitDetailUiState(
    val isLoading: Boolean = true,
    val habit: Habit? = null,
    val stats: HabitStats? = null,
    val entries: List<HabitEntry> = emptyList(),
    val today: Long = 0,
    // Which month the calendar is showing, as the epoch day of its first day.
    val visibleMonthStart: Long = 0,
    val weekDone: Int = 0,
    val weekTarget: Int = 0,
    /** ISO weekday the user's week starts on (1 = Monday). */
    val weekStartsOn: Int = 1
)