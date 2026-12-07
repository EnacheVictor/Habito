package com.victorenache.habito.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build

/**
 * Sets alarms exactly when the user allows it, otherwise within a 10-minute
 * window. Exact alarms need no permission below Android 12.
 */
class AlarmTimer(context: Context) {

    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun set(triggerAtMillis: Long, alarm: PendingIntent) {
        val canBeExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            alarmManager.canScheduleExactAlarms()
        if (canBeExact) {
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, alarm)
                return
            } catch (e: SecurityException) {
                // Permission revoked between the check and the call: fall through.
            }
        }
        alarmManager.setWindow(AlarmManager.RTC_WAKEUP, triggerAtMillis, WINDOW_MILLIS, alarm)
    }

    fun cancel(alarm: PendingIntent) {
        alarmManager.cancel(alarm)
        alarm.cancel()
    }

    private companion object {
        const val WINDOW_MILLIS = 10 * 60 * 1000L
    }
}
