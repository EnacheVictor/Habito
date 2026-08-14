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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.victorenache.habito.domain.model.HabitFrequencyType
import com.victorenache.habito.ui.theme.HabitColors
import com.victorenache.habito.ui.theme.HabitIcons
import com.victorenache.habito.ui.theme.parseHexColor
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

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

    AddHabitContent(
        state = state,
        onNameChange = viewModel::onNameChange,
        onIconChange = viewModel::onIconChange,
        onColorChange = viewModel::onColorChange,
        onFrequencyChange = viewModel::onFrequencyChange,
        onTargetCountChange = viewModel::onTargetCountChange,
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
    onSave: () -> Unit,
    onBack: () -> Unit
) {
    val accent = parseHexColor(state.colorHex)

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
                    shape = RoundedCornerShape(14.dp),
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
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HabitIcons.forEach { emoji ->
                        val selected = state.icon == emoji
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) accent.copy(alpha = 0.22f)
                                    else MaterialTheme.colorScheme.background
                                )
                                .then(
                                    if (selected)
                                        Modifier.border(1.5.dp, accent, RoundedCornerShape(12.dp))
                                    else Modifier
                                )
                                .clickable { onIconChange(emoji) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(emoji, fontSize = 19.sp)
                        }
                    }
                }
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
                                .clip(RoundedCornerShape(10.dp))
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
                            StepperButton("−", accent) {
                                onTargetCountChange(state.targetCount - 1)
                            }
                            Text(
                                text = state.targetCount.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.size(28.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            StepperButton("+", accent) {
                                onTargetCountChange(state.targetCount + 1)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

/** Live preview of how the habit will appear in the list. */
@Composable
private fun HabitPreview(
    state: AddHabitUiState,
    accent: androidx.compose.ui.graphics.Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 14.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(accent.copy(alpha = 0.18f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(state.icon, fontSize = 21.sp)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = state.name.ifBlank { "Your habit" },
                style = MaterialTheme.typography.titleMedium,
                color = if (state.name.isBlank())
                    MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = previewSubtitle(state),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box(
            modifier = Modifier
                .size(28.dp)
                .border(2.dp, accent, CircleShape)
        )
    }
}

@Composable
private fun SectionCard(
    label: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        content()
    }
}

@Composable
private fun StepperButton(
    symbol: String,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.18f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(symbol, style = MaterialTheme.typography.bodyMedium, color = accent)
    }
}

private fun labelFor(type: HabitFrequencyType): String = when (type) {
    HabitFrequencyType.DAILY -> "Every day"
    HabitFrequencyType.TIMES_PER_DAY -> "A few times a day"
    HabitFrequencyType.TIMES_PER_WEEK -> "A few times a week"
    HabitFrequencyType.SPECIFIC_DAYS -> "On selected days"
}

private fun previewSubtitle(state: AddHabitUiState): String = when (state.frequencyType) {
    HabitFrequencyType.DAILY -> "Every day"
    HabitFrequencyType.TIMES_PER_DAY -> "${state.targetCount}× per day"
    HabitFrequencyType.TIMES_PER_WEEK -> "${state.targetCount}× per week"
    HabitFrequencyType.SPECIFIC_DAYS -> "On selected days"
}

@Composable
private fun BackChevron(onClick: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.Canvas(Modifier.size(18.dp)) {
            val w = size.width
            val h = size.height
            drawLine(
                color = ink,
                start = Offset(w * 0.62f, h * 0.15f),
                end = Offset(w * 0.28f, h * 0.5f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = ink,
                start = Offset(w * 0.28f, h * 0.5f),
                end = Offset(w * 0.62f, h * 0.85f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}