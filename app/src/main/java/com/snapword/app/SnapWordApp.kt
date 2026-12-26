package com.snapword.app

import android.app.Application
import com.snapword.app.di.AppContainer
import com.snapword.app.worker.EnrichSweepWorker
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
                val hasPending = container.repository.getPendingWordIds(
                    before = System.currentTimeMillis() - EnrichSweepWorker.GRACE_PERIOD_MS,
                    limit = 1
                ).isNotEmpty()
                if (hasPending) {
                    EnrichSweepWorker.enqueue(this@SnapWordApp, includeRecent = false)
                }
            }
        }
        val settings = container.prefs.settings.value
        if (settings.reminderEnabled) {
            ReminderScheduler.scheduleNext(this, settings.reminderHour)
        }
    }
}
