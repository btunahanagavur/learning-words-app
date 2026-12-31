package com.snapword.app.data.repository

import com.snapword.app.data.local.DictHit
import com.snapword.app.data.local.LookupEventRecord
import com.snapword.app.data.local.TrLink
import com.snapword.app.data.remote.FreeServerCooldown
import com.snapword.app.data.remote.FreeTranslator
import com.snapword.app.data.remote.GeminiTranslator
import com.snapword.app.data.remote.LookupException
import com.snapword.app.data.remote.SentenceTranslation
import com.snapword.app.data.remote.suspendRunCatching
import com.snapword.app.domain.FunctionWords
import com.snapword.app.domain.RecallGate
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.SensitiveText
import com.snapword.app.domain.Srs
import com.snapword.app.domain.TextTokenizer
import com.snapword.app.domain.UpsertResult
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordFormat
import com.snapword.app.domain.study.LearningReport
import com.snapword.app.platform.ioDispatcher
import com.snapword.app.platform.nowMillis
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withTimeoutOrNull

enum class LookupSource(val badge: String) {
    SAVED("Defterinde kayıtlı"),
    OFFLINE_DICT("Çevrimdışı sözlük"),
    OFFLINE_MLKIT("Çevrimdışı çeviri (ML Kit)"),
    AI("Gemini AI"),
    FREE_ONLINE("Ücretsiz sözlük")
}

sealed interface LookupEvent {
    data class Loading(val query: String) : LookupEvent
    data class Ready(
        val entry: WordEntry,
        val source: LookupSource,
        val isEnriching: Boolean,
        val upsertResult: UpsertResult? = null,
        val enrichmentNote: String? = null,
        val isConfigWarning: Boolean = false,
        val enrichingWithAi: Boolean = false,
        val skippedAutoSave: Boolean = false,
        val recallGate: Boolean = false,
        val recallDaysAgo: Int = 0,
        val trLink: TrLink? = null
    ) : LookupEvent

    /** Türkçe sözcüğün birden çok karşılığı var; kullanıcı seçene kadar hiçbir şey kaydedilmez. */
    data class Choices(val query: String, val candidates: List<DictHit>) : LookupEvent

    /** Hassas bilgi algılandı; kullanıcı onaylamadan internete gönderilmez. */
    data class NeedsConsent(val query: String, val kind: SensitiveText.Kind) : LookupEvent

    data class Error(
        val message: String,
        val isConfigError: Boolean = false,
        val isNetworkOffline: Boolean = false,
        val isNotFound: Boolean = false
    ) : LookupEvent
}

sealed interface SentenceLookupEvent {
    data class Loading(val sentence: String) : SentenceLookupEvent
    data class Ready(
        val result: SentenceTranslation,
        val source: LookupSource
    ) : SentenceLookupEvent
    data class Glossary(
        val sentence: String,
        val words: List<DictHit>,
        val reason: String? = null
    ) : SentenceLookupEvent
    data class NeedsConsent(
        val sentence: String,
        val kind: SensitiveText.Kind
    ) : SentenceLookupEvent
    data class Error(
        val message: String,
        val isConfigError: Boolean = false,
        val isNetworkOffline: Boolean = false
    ) : SentenceLookupEvent
}

private data class OnlineOutcome(
    val entry: WordEntry? = null,
    val usedAi: Boolean = false,
    val error: Throwable? = null,
    val timedOut: Boolean = false
)

/**
 * Hibrit çeviri hattı (v4.2):
 * 1) Defterimde zaten varsa <10 ms'de göster (enrichState == PENDING ise zenginleştirmeye devam et)
 * 2) Çevrimdışı Wiktionary+Tatoeba+WikDict sözlüğünde varsa <30 ms'de anında göster
 * 3) Çevrimiçi olarak Gemini AI -> FreeTranslator sırasıyla ID tabanlı güvenle zenginleştir
 */
