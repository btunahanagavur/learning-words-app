package com.snapword.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import com.snapword.app.R
import com.snapword.app.SnapWordApp
import com.snapword.app.data.local.SnapWordDatabase
import com.snapword.app.domain.WordFormat
import com.snapword.app.ui.MainActivity
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class WordWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        scope.launch {
            try {
                withTimeoutOrNull(WIDGET_TIMEOUT_MS) {
                    updateWidgets(context.applicationContext, manager, appWidgetIds, pickNew = false)
                }
            } finally {
                pending.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_NEXT) {
            val pending = goAsync()
            val appCtx = context.applicationContext
            scope.launch {
                try {
                    withTimeoutOrNull(WIDGET_TIMEOUT_MS) {
                        val manager = AppWidgetManager.getInstance(appCtx)
                        val ids = manager.getAppWidgetIds(ComponentName(appCtx, WordWidgetProvider::class.java))
                        if (ids.isNotEmpty()) updateWidgets(appCtx, manager, ids, pickNew = true)
                    }
                } finally {
                    pending.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_WIDGET_NEXT = "com.vocabolt.app.ACTION_WIDGET_NEXT"
        private const val WIDGET_PREFS = "snapword_widget"
        private const val KEY_LAST_WORD_ID = "last_word_id"
        private const val WIDGET_TIMEOUT_MS = 8_000L
        private const val DEBOUNCE_MS = 500L
        private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
            Log.w("WordWidgetProvider", "Widget update failed", throwable)
        }
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)

        @Volatile
        private var debounceJob: Job? = null

        fun requestUpdate(context: Context) {
            val appCtx = context.applicationContext
            debounceJob?.cancel()
            debounceJob = scope.launch {
                delay(DEBOUNCE_MS)
                withTimeoutOrNull(WIDGET_TIMEOUT_MS) {
                    val manager = AppWidgetManager.getInstance(appCtx)
                    val ids = manager.getAppWidgetIds(ComponentName(appCtx, WordWidgetProvider::class.java))
                    if (ids.isNotEmpty()) {
                        updateWidgets(appCtx, manager, ids, pickNew = false)
                    }
                }
            }
        }

        private suspend fun updateWidgets(
            context: Context,
            manager: AppWidgetManager,
            appWidgetIds: IntArray,
            pickNew: Boolean
        ) {
            val dao = SnapWordDatabase.getInstance(context).wordDao()
            val prefs = context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
            val lastId = prefs.getLong(KEY_LAST_WORD_ID, -1L)

            val entry = (if (!pickNew && lastId > 0L) dao.getById(lastId) else null)
                ?: (if (lastId > 0L) dao.getRandomWordExcluding(lastId) else null)
                ?: dao.getAnyRandomWord()

            val domain = entry?.toDomain()
            if (domain != null) {
                prefs.edit().putLong(KEY_LAST_WORD_ID, domain.id).apply()
            }

            // Ana sayfadaki "Bugünkü 5 dakikan" kartıyla aynı hesap
            val container = (context.applicationContext as SnapWordApp).container
            val settings = container.prefs.settings.value
            val session = container.repository.observeSessionCounts(settings.sessionSize, settings.dailyNewLimit).first()

            val openAppIntent = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val openFlashcardsIntent = PendingIntent.getActivity(
                context,
                2,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(MainActivity.EXTRA_START_ROUTE, MainActivity.ROUTE_SESSION)
                },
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
                views.setOnClickPendingIntent(R.id.tvWidgetDue, openFlashcardsIntent)

                if (domain == null) {
                    views.setTextViewText(R.id.tvWidgetWord, "VocaBolt")
                    views.setViewVisibility(R.id.tvWidgetMeta, View.GONE)
                    views.setTextViewText(R.id.tvWidgetTurkish, "Henüz kelime yok")
                    views.setTextViewText(R.id.tvWidgetExample, "Uygulamayı açıp ilk kelimeni ekle.")
                    views.setViewVisibility(R.id.tvWidgetExample, View.VISIBLE)
                    views.setViewVisibility(R.id.tvWidgetDue, View.GONE)
                } else {
                    views.setTextViewText(R.id.tvWidgetWord, domain.word)
                    val meta = WordFormat.meta(domain)
                    if (meta.isNotEmpty()) {
                        views.setTextViewText(R.id.tvWidgetMeta, meta)
                        views.setViewVisibility(R.id.tvWidgetMeta, View.VISIBLE)
                    } else {
                        views.setViewVisibility(R.id.tvWidgetMeta, View.GONE)
                    }
                    views.setTextViewText(R.id.tvWidgetTurkish, domain.turkish)
                    if (domain.exampleEn.isNotBlank()) {
                        views.setTextViewText(R.id.tvWidgetExample, domain.exampleEn)
                        views.setViewVisibility(R.id.tvWidgetExample, View.VISIBLE)
                    } else {
                        views.setViewVisibility(R.id.tvWidgetExample, View.GONE)
                    }
                    val dueText = if (session.totalQueued > 0) "${session.totalQueued} kelime sırada →" else "Sırada kelime yok ✓"
                    views.setTextViewText(R.id.tvWidgetDue, dueText)
                    views.setViewVisibility(R.id.tvWidgetDue, View.VISIBLE)
                }
                manager.updateAppWidget(widgetId, views)
            }
        }
    }
}
