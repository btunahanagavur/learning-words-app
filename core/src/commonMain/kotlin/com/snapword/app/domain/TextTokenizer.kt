package com.snapword.app.domain

/**
 * WhatsApp/Instagram mesajı veya pano metninden seçilebilir kelimeleri ayıklar,
 * gizlilik dostu tek-cümle bağlam çıkarır ve pano içeriğini denetler.
 */
object TextTokenizer {
    private val URL_REGEX = Regex("(https?://|www\\.)\\S+", RegexOption.IGNORE_CASE)
    private val EMAIL_REGEX = Regex("^[\\w.+-]+@[\\w.-]+\\.[a-z]{2,}$", RegexOption.IGNORE_CASE)
    private val INLINE_EMAIL_REGEX = Regex("[\\w.+-]+@[\\w.-]+\\.[a-z]{2,}", RegexOption.IGNORE_CASE)
    private val PHONE_OR_LONG_NUM_REGEX = Regex("\\+?\\d[\\d\\s\\-]{4,}\\d")
    private val MANY_DIGITS_REGEX = Regex("\\d{5,}")
    private val SENTENCE_SPLIT_REGEX = Regex("(?<=[.!?…])\\s+|\\r?\\n+")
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

    /**
     * Mesajdan yalnızca [token] kelimesinin geçtiği tek cümleyi çıkarır;
     * URL, e-posta ve uzun sayı dizilerini (telefon/kod/IBAN) maskeler.
     */
    fun sentenceContaining(raw: String, token: String, maxLen: Int = 180): String {
        val cleanToken = normalize(token)
        if (cleanToken.isEmpty() || raw.isBlank()) return ""

        val cleanedRaw = raw
            .replace('’', '\'')
            .replace('‘', '\'')
            .replace('ʼ', '\'')
            .let { URL_REGEX.replace(it, "[…]") }
            .let { INLINE_EMAIL_REGEX.replace(it, "[…]") }
            .let { PHONE_OR_LONG_NUM_REGEX.replace(it, "[…]") }
            .let { MANY_DIGITS_REGEX.replace(it, "[…]") }

        val sentences = cleanedRaw
            .split(SENTENCE_SPLIT_REGEX)
            .map { it.replace(Regex("\\s+"), " ").trim() }
            .filter { it.isNotEmpty() }

        val tokenRegex = Regex(Regex.escape(cleanToken), RegexOption.IGNORE_CASE)
        fun findBounded(text: String): MatchResult? = tokenRegex.findAll(text).firstOrNull { m ->
            val before = text.getOrNull(m.range.first - 1)
            val after = text.getOrNull(m.range.last + 1)
            (before == null || !before.isLetter()) && (after == null || !after.isLetter())
        }
        val matched = sentences.firstOrNull { findBounded(it) != null } ?: return ""

        if (matched.length <= maxLen) return matched
        val match = findBounded(matched) ?: return ""
        val center = (match.range.first + match.range.last + 1) / 2
        val start = (center - maxLen / 2).coerceIn(0, matched.length - maxLen)
        val end = (start + maxLen).coerceAtMost(matched.length)
        val window = matched.substring(start, end).trim()
        return (if (start > 0) "…" else "") + window + (if (end < matched.length) "…" else "")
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
