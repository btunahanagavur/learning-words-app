package com.snapword.app

import android.app.Application
import com.snapword.app.di.AppContainer
import com.snapword.app.worker.EnrichWordWorker
import com.snapword.app.worker.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SnapWordApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            container.offlineDictionary.warmUp()
            if (container.prefs.settings.value.onlineEnrichment) {
                EnrichWordWorker.enqueuePending(this@SnapWordApp, container.repository, limit = 10)
            }
        }
        val settings = container.prefs.settings.value
        if (settings.reminderEnabled) {
            ReminderScheduler.scheduleNext(this, settings.reminderHour)
        }
    }
}
