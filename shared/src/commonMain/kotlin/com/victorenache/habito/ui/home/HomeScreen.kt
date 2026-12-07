package com.victorenache.habito.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.ui.components.HabitActionSheet
import com.victorenache.habito.ui.components.HabitIconView
import com.victorenache.habito.ui.components.HabitRowView
import com.victorenache.habito.ui.components.TodayHeader
import com.victorenache.habito.ui.platform.rememberReducedMotion
import com.victorenache.habito.ui.theme.HabitoShapes
import com.victorenache.habito.ui.theme.Ink
import com.victorenache.habito.ui.theme.InkMuted
import com.victorenache.habito.ui.theme.SurfaceHigh
import com.victorenache.habito.ui.theme.SurfaceRow
import com.victorenache.habito.ui.theme.parseHexColor
import habito.shared.generated.resources.Res
import habito.shared.generated.resources.check
import habito.shared.generated.resources.plus
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(
    onOpenHabitForm: (Long?) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: HomeViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    HomeContent(
        state = state,
        onCheckIn = viewModel::onCheckIn,
        onOpenHabitForm = onOpenHabitForm,
        onOpenHabitDetail = onOpenHabitDetail,
        onOpenSettings = onOpenSettings,
        onLongPress = viewModel::onHabitLongPress,
        onArchive = viewModel::onArchiveClick,
        onDelete = viewModel::onDeleteClick,
        onDismissSheet = viewModel::onDismissSheet,
        onConfirmDelete = viewModel::onConfirmDelete,
        onCancelDelete = viewModel::onCancelDelete,
        onMilestoneDismiss = viewModel::onMilestoneDismiss
    )
}

@Composable
private fun HomeContent(
    state: HomeUiState,
    onCheckIn: (Long) -> Unit,
    onOpenHabitForm: (Long?) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onLongPress: (Habit) -> Unit,
    onArchive: (Habit) -> Unit,
    onDelete: (Habit) -> Unit,
    onDismissSheet: () -> Unit,
    onConfirmDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    onMilestoneDismiss: () -> Unit
) {
    val reducedMotion = rememberReducedMotion()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp)
        ) {
            TodayHeader(
                dateLabel = state.todayLabel,
                done = state.completedCount,
                total = state.totalCount,
                headline = state.headline,
                onOpenSettings = onOpenSettings,
                modifier = Modifier.padding(bottom = 20.dp)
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
                    NewHabitRow(onClick = { onOpenHabitForm(null) })
                }

                else -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.sections.forEach { section ->
                            item(key = "section-${section.section.name}") {
                                Text(
                                    text = section.section.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted,
                                    modifier = rowMotion(reducedMotion)
                                        .padding(top = 12.dp, bottom = 2.dp)
                                )
                            }
                            items(section.habits, key = { it.habit.id }) { item ->
                                HabitRow(
                                    item = item,
                                    reducedMotion = reducedMotion,
                                    onCheckIn = { onCheckIn(item.habit.id) },
                                    onLongPress = { onLongPress(item.habit) },
                                    onOpenDetail = { onOpenHabitDetail(item.habit.id) },
                                    modifier = rowMotion(reducedMotion)
                                )
                            }
                        }
                        item(key = "new-habit") {
                            NewHabitRow(
                                onClick = { onOpenHabitForm(null) },
                                modifier = rowMotion(reducedMotion)
                            )
                        }
                    }
                }
            }
        }

        MilestoneBanner(
            message = state.milestone,
            onDismiss = onMilestoneDismiss,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp)
        )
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

/** Rows slide to their new place when a habit completes; still with reduced motion. */
private fun LazyItemScope.rowMotion(reducedMotion: Boolean): Modifier =
    if (reducedMotion) {
        Modifier.animateItem(fadeInSpec = null, placementSpec = null, fadeOutSpec = null)
    } else {
        Modifier.animateItem()
    }

/**
 * One habit. The row's background fills from the left with the habit colour,
 * as wide as today's progress (the week's, for weekly habits). Tap opens
 * Detail, long press the action sheet, and the plus circle checks in.
 */
@Composable
private fun HabitRow(
    item: HabitWithStats,
    reducedMotion: Boolean,
    onCheckIn: () -> Unit,
    onLongPress: () -> Unit,
    onOpenDetail: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    HabitRowView(
        iconKey = item.habit.icon,
        name = item.habit.name,
        subtitle = item.subtitle,
        color = parseHexColor(item.habit.colorHex),
        fraction = item.fraction,
        doneToday = item.stats.isCompletedToday,
        goalMet = TodayPresenter.isGoalMet(item.habit, item.stats),
        modifier = modifier,
        reducedMotion = reducedMotion,
        onClick = onOpenDetail,
        onLongClick = onLongPress,
        onCheckIn = {
            // Light tick for a check-in, a firmer one when it completes the goal.
            haptics.performHapticFeedback(
                if (TodayPresenter.checkInCompletes(item.stats)) HapticFeedbackType.Confirm
                else HapticFeedbackType.TextHandleMove
            )
            onCheckIn()
        }
    )
}

/** A plain text row: no card. */
@Composable
private fun NewHabitRow(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(HabitoShapes.Row)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            painter = painterResource(Res.drawable.plus),
            contentDescription = null,
            tint = InkMuted,
            modifier = Modifier.size(21.dp)
        )
        Text(
            text = "New habit",
            style = MaterialTheme.typography.bodyMedium,
            color = InkMuted
        )
    }
}

/**
 * A short celebration after the check-in that reaches a streak milestone.
 * Slides up in the habit's colour and leaves on its own; a tap dismisses it.
 */
@Composable
private fun MilestoneBanner(
    message: MilestoneMessage?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Keep showing the last message while the exit animation runs.
    val shown = rememberLast(message)

    AnimatedVisibility(
        visible = message != null,
        enter = slideInVertically { it / 2 } + fadeIn() + scaleIn(initialScale = 0.92f),
        exit = slideOutVertically { it / 2 } + fadeOut(),
        modifier = modifier
    ) {
        val current = shown ?: return@AnimatedVisibility
        val habitColor = parseHexColor(current.colorHex)
        // Looks like a completed habit row, raised: fully filled, no spine.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(HabitoShapes.Row)
                .background(SurfaceHigh)
                .background(habitColor.copy(alpha = 0.20f))
                .clickable(onClick = onDismiss)
                .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            HabitIconView(key = current.iconKey, tint = habitColor)
            Column {
                Text(
                    text = current.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = habitColor
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${current.habitName} · ${current.note}",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
        }
    }
}

/** The most recent non-null [value], so exit animations keep their content. */
@Composable
private fun <T : Any> rememberLast(value: T?): T? {
    val holder = remember { arrayOfNulls<Any>(1) }
    if (value != null) holder[0] = value
    @Suppress("UNCHECKED_CAST")
    return holder[0] as T?
}

