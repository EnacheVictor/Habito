package com.victorenache.habito.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.victorenache.habito.domain.model.AppSettings
import com.victorenache.habito.domain.repository.NotificationCheckScheduler
import com.victorenache.habito.domain.repository.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * [SettingsRepository] on a Preferences DataStore. Missing keys fall back to
 * the [AppSettings] defaults. Changing a notification setting reschedules the checks.
 */
class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>,
    private val notificationCheckScheduler: NotificationCheckScheduler
) : SettingsRepository {

    private val defaults = AppSettings()

    override val settings: Flow<AppSettings> = dataStore.data.map { prefs ->
        AppSettings(
            atRiskAlertsEnabled = prefs[AT_RISK_ENABLED] ?: defaults.atRiskAlertsEnabled,
            atRiskCheckMinutes = prefs[AT_RISK_CHECK_MINUTES] ?: defaults.atRiskCheckMinutes,
            nearBestEnabled = prefs[NEAR_BEST_ENABLED] ?: defaults.nearBestEnabled,
            comebackEnabled = prefs[COMEBACK_ENABLED] ?: defaults.comebackEnabled,
            weeklyRecapEnabled = prefs[WEEKLY_RECAP_ENABLED] ?: defaults.weeklyRecapEnabled,
            quietHoursStart = prefs[QUIET_START] ?: defaults.quietHoursStart,
            quietHoursEnd = prefs[QUIET_END] ?: defaults.quietHoursEnd,
            maxNotificationsPerDay = prefs[MAX_PER_DAY] ?: defaults.maxNotificationsPerDay,
            weekStartsOn = prefs[WEEK_STARTS_ON] ?: defaults.weekStartsOn,
            exactPromptDismissed = prefs[EXACT_PROMPT_DISMISSED] ?: defaults.exactPromptDismissed
        )
    }

    override suspend fun setAtRiskAlertsEnabled(enabled: Boolean) =
        editAlerts { it[AT_RISK_ENABLED] = enabled }

    override suspend fun setAtRiskCheckMinutes(minutes: Int) =
        editAlerts { it[AT_RISK_CHECK_MINUTES] = minutes.coerceIn(0, MINUTES_PER_DAY - 1) }

    override suspend fun setNearBestEnabled(enabled: Boolean) =
        editAlerts { it[NEAR_BEST_ENABLED] = enabled }

    override suspend fun setComebackEnabled(enabled: Boolean) =
        editAlerts { it[COMEBACK_ENABLED] = enabled }

    override suspend fun setWeeklyRecapEnabled(enabled: Boolean) =
        editAlerts { it[WEEKLY_RECAP_ENABLED] = enabled }

    // Quiet hours can move the morning check; they also decide what is sent.
    override suspend fun setQuietHours(startMinutes: Int, endMinutes: Int) = editAlerts {
        it[QUIET_START] = startMinutes.coerceIn(0, MINUTES_PER_DAY - 1)
        it[QUIET_END] = endMinutes.coerceIn(0, MINUTES_PER_DAY - 1)
    }

    override suspend fun setMaxNotificationsPerDay(max: Int) {
        dataStore.edit { it[MAX_PER_DAY] = max.coerceAtLeast(0) }
    }

    // The weekly recap goes out on the last day of the week.
    override suspend fun setWeekStartsOn(isoWeekday: Int) =
        editAlerts { it[WEEK_STARTS_ON] = isoWeekday.coerceIn(1, 7) }

    override suspend fun setExactPromptDismissed(dismissed: Boolean) {
        dataStore.edit { it[EXACT_PROMPT_DISMISSED] = dismissed }
    }

    override suspend fun notificationsSentToday(today: Long): Int {
        val prefs = dataStore.data.first()
        return if (prefs[SENT_DAY] == today) prefs[SENT_COUNT] ?: 0 else 0
    }

    override suspend fun recordNotificationSent(today: Long) {
        dataStore.edit {
            val count = if (it[SENT_DAY] == today) it[SENT_COUNT] ?: 0 else 0
            it[SENT_DAY] = today
            it[SENT_COUNT] = count + 1
        }
    }

    override suspend fun comebacksNotified(): Map<Long, Long> =
        dataStore.data.first()[COMEBACKS_SENT].orEmpty().mapNotNull(::parseComeback).toMap()

    /** One entry per habit, so the set never grows beyond the number of habits. */
    override suspend fun recordComebackNotified(habitId: Long, missedDay: Long) {
        dataStore.edit { prefs ->
            val others = prefs[COMEBACKS_SENT].orEmpty()
                .filterNot { parseComeback(it)?.first == habitId }
            prefs[COMEBACKS_SENT] = (others + "$habitId:$missedDay").toSet()
        }
    }

    /** "habitId:missedDay", or null when malformed. */
    private fun parseComeback(value: String): Pair<Long, Long>? {
        val parts = value.split(':')
        val habitId = parts.getOrNull(0)?.toLongOrNull() ?: return null
        val day = parts.getOrNull(1)?.toLongOrNull() ?: return null
        return habitId to day
    }

    override suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    /** Edits that change when (or whether) a notification check runs. */
    private suspend fun editAlerts(block: (MutablePreferences) -> Unit) {
        dataStore.edit(block)
        try {
            notificationCheckScheduler.sync()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            println("Notification check sync failed: ${e.message}")
        }
    }

    private companion object {
        const val MINUTES_PER_DAY = 24 * 60

        val AT_RISK_ENABLED = booleanPreferencesKey("at_risk_alerts_enabled")
        val AT_RISK_CHECK_MINUTES = intPreferencesKey("at_risk_check_minutes")
        val NEAR_BEST_ENABLED = booleanPreferencesKey("near_best_enabled")
        val COMEBACK_ENABLED = booleanPreferencesKey("comeback_enabled")
        val WEEKLY_RECAP_ENABLED = booleanPreferencesKey("weekly_recap_enabled")
        val COMEBACKS_SENT = stringSetPreferencesKey("comebacks_sent")
        val QUIET_START = intPreferencesKey("quiet_hours_start")
        val QUIET_END = intPreferencesKey("quiet_hours_end")
        val MAX_PER_DAY = intPreferencesKey("max_notifications_per_day")
        val WEEK_STARTS_ON = intPreferencesKey("week_starts_on")
        val EXACT_PROMPT_DISMISSED = booleanPreferencesKey("exact_prompt_dismissed")
        val SENT_DAY = longPreferencesKey("notifications_sent_day")
        val SENT_COUNT = intPreferencesKey("notifications_sent_count")
    }
}
