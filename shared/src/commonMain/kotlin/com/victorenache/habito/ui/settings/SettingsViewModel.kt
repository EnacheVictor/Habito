package com.victorenache.habito.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.victorenache.habito.domain.repository.SettingsRepository
import com.victorenache.habito.domain.usecase.DeleteAllDataUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val deleteAllData: DeleteAllDataUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                _uiState.update { it.copy(settings = settings, isLoading = false) }
            }
        }
    }

    fun onNotificationToggle(type: NotificationType, enabled: Boolean) = save {
        when (type) {
            NotificationType.AT_RISK -> settingsRepository.setAtRiskAlertsEnabled(enabled)
            NotificationType.NEAR_BEST -> settingsRepository.setNearBestEnabled(enabled)
            NotificationType.COMEBACK -> settingsRepository.setComebackEnabled(enabled)
            NotificationType.WEEKLY_RECAP -> settingsRepository.setWeeklyRecapEnabled(enabled)
        }
    }

    fun onCheckTimeChange(minutes: Int) = save {
        settingsRepository.setAtRiskCheckMinutes(minutes)
    }

    fun onQuietHoursStartChange(minutes: Int) = save {
        settingsRepository.setQuietHours(minutes, _uiState.value.settings.quietHoursEnd)
    }

    fun onQuietHoursEndChange(minutes: Int) = save {
        settingsRepository.setQuietHours(_uiState.value.settings.quietHoursStart, minutes)
    }

    fun onWeekStartsOnChange(isoWeekday: Int) = save {
        settingsRepository.setWeekStartsOn(isoWeekday)
    }

    fun onDeleteAllConfirmed() {
        if (_uiState.value.isDeleting) return
        _uiState.update { it.copy(isDeleting = true) }
        viewModelScope.launch {
            deleteAllData()
            _uiState.update { it.copy(isDeleting = false, isDataDeleted = true) }
        }
    }

    private fun save(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
