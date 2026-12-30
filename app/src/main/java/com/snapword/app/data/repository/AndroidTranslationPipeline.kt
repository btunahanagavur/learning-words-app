package com.snapword.app.data.repository

import com.snapword.app.data.local.OfflineDictionary
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.data.remote.GatewayOutcome
import com.snapword.app.data.remote.SentenceTranslation

fun createTranslationPipeline(
    repository: WordRepository,
    offlineDictionary: OfflineDictionary,
    prefs: PrefsStore,
    offlineSentenceTranslate: (suspend (String) -> SentenceTranslation?)? = null,
    onScheduleDeferredEnrich: (Long) -> Unit = {},
    onScheduleDelayedSweep: () -> Unit = {},
    proxySentenceTranslate: (suspend (String) -> GatewayOutcome<SentenceTranslation>)? = null
): TranslationPipeline = TranslationPipeline(
    repository = repository,
    offlineLookup = { offlineDictionary.lookup(it) },
    apiKeyProvider = { prefs.getApiKey() },
    modelProvider = { prefs.getModel() },
    onlineEnrichmentEnabled = { prefs.settings.value.effectiveOnlineEnrichment },
    offlineSentenceTranslate = offlineSentenceTranslate,
    onScheduleDeferredEnrich = onScheduleDeferredEnrich,
    onScheduleDelayedSweep = onScheduleDelayedSweep,
    turkishCandidates = { offlineDictionary.turkishCandidates(it) },
    spellSuggestions = { offlineDictionary.spellSuggestions(it) },
    recallGateEnabled = { prefs.settings.value.recallGateEnabled },
    trLinkLookup = { offlineDictionary.lookupTrLink(it) },
    proxySentenceTranslate = proxySentenceTranslate
)
