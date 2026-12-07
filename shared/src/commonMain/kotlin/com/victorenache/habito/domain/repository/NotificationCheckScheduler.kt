package com.victorenache.habito.domain.repository

/**
 * Keeps the next smart-notification check (morning comeback, weekly recap,
 * evening at-risk) scheduled from the current settings. One check at a time.
 */
interface NotificationCheckScheduler {
    /** Schedules the next check, or cancels it when every type is off. */
    suspend fun sync()

    suspend fun cancel()
}
