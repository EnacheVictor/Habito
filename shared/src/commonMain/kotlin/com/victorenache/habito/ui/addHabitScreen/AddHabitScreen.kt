package com.victorenache.habito.ui.addHabitScreen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.victorenache.habito.domain.model.HabitFrequencyType
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AddHabitScreen(
    onDone: () -> Unit,
    viewModel: AddHabitViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Leave the screen once the habit has been stored.
    LaunchedEffect(state.isSaved) {
        if (state.isSaved) onDone()
    }

    AddHabitContent(
        state = state,
        onNameChange = viewModel::onNameChange,
        onIconChange = viewModel::onIconChange,
        onFrequencyChange = viewModel::onFrequencyChange,
        onTargetCountChange = viewModel::onTargetCountChange,
        onSave = viewModel::onSave,
        onBack = onDone
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddHabitContent(
    state: AddHabitUiState,
    onNameChange: (String) -> Unit,
    onIconChange: (String) -> Unit,
    onFrequencyChange: (HabitFrequencyType) -> Unit,
    onTargetCountChange: (Int) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("New habit") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text("←")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            OutlinedTextField(
                value = state.name,
                onValueChange = onNameChange,
                label = { Text("Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = state.icon,
                onValueChange = { if (it.length <= 2) onIconChange(it) },
                label = { Text("Icon") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Goal", style = MaterialTheme.typography.titleSmall)

                HabitFrequencyType.entries.forEach { type ->
                    FilterChip(
                        selected = state.frequencyType == type,
                        onClick = { onFrequencyChange(type) },
                        label = { Text(labelFor(type)) },
                        colors = FilterChipDefaults.filterChipColors()
                    )
                }
            }

            // Target only matters for the two counted types.
            if (state.frequencyType == HabitFrequencyType.TIMES_PER_DAY ||
                state.frequencyType == HabitFrequencyType.TIMES_PER_WEEK
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("How many times?", style = MaterialTheme.typography.bodyLarge)
                    Button(onClick = { onTargetCountChange(state.targetCount - 1) }) {
                        Text("-")
                    }
                    Text(
                        text = state.targetCount.toString(),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Button(onClick = { onTargetCountChange(state.targetCount + 1) }) {
                        Text("+")
                    }
                }
            }

            Button(
                onClick = onSave,
                enabled = state.canSave,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Create habit")
            }
        }
    }
}

private fun labelFor(type: HabitFrequencyType): String = when (type) {
    HabitFrequencyType.DAILY -> "Every day"
    HabitFrequencyType.TIMES_PER_DAY -> "X times per day"
    HabitFrequencyType.TIMES_PER_WEEK -> "X times per week"
    HabitFrequencyType.SPECIFIC_DAYS -> "Specific days"
}