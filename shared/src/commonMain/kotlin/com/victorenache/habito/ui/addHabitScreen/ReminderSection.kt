package com.victorenache.habito.ui.addHabitScreen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.victorenache.habito.ui.components.SectionCard
import com.victorenache.habito.ui.components.TimePickerDialog
import com.victorenache.habito.ui.theme.Accent
import com.victorenache.habito.ui.theme.Canvas
import com.victorenache.habito.ui.theme.Hairline
import com.victorenache.habito.ui.theme.Ink
import com.victorenache.habito.ui.theme.InkFaint
import com.victorenache.habito.ui.theme.InkMuted
import com.victorenache.habito.ui.theme.SurfaceHigh
import habito.shared.generated.resources.Res
import habito.shared.generated.resources.plus
import habito.shared.generated.resources.x
import org.jetbrains.compose.resources.painterResource
import com.victorenache.habito.ui.theme.HabitoShapes

/** Why reminders may not work as set, shown as a note on the card. */
enum class ReminderNotice { NOTIFICATIONS_OFF, MAY_BE_LATE }

/**
 * "Reminders" card: an on/off toggle, then the sorted times and an "Add time" row.
 * Reminders are app UI, so they use [Accent] rather than the habit's colour.
 */
@Composable
internal fun ReminderSection(
    state: AddHabitUiState,
    onToggle: (Boolean) -> Unit,
    onAddTime: () -> Unit,
    onRemoveTime: (Int) -> Unit,
    notice: ReminderNotice?,
    onOpenNotificationSettings: () -> Unit
) {
    SectionCard("Reminders") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(HabitoShapes.Control)
                    .clickable { onToggle(!state.reminderEnabled) }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Remind me",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ink,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = state.reminderEnabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Canvas,
                        checkedTrackColor = Accent,
                        checkedBorderColor = Accent,
                        uncheckedThumbColor = InkFaint,
                        uncheckedTrackColor = Canvas,
                        uncheckedBorderColor = Hairline
                    )
                )
            }

            if (state.reminderEnabled) {
                state.reminderTimes.forEach { minutes ->
                    ReminderTimeRow(minutes = minutes, onRemove = { onRemoveTime(minutes) })
                }

                if (state.canAddReminder) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(HabitoShapes.Control)
                            .clickable(onClick = onAddTime)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.plus),
                            contentDescription = null,
                            tint = Accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Add time",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Accent
                        )
                    }
                } else {
                    Text(
                        text = "Up to ${AddHabitUiState.MAX_REMINDERS} reminders",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkFaint,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                    )
                }

                notice?.let { ReminderNoticeText(it, onOpenNotificationSettings) }
            }
        }
    }
}

/** A quiet note instead of asking again after the user declined. */
@Composable
private fun ReminderNoticeText(notice: ReminderNotice, onOpenNotificationSettings: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        Text(
            text = when (notice) {
                ReminderNotice.NOTIFICATIONS_OFF -> "Notifications are off, so reminders won't show."
                ReminderNotice.MAY_BE_LATE -> "Reminders may arrive up to 10 minutes late."
            },
            style = MaterialTheme.typography.bodySmall,
            color = InkMuted
        )
        if (notice == ReminderNotice.NOTIFICATIONS_OFF) {
            Text(
                text = "Open settings",
                style = MaterialTheme.typography.bodySmall,
                color = Accent,
                modifier = Modifier
                    .clip(HabitoShapes.Small)
                    .clickable(onClick = onOpenNotificationSettings)
                    .padding(vertical = 6.dp)
            )
        }
    }
}

/** Asked once, after notifications are allowed, when exact alarms aren't. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExactTimingDialog(onAllow: () -> Unit, onDecline: () -> Unit) {
    BasicAlertDialog(onDismissRequest = onDecline) {
        Column(
            modifier = Modifier
                .clip(HabitoShapes.Card)
                .background(SurfaceHigh)
                .padding(20.dp)
        ) {
            Text(
                text = "Reminders can arrive up to 10 minutes late. Allow exact timing?",
                style = MaterialTheme.typography.bodyMedium,
                color = Ink
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDecline) {
                    Text("Not now", color = InkMuted)
                }
                TextButton(onClick = onAllow) {
                    Text("Allow", color = Accent)
                }
            }
        }
    }
}

@Composable
private fun ReminderTimeRow(minutes: Int, onRemove: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HabitoShapes.Control)
            .background(Canvas)
            .padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = formatTimeOfDay(minutes),
            style = MaterialTheme.typography.bodyMedium,
            color = Ink,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(Res.drawable.x),
                contentDescription = "Remove ${formatTimeOfDay(minutes)}",
                tint = InkMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/** The shared time picker, set up for adding a reminder time. */
@Composable
internal fun ReminderTimePickerDialog(
    initialMinutes: Int,
    existingTimes: List<Int>,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    TimePickerDialog(
        title = "Reminder time",
        initialMinutes = initialMinutes,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        confirmLabel = "Add",
        disallowed = existingTimes
    )
}
