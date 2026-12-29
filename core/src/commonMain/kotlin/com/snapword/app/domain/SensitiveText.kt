package com.snapword.app.domain

import com.snapword.app.platform.lowercaseTr

/**
 * İnternete gönderilmeden önce hassas veri kalıplarını tarar.
 * KMP / iOS (Kotlin/Native) uyumluluğu için regex lookbehind, `\p{L}` ve `(?iu)` kullanmaz.
 * Bulursa kullanıcıya sorulur; metin asla kaydedilmez veya loglanmaz.
 */
object SensitiveText {
    enum class Kind(val label: String) {
        CARD("kart numarası"),
        IBAN("IBAN"),
        NATIONAL_ID("kimlik numarası"),
        EMAIL("e-posta adresi"),
        SECRET("şifre veya anahtar"),
        PHONE("telefon numarası")
    }

    private val EMAIL = Regex("[A-Za-z0-9_.+-]+@[A-Za-z0-9-]+\\.[A-Za-z0-9.]{2,}")
    private val DIGITS = Regex("\\+?\\d(?:[ .()-]?\\d){9,18}")
    private val IBAN = Regex("[A-Za-z]{2}\\d{2}(?: ?[A-Za-z0-9]){11,30}")
    private val KEY = Regex(
        "AIza[A-Za-z0-9_-]{30,}" +
            "|sk-[A-Za-z0-9_-]{16,}" +
            "|gh[pousr]_[A-Za-z0-9_]{20,}" +
            "|eyJ[A-Za-z0-9_-]{8,}\\.[A-Za-z0-9_-]{8,}" +
            "|-----BEGIN [A-Z ]*PRIVATE KEY"
    )
    private val PRIVATE_KEY_BLOCK = Regex(
        "-----BEGIN [A-Z ]*PRIVATE KEY-----[\\s\\S]*?(?:-----END [A-Z ]*PRIVATE KEY-----|$)"
    )
    private val LABELLED = Regex(
        "(?:şifre|parola|password|passwd|pin|token|api[ _-]?key|secret)\\s*[:=]\\s*\\S{4,}"
    )
    private val LABELLED_REDACT = Regex(
        "([şŞ][iİıI]fre|parola|password|passwd|pin|token|api[ _-]?key|secret)\\s*[:=]\\s*\\S+",
        RegexOption.IGNORE_CASE
    )
    private val SHORT_AI_KEY = Regex("AIza[A-Za-z0-9_-]{8,}")

    private fun hasWordBoundaries(text: String, range: IntRange): Boolean {
        val beforeOk = range.first == 0 || !text[range.first - 1].isLetterOrDigit()
        val afterOk = range.last + 1 >= text.length || !text[range.last + 1].isLetterOrDigit()
        return beforeOk && afterOk
    }

    fun find(text: String): Kind? {
        if (text.isBlank()) return null
        if (KEY.containsMatchIn(text) || LABELLED.containsMatchIn(text.lowercaseTr())) return Kind.SECRET
        if (EMAIL.containsMatchIn(text)) return Kind.EMAIL
        for (m in IBAN.findAll(text)) {
            if (hasWordBoundaries(text, m.range) && isIban(m.value)) return Kind.IBAN
        }
        for (m in DIGITS.findAll(text)) {
            if (!hasWordBoundaries(text, m.range)) continue
            val d = m.value.filter(Char::isDigit)
            if (d.length in 13..19 && luhn(d)) return Kind.CARD
            if (d.length == 11 && isTurkishId(d)) return Kind.NATIONAL_ID
            if (d.length in 10..13 && (m.value.startsWith("+") || d.startsWith("05") || d.startsWith("5"))) {
                return Kind.PHONE
            }
        }
        if (text.split(Regex("\\s+")).any(::looksLikePassword)) return Kind.SECRET
        return null
    }

    /** Hata mesajları ve çökme kayıtlarından API anahtarı, özel anahtar, e-posta, IBAN ve kart no temizler. */
    fun redactForLogs(raw: String): String {
        if (raw.isEmpty()) return raw
        var out = PRIVATE_KEY_BLOCK.replace(raw, "[REDACTED]")
        out = KEY.replace(out, "[REDACTED]")
        out = SHORT_AI_KEY.replace(out, "[REDACTED]")
        out = LABELLED_REDACT.replace(out) { mr ->
            val sepIdx = mr.value.indexOfFirst { it == ':' || it == '=' }
            if (sepIdx >= 0) "${mr.value.substring(0, sepIdx + 1)} [REDACTED]" else "[REDACTED]"
        }
        out = EMAIL.replace(out, "[REDACTED]")
        out = IBAN.replace(out) { mr ->
            if (hasWordBoundaries(out, mr.range) && isIban(mr.value)) "[REDACTED]" else mr.value
        }
        out = DIGITS.replace(out) { mr ->
            val d = mr.value.filter(Char::isDigit)
            if (hasWordBoundaries(out, mr.range) && d.length in 13..19 && luhn(d)) "[REDACTED]" else mr.value
        }
        return out
    }

    private fun looksLikePassword(t: String): Boolean {
        val w = t.trim('.', ',', ';', ':', '"', '\'', '(', ')')
        if (w.length < 8 || "://" in w) return false
        val mixed = w.any(Char::isUpperCase) && w.any(Char::isLowerCase) && w.any(Char::isDigit)
        return (mixed && w.any { it in "!@#$%^&*_=?~" }) ||
            (w.length >= 24 && mixed && w.none { it == '-' || it == ',' })
    }

    private fun luhn(d: String): Boolean = d.reversed().withIndex().sumOf { (i, c) ->
        val n = c - '0'
        if (i % 2 == 0) n else (n * 2).let { if (it > 9) it - 9 else it }
    } % 10 == 0

    private fun isTurkishId(d: String): Boolean {
        val n = d.map { it - '0' }
        if (n[0] == 0) return false
        val tenth = ((n[0] + n[2] + n[4] + n[6] + n[8]) * 7 - (n[1] + n[3] + n[5] + n[7])).mod(10)
        return tenth == n[9] && n.take(10).sum() % 10 == n[10]
    }

    private fun isIban(raw: String): Boolean {
        val s = raw.replace(" ", "").uppercase()
        if (s.length !in 15..34) return false
        return (s.drop(4) + s.take(4)).fold(0) { acc, c ->
            val v = if (c.isDigit()) c - '0' else c - 'A' + 10
            (acc * (if (v > 9) 100 else 10) + v) % 97
        } == 1
    }
}

private val CSV_FORMULA_PREFIXES = setOf('=', '+', '-', '@', '\t', '\r')

/** Excel ve benzerleri =, +, -, @ ile başlayan hücreyi formül olarak çalıştırır. */
fun csvCell(value: String): String {
    val safe = if (value.firstOrNull() in CSV_FORMULA_PREFIXES) "'$value" else value
    return if (safe.any { it in ",\"\n\r" }) "\"${safe.replace("\"", "\"\"")}\"" else safe
}

/** Dışa aktarılan `'=` gibi formül korumasını içe aktarırken geri alır. */
fun unescapeCsvCell(value: String): String =
    if (value.length >= 2 && value[0] == '\'' && value[1] in CSV_FORMULA_PREFIXES) {
        value.substring(1)
    } else {
        value
    }

fun escapeHtml(value: String): String = buildString(value.length) {
    for (c in value) {
        when (c) {
            '&' -> append("&amp;")
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            else -> append(c)
        }
    }
}
