package com.victorenache.habito

import android.app.Application
import com.victorenache.habito.di.initKoin
import com.victorenache.habito.domain.repository.NotificationCheckScheduler
import com.victorenache.habito.domain.repository.ReminderScheduler
import com.victorenache.habito.reminders.ReminderNotifications
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext

class HabitoApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        initKoin {
            androidContext(this@HabitoApplication)
        }
        ReminderNotifications.createChannels(this)

        // A force-stop clears alarms without any broadcast, so resync on every start.
        appScope.launch {
            val koin = GlobalContext.get()
            koin.get<ReminderScheduler>().syncAll()
            koin.get<NotificationCheckScheduler>().sync()
        }
    }
}
