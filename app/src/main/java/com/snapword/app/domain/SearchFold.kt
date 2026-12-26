package com.snapword.app.domain

import java.util.Locale

object SearchFold {
    val TR_LOCALE: Locale = Locale.forLanguageTag("tr-TR")

    fun normalizeKey(word: String): String = word.trim().lowercase(Locale.ROOT)

    /** Büyük/küçük harf ve Türkçe karakter farkını yok sayan arama anahtarı. */
    fun fold(raw: String): String = raw.lowercase(TR_LOCALE)
        .replace("\u0307", "")
        .replace('ı', 'i')
        .replace('ş', 's')
        .replace('ğ', 'g')
        .replace('ç', 'c')
        .replace('ö', 'o')
        .replace('ü', 'u')

    fun buildSearchNorm(
        word: String,
        turkish: String,
        note: String = "",
        tags: String = "",
        synonyms: String = ""
    ): String = fold("$word $turkish $note $tags $synonyms").replace(Regex("\\s+"), " ").trim()

    /** SQLite FTS4 MATCH sorgusuna güvenli prefix tokens üretir. */
    fun toFtsQuery(raw: String): String {
        val tokens = fold(raw)
            .split(Regex("[^a-z0-9]+"))
            .filter { it.isNotEmpty() }
            .take(8)
        return tokens.joinToString(" ") { "$it*" }
    }
}
