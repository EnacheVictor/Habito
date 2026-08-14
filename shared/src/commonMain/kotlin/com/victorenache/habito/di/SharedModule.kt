package com.victorenache.habito.di

import com.victorenache.habito.data.local.HabitDatabase
import com.victorenache.habito.data.repository.HabitRepositoryImpl
import com.victorenache.habito.domain.repository.HabitRepository
import com.victorenache.habito.domain.usecase.StreakCalculator
import com.victorenache.habito.ui.addHabitScreen.AddHabitViewModel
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

    // Repository: the interface is what everyone depends on,
    // the Room-backed implementation is what actually gets created.
    single<HabitRepository> { HabitRepositoryImpl(get(), get()) }
    factory { HomeViewModel(get(), get()) }
    factory { (habitId: Long?) -> AddHabitViewModel(get(), habitId) }
    factory { (habitId: Long) -> HabitDetailViewModel(get(), get(), habitId) }

}