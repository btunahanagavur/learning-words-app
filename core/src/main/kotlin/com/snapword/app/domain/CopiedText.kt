package com.snapword.app.domain

import java.text.Normalizer
import java.util.Locale

object CopiedText {
    private val SOFT_HYPHEN = Regex("\u00AD\\s*")
    private val BROKEN_WORD = Regex("(\\p{L})[-\u2010]\\s*\\r?\\n\\s*(\\p{Ll})")
    private val BROKEN_FULL = Regex("([\\p{L}-]*\\p{L})[-\u2010]\\s*\\r?\\n\\s*(\\p{Ll}[\\p{L}-]*)")
    private val SOFT_LINE = Regex("(?<=[^\\s.!?…])[ \\t]*\\r?\\n[ \\t]*(?=[^\\s])")

    private fun normalize(raw: String): String =
        Normalizer.normalize(raw, Normalizer.Form.NFKC).replace(SOFT_HYPHEN, "")

    /** PDF'ten kopyalanan metindeki satır sonu tirelerini, yumuşak satır sonlarını ve bitişik harfleri (ﬁ, ﬂ) düzeltir. */
    fun clean(raw: String): String = normalize(raw)
        .replace(BROKEN_WORD, "$1$2")
        .replace(SOFT_LINE, " ")

    /** "wellknown" -> "well-known": yalnızca bu seçimde satır sonunda bölünen kelimeler. */
    fun hyphenAlternatives(raw: String): Map<String, String> =
        BROKEN_FULL.findAll(normalize(raw)).associate { m ->
            val (a, b) = m.destructured
            (a + b).lowercase(Locale.ROOT) to "$a-$b"
        }
}
