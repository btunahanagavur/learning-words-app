package com.snapword.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.snapword.app.R
import com.snapword.app.SnapWordApp
import com.snapword.app.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class CompactStreakWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        val appCtx = context.applicationContext
        scope.launch {
            try {
                withTimeoutOrNull(8_000L) {
                    updateAll(appCtx, manager, appWidgetIds)
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        suspend fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, CompactStreakWidgetProvider::class.java))
            if (ids.isNotEmpty()) updateAll(context, manager, ids)
        }

        private suspend fun updateAll(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val container = (context.applicationContext as SnapWordApp).container
            val s = container.prefs.settings.value
            val snap = container.repository.buildWidgetSnapshot(
                dailyGoal = s.dailyGoal,
                sessionSize = s.sessionSize,
                dailyNewLimit = s.dailyNewLimit
            )
            val openApp = PendingIntent.getActivity(
                context,
                10,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            for (id in ids) {
                val views = RemoteViews(context.packageName, R.layout.widget_compact)
                views.setOnClickPendingIntent(R.id.compactWidgetRoot, openApp)
                views.setTextViewText(R.id.tvCompactStreak, "${snap.streak} gün")
                views.setTextViewText(R.id.tvCompactDue, "${snap.dueCount} sırada")
                manager.updateAppWidget(id, views)
            }
        }
    }
}
