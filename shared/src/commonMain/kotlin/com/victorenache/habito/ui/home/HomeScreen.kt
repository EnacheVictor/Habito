package com.victorenache.habito.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.ui.components.HabitActionSheet
import com.victorenache.habito.ui.components.ProgressRing
import com.victorenache.habito.ui.components.TodayHeader
import com.victorenache.habito.ui.theme.parseHexColor
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(
    onOpenHabitForm: (Long?) -> Unit,
    viewModel: HomeViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    HomeContent(
        state = state,
        onCheckIn = viewModel::onCheckIn,
        onOpenHabitForm = onOpenHabitForm,
        onLongPress = viewModel::onHabitLongPress,
        onArchive = viewModel::onArchiveClick,
        onDelete = viewModel::onDeleteClick,
        onDismissSheet = viewModel::onDismissSheet,
        onConfirmDelete = viewModel::onConfirmDelete,
        onCancelDelete = viewModel::onCancelDelete
    )
}

@Composable
private fun HomeContent(
    state: HomeUiState,
    onCheckIn: (Long) -> Unit,
    onOpenHabitForm: (Long?) -> Unit,
    onLongPress: (Habit) -> Unit,
    onArchive: (Habit) -> Unit,
    onDelete: (Habit) -> Unit,
    onDismissSheet: () -> Unit,
    onConfirmDelete: () -> Unit,
    onCancelDelete: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        TodayHeader(
            dateLabel = state.todayLabel,
            habits = state.habits,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            state.habits.isEmpty() -> {
                Column {
                    Text(
                        text = "Start with one habit you want to keep.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                    AddHabitRow(onClick = { onOpenHabitForm(null) })
                }
            }

            else -> {
                LazyColumn {
                    items(state.habits, key = { it.habit.id }) { item ->
                        HabitRow(
                            item = item,
                            today = state.today,
                            onCheckIn = { onCheckIn(item.habit.id) },
                            onLongPress = { onLongPress(item.habit) }
                        )
                    }
                    item {
                        AddHabitRow(onClick = { onOpenHabitForm(null) })
                    }
                }
            }
        }
    }

    state.selectedHabit?.let { habit ->
        HabitActionSheet(
            habit = habit,
            onEdit = {
                onDismissSheet()
                onOpenHabitForm(habit.id)
            },
            onArchive = { onArchive(habit) },
            onDelete = { onDelete(habit) },
            onDismiss = onDismissSheet
        )
    }

    state.habitPendingDelete?.let { habit ->
        AlertDialog(
            onDismissRequest = onCancelDelete,
            title = { Text("Delete ${habit.name}?") },
            text = { Text("This removes the habit and all its history.") },
            confirmButton = {
                TextButton(onClick = onConfirmDelete) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = onCancelDelete) { Text("Cancel") }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }
}

@Composable
private fun HabitRow(
    item: HabitWithStats,
    today: Long,
    onCheckIn: () -> Unit,
    onLongPress: () -> Unit
) {
    val habitColor = parseHexColor(item.habit.colorHex)
    val isDone = item.stats.isCompletedToday

    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = { /* detail screen, later */ },
                    onLongClick = onLongPress
                )
                .alpha(if (isDone) 0.4f else 1f)
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Icon tile, tinted with the habit's own colour.
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(
                        color = habitColor.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(text = item.habit.icon, fontSize = 19.sp)
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = item.habit.name,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = progressLabel(item),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(7.dp))

                ConsistencyRibbon(
                    completedDays = item.completedDays,
                    today = today,
                    createdEpochDay = item.createdEpochDay,
                    color = habitColor
                )
            }

            // The target to hit, not a labelled button.
            ProgressRing(
                progress = item.stats.currentProgress,
                target = item.stats.targetProgress,
                color = habitColor,
                isDone = isDone,
                onClick = onCheckIn
            )
        }
    }
}


@Composable
private fun EmptyState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "No habits yet.\nAdd your first one to get started.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
    }
}

/** e.g. "3 of 4" for counted habits, "31 days" for a running streak. */
private fun progressLabel(item: HabitWithStats): String = when {
    item.stats.isCompletedToday && item.stats.currentStreak > 0 -> {
        val n = item.stats.currentStreak
        if (n == 1) "1 day" else "$n days"
    }
    else ->
        "${item.stats.currentProgress} of ${item.stats.targetProgress}"
}

@Composable
private fun AddHabitRow(onClick: () -> Unit) {
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline,
                        shape = RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "+",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "New habit",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}