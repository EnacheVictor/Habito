package com.victorenache.habito.reminders

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.victorenache.habito.domain.usecase.PlannedNotification
import com.victorenache.habito.domain.usecase.ReminderContent
import com.victorenache.habito.shared.R

/** Notification channels, the reminder notifications and the smart notifications. */
object ReminderNotifications {

    const val CHANNEL_REMINDERS = "reminders"
    const val CHANNEL_STREAK_ALERTS = "streak_alerts"

    /** Habit ids are small positive numbers, so this never clashes with a reminder. */
    const val CHECK_NOTIFICATION_ID = Int.MAX_VALUE - 1

    private const val DONE_TIMEOUT_MILLIS = 4_000L

    /** Two channels, so users can mute one in system settings and keep the other. */
    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannels(
            listOf(
                NotificationChannel(
                    CHANNEL_REMINDERS,
                    "Reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "The reminder times you set for each habit"
                },
                NotificationChannel(
                    CHANNEL_STREAK_ALERTS,
                    "Streak alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    // Re-creating a channel updates its text but never the user's settings.
                    description = "Streak warnings, comebacks and your weekly recap"
                }
            )
        )
    }

    /** The reminder itself, with "Done" and "Snooze 1h". Returns whether it was posted. */
    fun showReminder(context: Context, habitId: Long, content: ReminderContent): Boolean {
        val id = notificationId(habitId)
        val notification = builder(context, CHANNEL_REMINDERS, content.title, content.body)
            .setContentIntent(ReminderIntents.openHabit(context, habitId))
            .addAction(0, "Done", ReminderIntents.action(context, habitId, ReminderIntents.ACTION_DONE, id))
            .addAction(0, "Snooze 1h", ReminderIntents.action(context, habitId, ReminderIntents.ACTION_SNOOZE, id))
            .build()
        return notify(context, id, CHANNEL_REMINDERS, notification)
    }

    /**
     * One smart notification on the "Streak alerts" channel; always the same id,
     * so a newer one replaces an older one. Opens Today, and offers "Done" only
     * when a single habit is listed. The weekly recap alone is posted silently.
     * Returns whether it was posted.
     */
    fun showCheckNotification(context: Context, plan: PlannedNotification): Boolean {
        val builder = builder(context, CHANNEL_STREAK_ALERTS, plan.title, plan.body)
            .setContentIntent(ReminderIntents.openToday(context))
            .setStyle(NotificationCompat.BigTextStyle().bigText(plan.body))
            .setSilent(plan.isRecapOnly)
        plan.habitIds.singleOrNull()?.let { habitId ->
            builder.addAction(
                0, "Done",
                ReminderIntents.action(context, habitId, ReminderIntents.ACTION_DONE, CHECK_NOTIFICATION_ID)
            )
        }
        return notify(context, CHECK_NOTIFICATION_ID, CHANNEL_STREAK_ALERTS, builder.build())
    }

    /** Replaces a notification after "Done": no actions, silent, gone after a few seconds. */
    fun showDone(context: Context, notificationId: Int, content: ReminderContent) {
        val channel = if (notificationId == CHECK_NOTIFICATION_ID) CHANNEL_STREAK_ALERTS else CHANNEL_REMINDERS
        val notification = builder(context, channel, content.title, content.body)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setTimeoutAfter(DONE_TIMEOUT_MILLIS)
            .build()
        notify(context, notificationId, channel, notification)
    }

    fun cancel(context: Context, habitId: Long) = cancelById(context, notificationId(habitId))

    fun cancelCheckNotification(context: Context) = cancelById(context, CHECK_NOTIFICATION_ID)

    fun cancelById(context: Context, notificationId: Int) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }

    /** One notification per habit: a later reminder replaces an earlier one. */
    fun notificationId(habitId: Long): Int = habitId.toInt()

    private fun builder(context: Context, channel: String, title: String, body: String) =
        NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_reminder)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)

    private fun notify(context: Context, id: Int, channel: String, notification: Notification): Boolean {
        if (!canPost(context, channel)) return false
        return try {
            NotificationManagerCompat.from(context).notify(id, notification)
            true
        } catch (e: SecurityException) {
            // Permission revoked while we were building the notification.
            false
        }
    }

    /** False when the app's notifications or this channel are turned off. */
    fun canPost(context: Context, channel: String): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return false
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return false
        return isChannelEnabled(context, channel)
    }

    /** A channel the user set to "off" in system settings has importance NONE. */
    fun isChannelEnabled(context: Context, channel: String): Boolean {
        val importance = NotificationManagerCompat.from(context)
            .getNotificationChannelCompat(channel)?.importance
            ?: return true // Not created yet: it will be, with its default importance.
        return importance != NotificationManagerCompat.IMPORTANCE_NONE
    }
}
