package com.victorenache.habito.ui.addHabitScreen

import com.victorenache.habito.domain.model.HabitFrequencyType
import com.victorenache.habito.domain.model.HabitIconKeys

/**
 * Everything the add-habit form needs to render and validate.
 */
data class AddHabitUiState(
    val name: String = "",
    val icon: String = HabitIconKeys.DEFAULT,
    val colorHex: String = "#5DCAA5",
    val frequencyType: HabitFrequencyType = HabitFrequencyType.DAILY,
    val targetCount: Int = 1,
    val reminderEnabled: Boolean = false,
    /** Minutes from midnight, sorted and unique. */
    val reminderTimes: List<Int> = emptyList(),
    val isSaved: Boolean = false,
    val isEditing: Boolean = false
) {
    /** The form can only be submitted with a non-blank name. */
    val canSave: Boolean get() = name.isNotBlank()

    val canAddReminder: Boolean get() = reminderTimes.size < MAX_REMINDERS

    companion object {
        const val MAX_REMINDERS = 5
        const val DEFAULT_REMINDER_MINUTES = 9 * 60
    }
}

/** Formats minutes from midnight as 24-hour "HH:mm". */
fun formatTimeOfDay(minutes: Int): String {
    val hours = (minutes / 60).toString().padStart(2, '0')
    val mins = (minutes % 60).toString().padStart(2, '0')
    return "$hours:$mins"
}
