package com.snapword.app.data.local

import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.WordForms

interface DictionaryRow {
    fun getString(index: Int): String
}

interface DictionarySqlExecutor {
    fun <T> query(sql: String, args: Array<String> = emptyArray(), mapper: (DictionaryRow) -> T): List<T>
}

class DictionaryQueries(private val executor: DictionarySqlExecutor) {

    fun getMeta(): DictMeta {
        val map = mutableMapOf<String, String>()
        runCatching {
            executor.query("SELECT k, v FROM meta") { row ->
                row.getString(0) to row.getString(1)
            }.forEach { (k, v) -> map[k] = v }
        }
        return DictMeta(
            version = map["version"] ?: "2026.12.5",
            entryCount = map["entry_count"]?.toIntOrNull() ?: 0,
            lemmaCount = map["lemma_count"]?.toIntOrNull() ?: 0,
            trIndexCount = map["tr_index_count"]?.toIntOrNull() ?: 0,
            exampleCount = map["example_count"]?.toIntOrNull() ?: 0,
            bilingualExampleCount = map["bilingual_example_count"]?.toIntOrNull() ?: 0,
            source = map["source"] ?: "Wiktionary (Kaikki.org, CC-BY-SA 4.0), WikDict (CC-BY-SA 4.0) & Tatoeba (CC-BY 2.0)"
        )
    }

    fun lookup(rawQuery: String): DictHit? {
        val clean = rawQuery.trim()
        if (clean.isEmpty()) return null
        val lower = clean.lowercase()

        queryEntry(lower)?.let { return attachTrLink(it) }

        queryLemma(lower)?.let { base ->
            queryEntry(base)?.let { return attachTrLink(it.copy(matchedFromLemma = lower)) }
        }

        for (stem in WordForms.candidates(lower)) {
            queryEntry(stem)?.let { return attachTrLink(it.copy(matchedFromLemma = lower)) }
        }

        val trFold = SearchFold.fold(clean)
        queryTrIndex(trFold)?.let { enKey ->
            queryEntry(enKey)?.let { return attachTrLink(it.copy(viaTurkish = true)) }
        }

        return null
    }

    /** `tr_links` kaydını doğrudan kelime, lemma veya çekim kökü üzerinden çözer. */
    fun lookupTrLink(rawWord: String): TrLink? {
        val lower = rawWord.trim().lowercase()
        if (lower.isEmpty()) return null
        queryTrLinkByKey(lower)?.let { return it }
        queryLemma(lower)?.let { base ->
            queryTrLinkByKey(base)?.let { return it }
        }
        for (stem in WordForms.candidates(lower)) {
            queryTrLinkByKey(stem)?.let { return it }
        }
        return null
    }

    /** Türkçe bir sözcüğün İngilizce karşılıkları — v4 sözlükte `tr_index(tr_fold, rank, word_lower)` sıralıdır. */
    fun turkishCandidates(rawQuery: String, limit: Int = 6): List<DictHit> {
        val key = SearchFold.fold(rawQuery).trim()
        if (key.isEmpty()) return emptyList()
        val fetchLimit = limit.coerceIn(1, 20)
        return runCatching {
            executor.query(
                """
                SELECT e.word, e.ipa, e.pos, e.turkish, e.example_en, e.example_tr, e.synonyms, e.antonyms
                FROM tr_index t JOIN entries e ON e.word_lower = t.word_lower
                WHERE t.tr_fold = ?
                ORDER BY t.rank ASC
                LIMIT 20
                """.trimIndent(),
                arrayOf(key)
            ) { row -> row.toDictHit(0) }
                .distinctBy { it.word.lowercase() }
                .take(fetchLimit)
        }.getOrDefault(emptyList())
    }

