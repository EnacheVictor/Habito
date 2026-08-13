package com.victorenache.habito.di

import com.victorenache.habito.data.local.HabitDatabase
import com.victorenache.habito.data.local.getDatabaseBuilder
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single<HabitDatabase> { getDatabaseBuilder() }
}