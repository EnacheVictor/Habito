package com.victorenache.habito.domain.usecase

import com.victorenache.habito.domain.model.AppSettings
import com.victorenache.habito.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** In-memory settings for tests. */
class FakeSettingsRepository(initial: AppSettings = AppSettings()) : SettingsRepository {

    private val state = MutableStateFlow(initial)
    override val settings: Flow<AppSettings> = state

    override suspend fun setAtRiskAlertsEnabled(enabled: Boolean) { state.value = state.value.copy(atRiskAlertsEnabled = enabled) }
    override suspend fun setAtRiskCheckMinutes(minutes: Int) { state.value = state.value.copy(atRiskCheckMinutes = minutes) }
    override suspend fun setNearBestEnabled(enabled: Boolean) { state.value = state.value.copy(nearBestEnabled = enabled) }
    override suspend fun setComebackEnabled(enabled: Boolean) { state.value = state.value.copy(comebackEnabled = enabled) }
    override suspend fun setWeeklyRecapEnabled(enabled: Boolean) { state.value = state.value.copy(weeklyRecapEnabled = enabled) }
    override suspend fun setQuietHours(startMinutes: Int, endMinutes: Int) {
        state.value = state.value.copy(quietHoursStart = startMinutes, quietHoursEnd = endMinutes)
    }
    override suspend fun setMaxNotificationsPerDay(max: Int) { state.value = state.value.copy(maxNotificationsPerDay = max) }
    override suspend fun setWeekStartsOn(isoWeekday: Int) { state.value = state.value.copy(weekStartsOn = isoWeekday) }
    override suspend fun setExactPromptDismissed(dismissed: Boolean) { state.value = state.value.copy(exactPromptDismissed = dismissed) }
    override suspend fun notificationsSentToday(today: Long): Int = 0
    override suspend fun recordNotificationSent(today: Long) = Unit
    private val comebacks = mutableMapOf<Long, Long>()
    override suspend fun comebacksNotified(): Map<Long, Long> = comebacks.toMap()
    override suspend fun recordComebackNotified(habitId: Long, missedDay: Long) { comebacks[habitId] = missedDay }
    override suspend fun clear() { state.value = AppSettings() }
}
