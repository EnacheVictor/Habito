package com.victorenache.habito.di

import com.victorenache.habito.data.local.HabitDatabase
import com.victorenache.habito.data.local.getDatabaseBuilder
import com.victorenache.habito.data.reminders.NoOpReminderScheduler
import com.victorenache.habito.data.settings.NoOpNotificationCheckScheduler
import com.victorenache.habito.data.settings.SETTINGS_FILE_NAME
import com.victorenache.habito.data.settings.createSettingsDataStore
import com.victorenache.habito.domain.repository.NotificationCheckScheduler
import com.victorenache.habito.domain.repository.ReminderScheduler
import org.koin.dsl.module
import java.io.File

actual val platformModule = module {
    single<HabitDatabase> { getDatabaseBuilder() }
    // Next to the database file.
    single {
        createSettingsDataStore(File(System.getProperty("java.io.tmpdir"), SETTINGS_FILE_NAME).absolutePath)
    }
    single<ReminderScheduler> { NoOpReminderScheduler() }
    single<NotificationCheckScheduler> { NoOpNotificationCheckScheduler() }
}
