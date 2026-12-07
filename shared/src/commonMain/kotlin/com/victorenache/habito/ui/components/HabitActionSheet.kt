package com.victorenache.habito.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.victorenache.habito.domain.model.Habit
import kotlinx.coroutines.launch
import com.victorenache.habito.ui.theme.parseHexColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitActionSheet(
    habit: Habit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()

    /** Slides the sheet away first, then runs the action. */
    fun dismissThen(action: () -> Unit) {
        scope.launch {
            sheetState.hide()
            onDismiss()
            action()
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(bottom = 32.dp)) {
            Row(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HabitIconView(key = habit.icon, tint = parseHexColor(habit.colorHex))
                Text(habit.name, style = MaterialTheme.typography.titleMedium)
            }

            SheetAction("Edit habit") { dismissThen(onEdit) }
            SheetAction("Archive") { dismissThen(onArchive) }
            SheetAction(
                label = "Delete",
                tint = MaterialTheme.colorScheme.error
            ) { dismissThen(onDelete) }
        }
    }
}

@Composable
private fun SheetAction(
    label: String,
    tint: Color = Color.Unspecified,
    onClick: () -> Unit
) {
    Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        color = if (tint == Color.Unspecified) MaterialTheme.colorScheme.onBackground else tint,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 16.dp)
    )
}