class TranslationPipeline(
    private val repository: WordRepository,
    private val offlineLookup: suspend (String) -> DictHit?,
    private val apiKeyProvider: () -> String,
    private val modelProvider: () -> String,
    private val onlineEnrichmentEnabled: () -> Boolean = { true },
    private val aiTranslate: suspend (word: String, context: String, apiKey: String, model: String, lockWord: Boolean) -> WordEntry =
        { w, ctx, key, model, lock -> GeminiTranslator.translate(w, key, model, contextSentence = ctx, lockWord = lock) },
    private val freeTranslate: suspend (word: String) -> WordEntry =
        { w -> FreeTranslator.translate(w) },
    private val aiEnrich: suspend (partial: WordEntry, apiKey: String, model: String) -> WordEntry =
        { p, key, model -> GeminiTranslator.enrichWord(p, key, model) },
    private val aiTranslateSentence: suspend (sentence: String, apiKey: String, model: String) -> SentenceTranslation =
        { s, key, model -> GeminiTranslator.translateSentence(s, key, model) },
    private val freeTranslateSentence: suspend (sentence: String) -> SentenceTranslation =
        { s -> FreeTranslator.translateSentence(s) },
    private val offlineSentenceTranslate: (suspend (sentence: String) -> SentenceTranslation?)? = null,
    private val freeServerCooldown: FreeServerCooldown = FreeServerCooldown.shared,
    private val onScheduleDeferredEnrich: (Long) -> Unit = {},
    private val onScheduleDelayedSweep: () -> Unit = {},
    private val popupTimeoutMs: Long = 12_000L,
    private val turkishCandidates: suspend (String) -> List<DictHit> = { emptyList() },
    private val spellSuggestions: suspend (String) -> List<DictHit> = { emptyList() },
    private val onRateLimited: () -> Unit = {},
    private val recallGateEnabled: () -> Boolean = { true },
    private val trLinkLookup: suspend (String) -> TrLink? = { null },
    private val clock: () -> Long = { nowMillis() },
    private val proxySentenceTranslate: (suspend (sentence: String) -> com.snapword.app.data.remote.GatewayOutcome<SentenceTranslation>)? = null
) {
    private val sentenceCacheMutex = kotlinx.coroutines.sync.Mutex()
    private val sentenceCache = mutableMapOf<String, Pair<SentenceTranslation, LookupSource>>()

    fun lookupAndEnrich(
        rawText: String,
        forceRefresh: Boolean = false,
        autoSave: Boolean = true,
        initialTags: String = "",
        contextSentence: String = "",
        refreshWordId: Long? = null,
        userConfirmed: Boolean = false
    ): Flow<LookupEvent> = flow {
        val clean = GeminiTranslator.sanitizeInput(rawText)
        if (clean.isEmpty()) {
            emit(LookupEvent.Error("Geçerli bir kelime seçilmedi."))
            return@flow
        }

        val rawContext = contextSentence.trim().take(260)
        val cleanContext = if (SensitiveText.find(rawContext) != null) "" else rawContext
        val onlineAllowed = onlineEnrichmentEnabled()
        val apiKey = if (onlineAllowed) apiKeyProvider() else ""
        val useAi = onlineAllowed && apiKey.isNotBlank()

        // 1. Saved DB hit
        var baselineEntry: WordEntry? = null
        var initialUpsert: UpsertResult? = null
        var baselineSource: LookupSource = LookupSource.OFFLINE_DICT
        var baselineTrLink: TrLink? = null
        var offlineHitCache: DictHit? = null
        var offlineHitChecked = false

        if (!forceRefresh) {
            val saved = repository.findByWordOrForm(clean) { q ->
                offlineHitCache = offlineLookup(q)
                offlineHitChecked = true
                offlineHitCache?.takeUnless { it.viaTurkish }?.word
            }
            if (saved != null) {
                val now = clock()
                val lastSeenAt = repository.getLastSeenAt(saved)
                baselineTrLink = trLinkLookup(saved.word)
                val withContext = saved.copy(
                    tags = if (initialTags.isNotBlank()) WordFormat.mergeTags(saved.tags, initialTags) else saved.tags,
                    contextSentence = saved.contextSentence.ifBlank { cleanContext }
                )
                if (recallGateEnabled() && RecallGate.shouldAsk(saved, lastSeenAt, now)) {
                    val daysAgo = ((now - lastSeenAt) / Srs.DAY_MS).toInt().coerceAtLeast(0)
                    emit(
                        LookupEvent.Ready(
                            entry = withContext,
                            source = LookupSource.SAVED,
                            isEnriching = false,
                            upsertResult = null,
                            recallGate = true,
                            recallDaysAgo = daysAgo,
                            trLink = baselineTrLink
                        )
                    )
                    return@flow
                }
                val upsert = if (autoSave) {
                    repository.recordLookupEvent(saved.word, LookupEventRecord.SOURCE_POPUP, "", now)
                    if (initialTags.isNotBlank() || (saved.contextSentence.isBlank() && cleanContext.isNotBlank())) {
                        repository.upsertWord(withContext, overwriteContent = false, incrementLookup = true)
                    } else {
                        repository.registerLookup(saved.id)
                    }
                } else null
                val shown = if (upsert != null) repository.getById(upsert.id) ?: withContext else withContext
                val shouldResumeEnrich = onlineAllowed && shown.enrichState != WordEntry.ENRICH_DONE
                emit(
                    LookupEvent.Ready(
                        entry = shown,
                        source = LookupSource.SAVED,
                        isEnriching = shouldResumeEnrich,
                        upsertResult = upsert,
                        enrichingWithAi = useAi,
                        trLink = baselineTrLink
                    )
                )
                if (!shouldResumeEnrich) return@flow
                baselineEntry = shown
                initialUpsert = upsert
                baselineSource = LookupSource.SAVED
            }
        }

        // 2. Instant offline dictionary hit (<30 ms)
        val skipAutoSave = autoSave && baselineEntry == null && FunctionWords.shouldSkipAutoSave(clean)
        val effectiveAutoSave = autoSave && !skipAutoSave

        if (baselineEntry == null) {
            val offlineHit = if (forceRefresh) null else if (offlineHitChecked) offlineHitCache else offlineLookup(clean)
            if (offlineHit?.viaTurkish == true) {
                val candidates = turkishCandidates(clean)
                if (candidates.size > 1) {
                    emit(LookupEvent.Choices(clean, candidates))
                    return@flow
                }
            }
            if (offlineHit != null) {
                baselineTrLink = offlineHit.trLink ?: trLinkLookup(offlineHit.word)
                val hitEntry = offlineHit.toWordEntry().copy(
                    tags = initialTags.trim(),
                    contextSentence = cleanContext
                )
                val needsOnline = onlineAllowed && (useAi || hitEntry.turkish.isBlank())
                val toSave = hitEntry.copy(
                    enrichState = if (needsOnline) WordEntry.ENRICH_PENDING else WordEntry.ENRICH_DONE
                )
                val alreadyDone: Boolean
                if (effectiveAutoSave) {
                    initialUpsert = repository.upsertWord(toSave, overwriteContent = false, incrementLookup = true)
                    baselineEntry = repository.getById(initialUpsert.id) ?: toSave.copy(id = initialUpsert.id)
                    repository.recordLookupEvent(baselineEntry.word, LookupEventRecord.SOURCE_POPUP, "", clock())
                    // N7: If existing row (e.g. "run" matched from "running") is already ENRICH_DONE, skip online call.
                    alreadyDone = baselineEntry.enrichState == WordEntry.ENRICH_DONE
                } else {
                    baselineEntry = toSave
                    alreadyDone = false
                }
                val willEnrich = needsOnline && !alreadyDone
                emit(
                    LookupEvent.Ready(
                        entry = baselineEntry,
                        source = if (initialUpsert?.wasExisting == true) LookupSource.SAVED else LookupSource.OFFLINE_DICT,
                        isEnriching = willEnrich,
                        upsertResult = initialUpsert,
                        enrichingWithAi = useAi,
                        skippedAutoSave = skipAutoSave,
                        trLink = baselineTrLink
                    )
                )
                if (!willEnrich) return@flow
            } else if (!onlineAllowed) {
                if (!clean.contains(' ')) {
                    val suggestions = spellSuggestions(clean)
                    if (suggestions.isNotEmpty()) {
                        emit(LookupEvent.Choices(clean, suggestions))
                        return@flow
                    }
                }
                if (SensitiveText.find(clean) == null) {
                    repository.recordLookupEvent(
                        word = clean,
                        source = LookupEventRecord.SOURCE_POPUP,
                        result = LearningReport.RESULT_MISSING,
                        at = clock()
                    )
                }
                emit(
                    LookupEvent.Error(
                        message = "Çevrimdışı sözlükte bulunamadı. Ayarlar'dan çevrimiçi zenginleştirmeyi açabilirsin.",
                        isNetworkOffline = true,
                        isNotFound = true
                    )
                )
                return@flow
            } else {
                val sensitiveKind = SensitiveText.find(clean)
                if (sensitiveKind != null && !userConfirmed) {
                    emit(LookupEvent.NeedsConsent(clean, sensitiveKind))
                    return@flow
                }
                emit(LookupEvent.Loading(clean))
            }
        }

        // 3. Background online enrichment with timeout & Gemini -> FreeTranslator fallback
        val target = baselineEntry?.word ?: clean
        val rawEffectiveContext = baselineEntry?.contextSentence?.ifBlank { cleanContext } ?: cleanContext
        val effectiveContext = if (SensitiveText.find(rawEffectiveContext) != null) "" else rawEffectiveContext
        val targetSensitiveKind = if (!userConfirmed) {
            SensitiveText.find(target) ?: SensitiveText.find(rawEffectiveContext)
        } else null
        if (targetSensitiveKind != null) {
            if (baselineEntry != null) {
                emit(
                    LookupEvent.Ready(
                        entry = baselineEntry,
                        source = baselineSource,
                        isEnriching = false,
                        upsertResult = initialUpsert,
                        enrichmentNote = "Hassas bilgi algılandı (${targetSensitiveKind.label}) — çevrimiçi gönderilmedi.",
                        skippedAutoSave = skipAutoSave,
                        trLink = baselineTrLink
                    )
                )
            } else {
                emit(LookupEvent.NeedsConsent(clean, targetSensitiveKind))
            }
            return@flow
        }
        val lockWord = baselineEntry != null || refreshWordId != null || forceRefresh
        val outcome = fetchOnline(
            target = target,
            context = effectiveContext,
            apiKey = apiKey,
            model = modelProvider(),
            useAi = useAi,
            lockWord = lockWord
        )

        val enriched = outcome.entry
        if (enriched != null) {
            // P2-1: Keep ENRICH_PENDING when user has an API key but Gemini fell back to FreeTranslator.
            val targetEnrichState = if (outcome.usedAi || !useAi) WordEntry.ENRICH_DONE else WordEntry.ENRICH_PENDING
            val tagged = enriched.copy(
                tags = initialTags.trim(),
                contextSentence = effectiveContext,
                enrichState = targetEnrichState
            )
            val prefer = outcome.usedAi
            var refreshMismatchNote: String? = null

            val shown: WordEntry = when {
                effectiveAutoSave && initialUpsert != null && baselineEntry != null -> {
                    // P0-1: Always update by ID, never re-lookup by AI-returned word.
                    // Never resurrect if user already undid the row.
                    val updated = repository.applyEnrichment(
                        baseId = baselineEntry.id,
                        expectedUpdatedAt = baselineEntry.updatedAt,
                        ai = tagged,
                        isNewRow = !initialUpsert.wasExisting,
                        preferEnrichment = prefer,
                        targetEnrichState = targetEnrichState
                    ) ?: return@flow
                    updated
                }
                // R1: Persist explicit refresh on a known saved row ID even when autoSave is false.
                refreshWordId != null -> {
                    val refreshed = repository.applyRefresh(
                        wordId = refreshWordId,
                        fresh = tagged,
                        preferEnrichment = prefer,
                        targetEnrichState = targetEnrichState
                    ) ?: tagged
                    if (SearchFold.normalizeKey(tagged.word) != SearchFold.normalizeKey(refreshed.word)) {
                        refreshMismatchNote = "Farklı kelime döndü, mevcut kayıt korundu"
                    }
                    refreshed
                }
                effectiveAutoSave -> {
                    val merged = if (baselineEntry != null) {
                        WordFormat.mergeWordFields(baselineEntry, tagged, preferEnrichment = prefer)
                    } else tagged
                    val saved = repository.upsertWord(
                        entry = merged,
                        overwriteContent = forceRefresh,
                        incrementLookup = !forceRefresh
                    )
                    initialUpsert = saved
                    repository.getById(saved.id) ?: merged.copy(id = saved.id)
                }
                else -> {
                    // R2: Stamp actual targetEnrichState instead of inheriting baselineEntry.enrichState.
                    val merged = if (baselineEntry != null) {
                        WordFormat.mergeWordFields(baselineEntry, tagged, preferEnrichment = prefer)
                    } else tagged
                    merged.copy(enrichState = targetEnrichState)
                }
            }

            if (targetEnrichState == WordEntry.ENRICH_PENDING && (effectiveAutoSave || refreshWordId != null)) {
                onScheduleDelayedSweep()
            }

            val note = when {
                refreshMismatchNote != null -> refreshMismatchNote
                useAi && !outcome.usedAi -> "Gemini yoğun — ücretsiz sözlük gösteriliyor"
                else -> null
            }

            emit(
                LookupEvent.Ready(
                    entry = shown,
                    source = if (refreshMismatchNote != null) LookupSource.SAVED
                    else if (outcome.usedAi) LookupSource.AI else LookupSource.FREE_ONLINE,
                    isEnriching = false,
                    upsertResult = initialUpsert,
                    enrichmentNote = note,
                    skippedAutoSave = skipAutoSave,
                    trLink = baselineTrLink ?: trLinkLookup(shown.word)
                )
            )
        } else {
            val tx = outcome.error as? LookupException
            if (baselineEntry != null) {
                if (tx?.isConfigError == true) {
                    if (effectiveAutoSave && initialUpsert != null) {
                        repository.markEnrichState(initialUpsert.id, WordEntry.ENRICH_FAILED)
                    }
                    emit(
                        LookupEvent.Ready(
                            entry = baselineEntry,
                            source = baselineSource,
                            isEnriching = false,
                            upsertResult = initialUpsert,
                            enrichmentNote = "API anahtarı geçersiz — Ayarlar'dan düzelt",
                            isConfigWarning = true,
                            skippedAutoSave = skipAutoSave,
                            trLink = baselineTrLink
                        )
                    )
                } else {
                    if (effectiveAutoSave && initialUpsert != null) {
                        onScheduleDeferredEnrich(initialUpsert.id)
                    }
                    val note = when {
                        outcome.timedOut -> "Bağlantı yavaş — çevrimdışı sözlük gösteriliyor"
                        tx?.isNetworkOffline == true -> "Çevrimdışı mod — Wiktionary"
                        else -> "Çevrimdışı sözlük gösteriliyor"
                    }
                    emit(
                        LookupEvent.Ready(
                            entry = baselineEntry,
                            source = baselineSource,
                            isEnriching = false,
                            upsertResult = initialUpsert,
                            enrichmentNote = note,
                            skippedAutoSave = skipAutoSave,
                            trLink = baselineTrLink
                        )
                    )
                }
            } else {
                if (!clean.contains(' ') && tx?.isConfigError != true) {
                    val suggestions = spellSuggestions(clean)
                    if (suggestions.isNotEmpty()) {
                        emit(LookupEvent.Choices(clean, suggestions))
                        return@flow
                    }
                }
                val isNotFound = tx?.isConfigError != true && !outcome.timedOut
                if (isNotFound && SensitiveText.find(clean) == null) {
                    repository.recordLookupEvent(
                        word = clean,
                        source = LookupEventRecord.SOURCE_POPUP,
                        result = LearningReport.RESULT_MISSING,
                        at = clock()
                    )
                }
                emit(
                    LookupEvent.Error(
                        message = when {
                            outcome.timedOut -> "İstek zaman aşımına uğradı. Tekrar dene."
                            else -> tx?.message ?: "Çeviri alınamadı. İnternet bağlantını kontrol et."
                        },
                        isConfigError = tx?.isConfigError == true,
                        isNetworkOffline = tx?.isNetworkOffline == true,
                        isNotFound = isNotFound
                    )
                )
            }
        }
    }.catch { e ->
        if (e is CancellationException) throw e
        emit(LookupEvent.Error("Kayıt sırasında hata oluştu."))
    }.flowOn(ioDispatcher)

    fun translateSentence(rawText: String, userConfirmed: Boolean = false): Flow<SentenceLookupEvent> = flow {
        val clean = rawText.replace(Regex("\\s+"), " ").trim()
        if (clean.isEmpty()) {
            emit(SentenceLookupEvent.Error("Çevrilecek bir mesaj bulunamadı."))
            return@flow
        }

        val cacheKey = clean.lowercase()
        val cached = sentenceCacheMutex.withLock { sentenceCache[cacheKey] }
        if (cached != null) {
            emit(SentenceLookupEvent.Ready(cached.first, cached.second))
            return@flow
        }

        emit(SentenceLookupEvent.Loading(clean))

        val onlineAllowed = onlineEnrichmentEnabled()
        val sensitiveKind = if (onlineAllowed && !userConfirmed) SensitiveText.find(clean) else null
        if (sensitiveKind != null) {
            // Try local offline ML Kit first without sending anything online
            val mlHit = offlineSentenceTranslate?.let { suspendRunCatching { it.invoke(clean) }.getOrNull() }
            if (mlHit != null && mlHit.translation.isNotBlank()) {
                emit(SentenceLookupEvent.Ready(mlHit, LookupSource.OFFLINE_MLKIT))
            } else {
                emit(SentenceLookupEvent.NeedsConsent(clean, sensitiveKind))
            }
            return@flow
        }

        val apiKey = if (onlineAllowed) apiKeyProvider() else ""
        val useAi = onlineAllowed && apiKey.isNotBlank()
        var failureReason: String? = null
        var isConfigErr = false
        var isOfflineErr = !onlineAllowed

        // 1. Gemini (when online & key configured)
        var outcome: Pair<SentenceTranslation, LookupSource>? = null
        if (useAi) {
            val aiTimeoutMs = minOf(8_000L, (popupTimeoutMs * 2) / 3)
            var aiErr: Throwable? = null
            outcome = withTimeoutOrNull(aiTimeoutMs) {
                val aiRes = suspendRunCatching { aiTranslateSentence(clean, apiKey, modelProvider()) }
                if (aiRes.isSuccess) {
                    aiRes.getOrThrow() to LookupSource.AI
                } else {
                    aiErr = aiRes.exceptionOrNull()
                    null
                }
            }
            if (outcome == null) {
                val err = aiErr as? LookupException
                if (err?.isConfigError == true) {
                    isConfigErr = true
                    failureReason = err.message
                } else if (err?.isNetworkOffline == true) {
                    isOfflineErr = true
                    failureReason = err.message
                } else if (err != null) {
                    failureReason = err.message
                }
            }
        }

        // 1b. Keyless AI proxy (ONLY when user has no own key, online enabled, and proxy configured)
        if (outcome == null && !useAi && onlineAllowed && proxySentenceTranslate != null && !isConfigErr && !isOfflineErr) {
            val aiTimeoutMs = minOf(8_000L, (popupTimeoutMs * 2) / 3)
            val proxyRes = withTimeoutOrNull(aiTimeoutMs) {
                suspendRunCatching { proxySentenceTranslate.invoke(clean) }.getOrNull()
            }
            when (proxyRes) {
                is com.snapword.app.data.remote.GatewayOutcome.Ok -> outcome = proxyRes.value to LookupSource.AI
                is com.snapword.app.data.remote.GatewayOutcome.DailyLimit -> failureReason = proxyRes.message
                com.snapword.app.data.remote.GatewayOutcome.Busy,
                com.snapword.app.data.remote.GatewayOutcome.Unauthorized,
                is com.snapword.app.data.remote.GatewayOutcome.Failed,
                null -> Unit
            }
        }

        // 2. Android optional ML Kit offline translator (works offline when model is ready)
        if (outcome == null && offlineSentenceTranslate != null && !isConfigErr) {
            val mlHit = suspendRunCatching { offlineSentenceTranslate.invoke(clean) }.getOrNull()
            if (mlHit != null && mlHit.translation.isNotBlank()) {
                outcome = mlHit to LookupSource.OFFLINE_MLKIT
            }
        }

        // 3. Free online server (ONLY if online enabled and shared 10-min 429 cooldown is inactive)
        if (outcome == null && onlineAllowed && !isConfigErr && !isOfflineErr) {
            if (freeServerCooldown.isActive()) {
                failureReason = "Ücretsiz çeviri sunucusu geçici olarak beklemede."
            } else {
                val freeTimeoutMs = if (useAi) maxOf(3_000L, popupTimeoutMs - minOf(8_000L, (popupTimeoutMs * 2) / 3)) else popupTimeoutMs
                var freeErr: Throwable? = null
                outcome = withTimeoutOrNull(freeTimeoutMs) {
                    val res = suspendRunCatching { freeTranslateSentence(clean) }
                    if (res.isSuccess) {
                        res.getOrThrow() to LookupSource.FREE_ONLINE
                    } else {
                        freeErr = res.exceptionOrNull()
                        null
                    }
                }
                val freeTx = freeErr as? LookupException
                if (freeTx?.isRateLimit == true) {
                    freeServerCooldown.markRateLimited()
                    onRateLimited()
                    failureReason = "Ücretsiz çeviri sınırı doldu."
                } else if (freeTx?.isNetworkOffline == true) {
                    isOfflineErr = true
                    failureReason = freeTx.message
                } else if (outcome == null) {
                    failureReason = freeTx?.message ?: "Cümle çevirisi zaman aşımına uğradı."
                }
            }
        } else if (outcome == null && !onlineAllowed) {
            failureReason = "Çevrimiçi çeviri kapalı."
        }

        if (outcome != null) {
            sentenceCacheMutex.withLock {
                if (sentenceCache.size >= SENTENCE_CACHE_LIMIT && !sentenceCache.containsKey(cacheKey)) {
                    sentenceCache.keys.firstOrNull()?.let { sentenceCache.remove(it) }
                }
                sentenceCache[cacheKey] = outcome
            }
            emit(SentenceLookupEvent.Ready(outcome.first, outcome.second))
            return@flow
        }

        // 4. Offline word-by-word glossary fallback (excluding function words)
        val glossary = buildOfflineGlossary(clean)
        if (glossary.isNotEmpty() && !isConfigErr) {
            emit(SentenceLookupEvent.Glossary(sentence = clean, words = glossary, reason = failureReason))
        } else {
            emit(
                SentenceLookupEvent.Error(
                    message = failureReason ?: "Cümle çevrilemedi. Bağlantını kontrol et.",
                    isConfigError = isConfigErr,
                    isNetworkOffline = isOfflineErr
                )
            )
        }
    }.catch { e ->
        if (e is CancellationException) throw e
        val tx = e as? LookupException
        if (tx?.isRateLimit == true) {
            freeServerCooldown.markRateLimited()
            onRateLimited()
        }
        val clean = rawText.replace(Regex("\\s+"), " ").trim()
        val glossary = if (clean.isNotEmpty() && tx?.isConfigError != true) buildOfflineGlossary(clean) else emptyList()
        if (glossary.isNotEmpty()) {
            emit(SentenceLookupEvent.Glossary(clean, glossary, tx?.message))
        } else {
            emit(
                SentenceLookupEvent.Error(
                    message = tx?.message ?: "Cümle çevrilemedi. Bağlantını kontrol et.",
                    isConfigError = tx?.isConfigError == true,
                    isNetworkOffline = tx?.isNetworkOffline == true
                )
            )
        }
    }.flowOn(ioDispatcher)

    private suspend fun buildOfflineGlossary(sentence: String): List<DictHit> {
        val tokens = TextTokenizer.extractPickableWords(sentence, maxCount = 24)
        val seen = HashSet<String>()
        val hits = ArrayList<DictHit>()
        for (raw in tokens) {
            val cleanTok = raw.trim()
            val key = cleanTok.lowercase()
            if (cleanTok.isEmpty() || !seen.add(key)) continue
            if (FunctionWords.shouldSkipAutoSave(cleanTok)) continue
            val hit = offlineLookup(cleanTok)
            if (hit != null && hit.turkish.isNotBlank()) {
                hits.add(hit)
            }
        }
        return hits
    }

    private suspend fun fetchOnline(
        target: String,
        context: String,
        apiKey: String,
        model: String,
        useAi: Boolean,
        lockWord: Boolean
    ): OnlineOutcome {
        if (useAi) {
            val aiTimeoutMs = minOf(8_000L, (popupTimeoutMs * 2) / 3)
            val freeTimeoutMs = maxOf(3_000L, popupTimeoutMs - aiTimeoutMs)

            var aiErr: Throwable? = null
            var aiTimedOut = false
            val aiOutcome = withTimeoutOrNull(aiTimeoutMs) {
                val aiRes = suspendRunCatching { aiTranslate(target, context, apiKey, model, lockWord) }
                if (aiRes.isSuccess) {
                    OnlineOutcome(entry = aiRes.getOrThrow(), usedAi = true)
                } else {
                    aiErr = aiRes.exceptionOrNull()
                    null
                }
            }
            if (aiOutcome != null) return aiOutcome
            if (aiErr == null) aiTimedOut = true

            val tx = aiErr as? LookupException
            if (tx?.isConfigError == true || tx?.isNetworkOffline == true || freeServerCooldown.isActive()) {
                return OnlineOutcome(error = aiErr)
            }

            // Non-config Gemini error or timeout: fall back to FreeTranslator within remaining budget
            val freeOutcome = withTimeoutOrNull(freeTimeoutMs) {
                val freeRes = suspendRunCatching { freeTranslate(target) }
                if (freeRes.isSuccess) {
                    OnlineOutcome(entry = freeRes.getOrThrow(), usedAi = false)
                } else {
                    val fErr = freeRes.exceptionOrNull()
                    if ((fErr as? LookupException)?.isRateLimit == true) {
                        freeServerCooldown.markRateLimited()
                        onRateLimited()
                    }
                    OnlineOutcome(error = aiErr ?: fErr, timedOut = aiTimedOut && fErr == null)
                }
            }
            return freeOutcome ?: OnlineOutcome(error = aiErr, timedOut = true)
        } else {
            if (freeServerCooldown.isActive()) {
                return OnlineOutcome(
                    error = LookupException(
                        "Ücretsiz çeviri sunucusu geçici olarak beklemede.",
                        isRateLimit = true
                    )
                )
            }
            val timed = withTimeoutOrNull(popupTimeoutMs) {
                val freeRes = suspendRunCatching { freeTranslate(target) }
                if (freeRes.isSuccess) {
                    OnlineOutcome(entry = freeRes.getOrThrow(), usedAi = false)
                } else {
                    val fErr = freeRes.exceptionOrNull()
                    if ((fErr as? LookupException)?.isRateLimit == true) {
                        freeServerCooldown.markRateLimited()
                        onRateLimited()
                    }
                    OnlineOutcome(error = fErr)
                }
            }
            return timed ?: OnlineOutcome(timedOut = true)
        }
    }

    /** Manuel Ekle için "Boş alanları doldur": kullanıcının yazdığı alanları ASLA ezmez. */
    suspend fun fillMissingFields(partial: WordEntry, userConfirmed: Boolean = false): WordEntry {
        val target = partial.word.trim().ifEmpty { partial.turkish.trim() }
        if (target.isEmpty()) {
            throw LookupException("Önce İngilizce kelime veya Türkçe anlam yaz.")
        }

        var working = partial
        // 1. Offline dictionary fills empty fields instantly
        offlineLookup(target)?.let { hit ->
            working = WordFormat.mergeWordFields(working, hit.toWordEntry(), preferEnrichment = false)
        }

        if (!onlineEnrichmentEnabled()) return working
        if (!userConfirmed && SensitiveText.find(target) != null) return working

        // 2. If key fields are still blank, enrich online without overwriting user text
        val needsOnline = working.turkish.isBlank() ||
            working.word.isBlank() ||
            working.exampleEn.isBlank() ||
            working.exampleTr.isBlank() ||
            working.phonetic.isBlank() ||
            working.level.isBlank()

        if (needsOnline) {
            val apiKey = apiKeyProvider()
            val online = if (apiKey.isNotBlank()) {
                val aiTimeoutMs = minOf(8_000L, (popupTimeoutMs * 2) / 3)
                val freeTimeoutMs = maxOf(3_000L, popupTimeoutMs - aiTimeoutMs)
                var aiErr: Throwable? = null
                val aiEntry = withTimeoutOrNull(aiTimeoutMs) {
                    val aiRes = suspendRunCatching { aiEnrich(working, apiKey, modelProvider()) }
                    if (aiRes.isSuccess) {
                        aiRes.getOrThrow()
                    } else {
                        aiErr = aiRes.exceptionOrNull()
                        null
                    }
                }
                if (aiEntry != null) {
                    aiEntry
                } else {
                    val tx = aiErr as? LookupException
                    if (tx?.isConfigError == true || tx?.isNetworkOffline == true || freeServerCooldown.isActive()) {
                        null
                    } else {
                        withTimeoutOrNull(freeTimeoutMs) {
                            suspendRunCatching {
                                WordFormat.mergeWordFields(working, freeTranslate(target), preferEnrichment = false)
                            }.getOrNull()
                        }
                    }
                }
            } else if (!freeServerCooldown.isActive()) {
                withTimeoutOrNull(popupTimeoutMs) {
                    suspendRunCatching {
                        WordFormat.mergeWordFields(working, freeTranslate(target), preferEnrichment = false)
                    }.getOrNull()
                }
            } else {
                null
            }
            if (online != null) working = online
        }

        return working
    }

    companion object {
        private const val SENTENCE_CACHE_LIMIT = 200
    }
}
