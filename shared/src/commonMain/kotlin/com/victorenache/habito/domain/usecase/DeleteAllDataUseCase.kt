package com.victorenache.habito.domain.usecase

import com.victorenache.habito.domain.repository.NotificationCheckScheduler
import com.victorenache.habito.domain.repository.HabitRepository
import com.victorenache.habito.domain.repository.ReminderScheduler
import com.victorenache.habito.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.first

/** Wipes everything on this device: habits, check-ins, settings, alarms and notifications. */
class DeleteAllDataUseCase(
    private val habitRepository: HabitRepository,
    private val settingsRepository: SettingsRepository,
    private val reminderScheduler: ReminderScheduler,
    private val notificationCheckScheduler: NotificationCheckScheduler
) {

    suspend operator fun invoke() {
        // Alarms first, while the habit ids are still known.
        val habits = habitRepository.observeHabits().first() +
            habitRepository.observeArchivedHabits().first()
        habits.forEach { reminderScheduler.cancel(it.id) }
        notificationCheckScheduler.cancel()

        habitRepository.deleteAll()
        settingsRepository.clear()
    }
}
