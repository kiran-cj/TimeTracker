package com.timetracker.app

import android.app.Application
import com.timetracker.app.notify.Notifier
import com.timetracker.app.notify.Scheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TimeTrackerApp : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        Notifier.createChannels(this)
        scope.launch { Scheduler.rescheduleAll(this@TimeTrackerApp) }
    }
}
