package com.snapword.app.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.snapword.app.R
import com.snapword.app.SnapWordApp
import com.snapword.app.ui.MainActivity
import com.snapword.app.widget.WordWidgetProvider
import kotlinx.coroutines.flow.first

class DailyReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as SnapWordApp).container
        val settings = container.prefs.settings.value
        if (!settings.reminderEnabled) return Result.success()

        // Bir sonraki gün için tekrar planla
        ReminderScheduler.scheduleNext(applicationContext, settings.reminderHour)
        runCatching { WordWidgetProvider.requestUpdate(applicationContext) }

        val session = container.repository
            .observeSessionCounts(settings.sessionSize, settings.dailyNewLimit)
            .first()
        if (session.totalQueued <= 0) return Result.success()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return Result.success()
        }

        ensureChannel(applicationContext)
        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_START_ROUTE, MainActivity.ROUTE_SESSION)
        }
        val pi = PendingIntent.getActivity(
            applicationContext,
            1001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_snapword)
            .setContentTitle("Tekrar zamanı!")
            .setContentText("Bugünkü 5 dakikan hazır: ${session.total} kelime")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
        }
        return Result.success()
    }

    private fun ensureChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Günlük Hatırlatma",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Tekrar bekleyen kelimeler için günlük hatırlatma"
        }
        nm.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "snapword_daily_reminder"
        private const val NOTIFICATION_ID = 4201
    }
}
