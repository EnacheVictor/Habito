package com.victorenache.habito.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.victorenache.habito.domain.usecase.NotificationCheckUseCase
import com.victorenache.habito.ui.addHabitScreen.formatTimeOfDay
import com.victorenache.habito.ui.components.BackChevron
import com.victorenache.habito.ui.components.HabitoSwitch
import com.victorenache.habito.ui.components.PlainRow
import com.victorenache.habito.ui.components.RowGroup
import com.victorenache.habito.ui.components.TimePickerDialog
import com.victorenache.habito.ui.platform.NotificationChannelKind
import com.victorenache.habito.ui.platform.ReminderPermissions
import com.victorenache.habito.ui.platform.rememberAppVersion
import com.victorenache.habito.ui.platform.rememberReminderPermissions
import com.victorenache.habito.ui.theme.Accent
import com.victorenache.habito.ui.theme.Canvas
import com.victorenache.habito.ui.theme.Danger
import com.victorenache.habito.ui.theme.Ink
import com.victorenache.habito.ui.theme.InkFaint
import com.victorenache.habito.ui.theme.InkMuted
import com.victorenache.habito.ui.theme.SurfaceHigh
import org.koin.compose.viewmodel.koinViewModel
import com.victorenache.habito.ui.theme.HabitoShapes
import com.victorenache.habito.ui.theme.SurfaceRow

/** Which time the picker is editing. */
private enum class TimeField { CHECK, QUIET_START, QUIET_END }

/** Pushed from the gear on Today. [onDataDeleted] leaves once everything is wiped. */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onDataDeleted: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val permissions = rememberReminderPermissions()

    LaunchedEffect(state.isDataDeleted) {
        if (state.isDataDeleted) onDataDeleted()
    }

    SettingsContent(
        state = state,
        permissions = permissions,
        appVersion = rememberAppVersion(),
        onBack = onBack,
        onNotificationToggle = viewModel::onNotificationToggle,
        onCheckTimeChange = viewModel::onCheckTimeChange,
        onQuietHoursStartChange = viewModel::onQuietHoursStartChange,
        onQuietHoursEndChange = viewModel::onQuietHoursEndChange,
        onWeekStartsOnChange = viewModel::onWeekStartsOnChange,
        onDeleteAllConfirmed = viewModel::onDeleteAllConfirmed
    )
}

