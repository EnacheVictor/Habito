package com.victorenache.habito.ui.addHabitScreen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.victorenache.habito.domain.model.HabitFrequencyType
import com.victorenache.habito.ui.components.BackChevron
import com.victorenache.habito.ui.components.SectionCard
import com.victorenache.habito.ui.platform.NotificationChannelKind
import com.victorenache.habito.ui.platform.rememberReminderPermissions
import com.victorenache.habito.ui.theme.HabitColors
import com.victorenache.habito.ui.theme.HabitIcon
import com.victorenache.habito.ui.theme.InkMuted
import com.victorenache.habito.ui.components.HabitIconView
import androidx.compose.ui.graphics.Color
import com.victorenache.habito.ui.theme.parseHexColor
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import com.victorenache.habito.domain.model.Habit
import com.victorenache.habito.domain.model.HabitStats
import com.victorenache.habito.ui.components.HabitRowView
import com.victorenache.habito.ui.home.TodayPresenter
import com.victorenache.habito.ui.theme.HabitoShapes
import androidx.compose.material3.Icon
import habito.shared.generated.resources.Res
import habito.shared.generated.resources.minus
import habito.shared.generated.resources.plus
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

@Composable
fun AddHabitScreen(
    habitId: Long?,
    onDone: () -> Unit,
    viewModel: AddHabitViewModel = koinViewModel { parametersOf(habitId) }
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.isSaved) {
        if (state.isSaved) onDone()
    }

    // Permissions are asked in context: only when reminders are switched on.
    val permissions = rememberReminderPermissions()
    var showExactPrompt by rememberSaveable { mutableStateOf(false) }

    if (showExactPrompt) {
        ExactTimingDialog(
            onAllow = {
                permissions.dismissExactPrompt()
                permissions.openExactAlarmSettings()
                showExactPrompt = false
            },
            onDecline = {
                permissions.dismissExactPrompt()
                showExactPrompt = false
            }
        )
    }

    AddHabitContent(
        state = state,
        onNameChange = viewModel::onNameChange,
        onIconChange = viewModel::onIconChange,
        onColorChange = viewModel::onColorChange,
        onFrequencyChange = viewModel::onFrequencyChange,
        onTargetCountChange = viewModel::onTargetCountChange,
        onReminderToggle = { enabled ->
            viewModel.onReminderToggle(enabled)
            if (enabled) {
                permissions.requestNotifications { granted ->
                    if (granted && !permissions.exactAlarmsAllowed && !permissions.exactPromptDismissed) {
                        showExactPrompt = true
                    }
                }
            }
        },
        onAddReminderTime = viewModel::onAddReminderTime,
        onRemoveReminderTime = viewModel::onRemoveReminderTime,
        reminderNotice = when {
            !permissions.notificationsGranted -> ReminderNotice.NOTIFICATIONS_OFF
            NotificationChannelKind.REMINDERS !in permissions.enabledChannels -> ReminderNotice.NOTIFICATIONS_OFF
            !permissions.exactAlarmsAllowed -> ReminderNotice.MAY_BE_LATE
            else -> null
        },
        onOpenNotificationSettings = {
            // App-level switch first; otherwise only the Reminders channel is off.
            if (!permissions.notificationsGranted) permissions.openNotificationSettings()
            else permissions.openChannelSettings(NotificationChannelKind.REMINDERS)
        },
        onSave = viewModel::onSave,
        onBack = onDone
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddHabitContent(
    state: AddHabitUiState,
    onNameChange: (String) -> Unit,
    onIconChange: (String) -> Unit,
    onColorChange: (String) -> Unit,
    onFrequencyChange: (HabitFrequencyType) -> Unit,
    onTargetCountChange: (Int) -> Unit,
    onReminderToggle: (Boolean) -> Unit,
    onAddReminderTime: (Int) -> Unit,
    onRemoveReminderTime: (Int) -> Unit,
    reminderNotice: ReminderNotice?,
    onOpenNotificationSettings: () -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit
) {
    val accent = parseHexColor(state.colorHex)
    var showTimePicker by rememberSaveable { mutableStateOf(false) }

    if (showTimePicker) {
        ReminderTimePickerDialog(
            initialMinutes = suggestedReminderTime(state.reminderTimes),
            existingTimes = state.reminderTimes,
            onConfirm = { minutes ->
                onAddReminderTime(minutes)
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BackChevron(onClick = onBack)
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(16.dp)
            ) {
                Button(
                    onClick = onSave,
                    enabled = state.canSave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = HabitoShapes.Row,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = MaterialTheme.colorScheme.background
                    )
                ) {
                    Text(
                        text = if (state.isEditing) "Save changes" else "Create habit",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HabitPreview(state = state, accent = accent)

            SectionCard("Name") {
                BasicTextField(
                    value = state.name,
                    onValueChange = onNameChange,
                    singleLine = true,
                    textStyle = LocalTextStyle.current.copy(
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 16.sp
                    ),
                    cursorBrush = SolidColor(accent),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        if (state.name.isEmpty()) {
                            Text(
                                text = "Ex: Read for 20 minutes",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        inner()
                    }
                )
            }

            SectionCard("Icon") {
                IconGrid(selected = state.icon, accent = accent, onSelect = onIconChange)
            }

            SectionCard("Colour") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    HabitColors.forEach { hex ->
                        val selected = state.colorHex == hex
                        Box(
                            modifier = Modifier.size(34.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .border(
                                            1.5.dp,
                                            parseHexColor(hex),
                                            CircleShape
                                        )
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(if (selected) 24.dp else 30.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(hex))
                                    .clickable { onColorChange(hex) }
                            )
                        }
                    }
                }
            }

            SectionCard("Goal") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HabitFrequencyType.entries.forEach { type ->
                        val selected = state.frequencyType == type
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(HabitoShapes.Control)
                                .background(
                                    if (selected) accent.copy(alpha = 0.15f)
                                    else MaterialTheme.colorScheme.background
                                )
                                .clickable { onFrequencyChange(type) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (selected) Modifier.background(accent)
                                        else Modifier.border(
                                            1.dp,
                                            MaterialTheme.colorScheme.outline,
                                            CircleShape
                                        )
                                    )
                            )
                            Text(
                                text = labelFor(type),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    if (state.frequencyType == HabitFrequencyType.TIMES_PER_DAY ||
                        state.frequencyType == HabitFrequencyType.TIMES_PER_WEEK
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "How many times",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            StepperButton(Res.drawable.minus, "Fewer", accent) {
                                onTargetCountChange(state.targetCount - 1)
                            }
                            Text(
                                text = state.targetCount.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.size(28.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            StepperButton(Res.drawable.plus, "More", accent) {
                                onTargetCountChange(state.targetCount + 1)
                            }
                        }
                    }
                }
            }

            ReminderSection(
                state = state,
                onToggle = onReminderToggle,
                onAddTime = { showTimePicker = true },
                onRemoveTime = onRemoveReminderTime,
                notice = reminderNotice,
                onOpenNotificationSettings = onOpenNotificationSettings
            )

            Spacer(Modifier.height(8.dp))
        }
    }
}

/**
 * Every habit icon in a six-column grid. The selected one sits on a 15%
 * habit-colour circle and takes the habit colour; the rest stay muted.
 */
@Composable
private fun IconGrid(
    selected: String,
    accent: androidx.compose.ui.graphics.Color,
    onSelect: (String) -> Unit
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        maxItemsInEachRow = ICON_COLUMNS,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        HabitIcon.keys.forEach { key ->
            val isSelected = key == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) accent.copy(alpha = 0.15f) else Color.Transparent)
                        .clickable { onSelect(key) },
                    contentAlignment = Alignment.Center
                ) {
                    HabitIconView(key = key, tint = if (isSelected) accent else InkMuted)
                }
            }
        }
    }
}

