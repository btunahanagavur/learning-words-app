package com.kelimekarti.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.TaskStackBuilder
import androidx.core.content.ContextCompat
import java.util.concurrent.Executors

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (!Prefs.isReminderEnabled(context)) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val executor = Executors.newSingleThreadExecutor()
        executor.execute {
            try {
                // Yarınki hatırlatmayı hemen yeniden planla
                ReminderScheduler.sync(appContext)

                val stats = VocabDbHelper.getInstance(appContext).getStats()
                if (stats.due <= 0) return@execute

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        appContext, Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) return@execute
                }

                createChannel(appContext)

                val mainIntent = Intent(appContext, MainActivity::class.java)
                val flashIntent = Intent(appContext, FlashcardActivity::class.java)
                val pendingIntent: PendingIntent = TaskStackBuilder.create(appContext)
                    .addNextIntent(mainIntent)
                    .addNextIntent(flashIntent)
                    .getPendingIntent(
                        NOTIF_ID,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )!!

                val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_launcher_foreground)
                    .setContentTitle("Tekrar zamanı!")
                    .setContentText("Bugün ${stats.due} kelimen tekrar bekliyor. 2 dakika ayırıp çalışmaya ne dersin?")
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setAutoCancel(true)
                    .setContentIntent(pendingIntent)
                    .build()

                runCatching {
                    NotificationManagerCompat.from(appContext).notify(NOTIF_ID, notification)
                }
            } finally {
                pendingResult.finish()
                executor.shutdown()
            }
        }
    }

    private fun createChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.channel_reminder_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_reminder_desc)
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "daily_review"
        private const val NOTIF_ID = 2001
    }
}
