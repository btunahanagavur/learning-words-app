package com.snapword.app.domain.study

import com.snapword.app.domain.ExamplePair
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordFormat

/** Kelimeyi önce kullanıcının kendi cümlesinde, yoksa örnek cümlede boşluğa çevirir. */
object ClozeBuilder {
    const val BLANK = "_____"
    private const val MIN_OTHER_WORDS = 2
    private val WORD = Regex("\\p{L}+")

    private val IRREGULAR: Map<String, List<String>> = mapOf(
        "be" to listOf("am", "is", "are", "was", "were", "been", "being"),
        "become" to listOf("became"), "begin" to listOf("began", "begun"),
        "break" to listOf("broke", "broken"), "bring" to listOf("brought"),
        "build" to listOf("built"), "buy" to listOf("bought"), "catch" to listOf("caught"),
        "choose" to listOf("chose", "chosen"), "come" to listOf("came"),
        "do" to listOf("does", "did", "done"), "draw" to listOf("drew", "drawn"),
        "drive" to listOf("drove", "driven"), "eat" to listOf("ate", "eaten"),
        "fall" to listOf("fell", "fallen"), "feel" to listOf("felt"),
        "fight" to listOf("fought"), "find" to listOf("found"), "forget" to listOf("forgot", "forgotten"),
        "get" to listOf("got", "gotten"), "give" to listOf("gave", "given"),
        "go" to listOf("goes", "went", "gone"), "grow" to listOf("grew", "grown"),
        "have" to listOf("has", "had"), "hear" to listOf("heard"), "hold" to listOf("held"),
        "keep" to listOf("kept"), "know" to listOf("knew", "known"), "leave" to listOf("left"),
        "lead" to listOf("led"), "lose" to listOf("lost"), "make" to listOf("made"),
        "mean" to listOf("meant"), "meet" to listOf("met"), "pay" to listOf("paid"),
        "rise" to listOf("rose", "risen"), "run" to listOf("ran"), "say" to listOf("said"),
        "see" to listOf("saw", "seen"), "sell" to listOf("sold"), "send" to listOf("sent"),
        "speak" to listOf("spoke", "spoken"), "spend" to listOf("spent"),
        "stand" to listOf("stood"), "steal" to listOf("stole", "stolen"),
        "take" to listOf("took", "taken"), "teach" to listOf("taught"),
        "tell" to listOf("told"), "think" to listOf("thought"), "throw" to listOf("threw", "thrown"),
        "understand" to listOf("understood"), "wake" to listOf("woke", "woken"),
        "wear" to listOf("wore", "worn"), "win" to listOf("won"), "write" to listOf("wrote", "written"),
        "child" to listOf("children"), "man" to listOf("men"), "woman" to listOf("women"),
        "person" to listOf("people"), "foot" to listOf("feet"), "tooth" to listOf("teeth"),
        "mouse" to listOf("mice")
    )

    fun build(
        entry: WordEntry,
        extraExamples: List<ExamplePair> = emptyList(),
        avoidSentence: String? = null
    ): Cloze? {
        val candidates = ArrayList<Cloze>()
        val own = entry.contextSentence.trim()
        if (own.isNotEmpty()) {
            mask(own, entry.word)?.let { (masked, surface) ->
                candidates.add(Cloze(masked = masked, surface = surface, fromUser = true))
            }
        }
        val allExamples = (WordFormat.examples(entry) + extraExamples)
            .distinctBy { it.en.trim().lowercase() }
        for (ex in allExamples) {
            mask(ex.en, entry.word)?.let { (masked, surface) ->
                candidates.add(Cloze(masked = masked, surface = surface, translation = ex.tr))
            }
        }
        if (candidates.isEmpty()) return null
        if (!avoidSentence.isNullOrBlank()) {
            candidates.firstOrNull { it.masked != avoidSentence }?.let { return it }
        }
        return candidates.first()
    }

    /** Cümledeki tüm geçişleri kapatır; aksi hâlde cevap cümlenin devamında görünürdü. */
    internal fun mask(sentence: String, word: String): Pair<String, String>? {
        val base = word.trim()
        if (base.isEmpty()) return null
        val alternatives = forms(base).sortedByDescending { it.length }.joinToString("|") { Regex.escape(it) }
        val regex = Regex("(?:$alternatives)", RegexOption.IGNORE_CASE)
        val matches = regex.findAll(sentence).filter { m ->
            val before = sentence.getOrNull(m.range.first - 1)
            val after = sentence.getOrNull(m.range.last + 1)
            (before == null || !before.isLetterOrDigit()) && (after == null || !after.isLetterOrDigit())
        }.toList()
        val first = matches.firstOrNull() ?: return null
        val masked = buildString(sentence.length) {
            var cursor = 0
            for (m in matches) {
                if (m.range.first < cursor) continue
                append(sentence, cursor, m.range.first)
                append(BLANK)
                cursor = m.range.last + 1
            }
            append(sentence, cursor, sentence.length)
        }
        if (WORD.findAll(masked).count() < MIN_OTHER_WORDS) return null
        return masked to first.value
    }

    internal fun forms(word: String): Set<String> {
        val lower = word.lowercase()
        val head = lower.substringBefore(' ')
        val tail = lower.removePrefix(head)
        val out = linkedSetOf(lower)
        inflect(head).mapTo(out) { it + tail }
        return out
    }

    private fun inflect(w: String): List<String> {
        val out = mutableListOf<String>()
        IRREGULAR[w]?.let { out += it }
        if (w.length < 2) return out
        val last = w.last()
        val prev = w[w.length - 2]
        val consonantY = last == 'y' && prev !in "aeiou"
        val stemE = if (last == 'e') w.dropLast(1) else w
        out += if (consonantY) w.dropLast(1) + "ies" else w + "s"
        if (last in "sxz" || w.endsWith("ch") || w.endsWith("sh") || last == 'o') out += w + "es"
        out += if (consonantY) w.dropLast(1) + "ied" else stemE + "ed"
        out += stemE + "ing"
        if (w.endsWith("ie")) out += w.dropLast(2) + "ying"
        val canDouble = w.length >= 3 && last !in "aeiouwxy" && prev in "aeiou" && w[w.length - 3] !in "aeiou"
        if (canDouble) {
            out += w + last + "ed"
            out += w + last + "ing"
        }
        return out
    }
}
