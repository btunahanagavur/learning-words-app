package com.snapword.app.domain

import com.snapword.app.platform.lowercaseTr

data class MixedWord(
    val tr: String,
    val en: String
)

/**
 * İnternetsiz karışık Türkçe-İngilizce cümle çözümlemesi.
 * Kotlin/Native (iOS) uyumluluğu için `\p{L}` regex yerine `Char.isLetter()` döngüsü kullanır.
 *
 * Kural:
 * - Cümle ortasında büyük harfle başlayan özel adlar atlanır.
 * - Kelime İngilizce sözlükte yoksa VE (ç, ğ, ö, ş, ü içeriyorsa veya Türkçe dizinde varsa) Türkçe kabul edilir.
 * - `ı` harfi tek başına kanıt sayılmaz (OCR/karışık girişlerde hatalı eşleşmeyi azaltır).
 */
object MixedText {
    private val TURKISH_LETTERS = setOf('ç', 'ğ', 'ı', 'ö', 'ş', 'ü')

    suspend fun turkishWords(
        text: String,
        isEnglish: suspend (String) -> Boolean,
        isTurkish: suspend (String) -> Boolean
    ): List<String> {
        val tokens = extractWords(text)
        val out = LinkedHashSet<String>()
        for ((start, raw) in tokens) {
            val startsSentence = isSentenceStart(text, start)
            if (raw.first().isUpperCase() && !startsSentence) continue
            val tr = raw.lowercaseTr()
            val enKey = raw.lowercase()
            if (isEnglish(enKey)) continue
            val hasDistinctTrLetter = tr.any { it in TURKISH_LETTERS && it != 'ı' }
            if (hasDistinctTrLetter || isTurkish(tr)) {
                out.add(raw)
            }
        }
        return out.toList()
    }

    internal fun extractWords(text: String): List<Pair<Int, String>> {
        val result = ArrayList<Pair<Int, String>>()
        val n = text.length
        var i = 0
        while (i < n) {
            if (!text[i].isLetter()) {
                i++
                continue
            }
            val start = i
            i++
            while (i < n) {
                val ch = text[i]
                if (ch.isLetter()) {
                    i++
                } else if ((ch == '\'' || ch == '’') && i + 1 < n && text[i + 1].isLetter()) {
                    i += 2
                } else {
                    break
                }
            }
            result.add(start to text.substring(start, i))
        }
        return result
    }

    private fun isSentenceStart(text: String, index: Int): Boolean {
        var j = index - 1
        while (j >= 0 && text[j].isWhitespace()) j--
        if (j < 0) return true
        val prev = text[j]
        return prev == '.' || prev == '!' || prev == '?' || prev == '\n'
    }
}
