package com.snapword.app.domain

import java.text.Normalizer

object CopiedText {
    private val SOFT_HYPHEN = Regex("\u00AD\\s*")
    private val BROKEN_WORD = Regex("(\\p{L})[-\u2010]\\s*\\r?\\n\\s*(\\p{Ll})")

    /** PDF'ten kopyalanan metindeki satır sonu tirelerini ve bitişik harfleri (ﬁ, ﬂ) düzeltir. */
    fun clean(raw: String): String = Normalizer.normalize(raw, Normalizer.Form.NFKC)
        .replace(SOFT_HYPHEN, "")
        .replace(BROKEN_WORD, "$1$2")

    /**
     * Satır sonuna denk gelen tireli kelimeler (örn. `well-\nknown`) için yedek arama hâlini üretir.
     * Temizlenen metinden farklı değilse null döner.
     */
    fun hyphenatedFallback(raw: String): String? {
        val normalized = Normalizer.normalize(raw, Normalizer.Form.NFKC)
            .replace(SOFT_HYPHEN, "")
        if (!BROKEN_WORD.containsMatchIn(normalized)) return null
        val hyphenated = normalized.replace(BROKEN_WORD, "$1-$2")
        val cleaned = normalized.replace(BROKEN_WORD, "$1$2")
        return hyphenated.takeIf { it != cleaned }
    }
}
