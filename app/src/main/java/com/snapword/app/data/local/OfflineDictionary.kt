package com.snapword.app.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.WordEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.zip.GZIPInputStream

data class DictHit(
    val word: String,
    val ipa: String = "",
    val pos: String = "",
    val turkish: String,
    val exampleEn: String = "",
    val exampleTr: String = "",
    val synonyms: String = "",
    val antonyms: String = "",
    val matchedFromLemma: String? = null
) {
    fun toWordEntry(): WordEntry = WordEntry(
        word = word,
        phonetic = ipa,
        partOfSpeech = pos,
        turkish = turkish,
        exampleEn = exampleEn,
        exampleTr = exampleTr,
        synonyms = synonyms,
        antonyms = antonyms
    )
}

data class DictMeta(
    val version: String = "—",
    val entryCount: Int = 0,
    val lemmaCount: Int = 0,
    val trIndexCount: Int = 0,
    val source: String = "Wiktionary (CC-BY-SA 4.0)"
)

/**
 * October 2026 Kaikki.org Wiktionary çevrimdışı SQLite sözlüğünü (gzipped asset)
 * tek sefer atomik olarak noBackupFilesDir'e açar ve salt-okunur <5 ms sorgular sunar.
 */
class OfflineDictionary(context: Context) {

    private val appContext = context.applicationContext
    private val openMutex = Mutex()

    @Volatile
    private var db: SQLiteDatabase? = null

    suspend fun warmUp() {
        withContext(Dispatchers.IO) { ensureDb() }
    }

    suspend fun getMeta(): DictMeta = withContext(Dispatchers.IO) {
        val database = ensureDb() ?: return@withContext DictMeta()
        val map = mutableMapOf<String, String>()
        runCatching {
            database.rawQuery("SELECT k, v FROM meta", null).use { c ->
                while (c.moveToNext()) map[c.getString(0)] = c.getString(1)
            }
        }
        DictMeta(
            version = map["version"] ?: "2026.10",
            entryCount = map["entry_count"]?.toIntOrNull() ?: 0,
            lemmaCount = map["lemma_count"]?.toIntOrNull() ?: 0,
            trIndexCount = map["tr_index_count"]?.toIntOrNull() ?: 0,
            source = map["source"] ?: "Wiktionary (Kaikki.org, CC-BY-SA 4.0)"
        )
    }

    suspend fun lookup(rawQuery: String): DictHit? = withContext(Dispatchers.IO) {
        val clean = rawQuery.trim()
        if (clean.isEmpty()) return@withContext null
        val database = ensureDb() ?: return@withContext null
        val lower = clean.lowercase(Locale.ROOT)

        // 1. Direct English match
        queryEntry(database, lower)?.let { return@withContext it }

        // 2. Lemma table lookup (went -> go, running -> run, mice -> mouse)
        queryLemma(database, lower)?.let { base ->
            queryEntry(database, base)?.let { return@withContext it.copy(matchedFromLemma = lower) }
        }

        // 3. Rule-based stem fallback for simple inflections
        for (stem in candidateStems(lower)) {
            queryEntry(database, stem)?.let { return@withContext it.copy(matchedFromLemma = lower) }
        }

        // 4. Reverse Turkish index lookup (kitap -> book, guzel -> beautiful)
        val trFold = SearchFold.fold(clean)
        queryTrIndex(database, trFold)?.let { enKey ->
            queryEntry(database, enKey)?.let { return@withContext it }
        }

        null
    }

    suspend fun autocomplete(rawPrefix: String, limit: Int = 6): List<DictHit> = withContext(Dispatchers.IO) {
        val clean = rawPrefix.trim()
        if (clean.length < 2) return@withContext emptyList()
        val database = ensureDb() ?: return@withContext emptyList()
        val lower = clean.lowercase(Locale.ROOT)
        val out = LinkedHashMap<String, DictHit>()

        // Clustered PRIMARY KEY range scan (<3 ms)
        val upper = nextPrefixBound(lower)
        if (upper != null) {
            runCatching {
                database.rawQuery(
                    """
                    SELECT word_lower, word, ipa, pos, turkish, example_en, example_tr, synonyms, antonyms
                    FROM entries
                    WHERE word_lower >= ? AND word_lower < ?
                    ORDER BY LENGTH(word_lower) ASC, word_lower ASC
                    LIMIT ?
                    """.trimIndent(),
                    arrayOf(lower, upper, limit.toString())
                ).use { c ->
                    while (c.moveToNext()) {
                        val key = c.getString(0)
                        out[key] = c.toDictHit(1)
                    }
                }
            }
        }

        // Also check Turkish reverse index when input has Turkish chars or EN results are sparse
        if (out.size < 2 || clean.any { it in "çğıöşüÇĞİÖŞÜ" }) {
            val trFold = SearchFold.fold(clean)
            val trUpper = nextPrefixBound(trFold)
            if (trUpper != null) {
                runCatching {
                    database.rawQuery(
                        """
                        SELECT e.word_lower, e.word, e.ipa, e.pos, e.turkish, e.example_en, e.example_tr, e.synonyms, e.antonyms
                        FROM tr_index t
                        JOIN entries e ON t.word_lower = e.word_lower
                        WHERE t.tr_fold >= ? AND t.tr_fold < ?
                        ORDER BY LENGTH(t.tr_fold) ASC
                        LIMIT ?
                        """.trimIndent(),
                        arrayOf(trFold, trUpper, limit.toString())
                    ).use { c ->
                        while (c.moveToNext() && out.size < limit) {
                            val key = c.getString(0)
                            if (!out.containsKey(key)) out[key] = c.toDictHit(1)
                        }
                    }
                }
            }
        }

        out.values.toList()
    }