    fun autocomplete(rawPrefix: String, limit: Int = 6): List<DictHit> {
        val clean = rawPrefix.trim()
        if (clean.length < 2) return emptyList()
        val lower = clean.lowercase()
        val out = LinkedHashMap<String, DictHit>()

        val upper = nextPrefixBound(lower)
        if (upper != null) {
            runCatching {
                executor.query(
                    """
                    SELECT word_lower, word, ipa, pos, turkish, example_en, example_tr, synonyms, antonyms
                    FROM entries
                    WHERE word_lower >= ? AND word_lower < ?
                    ORDER BY LENGTH(word_lower) ASC, word_lower ASC
                    LIMIT ?
                    """.trimIndent(),
                    arrayOf(lower, upper, limit.toString())
                ) { row -> row.getString(0) to row.toDictHit(1) }
                    .forEach { (k, hit) -> out[k] = hit }
            }
        }

        if (out.size < 2 || clean.any { it in "çğıöşüÇĞİÖŞÜ" }) {
            val trFold = SearchFold.fold(clean)
            val trUpper = nextPrefixBound(trFold)
            if (trUpper != null) {
                runCatching {
                    executor.query(
                        """
                        SELECT e.word_lower, e.word, e.ipa, e.pos, e.turkish, e.example_en, e.example_tr, e.synonyms, e.antonyms
                        FROM tr_index t
                        JOIN entries e ON t.word_lower = e.word_lower
                        WHERE t.tr_fold >= ? AND t.tr_fold < ?
                        ORDER BY LENGTH(t.tr_fold) ASC, t.rank ASC
                        LIMIT ?
                        """.trimIndent(),
                        arrayOf(trFold, trUpper, limit.toString())
                    ) { row -> row.getString(0) to row.toDictHit(1) }
                        .forEach { (key, hit) ->
                            if (out.size < limit && !out.containsKey(key)) out[key] = hit
                        }
                }
            }
        }

        return out.values.toList()
    }

    fun spellSuggestions(rawQuery: String, limit: Int = 3): List<DictHit> {
        val clean = rawQuery.trim().lowercase()
        if (clean.length < 3 || clean.any { it.isWhitespace() }) return emptyList()
        val first = clean.substring(0, 1)
        val upper = nextPrefixBound(first) ?: return emptyList()
        val minLen = (clean.length - 2).coerceAtLeast(2)
        val maxLen = clean.length + 2
        val candidates = runCatching {
            executor.query(
                """
                SELECT word_lower FROM entries
                WHERE word_lower >= ? AND word_lower < ?
                  AND LENGTH(word_lower) BETWEEN CAST(? AS INTEGER) AND CAST(? AS INTEGER)
                  AND INSTR(word_lower, ' ') = 0
                """.trimIndent(),
                arrayOf(first, upper, minLen.toString(), maxLen.toString())
            ) { row -> row.getString(0) }
        }.getOrDefault(emptyList())
        return com.snapword.app.domain.SpellSuggester
            .suggest(clean, candidates, limit)
            .mapNotNull { queryEntry(it) }
    }

    private fun queryEntry(wordLower: String): DictHit? =
        runCatching {
            executor.query(
                """
                SELECT word, ipa, pos, turkish, example_en, example_tr, synonyms, antonyms
                FROM entries WHERE word_lower = ? LIMIT 1
                """.trimIndent(),
                arrayOf(wordLower)
            ) { row -> row.toDictHit(0) }.firstOrNull()
        }.getOrNull()

    private fun queryLemma(formLower: String): String? =
        runCatching {
            executor.query(
                "SELECT lemma_lower FROM lemmas WHERE form_lower = ? LIMIT 1",
                arrayOf(formLower)
            ) { row -> row.getString(0) }.firstOrNull()
        }.getOrNull()

    private fun queryTrIndex(trFold: String): String? =
        runCatching {
            executor.query(
                "SELECT word_lower FROM tr_index WHERE tr_fold = ? ORDER BY rank ASC LIMIT 1",
                arrayOf(trFold)
            ) { row -> row.getString(0) }.firstOrNull()
        }.getOrNull()

    private fun attachTrLink(hit: DictHit): DictHit {
        val link = queryTrLinkByKey(hit.word.lowercase())
            ?: hit.matchedFromLemma?.let { queryTrLinkByKey(it.lowercase()) }
        return if (link != null) hit.copy(trLink = link) else hit
    }

    private fun queryTrLinkByKey(wordLower: String): TrLink? =
        runCatching {
            executor.query(
                """
                SELECT word_lower, kind, lookalike, real_meaning, use_instead
                FROM tr_links WHERE word_lower = ? LIMIT 1
                """.trimIndent(),
                arrayOf(wordLower)
            ) { row ->
                TrLink(
                    wordLower = row.getString(0),
                    kind = row.getString(1),
                    lookalike = row.getString(2),
                    realMeaning = row.getString(3),
                    useInstead = row.getString(4)
                )
            }.firstOrNull()
        }.getOrNull()

