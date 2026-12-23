package com.kelimekarti.app

/**
 * Hibrit çeviri motoru:
 * - API anahtarı yoksa doğrudan Ücretsiz Sözlük (FreeTranslator) kullanır.
 * - API anahtarı varsa Gemini'yi (yedek model zinciriyle) dener; kota dolması / sunucu hatasında
 *   otomatik olarak Ücretsiz Sözlük'e düşer.
 */
object TranslationEngine {

    data class TranslationOutput(
        val entry: WordEntry,
        val sourceLabel: String,
        val usedFreeMode: Boolean
    )

    fun translate(rawWord: String, apiKey: String, model: String): TranslationOutput {
        if (apiKey.isBlank()) {
            val entry = FreeTranslator.translate(rawWord)
            return TranslationOutput(entry, "Ücretsiz Sözlük", usedFreeMode = true)
        }
        return try {
            val entry = GeminiTranslator.translate(rawWord, apiKey, model)
            TranslationOutput(entry, "Gemini AI", usedFreeMode = false)
        } catch (e: GeminiTranslator.TranslationException) {
            if (e.isConfigError || e.isNetworkOffline) {
                throw e
            }
            val entry = FreeTranslator.translate(rawWord)
            TranslationOutput(entry, "Ücretsiz Sözlük (AI kotası doldu)", usedFreeMode = true)
        }
    }
}
