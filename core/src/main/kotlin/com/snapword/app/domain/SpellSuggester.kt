package com.snapword.app.domain

import java.util.Locale

object SpellSuggester {
    /** Yer değiştirme, eksik, fazla veya yanlış tek harf 1 hata sayılır (Damerau-Levenshtein / OSA). */
    fun distance(a: String, b: String): Int {
        val d = Array(a.length + 1) { i ->
            IntArray(b.length + 1) { j -> if (i == 0) j else if (j == 0) i else 0 }
        }
        for (i in 1..a.length) {
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                d[i][j] = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + cost)
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    d[i][j] = minOf(d[i][j], d[i - 2][j - 2] + 1)
                }
            }
        }
        return d[a.length][b.length]
    }

    fun suggest(query: String, candidates: List<String>, limit: Int = 3): List<String> {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.length < 3 || limit <= 0) return emptyList()
        val max = if (q.length >= 8) 2 else 1
        return candidates
            .asSequence()
            .map { it.lowercase(Locale.ROOT) }
            .distinct()
            .map { it to distance(q, it) }
            .filter { it.second in 1..max }
            .sortedWith(compareBy<Pair<String, Int>>({ it.second }, { it.first.length }, { it.first }))
            .take(limit)
            .map { it.first }
            .toList()
    }
}
