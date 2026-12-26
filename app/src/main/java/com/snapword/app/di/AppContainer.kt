package com.snapword.app.di

import android.content.Context
import com.snapword.app.data.local.OfflineDictionary
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.data.local.SecretStore
import com.snapword.app.data.local.SnapWordDatabase
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.data.repository.WordRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val secretStore: SecretStore by lazy { SecretStore(appContext) }
    val prefs: PrefsStore by lazy { PrefsStore(appContext, secretStore) }
    val database: SnapWordDatabase by lazy { SnapWordDatabase.getInstance(appContext) }
    val offlineDictionary: OfflineDictionary by lazy { OfflineDictionary(appContext) }
    val repository: WordRepository by lazy { WordRepository(appContext, database.wordDao()) }
    val translationPipeline: TranslationPipeline by lazy {
        TranslationPipeline(repository, offlineDictionary, prefs)
    }
}
