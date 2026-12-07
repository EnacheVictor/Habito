package com.victorenache.habito.di

import com.victorenache.habito.data.local.HabitDatabase
import com.victorenache.habito.data.local.documentDirectory
import com.victorenache.habito.data.local.getDatabaseBuilder
import com.victorenache.habito.data.reminders.NoOpReminderScheduler
import com.victorenache.habito.data.settings.NoOpNotificationCheckScheduler
import com.victorenache.habito.data.settings.SETTINGS_FILE_NAME
import com.victorenache.habito.data.settings.createSettingsDataStore
import com.victorenache.habito.domain.repository.NotificationCheckScheduler
import com.victorenache.habito.domain.repository.ReminderScheduler
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single<HabitDatabase> { getDatabaseBuilder() }
    single { createSettingsDataStore("${documentDirectory()}/$SETTINGS_FILE_NAME") }
    single<ReminderScheduler> { NoOpReminderScheduler() }
    single<NotificationCheckScheduler> { NoOpNotificationCheckScheduler() }
}
