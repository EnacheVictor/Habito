package com.victorenache.habito.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.victorenache.habito.ui.theme.Canvas
import com.victorenache.habito.ui.theme.parseHexColor
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(
    onAddHabit: () -> Unit,
    viewModel: HomeViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    HomeContent(
        state = state,
        onCheckIn = viewModel::onCheckIn,
        onAddHabit = onAddHabit
    )
}

@Composable
private fun HomeContent(
    state: HomeUiState,
    onCheckIn: (Long) -> Unit,
    onAddHabit: () -> Unit
) {
    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddHabit,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onBackground
            ) {
                Text("+", style = MaterialTheme.typography.titleMedium)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp)
        ) {
            Text(
                text = "Today",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 16.dp)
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

                state.habits.isEmpty() -> EmptyState()

                else -> {
                    LazyColumn {
                        items(state.habits, key = { it.habit.id }) { item ->
                            HabitRow(
                                item = item,
                                today = state.today,
                                onCheckIn = { onCheckIn(item.habit.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitRow(
    item: HabitWithStats,
    today: Long,
    onCheckIn: () -> Unit
) {
    val habitColor = parseHexColor(item.habit.colorHex)
    val isDone = item.stats.isCompletedToday

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isDone) 0.55f else 1f)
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
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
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
                color = habitColor
            )
        }

        // The target to hit, not a labelled button.
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .then(
                    if (isDone) Modifier.background(habitColor)
                    else Modifier.border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                )
                .clickable(enabled = !isDone, onClick = onCheckIn),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isDone) "✓" else "+",
                color = if (isDone) Canvas else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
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
    item.stats.isCompletedToday && item.stats.currentStreak > 0 ->
        "${item.stats.currentStreak} days"
    else ->
        "${item.stats.currentProgress} of ${item.stats.targetProgress}"
}