package com.vocabolt.desktop.data

import com.snapword.app.data.local.DictHit
import com.snapword.app.data.local.DictMeta
import com.snapword.app.data.local.DictionaryQueries
import com.snapword.app.data.local.DictionaryRow
import com.snapword.app.data.local.DictionarySqlExecutor
import com.snapword.app.data.local.TrLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.Closeable
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.sql.Connection
import java.sql.DriverManager
import java.util.Properties
import java.util.zip.GZIPInputStream

class DesktopOfflineDictionary(
    private val targetDir: File
) : Closeable {

    private val openMutex = Mutex()

    @Volatile
    private var connection: Connection? = null

    @Volatile
    private var queries: DictionaryQueries? = null

    @Volatile
    private var lastError: String? = null

    suspend fun warmUp() {
        withContext(Dispatchers.IO) { ensureQueries() }
    }

    suspend fun getMeta(): DictMeta = withContext(Dispatchers.IO) {
        val q = ensureQueries() ?: return@withContext DictMeta(error = lastError ?: "Sözlük dosyası açılamadı.")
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

    suspend fun lookupWithHyphenFallback(cleanedQuery: String, hyphenatedFallback: String?): DictHit? =
        withContext(Dispatchers.IO) {
            val q = ensureQueries() ?: return@withContext null
            q.lookup(cleanedQuery)
                ?: hyphenatedFallback?.takeIf { it.isNotBlank() && it != cleanedQuery }?.let { q.lookup(it) }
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
        val existingConn = connection
        val existingQueries = queries
        if (existingConn != null && !existingConn.isClosed && existingQueries != null) {
            return existingQueries
        }
        return openMutex.withLock {
            val lockedConn = connection
            val lockedQueries = queries
            if (lockedConn != null && !lockedConn.isClosed && lockedQueries != null) {
                return@withLock lockedQueries
            }
            runCatching {
                Class.forName("org.sqlite.JDBC")
                targetDir.mkdirs()
                val targetFile = File(targetDir, DB_FILE_NAME)
                targetDir.listFiles { f -> f.name.startsWith("snapword_dict_") && f.name != DB_FILE_NAME }
                    ?.forEach { it.delete() }
                if (!targetFile.exists() || targetFile.length() < 10_000L) {
                    val resourceStream = DesktopOfflineDictionary::class.java.getResourceAsStream(RESOURCE_PATH)
                        ?: error("Sözlük kaynağı bulunamadı: $RESOURCE_PATH")
                    val tmpFile = File(targetDir, "$DB_FILE_NAME.tmp")
                    BufferedInputStream(resourceStream, 32 * 1024).use { bis ->
                        bis.mark(4)
                        val b0 = bis.read()
                        val b1 = bis.read()
                        bis.reset()
                        val source = if (b0 == 0x1F && b1 == 0x8B) GZIPInputStream(bis) else bis
                        source.use { input ->
                            tmpFile.outputStream().use { out ->
                                input.copyTo(out, bufferSize = 32 * 1024)
                            }
                        }
                    }
                    try {
                        Files.move(
                            tmpFile.toPath(),
                            targetFile.toPath(),
                            StandardCopyOption.ATOMIC_MOVE,
                            StandardCopyOption.REPLACE_EXISTING
                        )
                    } catch (_: Exception) {
                        Files.move(
                            tmpFile.toPath(),
                            targetFile.toPath(),
                            StandardCopyOption.REPLACE_EXISTING
                        )
                    }
                }
                val props = Properties().apply {
                    setProperty("open_mode", "1") // SQLITE_OPEN_READONLY
                }
                val conn = DriverManager.getConnection("jdbc:sqlite:${targetFile.absolutePath}", props)
                val execLock = Any()
                val executor = object : DictionarySqlExecutor {
                    override fun <T> query(
                        sql: String,
                        args: Array<String>,
                        mapper: (DictionaryRow) -> T
                    ): List<T> = synchronized(execLock) {
                        conn.prepareStatement(sql).use { ps ->
                            args.forEachIndexed { idx, value -> ps.setString(idx + 1, value) }
                            ps.executeQuery().use { rs ->
                                val row = object : DictionaryRow {
                                    override fun getString(index: Int): String = rs.getString(index + 1).orEmpty()
                                }
                                buildList {
                                    while (rs.next()) add(mapper(row))
                                }
                            }
                        }
                    }
                }
                DictionaryQueries(executor).also {
                    connection = conn
                    queries = it
                    lastError = null
                }
            }.onFailure { err ->
                lastError = err.localizedMessage ?: "Sözlük yüklenemedi."
            }.getOrNull()
        }
    }

    override fun close() {
        runCatching { connection?.close() }
        connection = null
        queries = null
    }

    companion object {
        private const val RESOURCE_PATH = "/dict/snapword_dict.db.bin"
        private const val DB_FILE_NAME = "snapword_dict_2026_12_v5.db"
    }
}
