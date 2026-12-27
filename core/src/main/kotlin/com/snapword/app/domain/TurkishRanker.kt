package com.snapword.app.domain

/** Türkçe aramada adayları sıralar: aranan sözcük, anlam listesinde ne kadar öndeyse o kadar iyidir. */
object TurkishRanker {
    fun <T> rank(
        query: String,
        hits: List<T>,
        limit: Int = 6,
        word: (T) -> String,
        turkish: (T) -> String,
        hasExample: (T) -> Boolean
    ): List<T> {
        val key = SearchFold.fold(query).trim()
        fun score(hit: T): Int {
            val meanings = turkish(hit).split(',', ';').map { SearchFold.fold(it).trim() }
            val position = meanings.indexOf(key).takeIf { it >= 0 } ?: NOT_EXACT
            val multiWord = if (word(hit).trim().contains(' ')) 2 else 0
            return position * 4 + multiWord + if (hasExample(hit)) 0 else 1
        }
        return hits.distinctBy { SearchFold.normalizeKey(word(it)) }
            .sortedWith(compareBy({ score(it) }, { word(it).length }))
            .take(limit)
    }

    private const val NOT_EXACT = 20
}