private const val ICON_COLUMNS = 6

/**
 * Live preview: the exact Today row (shared [HabitRowView]) at 0%, as the
 * habit will first appear. Static: nothing in it reacts to touch.
 */
@Composable
private fun HabitPreview(
    state: AddHabitUiState,
    accent: androidx.compose.ui.graphics.Color
) {
    val habit = Habit(
        id = 0,
        name = state.name.ifBlank { "Your habit" },
        icon = state.icon,
        colorHex = state.colorHex,
        frequencyType = state.frequencyType,
        targetCount = state.targetCount,
        reminderEnabled = state.reminderEnabled,
        reminderTimes = state.reminderTimes,
        createdAt = 0
    )
    val counted = state.frequencyType == HabitFrequencyType.TIMES_PER_DAY ||
        state.frequencyType == HabitFrequencyType.TIMES_PER_WEEK
    val empty = HabitStats(
        currentStreak = 0,
        longestStreak = 0,
        isCompletedToday = false,
        currentProgress = 0,
        targetProgress = if (counted) state.targetCount else 1,
        completionRate = 0f
    )
    HabitRowView(
        iconKey = habit.icon,
        name = habit.name,
        // Minute -1: every reminder is still "next", so the earliest shows, like a fresh day.
        subtitle = TodayPresenter.subtitle(habit, empty, minutesIntoDay = -1),
        color = accent,
        fraction = 0f,
        doneToday = false,
        goalMet = false
    )
}

@Composable
private fun StepperButton(
    icon: DrawableResource,
    description: String,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.16f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = description,
            tint = accent,
            modifier = Modifier.size(18.dp)
        )
    }
}

private fun labelFor(type: HabitFrequencyType): String = when (type) {
    HabitFrequencyType.DAILY -> "Every day"
    HabitFrequencyType.TIMES_PER_DAY -> "A few times a day"
    HabitFrequencyType.TIMES_PER_WEEK -> "A few times a week"
    HabitFrequencyType.SPECIFIC_DAYS -> "On selected days"
}


/** 09:00 for the first reminder, otherwise an hour after the latest one. */
private fun suggestedReminderTime(times: List<Int>): Int {
    if (times.isEmpty()) return AddHabitUiState.DEFAULT_REMINDER_MINUTES
    var candidate = (times.max() + 60) % MINUTES_PER_DAY
    while (candidate in times) candidate = (candidate + 60) % MINUTES_PER_DAY
    return candidate
}

private const val MINUTES_PER_DAY = 24 * 60