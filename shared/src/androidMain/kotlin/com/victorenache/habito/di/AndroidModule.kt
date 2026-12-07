package com.victorenache.habito.di

import com.victorenache.habito.data.local.HabitDatabase
import com.victorenache.habito.data.local.getDatabaseBuilder
import com.victorenache.habito.data.settings.SETTINGS_FILE_NAME
import com.victorenache.habito.data.settings.createSettingsDataStore
import com.victorenache.habito.domain.repository.NotificationCheckScheduler
import com.victorenache.habito.domain.repository.ReminderScheduler
import com.victorenache.habito.reminders.AndroidNotificationCheckScheduler
import com.victorenache.habito.reminders.AndroidReminderScheduler
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

actual val platformModule = module {
    single<HabitDatabase> { getDatabaseBuilder(androidContext()) }
    single { createSettingsDataStore(androidContext().filesDir.resolve(SETTINGS_FILE_NAME).absolutePath) }

    // The concrete type is also exposed for snoozing from the notification.
    single { AndroidReminderScheduler(androidContext(), get(), get()) }
    single<ReminderScheduler> { get<AndroidReminderScheduler>() }
    // The concrete type is also exposed so the check receiver can schedule after the due time.
    single { AndroidNotificationCheckScheduler(androidContext()) }
    single<NotificationCheckScheduler> { get<AndroidNotificationCheckScheduler>() }
}