    private fun DictionaryRow.toDictHit(offset: Int): DictHit = DictHit(
        word = getString(offset),
        ipa = getString(offset + 1),
        pos = getString(offset + 2),
        turkish = getString(offset + 3),
        exampleEn = getString(offset + 4),
        exampleTr = getString(offset + 5),
        synonyms = getString(offset + 6),
        antonyms = getString(offset + 7)
    )

    private fun nextPrefixBound(prefix: String): String? {
        if (prefix.isEmpty()) return null
        val chars = prefix.toCharArray()
        for (i in chars.indices.reversed()) {
            if (chars[i] < Char.MAX_VALUE) {
                chars[i] = (chars[i].code + 1).toChar()
                return chars.concatToString(0, i + 1)
            }
        }
        return null
    }

    /** v4 sözlükteki `word_fields` tablosundan kelimenin alanlarını getirir. */
    fun fieldsForWord(rawWord: String): List<String> {
        val key = rawWord.trim().lowercase()
        if (key.isEmpty()) return emptyList()
        return runCatching {
            executor.query(
                "SELECT field FROM word_fields WHERE word_lower = ? ORDER BY field ASC",
                arrayOf(key)
            ) { row -> row.getString(0) }
        }.getOrDefault(emptyList())
    }

    fun fieldsForWords(words: Collection<String>): Map<String, List<String>> {
        val keys = words.map { com.snapword.app.domain.SearchFold.normalizeKey(it) }.filter { it.isNotEmpty() }.distinct()
        if (keys.isEmpty()) return emptyMap()
        val out = LinkedHashMap<String, List<String>>()
        for (chunk in keys.chunked(200)) {
            val placeholders = chunk.joinToString(",") { "?" }
            runCatching {
                executor.query(
                    "SELECT word_lower, field FROM word_fields WHERE word_lower IN ($placeholders)",
                    chunk.toTypedArray()
                ) { row -> row.getString(0) to row.getString(1) }
                    .forEach { (w, f) -> out[w] = (out[w].orEmpty() + f).distinct() }
            }
        }
        return out
    }

    fun trapWords(words: Collection<String>): Set<String> {
        val keys = words.map { com.snapword.app.domain.SearchFold.normalizeKey(it) }.filter { it.isNotEmpty() }.distinct()
        if (keys.isEmpty()) return emptySet()
        val out = LinkedHashSet<String>()
        for (chunk in keys.chunked(200)) {
            val placeholders = chunk.joinToString(",") { "?" }
            runCatching {
                executor.query(
                    "SELECT word_lower FROM tr_links WHERE kind = '${TrLink.KIND_TRAP}' AND word_lower IN ($placeholders)",
                    chunk.toTypedArray()
                ) { row -> row.getString(0) }
                    .forEach { out.add(it) }
            }
        }
        return out
    }

    /** Kelime düellosu havuzundan rastgele kelime ve elle yazılmış anlam. Zorluk: 1 kolay, 2 orta, 3 zor. */
    fun duelWords(level: Int, limit: Int = 60): List<Pair<String, String>> =
        runCatching {
            executor.query(
                "SELECT word, meaning FROM duel_words WHERE level = ? ORDER BY RANDOM() LIMIT ${limit.coerceIn(4, 200)}",
                arrayOf(level.coerceIn(1, 3).toString())
            ) { row -> row.getString(0) to row.getString(1) }
        }.getOrDefault(emptyList())

    /** İsteğe bağlı `examples(word_lower, en, tr, field)` tablosunu okur; v4 sözlükte tablo yoksa boş döner. */
    fun examplesForWord(rawWord: String, limit: Int = 5): List<com.snapword.app.domain.ExamplePair> {
        val key = rawWord.trim().lowercase()
        if (key.isEmpty()) return emptyList()
        return runCatching {
            executor.query(
                "SELECT en, tr FROM examples WHERE word_lower = ? LIMIT ?",
                arrayOf(key, limit.coerceIn(1, 10).toString())
            ) { row ->
                com.snapword.app.domain.ExamplePair(en = row.getString(0), tr = row.getString(1))
            }
        }.getOrDefault(emptyList())
    }

