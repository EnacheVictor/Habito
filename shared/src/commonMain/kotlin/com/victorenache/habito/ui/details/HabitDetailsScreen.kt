package com.victorenache.habito.ui.details

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.domain.model.HabitEntry
import com.victorenache.habito.domain.model.HabitFrequencyType
import com.victorenache.habito.domain.model.HabitStats
import com.victorenache.habito.domain.model.StreakUnit
import com.victorenache.habito.ui.components.BackChevron
import com.victorenache.habito.ui.theme.parseHexColor
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import com.victorenache.habito.ui.theme.asNumbers
import com.victorenache.habito.ui.components.HabitIconView
import androidx.compose.material3.Icon
import com.victorenache.habito.ui.theme.HabitoShapes
import com.victorenache.habito.ui.theme.InkMuted
import com.victorenache.habito.ui.theme.SurfaceLow
import habito.shared.generated.resources.Res
import habito.shared.generated.resources.ellipsis
import org.jetbrains.compose.resources.painterResource

@Composable
fun HabitDetailScreen(
    habitId: Long,
    onBack: () -> Unit,
    viewModel: HabitDetailViewModel = koinViewModel { parametersOf(habitId) }
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val habit = state.habit
    val visibleMonth by viewModel.visibleMonth.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp)
    ) {
        DetailTopBar(
            habit = habit,
            onBack = onBack,
            onMore = { /* action sheet, later */ }
        )

        if (habit != null && state.stats != null) {
            Spacer(Modifier.height(16.dp))
            StreakCards(
                stats = state.stats!!,
                color = parseHexColor(habit.colorHex)
            )
            Spacer(Modifier.height(10.dp))
            MonthCalendar(
                monthStart = visibleMonth,
                today = state.today,
                countByDay = state.entries.associate { it.epochDay to it.count },
                targetPerDay = if (habit.frequencyType == HabitFrequencyType.TIMES_PER_WEEK) 1
                else habit.targetCount,
                color = parseHexColor(habit.colorHex),
                onPrevMonth = viewModel::onPrevMonth,
                onNextMonth = viewModel::onNextMonth,
                onDayClick = viewModel::onDayClick,
                weekStartsOn = state.weekStartsOn
            )
            Spacer(Modifier.height(10.dp))
            StatsRow(
                stats = state.stats!!,
                entries = state.entries,
                weekDone = state.weekDone,
                weekTarget = state.weekTarget
            )
        }
    }
}

@Composable
private fun DetailTopBar(
    habit: Habit?,
    onBack: () -> Unit,
    onMore: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BackChevron(onClick = onBack)

        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (habit != null) {
                HabitIconView(key = habit.icon, tint = parseHexColor(habit.colorHex))
                Spacer(Modifier.size(9.dp))
                Text(
                    text = habit.name,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable(onClick = onMore),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(Res.drawable.ellipsis),
                contentDescription = "More",
                tint = InkMuted,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun StreakCards(stats: HabitStats, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatCard(
            value = stats.currentStreak.toString(),
            label = when (stats.streakUnit) {
                StreakUnit.WEEK -> "current weekly streak"
                StreakUnit.DAY -> "current daily streak"
            },
            valueColor = color,
            modifier = Modifier.weight(1f)
        )
        StatCard(
            value = stats.longestStreak.toString(),
            label = when (stats.streakUnit) {
                StreakUnit.WEEK -> "best weekly streak"
                StreakUnit.DAY -> "best daily streak"
            },
            valueColor = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StatCard(
    value: String,
    label: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(HabitoShapes.Card)
            .background(SurfaceLow)
            .padding(16.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.displaySmall.asNumbers(),
            color = valueColor
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StatsRow(
    stats: HabitStats,
    entries: List<HabitEntry>,
    weekDone: Int,
    weekTarget: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HabitoShapes.Card)
            .background(SurfaceLow)
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        SmallStat(
            value = "${(stats.completionRate * 100).toInt()}%",
            label = "consistency"
        )
        SmallStat(
            value = entries.sumOf { it.count }.toString(),
            label = "check-ins"
        )
        SmallStat(
            value = "$weekDone/$weekTarget",
            label = "this week"
        )
    }
}

@Composable
private fun SmallStat(value: String, label: String) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.asNumbers()
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}