package com.victorenache.habito.domain.repository

/**
 * Keeps the platform's scheduled reminders in step with the habits' settings.
 * Each call schedules only the next occurrence of every reminder time.
 */
interface ReminderScheduler {
    /** Re-schedules every habit, e.g. after a reboot or time zone change. */
    suspend fun syncAll()

    /** Re-schedules one habit's reminders from its current settings. */
    suspend fun sync(habitId: Long)

    /** Removes all of a habit's reminders and any notification it is showing. */
    suspend fun cancel(habitId: Long)
}
