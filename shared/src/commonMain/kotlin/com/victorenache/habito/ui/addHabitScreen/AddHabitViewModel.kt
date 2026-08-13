package com.victorenache.habito.ui.addHabitScreen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.domain.model.HabitFrequencyType
import com.victorenache.habito.domain.repository.HabitRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock

class AddHabitViewModel(
    private val repository: HabitRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddHabitUiState())
    val uiState: StateFlow<AddHabitUiState> = _uiState.asStateFlow()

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
            repository.createHabit(
                Habit(
                    id = 0,
                    name = state.name.trim(),
                    icon = state.icon,
                    colorHex = state.colorHex,
                    frequencyType = state.frequencyType,
                    targetCount = state.targetCount,
                    createdAt = Clock.System.now().toEpochMilliseconds()
                )
            )
            _uiState.update { it.copy(isSaved = true) }
        }
    }

    fun onColorChange(value: String) {
        _uiState.update { it.copy(colorHex = value) }
    }
}