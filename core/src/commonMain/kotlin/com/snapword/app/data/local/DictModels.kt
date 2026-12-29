package com.snapword.app.data.local

import com.snapword.app.domain.WordEntry

data class TrLink(
    val wordLower: String,
    val kind: String,
    val lookalike: String,
    val realMeaning: String = "",
    val useInstead: String = ""
) {
    val isTrap: Boolean get() = kind == KIND_TRAP
    val isSame: Boolean get() = kind == KIND_SAME

    companion object {
        const val KIND_TRAP = "trap"
        const val KIND_SAME = "same"

        fun capitalizeTr(text: String): String {
            if (text.isEmpty()) return text
            val first = text[0]
            val upper = when (first) {
                'i' -> "İ"
                'ı' -> "I"
                else -> first.uppercase()
            }
            return upper + text.substring(1)
        }
    }
}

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
    val viaTurkish: Boolean = false,
    val trLink: TrLink? = null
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
