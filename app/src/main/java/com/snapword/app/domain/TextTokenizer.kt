package com.snapword.app.domain

/**
 * WhatsApp/Instagram mesajı veya pano metninden seçilebilir kelimeleri ayıklar
 * ve pano içeriğinin çeviri önerisine uygun olup olmadığını denetler.
 */
object TextTokenizer {
    private val URL_REGEX = Regex("(https?://|www\\.)\\S+", RegexOption.IGNORE_CASE)
    private val EMAIL_REGEX = Regex("^[\\w.+-]+@[\\w.-]+\\.[a-z]{2,}$", RegexOption.IGNORE_CASE)
    private val INLINE_EMAIL_REGEX = Regex("[\\w.+-]+@[\\w.-]+\\.[a-z]{2,}", RegexOption.IGNORE_CASE)
    private val MANY_DIGITS_REGEX = Regex("\\d{5,}")
    private val WORD_TOKEN_REGEX = Regex("[A-Za-zçğıöşüÇĞİÖŞÜ]+(?:'[A-Za-z]+)?")

    fun normalize(raw: String): String =
        raw.replace('’', '\'')
            .replace('‘', '\'')
            .replace('ʼ', '\'')
            .replace(Regex("\\s+"), " ")
            .trim()

    fun shouldOfferWordPicker(raw: String): Boolean {
        val tokens = extractPickableWords(raw)
        return tokens.size >= 3
    }

    fun extractPickableWords(raw: String, maxCount: Int = 28): List<String> {
        val normalized = normalize(raw)
        if (normalized.isEmpty()) return emptyList()
        val clean = INLINE_EMAIL_REGEX.replace(URL_REGEX.replace(normalized, " "), " ")
        val seen = LinkedHashSet<String>()
        val result = mutableListOf<String>()
        for (match in WORD_TOKEN_REGEX.findAll(clean)) {
            val tok = match.value.trim('\'')
            if (tok.length < 2) continue
            val key = SearchFold.fold(tok)
            if (seen.add(key)) {
                result.add(tok)
                if (result.size >= maxCount) break
            }
        }
        return result
    }

    fun isUsefulClipboardText(raw: String?): Boolean {
        val clean = normalize(raw.orEmpty())
        if (clean.length < 2 || clean.length > 240) return false
        if (URL_REGEX.containsMatchIn(clean)) return false
        if (EMAIL_REGEX.matches(clean)) return false
        if (MANY_DIGITS_REGEX.containsMatchIn(clean)) return false
        return clean.any { it.isLetter() }
    }

    fun preview(raw: String, maxLen: Int = 44): String {
        val clean = normalize(raw)
        return if (clean.length <= maxLen) clean else clean.take(maxLen - 1).trimEnd() + "…"
    }
}
