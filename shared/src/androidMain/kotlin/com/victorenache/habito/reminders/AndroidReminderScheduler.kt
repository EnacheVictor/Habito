package com.victorenache.habito.reminders

import android.app.PendingIntent
import android.content.Context
import com.victorenache.habito.data.local.HabitDao
import com.victorenache.habito.data.repository.toDomain
import com.victorenache.habito.domain.repository.ReminderScheduler
import com.victorenache.habito.domain.usecase.ReminderTimeCalculator
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

/**
 * Schedules reminders with AlarmManager: only the next occurrence of each
 * reminder time. [ReminderAlarmReceiver] schedules the following one when it fires.
 *
 * Reads habits from [HabitDao] rather than the repository, because the
 * repository itself depends on this scheduler.
 */
class AndroidReminderScheduler(
    private val context: Context,
    private val habitDao: HabitDao,
    private val timeCalculator: ReminderTimeCalculator
) : ReminderScheduler {

    private val alarmTimer = AlarmTimer(context)

    override suspend fun syncAll() {
        habitDao.observeAll().first().forEach { sync(it.id) }
        // Archived habits keep no alarms.
        habitDao.observeArchived().first().forEach { cancelSlots(it.id) }
    }

    override suspend fun sync(habitId: Long) {
        cancelSlots(habitId)

        val habit = habitDao.observeById(habitId).first()?.toDomain() ?: return
        if (habit.isArchived || !habit.reminderEnabled) return

        val now = Clock.System.now()
        val zone = TimeZone.currentSystemDefault()
        habit.reminderTimes.take(ReminderIntents.MAX_SLOTS).forEachIndexed { slot, minute ->
            val next = timeCalculator.nextOccurrence(habit, minute, now, zone) ?: return@forEachIndexed
            val alarm = ReminderIntents.alarm(
                context, habitId, slot, PendingIntent.FLAG_UPDATE_CURRENT
            ) ?: return@forEachIndexed
            alarmTimer.set(next.toEpochMilliseconds(), alarm)
        }
    }

    override suspend fun cancel(habitId: Long) {
        cancelSlots(habitId)
        cancelSlot(habitId, ReminderIntents.SNOOZE_SLOT)
        ReminderNotifications.cancel(context, habitId)
    }

    /** Shows the habit's reminder again in an hour. */
    fun snooze(habitId: Long) {
        val alarm = ReminderIntents.alarm(
            context, habitId, ReminderIntents.SNOOZE_SLOT, PendingIntent.FLAG_UPDATE_CURRENT
        ) ?: return
        alarmTimer.set(System.currentTimeMillis() + SNOOZE_MILLIS, alarm)
    }

    private fun cancelSlots(habitId: Long) {
        repeat(ReminderIntents.MAX_SLOTS) { slot -> cancelSlot(habitId, slot) }
    }

    private fun cancelSlot(habitId: Long, slot: Int) {
        val alarm = ReminderIntents.alarm(
            context, habitId, slot, PendingIntent.FLAG_NO_CREATE
        ) ?: return
        alarmTimer.cancel(alarm)
    }

    private companion object {
        const val SNOOZE_MILLIS = 60 * 60 * 1000L
    }
}
