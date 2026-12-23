package com.kelimekarti.app

import android.app.PendingIntent
import android.app.TaskStackBuilder
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews

class WordWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        updateAll(context, manager, appWidgetIds, pickNew = false)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_NEXT) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, WordWidgetProvider::class.java))
            if (ids.isNotEmpty()) updateAll(context, manager, ids, pickNew = true)
        }
    }

    companion object {
        const val ACTION_WIDGET_NEXT = "com.kelimekarti.app.ACTION_WIDGET_NEXT"
        private const val WIDGET_PREFS = "kelimekarti_widget"
        private const val KEY_LAST_WORD_ID = "last_word_id"

        fun requestUpdate(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(ComponentName(appContext, WordWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                updateAll(appContext, manager, ids, pickNew = false)
            }
        }

        private fun updateAll(
            context: Context,
            manager: AppWidgetManager,
            appWidgetIds: IntArray,
            pickNew: Boolean
        ) {
            val db = VocabDbHelper.getInstance(context)
            val prefs = context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
            val lastId = prefs.getLong(KEY_LAST_WORD_ID, -1L)

            val entry = if (!pickNew && lastId > 0) {
                db.getById(lastId) ?: db.getRandomWord(-1L)
            } else {
                db.getRandomWord(lastId)
            }
            if (entry != null) {
                prefs.edit().putLong(KEY_LAST_WORD_ID, entry.id).apply()
            }

            val stats = db.getStats()
            val openAppIntent = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val openFlashcardsIntent = TaskStackBuilder.create(context)
                .addNextIntent(Intent(context, MainActivity::class.java))
                .addNextIntent(Intent(context, FlashcardActivity::class.java))
                .getPendingIntent(
                    2,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            val nextIntent = PendingIntent.getBroadcast(
                context,
                1,
                Intent(context, WordWidgetProvider::class.java).apply { action = ACTION_WIDGET_NEXT },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_word)
                views.setOnClickPendingIntent(R.id.widgetRoot, openAppIntent)
                views.setOnClickPendingIntent(R.id.btnWidgetNext, nextIntent)
                views.setOnClickPendingIntent(R.id.tvWidgetDue, openFlashcardsIntent ?: openAppIntent)

                if (entry == null) {
                    views.setTextViewText(R.id.tvWidgetWord, "KelimeKartı")
                    views.setViewVisibility(R.id.tvWidgetMeta, View.GONE)
                    views.setTextViewText(R.id.tvWidgetTurkish, "Henüz kelime yok")
                    views.setTextViewText(R.id.tvWidgetExample, "Uygulamayı açıp ilk kelimeni ekle.")
                    views.setViewVisibility(R.id.tvWidgetExample, View.VISIBLE)
                    views.setViewVisibility(R.id.tvWidgetDue, View.GONE)
                } else {
                    views.setTextViewText(R.id.tvWidgetWord, entry.word)
                    val meta = WordFormat.meta(entry)
                    if (meta.isNotEmpty()) {
                        views.setTextViewText(R.id.tvWidgetMeta, meta)
                        views.setViewVisibility(R.id.tvWidgetMeta, View.VISIBLE)
                    } else {
                        views.setViewVisibility(R.id.tvWidgetMeta, View.GONE)
                    }
                    views.setTextViewText(R.id.tvWidgetTurkish, entry.turkish)
                    if (entry.exampleEn.isNotBlank()) {
                        views.setTextViewText(R.id.tvWidgetExample, entry.exampleEn)
                        views.setViewVisibility(R.id.tvWidgetExample, View.VISIBLE)
                    } else {
                        views.setViewVisibility(R.id.tvWidgetExample, View.GONE)
                    }
                    val dueText = when {
                        stats.due > 0 -> "${stats.due} kelime tekrar bekliyor →"
                        else -> "Bugünkü tekrarlar tamam ✓"
                    }
                    views.setTextViewText(R.id.tvWidgetDue, dueText)
                    views.setViewVisibility(R.id.tvWidgetDue, View.VISIBLE)
                }

                manager.updateAppWidget(widgetId, views)
            }
        }
    }
}
