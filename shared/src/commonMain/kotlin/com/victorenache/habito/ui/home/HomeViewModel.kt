package com.victorenache.habito.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.victorenache.habito.domain.repository.HabitRepository
import com.victorenache.habito.domain.usecase.StreakCalculator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

class HomeViewModel(
    private val repository: HabitRepository,
    private val streakCalculator: StreakCalculator
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        observeHabits()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeHabits() {
        viewModelScope.launch {
            repository.observeHabits()
                .flatMapLatest { habits ->
                    if (habits.isEmpty()) {
                        flowOf(emptyList())
                    } else {
                        // For each habit, observe its entries and compute stats.
                        val flows = habits.map { habit ->
                            repository.observeEntries(habit.id)
                        }
                        combine(flows) { entryLists ->
                            habits.mapIndexed { index, habit ->
                                HabitWithStats(
                                    habit = habit,
                                    stats = streakCalculator.calculate(
                                        habit = habit,
                                        entries = entryLists[index],
                                        today = todayEpochDay()
                                    ),
                                    completedDays = entryLists[index]
                                        .filter { streakCalculator.isDayComplete(habit, it) }
                                        .map { it.epochDay }
                                        .toSet(),
                                    createdEpochDay = habit.createdAt / 86_400_000L
                                )
                            }.sortedBy { it.stats.isCompletedToday }
                        }
                    }
                }
                .collect { habitsWithStats ->
                    _uiState.value = HomeUiState(
                        todayLabel = formatToday(),
                        isLoading = false,
                        habits = habitsWithStats,
                        today = todayEpochDay()
                    )
                }
        }
    }

    fun onCheckIn(habitId: Long) {
        viewModelScope.launch {
            repository.checkInToday(
                habitId = habitId,
                epochDay = todayEpochDay(),
                timestamp = Clock.System.now().toEpochMilliseconds()
            )
        }
    }

    private fun todayEpochDay(): Long =
        Clock.System.todayIn(TimeZone.currentSystemDefault()).toEpochDays()

    private fun formatToday(): String {
        val date = Clock.System.todayIn(TimeZone.currentSystemDefault())
        val weekday = date.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }
        val month = date.month.name.lowercase().replaceFirstChar { it.uppercase() }
        return "$weekday, $month ${date.dayOfMonth}"
    }
}