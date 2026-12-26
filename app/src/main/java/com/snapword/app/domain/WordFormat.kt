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

    fun mergeWordFields(base: WordEntry, enrichment: WordEntry, preferEnrichment: Boolean = true): WordEntry {
        fun pick(primary: String, secondary: String) = primary.trim().ifEmpty { secondary.trim() }
        return if (preferEnrichment) {
            base.copy(
                word = pick(enrichment.word, base.word),
                phonetic = pick(enrichment.phonetic, base.phonetic),
                partOfSpeech = pick(enrichment.partOfSpeech, base.partOfSpeech),
                turkish = pick(enrichment.turkish, base.turkish),
                exampleEn = pick(enrichment.exampleEn, base.exampleEn),
                exampleTr = pick(enrichment.exampleTr, base.exampleTr),
                synonyms = pick(enrichment.synonyms, base.synonyms),
                antonyms = pick(enrichment.antonyms, base.antonyms),
                level = pick(enrichment.level, base.level),
                tags = mergeTags(base.tags, enrichment.tags)
            )
        } else {
            base.copy(
                word = pick(base.word, enrichment.word),
                phonetic = pick(base.phonetic, enrichment.phonetic),
                partOfSpeech = pick(base.partOfSpeech, enrichment.partOfSpeech),
                turkish = pick(base.turkish, enrichment.turkish),
                exampleEn = pick(base.exampleEn, enrichment.exampleEn),
                exampleTr = pick(base.exampleTr, enrichment.exampleTr),
                synonyms = pick(base.synonyms, enrichment.synonyms),
                antonyms = pick(base.antonyms, enrichment.antonyms),
                level = pick(base.level, enrichment.level),
                tags = mergeTags(base.tags, enrichment.tags)
            )
        }
    }
}
