package com.victorenache.habito.domain.model

/** User preferences. Times are minutes from midnight; weekdays are ISO (1 = Monday). */
data class AppSettings(
    val atRiskAlertsEnabled: Boolean = true,
    val atRiskCheckMinutes: Int = 20 * 60,
    /** "One more day and you match your best streak", sent with the evening check. */
    val nearBestEnabled: Boolean = true,
    /** The morning after a streak of 3 or more ended. */
    val comebackEnabled: Boolean = true,
    /** A short summary on the last day of the week. */
    val weeklyRecapEnabled: Boolean = true,
    val quietHoursStart: Int = 22 * 60 + 30,
    val quietHoursEnd: Int = 7 * 60 + 30,
    val maxNotificationsPerDay: Int = 3,
    val weekStartsOn: Int = 1,
    /** The exact-timing explanation was already answered once. */
    val exactPromptDismissed: Boolean = false
) {
    /** The evening check runs when either of its message types is on. */
    val eveningCheckEnabled: Boolean get() = atRiskAlertsEnabled || nearBestEnabled
}
