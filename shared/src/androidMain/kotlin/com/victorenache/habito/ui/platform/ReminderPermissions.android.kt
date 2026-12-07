package com.victorenache.habito.ui.platform

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.victorenache.habito.domain.repository.SettingsRepository
import com.victorenache.habito.reminders.ReminderNotifications
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@Composable
actual fun rememberReminderPermissions(): ReminderPermissions {
    val context = LocalContext.current
    val settingsRepository = koinInject<SettingsRepository>()
    val scope = rememberCoroutineScope()
    val permissions = remember(context) { AndroidReminderPermissions(context) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> permissions.onNotificationResult(granted) }
    permissions.launcher = launcher

    // "Already asked" lives in the settings store, so "Delete all data" resets it.
    // Until it has loaded, treat it as answered so the prompt never flashes up.
    val settings by settingsRepository.settings.collectAsState(initial = null)
    permissions.exactPromptDismissed = settings?.exactPromptDismissed ?: true
    permissions.onDismissExactPrompt = {
        scope.launch { settingsRepository.setExactPromptDismissed(true) }
    }

    // The user may change any of these in system settings and come back.
    LifecycleResumeEffect(permissions) {
        permissions.refresh()
        onPauseOrDispose { }
    }
    return permissions
}

private class AndroidReminderPermissions(private val context: Context) : ReminderPermissions {

    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    var launcher: ManagedActivityResultLauncher<String, Boolean>? = null
    var onDismissExactPrompt: () -> Unit = {}
    private var pendingResult: ((Boolean) -> Unit)? = null

    override var notificationsGranted by mutableStateOf(checkNotifications())
        private set
    override var enabledChannels by mutableStateOf(checkChannels())
        private set
    override var exactAlarmsAllowed by mutableStateOf(checkExactAlarms())
        private set
    override var exactPromptDismissed by mutableStateOf(true)

    fun refresh() {
        notificationsGranted = checkNotifications()
        enabledChannels = checkChannels()
        exactAlarmsAllowed = checkExactAlarms()
    }

    override fun requestNotifications(onResult: (Boolean) -> Unit) {
        val launcher = launcher
        if (notificationsGranted || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || launcher == null) {
            // Below Android 13 there is no runtime prompt; the result is the current state.
            refresh()
            onResult(notificationsGranted)
            return
        }
        pendingResult = onResult
        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    fun onNotificationResult(granted: Boolean) {
        refresh()
        pendingResult?.invoke(granted && notificationsGranted)
        pendingResult = null
    }

    override fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        start(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
    }

    override fun openNotificationSettings() {
        start(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        )
    }

    override fun openChannelSettings(channel: NotificationChannelKind) {
        start(
            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                .putExtra(Settings.EXTRA_CHANNEL_ID, channel.id)
        )
    }

    override fun dismissExactPrompt() {
        exactPromptDismissed = true
        onDismissExactPrompt()
    }

    private fun start(intent: Intent) {
        if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    private fun checkNotifications(): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    private fun checkChannels(): Set<NotificationChannelKind> =
        NotificationChannelKind.entries
            .filter { ReminderNotifications.isChannelEnabled(context, it.id) }
            .toSet()

    private fun checkExactAlarms(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    private val NotificationChannelKind.id: String
        get() = when (this) {
            NotificationChannelKind.REMINDERS -> ReminderNotifications.CHANNEL_REMINDERS
            NotificationChannelKind.STREAK_ALERTS -> ReminderNotifications.CHANNEL_STREAK_ALERTS
        }
}
