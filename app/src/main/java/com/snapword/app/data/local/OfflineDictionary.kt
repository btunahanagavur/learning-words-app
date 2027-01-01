package com.snapword.app.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.util.zip.GZIPInputStream

/**
 * Ekim 2026 Kaikki.org Wiktionary + Tatoeba çevrimdışı SQLite sözlüğünü (.db.bin)
 * tek sefer atomik olarak noBackupFilesDir'e açar ve salt-okunur <5 ms sorgular sunar.
 * Gzip magic-byte (0x1f 0x8b) kontrolü sayesinde hem sıkıştırılmış hem ham SQLite'ı güvenle okur.
 */
class OfflineDictionary(context: Context) {

    private val appContext = context.applicationContext
    private val openMutex = Mutex()

    @Volatile
    private var db: SQLiteDatabase? = null

    @Volatile
    private var queries: DictionaryQueries? = null

    @Volatile
    private var lastError: String? = null

    suspend fun warmUp() {
        withContext(Dispatchers.IO) { ensureQueries() }
    }

    suspend fun getMeta(): DictMeta = withContext(Dispatchers.IO) {
        val q = ensureQueries()
            ?: return@withContext DictMeta(error = lastError ?: "Sözlük dosyası açılamadı.")
        q.getMeta()
    }

    suspend fun lookup(rawQuery: String): DictHit? = withContext(Dispatchers.IO) {
        val q = ensureQueries() ?: return@withContext null
        q.lookup(rawQuery)
    }

    suspend fun lookupTrLink(word: String): TrLink? = withContext(Dispatchers.IO) {
        val q = ensureQueries() ?: return@withContext null
        q.lookupTrLink(word)
    }

    suspend fun turkishCandidates(rawQuery: String, limit: Int = 6): List<DictHit> = withContext(Dispatchers.IO) {
        val q = ensureQueries() ?: return@withContext emptyList()
        q.turkishCandidates(rawQuery, limit)
    }

    suspend fun autocomplete(rawPrefix: String, limit: Int = 6): List<DictHit> = withContext(Dispatchers.IO) {
        val q = ensureQueries() ?: return@withContext emptyList()
        q.autocomplete(rawPrefix, limit)
    }

    suspend fun spellSuggestions(rawQuery: String, limit: Int = 3): List<DictHit> = withContext(Dispatchers.IO) {
        val q = ensureQueries() ?: return@withContext emptyList()
        q.spellSuggestions(rawQuery, limit)
    }

    suspend fun fieldsForWord(rawWord: String): List<String> = withContext(Dispatchers.IO) {
        val q = ensureQueries() ?: return@withContext emptyList()
        q.fieldsForWord(rawWord)
    }

    suspend fun fieldsForWords(words: Collection<String>): Map<String, List<String>> = withContext(Dispatchers.IO) {
        val q = ensureQueries() ?: return@withContext emptyMap()
        q.fieldsForWords(words)
    }

    suspend fun trapWords(words: Collection<String>): Set<String> = withContext(Dispatchers.IO) {
        val q = ensureQueries() ?: return@withContext emptySet()
        q.trapWords(words)
    }

    suspend fun duelWords(level: Int): List<Pair<String, String>> = withContext(Dispatchers.IO) {
        ensureQueries()?.duelWords(level).orEmpty()
    }

    suspend fun examplesForWord(rawWord: String, limit: Int = 5): List<com.snapword.app.domain.ExamplePair> = withContext(Dispatchers.IO) {
        val q = ensureQueries() ?: return@withContext emptyList()
        q.examplesForWord(rawWord, limit)
    }

    suspend fun randomDuelWords(
        difficulty: com.snapword.app.domain.duel.DuelDifficulty = com.snapword.app.domain.duel.DuelDifficulty.MIXED,
        limit: Int = 40
    ): List<Pair<String, String>> = withContext(Dispatchers.IO) {
        val q = ensureQueries() ?: return@withContext emptyList()
        q.randomDuelWords(difficulty, limit)
    }

    private suspend fun ensureQueries(): DictionaryQueries? {
        val existingDb = db
        val existingQueries = queries
        if (existingDb != null && existingDb.isOpen && existingQueries != null) return existingQueries

        return openMutex.withLock {
            val lockedDb = db
            val lockedQueries = queries
            if (lockedDb != null && lockedDb.isOpen && lockedQueries != null) return@withLock lockedQueries

            runCatching {
                val targetDir = appContext.noBackupFilesDir
                val targetFile = File(targetDir, DB_FILE_NAME)
                targetDir.listFiles { f -> f.name.startsWith("snapword_dict_") && f.name != DB_FILE_NAME }
                    ?.forEach { it.delete() }
                if (!targetFile.exists() || targetFile.length() < 10_000L) {
                    val tmpFile = File(targetDir, "$DB_FILE_NAME.tmp")
                    BufferedInputStream(appContext.assets.open(ASSET_NAME), 32 * 1024).use { bis ->
                        bis.mark(4)
                        val b0 = bis.read()
                        val b1 = bis.read()
                        bis.reset()
                        val isGzip = (b0 == 0x1F && b1 == 0x8B)
                        val source = if (isGzip) GZIPInputStream(bis) else bis
                        source.use { input ->
                            tmpFile.outputStream().use { out ->
                                input.copyTo(out, bufferSize = 32 * 1024)
                            }
                        }
                    }
                    if (!tmpFile.renameTo(targetFile)) {
                        tmpFile.copyTo(targetFile, overwrite = true)
                        tmpFile.delete()
                    }
                }
                val opened = SQLiteDatabase.openDatabase(
                    targetFile.absolutePath,
                    null,
                    SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS
                )
                val executor = object : DictionarySqlExecutor {
                    override fun <T> query(
                        sql: String,
                        args: Array<String>,
                        mapper: (DictionaryRow) -> T
                    ): List<T> = opened.rawQuery(sql, if (args.isEmpty()) null else args).use { c ->
                        val row = object : DictionaryRow {
                            override fun getString(index: Int): String = c.getString(index).orEmpty()
                        }
                        buildList {
                            while (c.moveToNext()) add(mapper(row))
                        }
                    }
                }
                DictionaryQueries(executor).also {
                    db = opened
                    queries = it
                    lastError = null
                }
            }.onFailure { err ->
                lastError = err.localizedMessage ?: "Sözlük yüklenemedi."
            }.getOrNull()
        }
    }

    companion object {
        private const val ASSET_NAME = "snapword_dict.db.bin"
        private const val DB_FILE_NAME = "snapword_dict_2027_01_v6.db"
    }
}
