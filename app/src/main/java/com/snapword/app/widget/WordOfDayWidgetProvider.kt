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
import com.snapword.app.domain.Srs
import com.snapword.app.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class WordOfDayWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        val appCtx = context.applicationContext
        scope.launch {
            try {
                withTimeoutOrNull(8_000L) {
                    updateAll(appCtx, manager, appWidgetIds, pickNew = false)
                }
            } finally {
                pending.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action !in listOf(ACTION_WOTD_REVEAL, ACTION_WOTD_REMEMBERED, ACTION_WOTD_FORGOT)) return

        val pending = goAsync()
        val appCtx = context.applicationContext
        scope.launch {
            try {
                withTimeoutOrNull(8_000L) {
                    val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    val container = (appCtx as SnapWordApp).container
                    val wordId = prefs.getLong(KEY_WORD_ID, -1L)
                    when (action) {
                        ACTION_WOTD_REVEAL -> {
                            val revealed = prefs.getBoolean(KEY_REVEALED, false)
                            prefs.edit().putBoolean(KEY_REVEALED, !revealed).apply()
                            refresh(appCtx, pickNew = false)
                        }
                        ACTION_WOTD_REMEMBERED, ACTION_WOTD_FORGOT -> {
                            if (wordId > 0L) {
                                val entry = container.repository.getById(wordId)
                                if (entry != null) {
                                    val grade = if (action == ACTION_WOTD_REMEMBERED) Srs.Grade.GOOD else Srs.Grade.AGAIN
                                    container.repository.applyReview(entry, grade)
                                }
                            }
                            prefs.edit().putBoolean(KEY_REVEALED, false).apply()
                            refresh(appCtx, pickNew = true)
                            WordWidgetProvider.requestUpdate(appCtx)
                        }
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_WOTD_REVEAL = "com.vocabolt.app.ACTION_WOTD_REVEAL"
        const val ACTION_WOTD_REMEMBERED = "com.vocabolt.app.ACTION_WOTD_REMEMBERED"
        const val ACTION_WOTD_FORGOT = "com.vocabolt.app.ACTION_WOTD_FORGOT"

        private const val PREFS_NAME = "vocabolt_wotd_widget"
        private const val KEY_WORD_ID = "wotd_word_id"
        private const val KEY_REVEALED = "wotd_revealed"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        suspend fun refresh(context: Context, pickNew: Boolean = false) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, WordOfDayWidgetProvider::class.java))
            if (ids.isNotEmpty()) updateAll(context, manager, ids, pickNew = pickNew)
        }

        private suspend fun updateAll(
            context: Context,
            manager: AppWidgetManager,
            ids: IntArray,
            pickNew: Boolean
        ) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val lastId = prefs.getLong(KEY_WORD_ID, -1L)
            val revealed = if (pickNew) false else prefs.getBoolean(KEY_REVEALED, false)

            val container = (context.applicationContext as SnapWordApp).container
            val s = container.prefs.settings.value
            val snap = container.repository.buildWidgetSnapshot(
                dailyGoal = s.dailyGoal,
                sessionSize = s.sessionSize,
                dailyNewLimit = s.dailyNewLimit,
                preferredWordId = lastId,
                pickNew = pickNew
            )
            if (snap.wordId > 0L) {
                prefs.edit().putLong(KEY_WORD_ID, snap.wordId).putBoolean(KEY_REVEALED, revealed).apply()
            }

            val openApp = PendingIntent.getActivity(
                context,
                20,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val revealIntent = PendingIntent.getBroadcast(
                context,
                21,
                Intent(context, WordOfDayWidgetProvider::class.java).apply { action = ACTION_WOTD_REVEAL },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val forgotIntent = PendingIntent.getBroadcast(
                context,
                22,
                Intent(context, WordOfDayWidgetProvider::class.java).apply { action = ACTION_WOTD_FORGOT },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val rememberedIntent = PendingIntent.getBroadcast(
                context,
                23,
                Intent(context, WordOfDayWidgetProvider::class.java).apply { action = ACTION_WOTD_REMEMBERED },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            for (id in ids) {
                val views = RemoteViews(context.packageName, R.layout.widget_word_of_day)
                views.setOnClickPendingIntent(R.id.tvWotdHeader, openApp)
                views.setOnClickPendingIntent(R.id.tvWotdWord, revealIntent)
                views.setOnClickPendingIntent(R.id.tvWotdMeaning, revealIntent)
                views.setOnClickPendingIntent(R.id.btnWotdForgot, forgotIntent)
                views.setOnClickPendingIntent(R.id.btnWotdRemembered, rememberedIntent)

                views.setTextViewText(R.id.tvWotdStreak, "${snap.streak} gün · ${snap.dueCount} sırada")
                if (snap.wordEn.isBlank()) {
                    views.setTextViewText(R.id.tvWotdWord, "VocaBolt")
                    views.setTextViewText(R.id.tvWotdMeaning, "İlk kelimeni ekle.")
                } else {
                    views.setTextViewText(R.id.tvWotdWord, snap.wordEn)
                    views.setTextViewText(
                        R.id.tvWotdMeaning,
                        if (revealed) snap.wordTr else context.getString(R.string.widget_tap_meaning)
                    )
                }
                manager.updateAppWidget(id, views)
            }
        }
    }
}
