package com.snapword.app.domain

import java.util.Locale

/**
 * Sık geçen İngilizce işlev sözcükleri (artikeller, zamirler, edatlar, bağlaçlar, yardımcı fiiller).
 * Popup'ta çevrilir fakat defteri kirletmemek için otomatik kaydedilmez; kullanıcı isterse "Kaydet"e basar.
 */
object FunctionWords {

    private val WORDS: Set<String> = setOf(
        // Articles & determiners
        "the", "a", "an", "this", "that", "these", "those",
        "all", "any", "both", "each", "either", "neither", "every",
        "few", "many", "more", "most", "much", "other", "another",
        "some", "such", "only", "own", "same", "no", "none",
        // Pronouns
        "i", "you", "he", "she", "it", "we", "they",
        "me", "him", "her", "us", "them",
        "my", "your", "his", "its", "our", "their",
        "mine", "yours", "hers", "ours", "theirs",
        "myself", "yourself", "himself", "herself", "itself", "ourselves", "themselves",
        "who", "whom", "whose", "which", "what",
        // Auxiliaries & copula
        "be", "am", "is", "are", "was", "were", "been", "being",
        "have", "has", "had", "do", "does", "did",
        "will", "would", "shall", "should", "can", "could", "may", "might", "must",
        // Conjunctions & polarity
        "and", "or", "but", "nor", "yet", "so", "for",
        "if", "then", "else", "than", "not", "yes",
        "because", "although", "though", "since", "unless", "until", "while", "whether",
        // Prepositions & particles
        "in", "on", "at", "to", "of", "with", "by", "from", "as",
        "into", "onto", "out", "up", "down", "off", "over", "under",
        "about", "above", "after", "before", "between", "during", "through",
        "against", "around", "near", "per", "via", "within", "without",
        // Common adverbs & short function words
        "where", "when", "why", "how", "here", "there",
        "again", "further", "once", "too", "very", "just", "also", "now", "still", "even", "etc"
    )

    fun contains(word: String): Boolean = word.trim().lowercase(Locale.ROOT) in WORDS

    fun shouldSkipAutoSave(raw: String): Boolean {
        val clean = raw.trim()
        if (clean.isEmpty() || clean.contains(' ')) return false
        return clean.lowercase(Locale.ROOT) in WORDS
    }

    val count: Int get() = WORDS.size
}
