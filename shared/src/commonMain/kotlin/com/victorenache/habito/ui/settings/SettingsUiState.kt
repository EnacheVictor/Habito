package com.victorenache.habito.ui.settings

import com.victorenache.habito.domain.model.AppSettings
import com.victorenache.habito.domain.usecase.QuietHours

/** The smart notification types, each with its own toggle. */
enum class NotificationType { AT_RISK, NEAR_BEST, COMEBACK, WEEKLY_RECAP }

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val isLoading: Boolean = true,
    val isDeleting: Boolean = false,
    /** Set once "Delete all data" has finished, so the screen can leave. */
    val isDataDeleted: Boolean = false
) {
    /** The evening check falls inside quiet hours, so it would never be sent. */
    val checkTimeInQuietHours: Boolean
        get() = QuietHours(settings.quietHoursStart, settings.quietHoursEnd)
            .contains(settings.atRiskCheckMinutes)

    /** Quiet hours only matter while at least one type is on. */
    val anyNotificationOn: Boolean
        get() = settings.eveningCheckEnabled || settings.comebackEnabled || settings.weeklyRecapEnabled

    fun isOn(type: NotificationType): Boolean = when (type) {
        NotificationType.AT_RISK -> settings.atRiskAlertsEnabled
        NotificationType.NEAR_BEST -> settings.nearBestEnabled
        NotificationType.COMEBACK -> settings.comebackEnabled
        NotificationType.WEEKLY_RECAP -> settings.weeklyRecapEnabled
    }
}
