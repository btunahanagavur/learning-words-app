package com.snapword.app

import android.app.Application
import android.util.Log
import com.snapword.app.di.AppContainer
import com.snapword.app.util.CrashLog
import com.snapword.app.worker.EnrichSweepWorker
import com.snapword.app.worker.ReminderScheduler
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SnapWordApp : Application() {
    lateinit var container: AppContainer
        private set

    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e("SnapWordApp", "Background startup error", throwable)
    }
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)

    override fun onCreate() {
        super.onCreate()
        CrashLog.install(this)
        container = AppContainer(this)
        appScope.launch {
            runCatching { container.offlineDictionary.warmUp() }
                .onFailure { Log.e("SnapWordApp", "Dictionary warm-up failed", it) }
            if (container.prefs.settings.value.onlineEnrichment) {
                val hasPending = runCatching {
                    container.repository.getPendingWordIds(
                        before = System.currentTimeMillis() - EnrichSweepWorker.GRACE_PERIOD_MS,
                        limit = 1
                    ).isNotEmpty()
                }.onFailure {
                    Log.e("SnapWordApp", "Pending sweep lookup failed", it)
                }.getOrDefault(false)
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
