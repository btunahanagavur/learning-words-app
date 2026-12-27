package com.snapword.app.di

import android.content.Context
import androidx.room.withTransaction
import com.snapword.app.data.local.OfflineDictionary
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.data.local.RoomWordStore
import com.snapword.app.data.local.SecretStore
import com.snapword.app.data.local.SnapWordDatabase
import com.snapword.app.data.remote.AndroidMlKitTranslator
import com.snapword.app.data.repository.TransactionRunner
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.data.repository.createTranslationPipeline
import com.snapword.app.widget.WordWidgetProvider
import com.snapword.app.worker.EnrichSweepWorker
import com.snapword.app.worker.EnrichWordWorker

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val secretStore: SecretStore by lazy { SecretStore(appContext) }
    val prefs: PrefsStore by lazy { PrefsStore(appContext, secretStore) }
    val database: SnapWordDatabase by lazy { SnapWordDatabase.getInstance(appContext) }
    val offlineDictionary: OfflineDictionary by lazy { OfflineDictionary(appContext) }
    val mlKitTranslator: AndroidMlKitTranslator by lazy {
        AndroidMlKitTranslator(enabledProvider = { prefs.settings.value.mlKitOfflineTranslate })
    }
    val repository: WordRepository by lazy {
        WordRepository(
            store = RoomWordStore(database.wordDao()),
            txRunner = object : TransactionRunner {
                override suspend fun <T> run(block: suspend () -> T): T =
                    database.withTransaction { block() }
            },
            onWidgetRefresh = { WordWidgetProvider.requestUpdate(appContext) }
        )
    }
    val translationPipeline: TranslationPipeline by lazy {
        createTranslationPipeline(
            repository = repository,
            offlineDictionary = offlineDictionary,
            prefs = prefs,
            offlineSentenceTranslate = { sentence -> mlKitTranslator.translateSentenceIfReady(sentence) },
            onScheduleDeferredEnrich = { wordId -> EnrichWordWorker.enqueue(appContext, wordId) },
            onScheduleDelayedSweep = { EnrichSweepWorker.enqueueDelayed(appContext) }
        )
    }
}
