package com.victorenache.habito.domain.repository

import com.victorenache.habito.domain.model.AppSettings
import kotlinx.coroutines.flow.Flow

/** Persistent user preferences, today's notification count and comebacks already sent. */
interface SettingsRepository {

    val settings: Flow<AppSettings>

    suspend fun setAtRiskAlertsEnabled(enabled: Boolean)
    suspend fun setAtRiskCheckMinutes(minutes: Int)
    suspend fun setNearBestEnabled(enabled: Boolean)
    suspend fun setComebackEnabled(enabled: Boolean)
    suspend fun setWeeklyRecapEnabled(enabled: Boolean)
    suspend fun setQuietHours(startMinutes: Int, endMinutes: Int)
    suspend fun setMaxNotificationsPerDay(max: Int)
    suspend fun setWeekStartsOn(isoWeekday: Int)
    suspend fun setExactPromptDismissed(dismissed: Boolean)

    /** Notifications sent on [today] (epoch day); 0 once the day changes. */
    suspend fun notificationsSentToday(today: Long): Int

    suspend fun recordNotificationSent(today: Long)

    /** Habit id to the missed day of the last comeback sent for it. */
    suspend fun comebacksNotified(): Map<Long, Long>

    suspend fun recordComebackNotified(habitId: Long, missedDay: Long)

    /** Back to defaults, count included. */
    suspend fun clear()
}
