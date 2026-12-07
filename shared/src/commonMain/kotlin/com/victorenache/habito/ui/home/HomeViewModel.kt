package com.victorenache.habito.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.domain.repository.HabitRepository
import com.victorenache.habito.domain.repository.SettingsRepository
import com.victorenache.habito.domain.usecase.MilestoneDetector
import com.victorenache.habito.domain.usecase.StreakCalculator
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import kotlin.time.Clock

class HomeViewModel(
    private val repository: HabitRepository,
    private val streakCalculator: StreakCalculator,
    private val settingsRepository: SettingsRepository,
    private val milestoneDetector: MilestoneDetector
) : ViewModel() {

    private var milestoneDismissal: Job? = null

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        observeHabits()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeHabits() {
        viewModelScope.launch {
            val weekStartsOn = settingsRepository.settings
                .map { it.weekStartsOn }
                .distinctUntilChanged()

            combine(repository.observeHabits(), weekStartsOn) { habits, weekStart -> habits to weekStart }
                .flatMapLatest { (habits, weekStart) ->
                    if (habits.isEmpty()) {
                        flowOf(emptyList())
                    } else {
                        // For each habit, observe its entries and compute stats.
                        val flows = habits.map { habit ->
                            repository.observeEntries(habit.id)
                        }
                        // The ticker only re-derives text; it doesn't re-query entries.
                        val entries = combine(flows) { it.toList() }
                        combine(entries, minuteTicks()) { entryLists, _ ->
                            val minutes = minutesIntoDay()
                            habits.mapIndexed { index, habit ->
                                val stats = streakCalculator.calculate(
                                    habit = habit,
                                    entries = entryLists[index],
                                    today = todayEpochDay(),
                                    weekStartsOn = weekStart
                                )
                                HabitWithStats(
                                    habit = habit,
                                    stats = stats,
                                    completedDays = entryLists[index]
                                        .filter { streakCalculator.isDayComplete(habit, it) }
                                        .map { it.epochDay }
                                        .toSet(),
                                    createdEpochDay = habit.createdAt / 86_400_000L,
                                    fraction = TodayPresenter.fraction(habit, stats),
                                    subtitle = TodayPresenter.subtitle(habit, stats, minutes),
                                    section = TodayPresenter.sectionOf(habit)
                                )
                            }
                        }
                    }
                }
                .collect { habitsWithStats ->
                    val sections = TodayPresenter.group(habitsWithStats)
                    // Section order, so "Start with ..." names the earliest habit.
                    val ordered = sections.flatMap { it.habits }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            habits = ordered,
                            sections = sections,
                            headline = TodayPresenter.headline(ordered),
                            today = todayEpochDay(),
                            todayLabel = formatToday()
                        )
                    }
                }
        }
    }

    fun onCheckIn(habitId: Long) {
        val streakBefore = _uiState.value.habits
            .firstOrNull { it.habit.id == habitId }
            ?.stats?.currentStreak ?: 0

        viewModelScope.launch {
            val today = todayEpochDay()
            repository.checkInToday(
                habitId = habitId,
                epochDay = today,
                timestamp = Clock.System.now().toEpochMilliseconds()
            )
            celebrateMilestone(habitId, streakBefore, today)
        }
    }

    /** Shows a short message when this check-in took the streak onto a milestone. */
    private suspend fun celebrateMilestone(habitId: Long, streakBefore: Int, today: Long) {
        val habit = repository.observeHabit(habitId).first() ?: return
        val entries = repository.observeEntries(habitId).first()
        val weekStartsOn = settingsRepository.settings.first().weekStartsOn
        val stats = streakCalculator.calculate(habit, entries, today, weekStartsOn)
        val milestone = milestoneDetector.reached(streakBefore, stats.currentStreak, stats.streakUnit) ?: return

        val message = MilestoneMessage(
            id = Clock.System.now().toEpochMilliseconds(),
            habitName = habit.name,
            iconKey = habit.icon,
            colorHex = habit.colorHex,
            title = milestone.title,
            note = milestone.note
        )
        _uiState.update { it.copy(milestone = message) }

        milestoneDismissal?.cancel()
        milestoneDismissal = viewModelScope.launch {
            delay(MILESTONE_VISIBLE_MILLIS)
            onMilestoneDismiss()
        }
    }

    fun onMilestoneDismiss() {
        _uiState.update { it.copy(milestone = null) }
    }

    /** Once a minute, so "next reminder" times and the day roll over on their own. */
    private fun minuteTicks() = flow {
        while (true) {
            emit(Unit)
            delay(60_000L)
        }
    }

    private fun minutesIntoDay(): Int {
        val time = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).time
        return time.hour * 60 + time.minute
    }

    private fun todayEpochDay(): Long =
        Clock.System.todayIn(TimeZone.currentSystemDefault()).toEpochDays()

    private fun formatToday(): String {
        val date = Clock.System.todayIn(TimeZone.currentSystemDefault())
        val weekday = date.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }
        val month = date.month.name.lowercase().replaceFirstChar { it.uppercase() }
        return "$weekday, $month ${date.dayOfMonth}"
    }

    fun onHabitLongPress(habit: Habit) {
        _uiState.update { it.copy(selectedHabit = habit) }
    }

    fun onDismissSheet() {
        _uiState.update { it.copy(selectedHabit = null) }
    }

    fun onArchiveClick(habit: Habit) {
        viewModelScope.launch {
            repository.setArchived(habit, archived = true)
            _uiState.update { it.copy(selectedHabit = null) }
        }
    }

    fun onDeleteClick(habit: Habit) {
        _uiState.update { it.copy(selectedHabit = null, habitPendingDelete = habit) }
    }

    fun onConfirmDelete() {
        val habit = _uiState.value.habitPendingDelete ?: return
        viewModelScope.launch {
            repository.deleteHabit(habit)
            _uiState.update { it.copy(habitPendingDelete = null) }
        }
    }

    fun onCancelDelete() {
        _uiState.update { it.copy(habitPendingDelete = null) }
    }

    private companion object {
        const val MILESTONE_VISIBLE_MILLIS = 3_500L
    }
}