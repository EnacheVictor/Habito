package com.victorenache.habito.ui.addHabitScreen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.domain.model.HabitFrequencyType
import com.victorenache.habito.domain.repository.HabitRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock

class AddHabitViewModel(
    private val repository: HabitRepository,
    private val habitId: Long?
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddHabitUiState())
    val uiState: StateFlow<AddHabitUiState> = _uiState.asStateFlow()

    init {
        if (habitId != null) loadHabit(habitId)
    }

    private fun loadHabit(id: Long) {
        viewModelScope.launch {
            val habit = repository.observeHabit(id).first() ?: return@launch
            _uiState.update {
                it.copy(
                    name = habit.name,
                    icon = habit.icon,
                    colorHex = habit.colorHex,
                    frequencyType = habit.frequencyType,
                    targetCount = habit.targetCount,
                    reminderEnabled = habit.reminderEnabled,
                    reminderTimes = habit.reminderTimes.distinct().sorted(),
                    isEditing = true
                )
            }
        }
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value) }
    }

    fun onIconChange(value: String) {
        _uiState.update { it.copy(icon = value) }
    }

    fun onFrequencyChange(value: HabitFrequencyType) {
        // Daily habits always have a target of 1.
        val target = if (value == HabitFrequencyType.DAILY) 1 else _uiState.value.targetCount
        _uiState.update { it.copy(frequencyType = value, targetCount = target) }
    }

    fun onTargetCountChange(value: Int) {
        _uiState.update { it.copy(targetCount = value.coerceIn(1, 20)) }
    }

    fun onSave() {
        val state = _uiState.value
        if (!state.canSave) return

        viewModelScope.launch {
            if (habitId == null) {
                repository.createHabit(
                    Habit(
                        id = 0,
                        name = state.name.trim(),
                        icon = state.icon,
                        colorHex = state.colorHex,
                        frequencyType = state.frequencyType,
                        targetCount = state.targetCount,
                        reminderEnabled = state.reminderEnabled,
                        reminderTimes = state.reminderTimes,
                        createdAt = Clock.System.now().toEpochMilliseconds()
                    )
                )
            } else {
                // Keep the original creation date — it anchors streaks and the ribbon.
                val existing = repository.observeHabit(habitId).first() ?: return@launch
                repository.updateHabit(
                    existing.copy(
                        name = state.name.trim(),
                        icon = state.icon,
                        colorHex = state.colorHex,
                        frequencyType = state.frequencyType,
                        targetCount = state.targetCount,
                        reminderEnabled = state.reminderEnabled,
                        reminderTimes = state.reminderTimes
                    )
                )
            }
            _uiState.update { it.copy(isSaved = true) }
        }
    }

    /** Turning reminders on for the first time starts with 09:00. */
    fun onReminderToggle(enabled: Boolean) {
        _uiState.update {
            val times = if (enabled && it.reminderTimes.isEmpty()) {
                listOf(AddHabitUiState.DEFAULT_REMINDER_MINUTES)
            } else {
                it.reminderTimes
            }
            it.copy(reminderEnabled = enabled, reminderTimes = times)
        }
    }

    /** Adds a time unless it's a duplicate or the limit is reached. */
    fun onAddReminderTime(minutes: Int) {
        _uiState.update {
            if (!it.canAddReminder || minutes in it.reminderTimes) it
            else it.copy(reminderTimes = (it.reminderTimes + minutes).sorted())
        }
    }

    /** Removing the last time turns reminders off. */
    fun onRemoveReminderTime(minutes: Int) {
        _uiState.update {
            val times = it.reminderTimes - minutes
            it.copy(reminderTimes = times, reminderEnabled = it.reminderEnabled && times.isNotEmpty())
        }
    }

    fun onColorChange(value: String) {
        _uiState.update { it.copy(colorHex = value) }
    }
}