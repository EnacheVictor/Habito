package com.victorenache.habito.reminders

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.victorenache.habito.domain.usecase.CheckSlot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/** Intent actions, extras and PendingIntent factories shared by the reminder classes. */
object ReminderIntents {

    /** Read by MainActivity to open a habit's detail screen. */
    const val EXTRA_OPEN_HABIT_ID = "com.victorenache.habito.extra.OPEN_HABIT_ID"

    /** Read by MainActivity to open the Today screen. */
    const val EXTRA_OPEN_TODAY = "com.victorenache.habito.extra.OPEN_TODAY"

    /** Which notification a "Done" action should update. */
    const val EXTRA_NOTIFICATION_ID = "com.victorenache.habito.extra.NOTIFICATION_ID"

    const val ACTION_NOTIFICATION_CHECK = "com.victorenache.habito.action.NOTIFICATION_CHECK"

    /** Which checks an alarm runs ([CheckSlot] names) and when it was due. */
    const val EXTRA_CHECK_SLOTS = "com.victorenache.habito.extra.CHECK_SLOTS"
    const val EXTRA_CHECK_DUE_AT = "com.victorenache.habito.extra.CHECK_DUE_AT"

    const val EXTRA_HABIT_ID = "com.victorenache.habito.extra.HABIT_ID"
    const val ACTION_FIRE = "com.victorenache.habito.action.REMINDER_FIRE"
    const val ACTION_DONE = "com.victorenache.habito.action.REMINDER_DONE"
    const val ACTION_SNOOZE = "com.victorenache.habito.action.REMINDER_SNOOZE"

    /** One alarm per reminder time (slots 0..4); snooze has its own slot. */
    const val MAX_SLOTS = 5
    const val SNOOZE_SLOT = 9

    /**
     * The alarm for one habit's reminder slot. The data URI makes each slot a
     * distinct PendingIntent, so it can be replaced or cancelled on its own.
     */
    fun alarm(context: Context, habitId: Long, slot: Int, flags: Int): PendingIntent? {
        val intent = Intent(context, ReminderAlarmReceiver::class.java)
            .setAction(ACTION_FIRE)
            .setData(Uri.parse("habito://reminder/$habitId/$slot"))
            .putExtra(EXTRA_HABIT_ID, habitId)
        return PendingIntent.getBroadcast(context, 0, intent, flags or PendingIntent.FLAG_IMMUTABLE)
    }

    /**
     * The single smart-notification alarm. Extras don't affect PendingIntent
     * identity, so FLAG_UPDATE_CURRENT replaces the slots and FLAG_NO_CREATE
     * finds the alarm whatever they are.
     */
    fun checkAlarm(context: Context, slots: Set<CheckSlot>, dueAtMillis: Long, flags: Int): PendingIntent? {
        val intent = Intent(context, NotificationCheckReceiver::class.java)
            .setAction(ACTION_NOTIFICATION_CHECK)
            .setData(Uri.parse("habito://notification-check"))
            .putExtra(EXTRA_CHECK_SLOTS, slots.map { it.name }.toTypedArray())
            .putExtra(EXTRA_CHECK_DUE_AT, dueAtMillis)
        return PendingIntent.getBroadcast(context, 0, intent, flags or PendingIntent.FLAG_IMMUTABLE)
    }

    fun checkSlots(intent: Intent): Set<CheckSlot> =
        intent.getStringArrayExtra(EXTRA_CHECK_SLOTS).orEmpty()
            .mapNotNull { name -> CheckSlot.entries.firstOrNull { it.name == name } }
            .toSet()

    /** "Done" or "Snooze 1h" on the notification with [notificationId]. */
    fun action(context: Context, habitId: Long, action: String, notificationId: Int): PendingIntent {
        val intent = Intent(context, ReminderActionReceiver::class.java)
            .setAction(action)
            .setData(Uri.parse("habito://reminder-action/$habitId/$notificationId"))
            .putExtra(EXTRA_HABIT_ID, habitId)
            .putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        return PendingIntent.getBroadcast(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** Tapping the notification opens the app on the habit's detail screen. */
    fun openHabit(context: Context, habitId: Long): PendingIntent? {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: return null
        launch.putExtra(EXTRA_OPEN_HABIT_ID, habitId)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            context, habitId.toInt(), launch,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** Tapping a smart notification opens the app on Today. */
    fun openToday(context: Context): PendingIntent? {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: return null
        launch.putExtra(EXTRA_OPEN_TODAY, true)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            context, OPEN_TODAY_REQUEST_CODE, launch,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** Habit ids are positive, so this never clashes with [openHabit]'s request codes. */
    private const val OPEN_TODAY_REQUEST_CODE = -1
}

internal fun minutesIntoDay(): Int {
    val time = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).time
    return time.hour * 60 + time.minute
}

internal fun todayEpochDay(): Long =
    Clock.System.todayIn(TimeZone.currentSystemDefault()).toEpochDays()

/** Runs [block] off the main thread while keeping the broadcast alive until it ends. */
internal fun BroadcastReceiver.launchAsync(block: suspend () -> Unit) {
    val pending = goAsync()
    CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
        try {
            block()
        } finally {
            pending.finish()
        }
    }
}
