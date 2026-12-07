package com.victorenache.habito.di

import com.victorenache.habito.data.local.HabitDatabase
import com.victorenache.habito.data.repository.FakeCoachRepository
import com.victorenache.habito.data.repository.HabitRepositoryImpl
import com.victorenache.habito.domain.repository.CoachRepository
import com.victorenache.habito.domain.repository.HabitRepository
import com.victorenache.habito.domain.usecase.BuildCoachContextUseCase
import com.victorenache.habito.data.settings.DataStoreSettingsRepository
import com.victorenache.habito.domain.repository.SettingsRepository
import com.victorenache.habito.domain.usecase.NotificationCheckUseCase
import com.victorenache.habito.domain.usecase.DeleteAllDataUseCase
import com.victorenache.habito.domain.usecase.NotificationPlanner
import com.victorenache.habito.domain.usecase.ReminderContentBuilder
import com.victorenache.habito.domain.usecase.RiskEvaluator
import com.victorenache.habito.domain.usecase.ReminderTimeCalculator
import com.victorenache.habito.domain.usecase.MilestoneDetector
import com.victorenache.habito.domain.usecase.StreakCalculator
import com.victorenache.habito.ui.addHabitScreen.AddHabitViewModel
import com.victorenache.habito.ui.coach.CoachViewModel
import com.victorenache.habito.ui.settings.SettingsViewModel
import com.victorenache.habito.ui.details.HabitDetailViewModel
import com.victorenache.habito.ui.home.HomeViewModel
import org.koin.dsl.module

/**
 * Dependencies shared across all platforms.
 * The database itself is provided by each platform's module.
 */
val sharedModule = module {

    // DAOs come from the database instance.
    single { get<HabitDatabase>().habitDao() }
    single { get<HabitDatabase>().habitEntryDao() }
    single { StreakCalculator() }
    single { MilestoneDetector() }

    // Repository: the interface is what everyone depends on,
    // the Room-backed implementation is what actually gets created.
    // ReminderScheduler comes from each platform's module.
    single<HabitRepository> { HabitRepositoryImpl(get(), get(), get()) }
    single { ReminderTimeCalculator(get()) }
    single { ReminderContentBuilder(get()) }

    // Settings: the DataStore and NotificationCheckScheduler come from each platform's module.
    single<SettingsRepository> { DataStoreSettingsRepository(get(), get()) }
    single { RiskEvaluator(get()) }
    single { NotificationPlanner(get()) }
    single { NotificationCheckUseCase(get(), get(), get()) }
    factory { DeleteAllDataUseCase(get(), get(), get(), get()) }

    // Coach: the fake stands in until the real backend exists.
    single<CoachRepository> { FakeCoachRepository() }
    factory { BuildCoachContextUseCase(get(), get(), get()) }

    factory { HomeViewModel(get(), get(), get(), get()) }
    factory { CoachViewModel(get(), get()) }
    factory { SettingsViewModel(get(), get()) }
    factory { (habitId: Long?) -> AddHabitViewModel(get(), habitId) }
    factory { (habitId: Long) -> HabitDetailViewModel(get(), get(), get(), habitId) }

}