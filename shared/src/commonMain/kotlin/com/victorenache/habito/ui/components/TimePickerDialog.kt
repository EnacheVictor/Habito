package com.victorenache.habito.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.victorenache.habito.ui.theme.Accent
import com.victorenache.habito.ui.theme.Canvas
import com.victorenache.habito.ui.theme.Ink
import com.victorenache.habito.ui.theme.InkFaint
import com.victorenache.habito.ui.theme.InkMuted
import com.victorenache.habito.ui.theme.SurfaceHigh
import com.victorenache.habito.ui.theme.HabitoShapes

/**
 * Material 3 time picker in a dialog, 24-hour, in the app's tokens.
 * Times in [disallowed] (minutes from midnight) can't be confirmed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerDialog(
    title: String,
    initialMinutes: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
    confirmLabel: String = "Save",
    disallowed: List<Int> = emptyList(),
    disallowedMessage: String = "Already added"
) {
    val pickerState = rememberTimePickerState(
        initialHour = initialMinutes / 60,
        initialMinute = initialMinutes % 60,
        is24Hour = true
    )
    val picked = pickerState.hour * 60 + pickerState.minute
    val isDisallowed = picked in disallowed

    BasicAlertDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .clip(HabitoShapes.Card)
                .background(SurfaceHigh)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Ink,
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
            )

            TimePicker(
                state = pickerState,
                colors = TimePickerDefaults.colors(
                    clockDialColor = Canvas,
                    clockDialSelectedContentColor = Canvas,
                    clockDialUnselectedContentColor = Ink,
                    selectorColor = Accent,
                    containerColor = SurfaceHigh,
                    timeSelectorSelectedContainerColor = Accent,
                    timeSelectorUnselectedContainerColor = Canvas,
                    timeSelectorSelectedContentColor = Canvas,
                    timeSelectorUnselectedContentColor = Ink
                )
            )

            Text(
                text = if (isDisallowed) disallowedMessage else "",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = InkMuted)
                }
                TextButton(
                    onClick = { onConfirm(picked) },
                    enabled = !isDisallowed
                ) {
                    Text(confirmLabel, color = if (isDisallowed) InkFaint else Accent)
                }
            }
        }
    }
}
