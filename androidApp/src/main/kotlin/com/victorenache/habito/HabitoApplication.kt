package com.victorenache.habito

import android.app.Application
import com.victorenache.habito.di.initKoin
import org.koin.android.ext.koin.androidContext

class HabitoApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin {
            androidContext(this@HabitoApplication)
        }
    }
}