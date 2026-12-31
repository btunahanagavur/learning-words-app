package com.snapword.app.data.repository

import com.snapword.app.data.local.DictHit
import com.snapword.app.data.local.LookupEventRecord
import com.snapword.app.data.remote.GeminiTranslator
import com.snapword.app.data.remote.HttpTransport
import com.snapword.app.data.remote.LookupException
import com.snapword.app.data.remote.defaultHttpTransport
import com.snapword.app.domain.FunctionWords
import com.snapword.app.domain.MixedText
import com.snapword.app.domain.MixedWord
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.SensitiveText
import com.snapword.app.domain.WordEntry
import com.snapword.app.platform.lowercaseTr
import kotlinx.coroutines.CancellationException

data class QueuedMixedWord(
    val id: Long,
    val word: String,
    val tr: String,
    val newlyCreated: Boolean
)

sealed interface MixedResult {
    data class Done(
        val text: String,
        val words: List<MixedWord>,
        val queued: List<QueuedMixedWord> = emptyList()
    ) : MixedResult

    data class Suggestions(
        val byWord: Map<String, List<DictHit>>
    ) : MixedResult

    data class NeedsConsent(
        val reason: String,
        val text: String
    ) : MixedResult

    data class Failed(val message: String) : MixedResult
}

/**
 * Türkçe-İngilizce karışık cümleyi doğal İngilizceye tamamlar ve öğrenilmeye değer
 * kelimeleri (işlev kelimeleri hariç, mevcut defter kayıtlarını ezmeden) sıraya ekler.
 */
