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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
        topBar = {
            TopAppBar(
                title = { Text(if (state.isEditing) "Edit habit" else "New habit", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Text("←") }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            OutlinedTextField(
                value = state.name,
                onValueChange = onNameChange,
                label = { Text("Name") },
                placeholder = { Text("Read for 20 minutes") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            SectionLabel("Icon")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HabitIcons.forEach { emoji ->
                    val selected = state.icon == emoji
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) accent.copy(alpha = 0.22f)
                                else MaterialTheme.colorScheme.surface
                            )
                            .then(
                                if (selected)
                                    Modifier.border(1.5.dp, accent, RoundedCornerShape(12.dp))
                                else Modifier
                            )
                            .clickable { onIconChange(emoji) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(emoji, fontSize = 20.sp)
                    }
                }
            }

            SectionLabel("Colour")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HabitColors.forEach { hex ->
                    val selected = state.colorHex == hex
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(parseHexColor(hex))
                            .then(
                                if (selected)
                                    Modifier.border(2.dp, MaterialTheme.colorScheme.onBackground, CircleShape)
                                else Modifier
                            )
                            .clickable { onColorChange(hex) }
                    )
                }
            }

            SectionLabel("Goal")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HabitFrequencyType.entries.forEach { type ->
                    FilterChip(
                        selected = state.frequencyType == type,
                        onClick = { onFrequencyChange(type) },
                        label = { Text(labelFor(type)) }
                    )
                }
            }

            if (state.frequencyType == HabitFrequencyType.TIMES_PER_DAY ||
                state.frequencyType == HabitFrequencyType.TIMES_PER_WEEK
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = unitLabel(state.frequencyType),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    StepperButton("−") { onTargetCountChange(state.targetCount - 1) }
                    Text(
                        text = state.targetCount.toString(),
                        style = MaterialTheme.typography.titleLarge
                    )
                    StepperButton("+") { onTargetCountChange(state.targetCount + 1) }
                }
            }

            Button(
                onClick = onSave,
                enabled = state.canSave,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (state.isEditing) "Save changes" else "Create habit")
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun StepperButton(symbol: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(symbol, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun labelFor(type: HabitFrequencyType): String = when (type) {
    HabitFrequencyType.DAILY -> "Every day"
    HabitFrequencyType.TIMES_PER_DAY -> "Times per day"
    HabitFrequencyType.TIMES_PER_WEEK -> "Times per week"
    HabitFrequencyType.SPECIFIC_DAYS -> "Specific days"
}

private fun unitLabel(type: HabitFrequencyType): String = when (type) {
    HabitFrequencyType.TIMES_PER_WEEK -> "Times per week"
    else -> "Times per day"
}