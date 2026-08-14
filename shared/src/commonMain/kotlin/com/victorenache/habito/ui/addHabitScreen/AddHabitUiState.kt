package com.victorenache.habito.ui.addHabitScreen

import com.victorenache.habito.domain.model.HabitFrequencyType

/**
 * Everything the add-habit form needs to render and validate.
 */
data class AddHabitUiState(
    val name: String = "",
    val icon: String = "🎯",
    val colorHex: String = "#5DCAA5",
    val frequencyType: HabitFrequencyType = HabitFrequencyType.DAILY,
    val targetCount: Int = 1,
    val isSaved: Boolean = false,
    val isEditing: Boolean = false
) {
    /** The form can only be submitted with a non-blank name. */
    val canSave: Boolean get() = name.isNotBlank()
}