package com.victorenache.habito.reminders

import android.app.PendingIntent
import android.content.Context
import com.victorenache.habito.domain.repository.NotificationCheckScheduler
import com.victorenache.habito.domain.repository.SettingsRepository
import com.victorenache.habito.domain.usecase.NotificationCheckUseCase
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * One alarm at a time for the next smart-notification check (morning comeback,
 * weekly recap or evening check). [NotificationCheckReceiver] schedules the
 * following one when it fires. Checks that fall on the same minute share one
 * alarm, so they can never produce two notifications at once.
 *
 * Settings are injected lazily: the settings repository calls [sync] itself
 * whenever a notification setting changes, so constructing both eagerly would loop.
 */
class AndroidNotificationCheckScheduler(
    private val context: Context
) : NotificationCheckScheduler, KoinComponent {

    private val settingsRepository: SettingsRepository by inject()
    private val notificationCheck: NotificationCheckUseCase by inject()
    private val alarmTimer = AlarmTimer(context)

    override suspend fun sync() = syncAfter(Clock.System.now())

    /**
     * Schedules the first check strictly after [after]. The receiver passes the
     * time the alarm was due, so an early or repeated broadcast never re-arms
     * the check that just ran.
     */
    suspend fun syncAfter(after: Instant) {
        cancelAlarm()
        val settings = settingsRepository.settings.first()
        val now = Clock.System.now()
        val from = if (after > now) after else now
        val next = notificationCheck.nextCheck(settings, from, TimeZone.currentSystemDefault()) ?: return

        val alarm = ReminderIntents.checkAlarm(
            context, next.slots, next.at.toEpochMilliseconds(), PendingIntent.FLAG_UPDATE_CURRENT
        ) ?: return
        alarmTimer.set(next.at.toEpochMilliseconds(), alarm)
    }

    override suspend fun cancel() {
        cancelAlarm()
        ReminderNotifications.cancelCheckNotification(context)
    }

    private fun cancelAlarm() {
        ReminderIntents.checkAlarm(context, emptySet(), 0L, PendingIntent.FLAG_NO_CREATE)
            ?.let(alarmTimer::cancel)
    }
}
