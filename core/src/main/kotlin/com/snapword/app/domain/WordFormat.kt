package com.snapword.app.domain

data class ExamplePair(
    val en: String,
    val tr: String = ""
)

object WordFormat {

    fun meta(e: WordEntry): String =
        listOf(e.phonetic, e.partOfSpeech).filter { it.isNotBlank() }.joinToString("  •  ")

    fun examples(e: WordEntry): List<ExamplePair> {
        val enLines = e.exampleEn.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val trLines = e.exampleTr.lines().map { it.trim() }
        if (enLines.isEmpty()) return emptyList()
        return enLines.mapIndexed { idx, en ->
            ExamplePair(en = en, tr = trLines.getOrNull(idx).orEmpty())
        }
    }

    fun extra(e: WordEntry): String {
        val parts = mutableListOf<String>()
        if (e.level.isNotBlank()) parts.add("Seviye: ${e.level}")
        if (e.synonyms.isNotBlank()) parts.add("Eş anlam: ${e.synonyms}")
        if (e.antonyms.isNotBlank()) parts.add("Zıt anlam: ${e.antonyms}")
        return parts.joinToString("\n")
    }

    fun tagList(rawTags: String): List<String> =
        rawTags.split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { SearchFold.fold(it) }

    fun mergeTags(existing: String, incoming: String): String =
        (tagList(existing) + tagList(incoming))
            .distinctBy { SearchFold.fold(it) }
            .joinToString(", ")

    /**
     * Picks exampleEn and exampleTr atomically as a pair so a new English example
     * with a missing Turkish translation is never paired with an unrelated old Turkish line.
     */
    private fun pickExamples(p: WordEntry, s: WordEntry): Pair<String, String> {
        val pEn = p.exampleEn.trim()
        val pTr = p.exampleTr.trim()
        val sEn = s.exampleEn.trim()
        val sTr = s.exampleTr.trim()
        return when {
            pEn.isEmpty() -> sEn to sTr
            pTr.isEmpty() && pEn == sEn -> pEn to sTr
            else -> pEn to pTr
        }
    }

    fun mergeWordFields(base: WordEntry, enrichment: WordEntry, preferEnrichment: Boolean = true): WordEntry {
        fun pick(primary: String, secondary: String) = primary.trim().ifEmpty { secondary.trim() }
        val primary = if (preferEnrichment) enrichment else base
        val secondary = if (preferEnrichment) base else enrichment
        val (exEn, exTr) = pickExamples(primary, secondary)
        return base.copy(
            word = pick(primary.word, secondary.word),
            phonetic = pick(primary.phonetic, secondary.phonetic),
            partOfSpeech = pick(primary.partOfSpeech, secondary.partOfSpeech),
            turkish = pick(primary.turkish, secondary.turkish),
            exampleEn = exEn,
            exampleTr = exTr,
            synonyms = pick(primary.synonyms, secondary.synonyms),
            antonyms = pick(primary.antonyms, secondary.antonyms),
            level = pick(primary.level, secondary.level),
            contextSentence = pick(primary.contextSentence, secondary.contextSentence),
            tags = mergeTags(base.tags, enrichment.tags)
        )
    }
}
