package com.snapword.app.data.local

import com.snapword.app.domain.WordEntry

data class DictHit(
    val word: String,
    val ipa: String = "",
    val pos: String = "",
    val turkish: String,
    val exampleEn: String = "",
    val exampleTr: String = "",
    val synonyms: String = "",
    val antonyms: String = "",
    val matchedFromLemma: String? = null,
    /** true ise eşleşme Türkçe dizinden geldi; birden fazla İngilizce karşılık olabilir. */
    val viaTurkish: Boolean = false
) {
    fun toWordEntry(): WordEntry = WordEntry(
        word = word,
        phonetic = ipa,
        partOfSpeech = pos,
        turkish = turkish,
        exampleEn = exampleEn,
        exampleTr = exampleTr,
        synonyms = synonyms,
        antonyms = antonyms
    )
}

data class DictMeta(
    val version: String = "—",
    val entryCount: Int = 0,
    val lemmaCount: Int = 0,
    val trIndexCount: Int = 0,
    val exampleCount: Int = 0,
    val bilingualExampleCount: Int = 0,
    val source: String = "Wiktionary (CC-BY-SA 4.0) & Tatoeba (CC-BY 2.0)",
    val error: String? = null
)
