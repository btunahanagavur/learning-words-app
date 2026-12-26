package com.snapword.app.data.repository

import com.snapword.app.data.local.OfflineDictionary
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.data.remote.FreeTranslator
import com.snapword.app.data.remote.GeminiTranslator
import com.snapword.app.domain.UpsertResult
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordFormat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

enum class LookupSource(val badge: String) {
    SAVED("Defterinde kayıtlı"),
    OFFLINE_DICT("Çevrimdışı sözlük"),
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
        val enrichmentNote: String? = null
    ) : LookupEvent

    data class Error(
        val message: String,
        val isConfigError: Boolean = false,
        val isNetworkOffline: Boolean = false
    ) : LookupEvent
}

/**
 * Hibrit çeviri hattı:
 * 1) Defterimde zaten varsa <10 ms'de göster
 * 2) Ekim 2026 Wiktionary çevrimdışı sözlüğünde varsa <30 ms'de anında göster
 * 3) Çevrimiçi olarak Gemini AI (veya API anahtarsız FreeTranslator) ile sessizce zenginleştir
 */
class TranslationPipeline(
    private val repository: WordRepository,
    private val offlineDictionary: OfflineDictionary,
    private val prefs: PrefsStore
) {
    fun lookupAndEnrich(
        rawText: String,
        forceRefresh: Boolean = false,
        autoSave: Boolean = true,
        initialTags: String = ""
    ): Flow<LookupEvent> = flow {
        val clean = GeminiTranslator.sanitizeInput(rawText)
        if (clean.isEmpty()) {
            emit(LookupEvent.Error("Geçerli bir kelime seçilmedi."))
            return@flow
        }

        // 1. Saved DB hit
        if (!forceRefresh) {
            val saved = repository.findByWord(clean)
            if (saved != null) {
                val withTags = if (initialTags.isNotBlank()) {
                    saved.copy(tags = WordFormat.mergeTags(saved.tags, initialTags))
                } else saved
                val upsert = if (autoSave) {
                    if (initialTags.isNotBlank()) {
                        repository.upsertWord(withTags, overwriteContent = false, incrementLookup = true)
                    } else {
                        repository.registerLookup(saved.id)
                    }
                } else null
                val shown = if (upsert != null) repository.getById(upsert.id) ?: withTags else withTags
                emit(
                    LookupEvent.Ready(
                        entry = shown,
                        source = LookupSource.SAVED,
                        isEnriching = false,
                        upsertResult = upsert
                    )
                )
                return@flow
            }
        }

        // 2. Instant offline dictionary hit (<30 ms)
        val offlineHit = if (!forceRefresh) offlineDictionary.lookup(clean) else null
        var baselineEntry: WordEntry? = null
        var initialUpsert: UpsertResult? = null

        if (offlineHit != null) {
            val base = offlineHit.toWordEntry().copy(tags = initialTags.trim())
            if (autoSave) {
                initialUpsert = repository.upsertWord(base, overwriteContent = false, incrementLookup = true)
                baselineEntry = repository.getById(initialUpsert.id) ?: base.copy(id = initialUpsert.id)
            } else {
                baselineEntry = base
            }
            emit(
                LookupEvent.Ready(
                    entry = baselineEntry,
                    source = LookupSource.OFFLINE_DICT,
                    isEnriching = true,
                    upsertResult = initialUpsert
                )
            )
        } else {
            emit(LookupEvent.Loading(clean))
        }

        // 3. Background online enrichment (Gemini AI or zero-key FreeTranslator)
        val apiKey = prefs.getApiKey()
        val useAi = apiKey.isNotBlank()
        val onlineResult = runCatching {
            if (useAi) {
                GeminiTranslator.translate(clean, apiKey, prefs.getModel())
            } else {
                FreeTranslator.translate(clean)
            }
        }

        val enriched = onlineResult.getOrNull()
        if (enriched != null) {
            val tagged = enriched.copy(tags = initialTags.trim())
            val merged = if (baselineEntry != null) {
                WordFormat.mergeWordFields(baselineEntry, tagged, preferEnrichment = true)
            } else {
                tagged
            }

            val finalUpsert: UpsertResult? = if (autoSave) {
                if (initialUpsert != null) {
                    // Do NOT double-increment lookupCount; preserve original `previous` for safe Undo!
                    val updatedRow = repository.upsertWord(
                        entry = merged,
                        overwriteContent = true,
                        incrementLookup = false
                    )
                    initialUpsert.copy(
                        id = updatedRow.id,
                        lookupCount = updatedRow.lookupCount
                    )
                } else {
                    repository.upsertWord(
                        entry = merged,
                        overwriteContent = forceRefresh,
                        incrementLookup = true
                    )
                }
            } else {
                null
            }

            val shown = if (finalUpsert != null) {
                repository.getById(finalUpsert.id) ?: merged.copy(id = finalUpsert.id)
            } else {
                merged
            }

            emit(
                LookupEvent.Ready(
                    entry = shown,
                    source = if (useAi) LookupSource.AI else LookupSource.FREE_ONLINE,
                    isEnriching = false,
                    upsertResult = finalUpsert
                )
            )
        } else {
            val err = onlineResult.exceptionOrNull()
            if (baselineEntry != null) {
                // Keep offline dictionary hit seamlessly — no jarring error screen!
                val note = if ((err as? GeminiTranslator.TranslationException)?.isNetworkOffline == true) {
                    "Çevrimdışı mod — Wiktionary"
                } else {
                    "Çevrimdışı sözlük gösteriliyor"
                }
                emit(
                    LookupEvent.Ready(
                        entry = baselineEntry,
                        source = LookupSource.OFFLINE_DICT,
                        isEnriching = false,
                        upsertResult = initialUpsert,
                        enrichmentNote = note
                    )
                )
            } else {
                val tx = err as? GeminiTranslator.TranslationException
                emit(
                    LookupEvent.Error(
                        message = tx?.message ?: "Çeviri alınamadı. İnternet bağlantını kontrol et.",
                        isConfigError = tx?.isConfigError == true,
                        isNetworkOffline = tx?.isNetworkOffline == true
                    )
                )
            }
        }
    }

    /** Manuel Ekle için "✨ Boş alanları doldur": kullanıcının yazdığı alanları ASLA ezmez. */
    suspend fun fillMissingFields(partial: WordEntry): WordEntry {
        val target = partial.word.trim().ifEmpty { partial.turkish.trim() }
        if (target.isEmpty()) {
            throw GeminiTranslator.TranslationException("Önce İngilizce kelime veya Türkçe anlam yaz.")
        }

        var working = partial
        // 1. Offline dictionary fills empty fields instantly
        offlineDictionary.lookup(target)?.let { hit ->
            working = WordFormat.mergeWordFields(working, hit.toWordEntry(), preferEnrichment = false)
        }

        // 2. If key fields are still blank, enrich online without overwriting user text
        val needsOnline = working.turkish.isBlank() ||
            working.word.isBlank() ||
            working.exampleEn.isBlank() ||
            working.exampleTr.isBlank() ||
            working.phonetic.isBlank() ||
            working.level.isBlank()

        if (needsOnline) {
            val apiKey = prefs.getApiKey()
            val online = runCatching {
                if (apiKey.isNotBlank()) {
                    GeminiTranslator.enrichWord(working, apiKey, prefs.getModel())
                } else {
                    val free = FreeTranslator.translate(target)
                    WordFormat.mergeWordFields(working, free, preferEnrichment = false)
                }
            }.getOrNull()
            if (online != null) working = online
        }

        return working
    }
}
