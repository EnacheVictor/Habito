package com.victorenache.habito.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.domain.model.HabitFrequencyType
import com.victorenache.habito.ui.components.HabitActionSheet
import com.victorenache.habito.ui.components.ProgressRing
import com.victorenache.habito.ui.components.TodayHeader
import com.victorenache.habito.ui.theme.parseHexColor
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(
    onOpenHabitForm: (Long?) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    viewModel: HomeViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    HomeContent(
        state = state,
        onCheckIn = viewModel::onCheckIn,
        onOpenHabitForm = onOpenHabitForm,
        onOpenHabitDetail =  onOpenHabitDetail,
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
    onOpenHabitDetail: (Long) -> Unit,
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
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.habits, key = { it.habit.id }) { item ->
                        HabitRow(
                            item = item,
                            onCheckIn = { onCheckIn(item.habit.id) },
                            onLongPress = { onLongPress(item.habit) },
                            onOpenDetail = onOpenHabitDetail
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HabitRow(
    item: HabitWithStats,
    onCheckIn: () -> Unit,
    onLongPress: () -> Unit,
    onOpenDetail: (Long) -> Unit
    ) {
    val habitColor = parseHexColor(item.habit.colorHex)
    val isDone = item.stats.isCompletedToday
    val accent = if (isDone) MaterialTheme.colorScheme.outline else habitColor

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .combinedClickable(
                onClick = { onOpenDetail(item.habit.id) },
                onLongClick = onLongPress
            )
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Color spine: the habit's identity, on the card itself.
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(accent)
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = if (isDone) 0.10f else 0.20f)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = item.habit.icon, fontSize = 19.sp)
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.habit.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitleFor(item),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!isDone) {
                    Text(
                        text = "${item.stats.currentProgress}/${item.stats.targetProgress}",
                        style = MaterialTheme.typography.bodySmall,
                        color = habitColor
                    )
                }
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
}

/** e.g. "4× per week" or "Every day · 12 day streak" */
private fun subtitleFor(item: HabitWithStats): String {
    val frequency = when (item.habit.frequencyType) {
        HabitFrequencyType.DAILY -> "Every day"
        HabitFrequencyType.TIMES_PER_DAY -> "${item.habit.targetCount}× per day"
        HabitFrequencyType.TIMES_PER_WEEK -> "${item.habit.targetCount}× per week"
        HabitFrequencyType.SPECIFIC_DAYS -> "On selected days"
    }
    val streak = item.stats.currentStreak
    return if (streak > 0) {
        val unit = if (streak == 1) "day" else "days"
        "$frequency · $streak $unit"
    } else {
        frequency
    }
}


@Composable
private fun AddHabitRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Empty spine keeps this row aligned with the habit cards.
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.outline)
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "+",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "Add a habit",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}