package com.victorenache.habito.ui.platform

import androidx.compose.runtime.Composable

/** The app's notification channels, which users can switch off one by one. */
enum class NotificationChannelKind { REMINDERS, STREAK_ALERTS }

/**
 * What the platform allows for reminders and alerts, and how to ask for more.
 * Values are Compose state, refreshed when the app returns to the foreground.
 */
interface ReminderPermissions {
    /** Notifications can be shown at all (app-level permission/switch). */
    val notificationsGranted: Boolean

    /** Channels the user hasn't switched off in system settings. */
    val enabledChannels: Set<NotificationChannelKind>

    /** Reminders can fire at their exact time (otherwise up to ~10 minutes late). */
    val exactAlarmsAllowed: Boolean

    /** The user already answered the exact-timing explanation once. */
    val exactPromptDismissed: Boolean

    /** Shows the system prompt if needed; [onResult] gets whether notifications are allowed. */
    fun requestNotifications(onResult: (Boolean) -> Unit)

    fun openExactAlarmSettings()

    fun openNotificationSettings()

    fun openChannelSettings(channel: NotificationChannelKind)

    /** Remembers that the exact-timing explanation shouldn't be shown again. */
    fun dismissExactPrompt()
}

@Composable
expect fun rememberReminderPermissions(): ReminderPermissions

/** For platforms without reminders yet: everything is allowed and nothing is asked. */
internal object AllowAllReminderPermissions : ReminderPermissions {
    override val notificationsGranted = true
    override val enabledChannels = NotificationChannelKind.entries.toSet()
    override val exactAlarmsAllowed = true
    override val exactPromptDismissed = true
    override fun requestNotifications(onResult: (Boolean) -> Unit) = onResult(true)
    override fun openExactAlarmSettings() = Unit
    override fun openNotificationSettings() = Unit
    override fun openChannelSettings(channel: NotificationChannelKind) = Unit
    override fun dismissExactPrompt() = Unit
}