class MixedWriter(
    private val repository: WordRepository,
    private val offlineLookup: suspend (String) -> DictHit?,
    private val turkishCandidates: suspend (String) -> List<DictHit>,
    private val apiKeyProvider: () -> String,
    private val modelProvider: () -> String,
    private val onlineEnrichmentEnabled: () -> Boolean,
    private val autoSaveProvider: () -> Boolean = { true },
    private val transportProvider: () -> HttpTransport = { defaultHttpTransport() },
    private val aiProxyEnabled: () -> Boolean = { false },
    private val proxyUrlProvider: () -> String = { "" },
    private val idTokenProvider: suspend () -> String = { "" },
    private val proxyTransportProvider: ((String) -> HttpTransport)? = null,
    private val remoteConfigProvider: (suspend (String) -> com.snapword.app.data.remote.RemoteFeatureConfig)? = null
) {
    suspend fun complete(
        rawText: String,
        allowSensitiveOnce: Boolean = false
    ): MixedResult {
        val clean = rawText.trim()
        if (clean.isEmpty()) {
            return MixedResult.Failed("Önce bir cümle seç.")
        }
        if (clean.length > GeminiTranslator.MAX_MIXED_LENGTH) {
            return MixedResult.Failed("Metin çok uzun (en fazla ${GeminiTranslator.MAX_MIXED_LENGTH} karakter).")
        }

        if (!onlineEnrichmentEnabled()) {
            return offlineSuggestions(clean)
        }

        val apiKey = apiKeyProvider().trim()
        val proxyUrl = proxyUrlProvider().trim()
        val useProxy = apiKey.isEmpty() && aiProxyEnabled() && proxyUrl.isNotEmpty()
        if (apiKey.isEmpty() && !useProxy) {
            return offlineSuggestions(clean)
        }

        if (!allowSensitiveOnce) {
            val sensitive = SensitiveText.find(clean)
            if (sensitive != null) {
                return MixedResult.NeedsConsent(
                    reason = sensitive.label,
                    text = clean
                )
            }
        }

        if (useProxy) {
            val cfgProvider = remoteConfigProvider
            if (cfgProvider != null) {
                val cfg = runCatching { cfgProvider.invoke(proxyUrl) }
                    .getOrDefault(com.snapword.app.data.remote.RemoteFeatureConfig())
                if (!cfg.proxyEnabled || !cfg.mixedEnabled) {
                    return offlineSuggestions(clean)
                }
            }
            val pTransport = proxyTransportProvider?.invoke(proxyUrl)
            val outcome = com.snapword.app.data.remote.AiGateway.completeMixed(
                text = clean,
                userApiKey = "",
                model = modelProvider(),
                idTokenProvider = idTokenProvider,
                proxyBaseUrl = proxyUrl,
                proxyTransport = pTransport
            )
            return when (outcome) {
                is com.snapword.app.data.remote.GatewayOutcome.Ok -> {
                    val queued = if (autoSaveProvider()) {
                        queueWords(outcome.value.words, outcome.value.text)
                    } else {
                        emptyList()
                    }
                    MixedResult.Done(text = outcome.value.text, words = outcome.value.words, queued = queued)
                }
                is com.snapword.app.data.remote.GatewayOutcome.DailyLimit -> MixedResult.Failed(outcome.message)
                com.snapword.app.data.remote.GatewayOutcome.Busy,
                com.snapword.app.data.remote.GatewayOutcome.Unauthorized -> offlineSuggestions(clean)
                is com.snapword.app.data.remote.GatewayOutcome.Failed -> MixedResult.Failed(outcome.message)
            }
        }

        return try {
            val completion = GeminiTranslator.completeMixed(
                text = clean,
                apiKey = apiKey,
                model = modelProvider(),
                transport = transportProvider()
            )
            val queued = if (autoSaveProvider()) {
                queueWords(completion.words, completion.text)
            } else {
                emptyList()
            }
            MixedResult.Done(
                text = completion.text,
                words = completion.words,
                queued = queued
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: LookupException) {
            if (e.isNetworkOffline) {
                offlineSuggestions(clean)
            } else {
                MixedResult.Failed(e.message ?: "Tamamlama başarısız.")
            }
        } catch (e: Exception) {
            MixedResult.Failed(e.message ?: "Tamamlama başarısız.")
        }
    }

    suspend fun offlineSuggestions(text: String): MixedResult {
        val turkish = MixedText.turkishWords(
            text = text,
            isEnglish = { en ->
                val hit = offlineLookup(en)
                hit != null && !hit.viaTurkish
            },
            isTurkish = { tr ->
                turkishCandidates(tr).isNotEmpty()
            }
        )
        val byWord = LinkedHashMap<String, List<DictHit>>()
        for (word in turkish) {
            val hits = turkishCandidates(word.lowercaseTr()).take(5)
            if (hits.isNotEmpty()) {
                byWord[word] = hits
            }
        }
        return MixedResult.Suggestions(byWord)
    }

    suspend fun queueWords(
        words: List<MixedWord>,
        contextSentence: String
    ): List<QueuedMixedWord> {
        val queued = ArrayList<QueuedMixedWord>()
        val seen = HashSet<String>()
        for (pair in words) {
            val enClean = pair.en.trim()
            if (enClean.isEmpty()) continue
            val key = SearchFold.normalizeKey(enClean)
            if (key.isEmpty() || !seen.add(key)) continue
            if (FunctionWords.shouldSkipAutoSave(enClean)) continue

            val existing = repository.findByWordOrForm(enClean) { q -> offlineLookup(q)?.takeUnless { it.viaTurkish }?.word }
            if (existing != null) {
                repository.recordLookupEvent(
                    word = existing.word,
                    source = LookupEventRecord.SOURCE_WRITE,
                    result = "existing"
                )
                queued.add(
                    QueuedMixedWord(
                        id = existing.id,
                        word = existing.word,
                        tr = pair.tr.ifBlank { existing.turkish },
                        newlyCreated = false
                    )
                )
                continue
            }

            val hit = offlineLookup(enClean)?.takeUnless { it.viaTurkish }
            val entry = if (hit != null) {
                WordEntry(
                    word = hit.word.ifBlank { enClean },
                    phonetic = hit.ipa,
                    partOfSpeech = hit.pos,
                    turkish = hit.turkish.ifBlank { pair.tr },
                    exampleEn = hit.exampleEn,
                    exampleTr = hit.exampleTr,
                    synonyms = hit.synonyms,
                    antonyms = hit.antonyms,
                    tags = WRITE_TAG,
                    contextSentence = contextSentence.take(260),
                    enrichState = WordEntry.ENRICH_DONE
                )
            } else {
                WordEntry(
                    word = enClean,
                    turkish = pair.tr,
                    tags = WRITE_TAG,
                    contextSentence = contextSentence.take(260),
                    enrichState = WordEntry.ENRICH_PENDING
                )
            }
            val upsert = repository.upsertWord(
                entry = entry,
                overwriteContent = false,
                incrementLookup = false
            )
            repository.recordLookupEvent(
                word = entry.word,
                source = LookupEventRecord.SOURCE_WRITE,
                result = if (upsert.wasExisting) "existing" else "added"
            )
            queued.add(
                QueuedMixedWord(
                    id = upsert.id,
                    word = entry.word,
                    tr = pair.tr.ifBlank { entry.turkish },
                    newlyCreated = !upsert.wasExisting
                )
            )
        }
        return queued
    }

    /** Yalnızca bu tamamlama sırasında yeni eklenen kelimeleri siler; önceden defterde olanlara dokunmaz. */
    suspend fun undoQueuedWords(queued: List<QueuedMixedWord>): Int {
        val idsToDelete = queued.filter { it.newlyCreated && it.id > 0L }.map { it.id }.distinct()
        if (idsToDelete.isEmpty()) return 0
        repository.deleteWords(idsToDelete)
        return idsToDelete.size
    }

    companion object {
        const val WRITE_TAG = "yazarken"
    }
}
