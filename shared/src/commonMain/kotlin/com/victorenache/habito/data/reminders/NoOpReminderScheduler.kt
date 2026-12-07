package com.victorenache.habito.data.reminders

import com.victorenache.habito.domain.repository.ReminderScheduler

/** For platforms without reminders yet (iOS, desktop). */
class NoOpReminderScheduler : ReminderScheduler {
    override suspend fun syncAll() = Unit
    override suspend fun sync(habitId: Long) = Unit
    override suspend fun cancel(habitId: Long) = Unit
}
