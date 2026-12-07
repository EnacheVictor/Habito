package com.victorenache.habito.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.victorenache.habito.domain.repository.NotificationCheckScheduler
import com.victorenache.habito.domain.repository.HabitRepository
import com.victorenache.habito.domain.repository.ReminderScheduler
import com.victorenache.habito.domain.repository.SettingsRepository
import com.victorenache.habito.domain.usecase.NotificationCheckUseCase
import com.victorenache.habito.domain.usecase.ReminderContentBuilder
import kotlinx.coroutines.flow.first
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * A reminder alarm fired. Re-checks the database before showing anything,
 * then schedules the habit's next occurrence.
 */
class ReminderAlarmReceiver : BroadcastReceiver(), KoinComponent {

    private val repository: HabitRepository by inject()
    private val settingsRepository: SettingsRepository by inject()
    private val scheduler: ReminderScheduler by inject()
    private val contentBuilder: ReminderContentBuilder by inject()

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ReminderIntents.ACTION_FIRE) return
        val habitId = intent.getLongExtra(ReminderIntents.EXTRA_HABIT_ID, -1L)
        if (habitId < 0) return

        launchAsync {
            val habit = repository.observeHabit(habitId).first()
            val entries = if (habit != null) repository.observeEntries(habitId).first() else emptyList()
            val weekStartsOn = settingsRepository.settings.first().weekStartsOn
            val today = todayEpochDay()

            contentBuilder.build(habit, entries, today, weekStartsOn)?.let { content ->
                // Reminders count toward the daily budget but are never blocked by it.
                if (ReminderNotifications.showReminder(context, habitId, content)) {
                    settingsRepository.recordNotificationSent(today)
                }
            }

            // Now is past this alarm's time, so this schedules the following one.
            // A deleted or archived habit just ends up with no alarms.
            scheduler.sync(habitId)
        }
    }
}

/**
 * A smart-notification check (morning comeback, weekly recap, evening check).
 * Re-reads settings and data now, posts at most one notification, then
 * schedules the next check.
 */
class NotificationCheckReceiver : BroadcastReceiver(), KoinComponent {

    private val repository: HabitRepository by inject()
    private val settingsRepository: SettingsRepository by inject()
    private val notificationCheck: NotificationCheckUseCase by inject()
    private val scheduler: AndroidNotificationCheckScheduler by inject()

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ReminderIntents.ACTION_NOTIFICATION_CHECK) return
        val slots = ReminderIntents.checkSlots(intent)
        val dueAt = Instant.fromEpochMilliseconds(intent.getLongExtra(ReminderIntents.EXTRA_CHECK_DUE_AT, 0L))

        launchAsync {
            val settings = settingsRepository.settings.first()
            val habits = repository.observeHabits().first()
            val entries = habits.associate { it.id to repository.observeEntries(it.id).first() }
            val today = todayEpochDay()

            val plan = notificationCheck.plan(
                slots = slots,
                habits = habits,
                entriesByHabit = entries,
                settings = settings,
                today = today,
                minutesIntoDay = minutesIntoDay(),
                sentToday = settingsRepository.notificationsSentToday(today),
                comebacksNotified = settingsRepository.comebacksNotified()
            )
            if (plan != null && ReminderNotifications.showCheckNotification(context, plan)) {
                settingsRepository.recordNotificationSent(today)
                plan.covers.forEach { message ->
                    val habitId = message.habit?.id ?: return@forEach
                    message.missedDay?.let { settingsRepository.recordComebackNotified(habitId, it) }
                }
            }

            // The next check (or nothing, if every type was turned off meanwhile).
            scheduler.syncAfter(dueAt)
        }
    }
}

/** "Done" and "Snooze 1h" on a reminder, or "Done" on a smart notification. */
class ReminderActionReceiver : BroadcastReceiver(), KoinComponent {

    private val repository: HabitRepository by inject()
    private val settingsRepository: SettingsRepository by inject()
    private val scheduler: AndroidReminderScheduler by inject()
    private val contentBuilder: ReminderContentBuilder by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val habitId = intent.getLongExtra(ReminderIntents.EXTRA_HABIT_ID, -1L)
        if (habitId < 0) return
        val notificationId = intent.getIntExtra(
            ReminderIntents.EXTRA_NOTIFICATION_ID,
            ReminderNotifications.notificationId(habitId)
        )

        when (intent.action) {
            ReminderIntents.ACTION_DONE -> launchAsync {
                val today = todayEpochDay()
                repository.checkInToday(habitId, today, Clock.System.now().toEpochMilliseconds())

                val habit = repository.observeHabit(habitId).first()
                if (habit == null) {
                    ReminderNotifications.cancelById(context, notificationId)
                    return@launchAsync
                }
                val entries = repository.observeEntries(habitId).first()
                val weekStartsOn = settingsRepository.settings.first().weekStartsOn
                ReminderNotifications.showDone(
                    context, notificationId,
                    contentBuilder.buildDone(habit, entries, today, weekStartsOn)
                )
            }

            ReminderIntents.ACTION_SNOOZE -> {
                scheduler.snooze(habitId)
                ReminderNotifications.cancelById(context, notificationId)
            }
        }
    }
}

/**
 * Alarms don't survive a reboot or an app update, and a clock or time zone
 * change moves when they should fire, so everything is rescheduled. Also runs
 * when exact alarms are granted, to upgrade inexact alarms.
 */
class ReminderRescheduleReceiver : BroadcastReceiver(), KoinComponent {

    private val reminderScheduler: ReminderScheduler by inject()
    private val notificationCheckScheduler: NotificationCheckScheduler by inject()

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in HANDLED_ACTIONS) return
        launchAsync {
            reminderScheduler.syncAll()
            notificationCheckScheduler.sync()
        }
    }

    private companion object {
        val HANDLED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
        )
    }
}
