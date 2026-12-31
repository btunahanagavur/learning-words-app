package com.snapword.app.di

import android.content.Context
import androidx.room.withTransaction
import com.snapword.app.data.local.OfflineDictionary
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.data.local.RoomPackStore
import com.snapword.app.data.local.RoomWordStore
import com.snapword.app.data.local.SecretStore
import com.snapword.app.data.local.SnapWordDatabase
import com.snapword.app.BuildConfig
import com.snapword.app.data.remote.AiGateway
import com.snapword.app.data.remote.AiProxyConfigCache
import com.snapword.app.data.remote.AndroidMlKitTranslator
import com.snapword.app.data.remote.GatewayOutcome
import com.snapword.app.data.remote.PackCatalogClient
import com.snapword.app.data.repository.MixedWriter
import com.snapword.app.data.repository.PackRepository
import com.snapword.app.data.repository.TransactionRunner
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.data.repository.createTranslationPipeline
import com.snapword.app.service.AndroidAiProxyAuth
import com.snapword.app.widget.WordWidgetProvider
import com.snapword.app.worker.EnrichSweepWorker
import com.snapword.app.worker.EnrichWordWorker

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val secretStore: SecretStore by lazy { SecretStore(appContext) }
    val prefs: PrefsStore by lazy { PrefsStore(appContext, secretStore) }
    val aiProxyConfigCache: AiProxyConfigCache by lazy { AiProxyConfigCache() }
    val aiProxyAuth: AndroidAiProxyAuth by lazy {
        AndroidAiProxyAuth(appContext, secretStore, prefs)
    }
    val database: SnapWordDatabase by lazy { SnapWordDatabase.getInstance(appContext) }
    val offlineDictionary: OfflineDictionary by lazy { OfflineDictionary(appContext) }
    val mlKitTranslator: AndroidMlKitTranslator by lazy {
        AndroidMlKitTranslator(enabledProvider = { prefs.settings.value.mlKitOfflineTranslate })
    }
    private val txRunner: TransactionRunner by lazy {
        object : TransactionRunner {
            override suspend fun <T> run(block: suspend () -> T): T =
                database.withTransaction { block() }
        }
    }
    val packStore: RoomPackStore by lazy { RoomPackStore(database) }
    val packRepository: PackRepository by lazy {
        PackRepository(store = packStore, txRunner = txRunner)
    }
    val packCatalog: PackCatalogClient by lazy { PackCatalogClient() }
    val repository: WordRepository by lazy {
        WordRepository(
            store = RoomWordStore(database.wordDao()),
            txRunner = txRunner,
            onWidgetRefresh = { WordWidgetProvider.requestUpdate(appContext) },
            packDailyFlow = packStore.observePackDailyStats(),
            packReviews = packStore::getAllPackReviewsOnce
        )
    }
    val translationPipeline: TranslationPipeline by lazy {
        createTranslationPipeline(
            repository = repository,
            offlineDictionary = offlineDictionary,
            prefs = prefs,
            offlineSentenceTranslate = { sentence -> mlKitTranslator.translateSentenceIfReady(sentence) },
            onScheduleDeferredEnrich = { wordId -> EnrichWordWorker.enqueue(appContext, wordId) },
            onScheduleDelayedSweep = { EnrichSweepWorker.enqueueDelayed(appContext) },
            proxySentenceTranslate = { sentence ->
                val settings = prefs.settings.value
                val proxyUrl = prefs.effectiveAiProxyUrl(BuildConfig.AI_PROXY_URL)
                if (!settings.aiProxyEnabled || !settings.effectiveOnlineEnrichment || prefs.getApiKey().isNotBlank() || proxyUrl.isBlank()) {
                    GatewayOutcome.Busy
                } else if (!aiProxyConfigCache.isSentenceAllowed(proxyUrl)) {
                    GatewayOutcome.Busy
                } else {
                    AiGateway.translateSentence(
                        sentence = sentence,
                        userApiKey = "",
                        model = prefs.getModel(),
                        idTokenProvider = { aiProxyAuth.getStoredIdToken() },
                        proxyBaseUrl = proxyUrl
                    )
                }
            }
        )
    }
    val mixedWriter: MixedWriter by lazy {
        MixedWriter(
            repository = repository,
            offlineLookup = { query -> offlineDictionary.lookup(query) },
            turkishCandidates = { query -> offlineDictionary.turkishCandidates(query) },
            apiKeyProvider = { prefs.getApiKey() },
            modelProvider = { prefs.getModel() },
            onlineEnrichmentEnabled = { prefs.settings.value.effectiveOnlineEnrichment },
            autoSaveProvider = { prefs.settings.value.autoSave },
            aiProxyEnabled = { prefs.settings.value.aiProxyEnabled },
            proxyUrlProvider = { prefs.effectiveAiProxyUrl(BuildConfig.AI_PROXY_URL) },
            idTokenProvider = { aiProxyAuth.getStoredIdToken() },
            remoteConfigProvider = { url -> aiProxyConfigCache.get(url) }
        )
    }
    val driveAuth: com.snapword.app.service.AndroidDriveAuth by lazy {
        com.snapword.app.service.AndroidDriveAuth(appContext, secretStore, prefs)
    }
    val syncManager: com.snapword.app.service.AndroidSyncManager by lazy {
        com.snapword.app.service.AndroidSyncManager(appContext, driveAuth, repository, packRepository, prefs)
    }
}