    /** Sunucusuz Kelime Düellosu için zorluğa göre rastgele temiz İngilizce–Türkçe çiftleri seçer. */
    fun randomDuelWords(
        difficulty: com.snapword.app.domain.duel.DuelDifficulty = com.snapword.app.domain.duel.DuelDifficulty.MIXED,
        limit: Int = 40
    ): List<Pair<String, String>> {
        val safeLimit = limit.coerceIn(4, 120)
        // v5 sözlükte elle seçilmiş `duel_words` havuzu varsa öncelikle onu kullan.
        val curated = runCatching {
            when (difficulty) {
                com.snapword.app.domain.duel.DuelDifficulty.EASY ->
                    executor.query(
                        "SELECT word, meaning FROM duel_words WHERE level = ? ORDER BY RANDOM() LIMIT ?",
                        arrayOf("1", safeLimit.toString())
                    ) { row -> row.getString(0).trim() to row.getString(1).trim() }
                com.snapword.app.domain.duel.DuelDifficulty.MEDIUM ->
                    executor.query(
                        "SELECT word, meaning FROM duel_words WHERE level = ? ORDER BY RANDOM() LIMIT ?",
                        arrayOf("2", safeLimit.toString())
                    ) { row -> row.getString(0).trim() to row.getString(1).trim() }
                com.snapword.app.domain.duel.DuelDifficulty.HARD ->
                    executor.query(
                        "SELECT word, meaning FROM duel_words WHERE level = ? ORDER BY RANDOM() LIMIT ?",
                        arrayOf("3", safeLimit.toString())
                    ) { row -> row.getString(0).trim() to row.getString(1).trim() }
                com.snapword.app.domain.duel.DuelDifficulty.MIXED ->
                    executor.query(
                        "SELECT word, meaning FROM duel_words ORDER BY RANDOM() LIMIT ?",
                        arrayOf(safeLimit.toString())
                    ) { row -> row.getString(0).trim() to row.getString(1).trim() }
            }.filter { (w, m) -> w.isNotEmpty() && m.isNotEmpty() }.distinctBy { it.first.lowercase() }
        }.getOrDefault(emptyList())
        if (curated.size >= com.snapword.app.domain.duel.WordDuel.MIN_QUESTIONS) {
            return curated.take(safeLimit)
        }
        val sql = when (difficulty) {
            com.snapword.app.domain.duel.DuelDifficulty.EASY ->
                """
                SELECT word, turkish FROM entries
                WHERE LENGTH(word_lower) BETWEEN 3 AND 6
                  AND word_lower NOT LIKE '% %' AND word_lower NOT LIKE '%-%' AND word_lower NOT LIKE '%''%'
                  AND turkish != '' AND LENGTH(turkish) <= 48
                ORDER BY RANDOM() LIMIT ?
                """.trimIndent()
            com.snapword.app.domain.duel.DuelDifficulty.MEDIUM ->
                """
                SELECT word, turkish FROM entries
                WHERE LENGTH(word_lower) BETWEEN 6 AND 9
                  AND word_lower NOT LIKE '% %' AND word_lower NOT LIKE '%-%' AND word_lower NOT LIKE '%''%'
                  AND turkish != '' AND LENGTH(turkish) <= 56
                ORDER BY RANDOM() LIMIT ?
                """.trimIndent()
            com.snapword.app.domain.duel.DuelDifficulty.HARD ->
                """
                SELECT e.word, e.turkish FROM entries e
                LEFT JOIN word_fields wf ON wf.word_lower = e.word_lower
                WHERE (LENGTH(e.word_lower) >= 9 OR wf.field IS NOT NULL)
                  AND e.word_lower NOT LIKE '% %' AND e.word_lower NOT LIKE '%-%' AND e.word_lower NOT LIKE '%''%'
                  AND e.turkish != '' AND LENGTH(e.turkish) <= 64
                ORDER BY RANDOM() LIMIT ?
                """.trimIndent()
            com.snapword.app.domain.duel.DuelDifficulty.MIXED ->
                """
                SELECT word, turkish FROM entries
                WHERE LENGTH(word_lower) BETWEEN 3 AND 16
                  AND word_lower NOT LIKE '% %' AND word_lower NOT LIKE '%-%' AND word_lower NOT LIKE '%''%'
                  AND turkish != '' AND LENGTH(turkish) <= 60
                ORDER BY RANDOM() LIMIT ?
                """.trimIndent()
        }
        return runCatching {
            executor.query(sql, arrayOf((safeLimit * 2).toString())) { row ->
                row.getString(0).trim() to row.getString(1).trim()
            }
                .filter { (w, m) -> w.all { c -> c in 'a'..'z' || c in 'A'..'Z' } && m.isNotEmpty() }
                .distinctBy { it.first.lowercase() }
                .take(safeLimit)
        }.getOrDefault(emptyList())
    }
}