@Composable
private fun SettingsContent(
    state: SettingsUiState,
    permissions: ReminderPermissions,
    appVersion: String,
    onBack: () -> Unit,
    onNotificationToggle: (NotificationType, Boolean) -> Unit,
    onCheckTimeChange: (Int) -> Unit,
    onQuietHoursStartChange: (Int) -> Unit,
    onQuietHoursEndChange: (Int) -> Unit,
    onWeekStartsOnChange: (Int) -> Unit,
    onDeleteAllConfirmed: () -> Unit
) {
    val settings = state.settings
    var editingTime by rememberSaveable { mutableStateOf<TimeField?>(null) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    editingTime?.let { field ->
        TimePickerDialog(
            title = when (field) {
                TimeField.CHECK -> "Evening check"
                TimeField.QUIET_START -> "Quiet hours start"
                TimeField.QUIET_END -> "Quiet hours end"
            },
            initialMinutes = when (field) {
                TimeField.CHECK -> settings.atRiskCheckMinutes
                TimeField.QUIET_START -> settings.quietHoursStart
                TimeField.QUIET_END -> settings.quietHoursEnd
            },
            onConfirm = { minutes ->
                when (field) {
                    TimeField.CHECK -> onCheckTimeChange(minutes)
                    TimeField.QUIET_START -> onQuietHoursStartChange(minutes)
                    TimeField.QUIET_END -> onQuietHoursEndChange(minutes)
                }
                editingTime = null
            },
            onDismiss = { editingTime = null }
        )
    }

    if (confirmDelete) {
        DeleteAllDialog(
            isDeleting = state.isDeleting,
            onConfirm = onDeleteAllConfirmed,
            onDismiss = { confirmDelete = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BackChevron(onClick = onBack)
            Text(
                text = "Settings",
                style = MaterialTheme.typography.titleLarge,
                color = Ink,
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RowGroup("Notifications") {
                NotificationType.entries.forEach { type ->
                    ToggleRow(
                        title = toggleTitle(type),
                        subtitle = toggleSubtitle(type, settings.weekStartsOn),
                        checked = state.isOn(type),
                        onCheckedChange = { onNotificationToggle(type, it) }
                    )
                }

                // The evening check sends both the at-risk alert and near personal best.
                val eveningOn = settings.eveningCheckEnabled
                ValueRow("Evening check time", formatTimeOfDay(settings.atRiskCheckMinutes), enabled = eveningOn) {
                    editingTime = TimeField.CHECK
                }
                val anyOn = state.anyNotificationOn
                ValueRow("Quiet hours from", formatTimeOfDay(settings.quietHoursStart), enabled = anyOn) {
                    editingTime = TimeField.QUIET_START
                }
                ValueRow("Quiet hours until", formatTimeOfDay(settings.quietHoursEnd), enabled = anyOn) {
                    editingTime = TimeField.QUIET_END
                }
                if (eveningOn && state.checkTimeInQuietHours) {
                    Note("The evening check is inside quiet hours, so it won't be sent.")
                }
                if (anyOn) {
                    Note("Sent at most ${settings.maxNotificationsPerDay} times a day, counting reminders, and never two at once.")
                }
            }

            RowGroup("System") {
                PermissionStatus(permissions)
            }

            RowGroup("General") {
                PlainRow {
                    Text(
                        "Week starts on",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Ink,
                        modifier = Modifier.weight(1f)
                    )
                    WeekStartChoice(selected = settings.weekStartsOn, onSelect = onWeekStartsOnChange)
                }
            }

            RowGroup("Data") {
                PlainRow(onClick = { confirmDelete = true }) {
                    Text(
                        text = "Delete all data",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Danger
                    )
                }
            }

            RowGroup("About") {
                ValueRow("Version", appVersion.ifBlank { "Unknown" }, onClick = null)
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

/** A notification type with its on/off switch; the whole row toggles it. */
@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    PlainRow(onClick = { onCheckedChange(!checked) }) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = Ink)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkMuted)
        }
        HabitoSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun toggleTitle(type: NotificationType): String = when (type) {
    NotificationType.AT_RISK -> "Evening at-risk alert"
    NotificationType.NEAR_BEST -> "Near your best streak"
    NotificationType.COMEBACK -> "Comeback"
    NotificationType.WEEKLY_RECAP -> "Weekly recap"
}

private fun toggleSubtitle(type: NotificationType, weekStartsOn: Int): String = when (type) {
    NotificationType.AT_RISK -> "One summary when a streak or goal is slipping"
    NotificationType.NEAR_BEST -> "When one more day matches your best streak"
    NotificationType.COMEBACK -> "The morning after a streak ends, a nudge to restart"
    NotificationType.WEEKLY_RECAP -> "${lastDayName(weekStartsOn)} at ${formatTimeOfDay(NotificationCheckUseCase.RECAP_MINUTE)}, your week in one line"
}

/** The day before the week starts: Sunday for a Monday start. */
private fun lastDayName(weekStartsOn: Int): String =
    WEEKDAY_NAMES[(weekStartsOn + 5) % 7]

private val WEEKDAY_NAMES = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

/** A label with its value on the right; tappable when [onClick] is set. */
@Composable
private fun ValueRow(
    label: String,
    value: String,
    enabled: Boolean = true,
    onClick: (() -> Unit)?
) {
    PlainRow(onClick = onClick, enabled = enabled) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (enabled) Ink else InkFaint,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = if (enabled) InkMuted else InkFaint
        )
    }
}

/**
 * Whether notifications (app-wide and per channel) and exact timing are allowed,
 * each with a "Fix" that opens the matching system settings page.
 */
@Composable
private fun PermissionStatus(permissions: ReminderPermissions) {
    StatusRow(
        label = "Notifications",
        status = if (permissions.notificationsGranted) "Allowed" else "Off",
        onFix = permissions::openNotificationSettings.takeUnless { permissions.notificationsGranted }
    )
    // Channel switches only matter while notifications are allowed at all.
    if (permissions.notificationsGranted) {
        listOf(
            NotificationChannelKind.REMINDERS to "Reminders",
            NotificationChannelKind.STREAK_ALERTS to "Streak alerts"
        ).forEach { (channel, label) ->
            val on = channel in permissions.enabledChannels
            StatusRow(
                label = label,
                status = if (on) "On" else "Off",
                onFix = if (on) null else ({ permissions.openChannelSettings(channel) })
            )
        }
    }
    StatusRow(
        label = "Exact timing",
        status = if (permissions.exactAlarmsAllowed) "Allowed" else "Up to 10 min late",
        onFix = permissions::openExactAlarmSettings.takeUnless { permissions.exactAlarmsAllowed }
    )
}

@Composable
private fun StatusRow(label: String, status: String, onFix: (() -> Unit)?) {
    PlainRow(onClick = onFix) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Ink,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = status,
            style = MaterialTheme.typography.bodyMedium,
            color = InkMuted
        )
        if (onFix != null) {
            // The whole row opens the fix; this just says so. Accent: a primary app action.
            Text(
                text = "Fix",
                style = MaterialTheme.typography.bodyMedium,
                color = Accent,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
    }
}

@Composable
private fun Note(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = InkMuted,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
    )
}

/** Monday or Sunday as two pills. Neutral: the selected one is Ink on the row. */
@Composable
private fun WeekStartChoice(selected: Int, onSelect: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf(1 to "Monday", 7 to "Sunday").forEach { (weekday, label) ->
            val isSelected = weekday == selected
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = if (isSelected) Canvas else InkMuted,
                modifier = Modifier
                    .clip(HabitoShapes.Pill)
                    .background(if (isSelected) Ink else SurfaceRow)
                    .clickable { onSelect(weekday) }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeleteAllDialog(isDeleting: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    BasicAlertDialog(onDismissRequest = { if (!isDeleting) onDismiss() }) {
        Column(
            modifier = Modifier
                .clip(HabitoShapes.Card)
                .background(SurfaceHigh)
                .padding(20.dp)
        ) {
            Text("Delete all data?", style = MaterialTheme.typography.titleMedium, color = Ink)
            Text(
                text = "This removes all habits, check-ins and settings from this device. It can't be undone.",
                style = MaterialTheme.typography.bodyMedium,
                color = InkMuted,
                modifier = Modifier.padding(top = 8.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss, enabled = !isDeleting) {
                    Text("Cancel", color = InkMuted)
                }
                TextButton(onClick = onConfirm, enabled = !isDeleting) {
                    Text(if (isDeleting) "Deleting…" else "Delete", color = Danger)
                }
            }
        }
    }
}
