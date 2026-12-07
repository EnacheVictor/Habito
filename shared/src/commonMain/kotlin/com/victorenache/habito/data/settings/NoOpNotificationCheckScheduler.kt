package com.victorenache.habito.data.settings

import com.victorenache.habito.domain.repository.NotificationCheckScheduler

/** For platforms without notifications yet (iOS, desktop). */
class NoOpNotificationCheckScheduler : NotificationCheckScheduler {
    override suspend fun sync() = Unit
    override suspend fun cancel() = Unit
}