    private suspend fun ensureDb(): SQLiteDatabase? {
        db?.let { if (it.isOpen) return it }
        return openMutex.withLock {
            db?.let { if (it.isOpen) return@withLock it }
            runCatching {
                val targetDir = appContext.noBackupFilesDir
                val targetFile = File(targetDir, DB_FILE_NAME)
                if (!targetFile.exists() || targetFile.length() < 10_000L) {
                    // Clean up older dictionary versions if any
                    targetDir.listFiles { f -> f.name.startsWith("snapword_dict_") && f.name != DB_FILE_NAME }
                        ?.forEach { it.delete() }
                    val tmpFile = File(targetDir, "$DB_FILE_NAME.tmp")
                    appContext.assets.open(ASSET_NAME).use { assetIn ->
                        GZIPInputStream(assetIn).use { gzIn ->
                            tmpFile.outputStream().use { out ->
                                gzIn.copyTo(out, bufferSize = 32 * 1024)
                            }
                        }
                    }
                    if (!tmpFile.renameTo(targetFile)) {
                        tmpFile.copyTo(targetFile, overwrite = true)
                        tmpFile.delete()
                    }
                }
                SQLiteDatabase.openDatabase(
                    targetFile.absolutePath,
                    null,
                    SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS
                ).also { db = it }
            }.getOrNull()
        }
    }

    private fun queryEntry(database: SQLiteDatabase, wordLower: String): DictHit? =
        runCatching {
            database.rawQuery(
                """
                SELECT word, ipa, pos, turkish, example_en, example_tr, synonyms, antonyms
                FROM entries WHERE word_lower = ? LIMIT 1
                """.trimIndent(),
                arrayOf(wordLower)
            ).use { c -> if (c.moveToFirst()) c.toDictHit(0) else null }
        }.getOrNull()

    private fun queryLemma(database: SQLiteDatabase, formLower: String): String? =
        runCatching {
            database.rawQuery(
                "SELECT lemma_lower FROM lemmas WHERE form_lower = ? LIMIT 1",
                arrayOf(formLower)
            ).use { c -> if (c.moveToFirst()) c.getString(0) else null }
        }.getOrNull()

    private fun queryTrIndex(database: SQLiteDatabase, trFold: String): String? =
        runCatching {
            database.rawQuery(
                "SELECT word_lower FROM tr_index WHERE tr_fold = ? LIMIT 1",
                arrayOf(trFold)
            ).use { c -> if (c.moveToFirst()) c.getString(0) else null }
        }.getOrNull()

    private fun android.database.Cursor.toDictHit(offset: Int): DictHit = DictHit(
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
                return String(chars, 0, i + 1)
            }
        }
        return null
    }

    private fun candidateStems(lower: String): List<String> {
        if (lower.contains(' ') || lower.length < 4) return emptyList()
        val stems = LinkedHashSet<String>()
        if (lower.endsWith("ies") && lower.length > 4) stems.add(lower.dropLast(3) + "y")
        if (lower.endsWith("es") && lower.length > 4) stems.add(lower.dropLast(2))
        if (lower.endsWith("s") && !lower.endsWith("ss")) stems.add(lower.dropLast(1))
        if (lower.endsWith("ied") && lower.length > 4) stems.add(lower.dropLast(3) + "y")
        if (lower.endsWith("ed") && lower.length > 4) {
            val base = lower.dropLast(2)
            stems.add(base)
            stems.add(base + "e")
            if (base.length >= 3 && base.last() == base[base.length - 2]) stems.add(base.dropLast(1))
        }
        if (lower.endsWith("ing") && lower.length > 5) {
            val base = lower.dropLast(3)
            stems.add(base)
            stems.add(base + "e")
            if (base.length >= 3 && base.last() == base[base.length - 2]) stems.add(base.dropLast(1))
        }
        if (lower.endsWith("er") && lower.length > 4) stems.add(lower.dropLast(2))
        if (lower.endsWith("est") && lower.length > 5) stems.add(lower.dropLast(3))
        if (lower.endsWith("ly") && lower.length > 4) stems.add(lower.dropLast(2))
        return stems.toList()
    }

    companion object {
        private const val ASSET_NAME = "snapword_dict.db.gz"
        private const val DB_FILE_NAME = "snapword_dict_2026_10.db"
    }
}
