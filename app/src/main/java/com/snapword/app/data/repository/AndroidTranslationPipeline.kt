package com.snapword.app.data.repository

import com.snapword.app.data.local.OfflineDictionary
import com.snapword.app.data.local.PrefsStore

fun createTranslationPipeline(
    repository: WordRepository,
    offlineDictionary: OfflineDictionary,
    prefs: PrefsStore,
    onScheduleDeferredEnrich: (Long) -> Unit = {},
    onScheduleDelayedSweep: () -> Unit = {}
): TranslationPipeline = TranslationPipeline(
    repository = repository,
    offlineLookup = { offlineDictionary.lookup(it) },
    apiKeyProvider = { prefs.getApiKey() },
    modelProvider = { prefs.getModel() },
    onlineEnrichmentEnabled = { prefs.settings.value.onlineEnrichment },
    onScheduleDeferredEnrich = onScheduleDeferredEnrich,
    onScheduleDelayedSweep = onScheduleDelayedSweep,
    turkishCandidates = { offlineDictionary.turkishCandidates(it) },
    spellSuggestions = { offlineDictionary.spellSuggestions(it) }
)
