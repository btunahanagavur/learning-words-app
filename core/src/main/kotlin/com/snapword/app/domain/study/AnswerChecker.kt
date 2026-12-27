package com.snapword.app.domain.study

import java.util.Locale
import kotlin.math.abs

/** Yazılan cevabı değerlendirir: küçük yazım hatasını hoş görür, başka bir gerçek kelimeyi görmez. */
object AnswerChecker {
    private val LEADING = Regex("^(?:to|a|an|the)\\s+")

    /** Türkçe klavyede kolayca karışan ı/İ harflerini de eşitler. */
    fun normalize(raw: String): String = raw
        .replace('’', '\'')
        .replace('‘', '\'')
        .replace('İ', 'i')
        .lowercase(Locale.ROOT)
        .replace("\u0307", "")
        .replace('ı', 'i')
        .replace(Regex("\\s+"), " ")
        .trim()
        .trim('.', ',', '!', '?', ';', ':', '"', '\'')

    /** @param otherWords Defterdeki diğer kelimeler; "form" yerine "from" yazmak yazım hatası sayılmaz. */
    fun check(typed: String, accepted: List<String>, otherWords: Set<String> = emptySet()): Verdict {
        val answer = normalize(typed)
        if (answer.isEmpty()) return Verdict.WRONG
        val targets = accepted.map(::normalize).filter { it.isNotEmpty() }
        if (targets.any { it == answer || bare(it) == bare(answer) }) return Verdict.CORRECT
        if (answer in otherWords) return Verdict.WRONG
        val close = targets.any { target ->
            val limit = when {
                target.length < 4 -> 0
                target.length < 8 -> 1
                else -> 2
            }
            limit > 0 && distance(bare(answer), bare(target)) <= limit
        }
        return if (close) Verdict.TYPO else Verdict.WRONG
    }

    private fun bare(s: String): String = LEADING.replace(s, "").ifEmpty { s }

    /** Yan yana iki harfin yer değişimini tek hata sayan Damerau-Levenshtein uzaklığı. */
    internal fun distance(a: String, b: String): Int {
        if (abs(a.length - b.length) > 2) return 3
        val d = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) d[i][0] = i
        for (j in 0..b.length) d[0][j] = j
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
}
