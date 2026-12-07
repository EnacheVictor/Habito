package com.victorenache.habito.ui.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.victorenache.habito.domain.model.HabitFrequencyType
import com.victorenache.habito.domain.repository.HabitRepository
import com.victorenache.habito.domain.repository.SettingsRepository
import com.victorenache.habito.domain.usecase.StreakCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlin.time.Clock

class HabitDetailViewModel(
    private val repository: HabitRepository,
    private val streakCalculator: StreakCalculator,
    private val settingsRepository: SettingsRepository,
    private val habitId: Long
) : ViewModel() {

    private val _uiState = MutableStateFlow(HabitDetailUiState())
    val uiState: StateFlow<HabitDetailUiState> = _uiState.asStateFlow()

    init {
        observeHabit()
    }

    private fun observeHabit() {
        viewModelScope.launch {
            combine(
                repository.observeHabit(habitId),
                repository.observeEntries(habitId),
                settingsRepository.settings
            ) { habit, entries, settings ->
                Triple(habit, entries, settings.weekStartsOn)
            }.collect { (habit, entries, weekStartsOn) ->
                if (habit == null) return@collect

                val today = todayEpochDay()
                val weekStart = streakCalculator.startOfWeek(today, weekStartsOn)
                val thisWeek = entries.filter { it.epochDay in weekStart..today }

                val weekDone = when (habit.frequencyType) {
                    HabitFrequencyType.TIMES_PER_WEEK -> thisWeek.sumOf { it.count }
                    else -> thisWeek.count { streakCalculator.isDayComplete(habit, it) }
                }

                val weekTarget = when (habit.frequencyType) {
                    HabitFrequencyType.TIMES_PER_WEEK -> habit.targetCount
                    // Only days that have already passed, so the ratio stays honest.
                    else -> (today - weekStart + 1).toInt()
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        habit = habit,
                        entries = entries,
                        today = today,
                        stats = streakCalculator.calculate(
                            habit = habit,
                            entries = entries,
                            today = today,
                            weekStartsOn = weekStartsOn
                        ),
                        weekDone = weekDone,
                        weekTarget = weekTarget,
                        weekStartsOn = weekStartsOn
                    )
                }
            }
        }
    }

    private fun todayEpochDay(): Long =
        Clock.System.todayIn(TimeZone.currentSystemDefault()).toEpochDays()

    private val _visibleMonth = MutableStateFlow(
        Clock.System.todayIn(TimeZone.currentSystemDefault()).let {
            LocalDate(it.year, it.month, 1)
        }
    )
    val visibleMonth: StateFlow<LocalDate> = _visibleMonth.asStateFlow()

    fun onPrevMonth() {
        _visibleMonth.update { it.minus(1, DateTimeUnit.MONTH) }
    }

    fun onNextMonth() {
        _visibleMonth.update { it.plus(1, DateTimeUnit.MONTH) }
    }

    fun onDayClick(epochDay: Long) {
        val state = _uiState.value
        val habit = state.habit ?: return
        if (epochDay > state.today) return

        val current = state.entries.firstOrNull { it.epochDay == epochDay }?.count ?: 0

        val next = when {
            // Weekly habits count distinct days, so a day is on or off.
            habit.frequencyType == HabitFrequencyType.TIMES_PER_WEEK -> {
                if (current >= 1) 0 else 1
            }
            habit.targetCount <= 1 -> if (current >= 1) 0 else 1
            current >= habit.targetCount -> 0
            else -> current + 1
        }

        viewModelScope.launch {
            repository.setCount(
                habitId = habit.id,
                epochDay = epochDay,
                count = next,
                timestamp = Clock.System.now().toEpochMilliseconds()
            )
        }
    }
}