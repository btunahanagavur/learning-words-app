package com.vocabolt.desktop.data

import com.snapword.app.data.local.DailyReviewStat
import com.snapword.app.data.local.ReviewRecord
import com.snapword.app.data.local.WordStore
import com.snapword.app.data.repository.TransactionRunner
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import java.sql.PreparedStatement
import java.sql.ResultSet
import java.sql.Statement
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.coroutineContext

/**
 * Room v3 şemasının (`3.json`) SQLite JDBC karşılığı.
 * Tek bağlantı + re-entrant `TxContext` + `Mutex` ile güvenli eşzamanlı yazma,
 * `dataVersion` sayacı ile reaktif Flow güncellemeleri sağlar.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SqliteWordStore(
    private val dbFile: File?
) : WordStore, TransactionRunner, Closeable {

    private class TxContext : CoroutineContext.Element {
        override val key: CoroutineContext.Key<TxContext> get() = Key
        var dirty: Boolean = false

        companion object Key : CoroutineContext.Key<TxContext>
    }

    private val mutex = Mutex()
    private val dataVersion = MutableStateFlow(0L)
    private val connection: Connection

    init {
        Class.forName("org.sqlite.JDBC")
        val url = if (dbFile != null) {
            dbFile.parentFile?.mkdirs()
            "jdbc:sqlite:${dbFile.absolutePath}"
        } else {
            "jdbc:sqlite::memory:"
        }
        connection = DriverManager.getConnection(url)
        connection.autoCommit = true
        try {
            initSchema(connection)
        } catch (t: Throwable) {
            runCatching { connection.close() }
            throw t
        }
    }

    private fun initSchema(conn: Connection) {
        conn.createStatement().use { st ->
            if (dbFile != null) {
                st.execute("PRAGMA journal_mode = WAL")
            }
            st.execute("PRAGMA busy_timeout = 5000")
            val version = st.executeQuery("PRAGMA user_version").use { rs ->
                if (rs.next()) rs.getInt(1) else 0
            }
            when {
                version == 0 -> {
                    SCHEMA_STATEMENTS.forEach { st.execute(it) }
                    st.execute("PRAGMA user_version = $SCHEMA_VERSION")
                }
                version == SCHEMA_VERSION -> Unit
                version > SCHEMA_VERSION -> throw IllegalStateException(
                    "Veritabanı daha yeni bir VocaBolt sürümüne ait (şema v$version, desteklenen v$SCHEMA_VERSION). Uygulamayı güncelle."
                )
                else -> throw IllegalStateException("Desteklenmeyen veritabanı şema sürümü: v$version.")
            }
        }
    }

    override suspend fun <T> run(block: suspend () -> T): T {
        if (coroutineContext[TxContext] != null) {
            return block()
        }
        return mutex.withLock {
            val tx = TxContext()
            connection.createStatement().use { it.execute("BEGIN IMMEDIATE") }
            try {
                val result = withContext(tx) { block() }
                connection.createStatement().use { it.execute("COMMIT") }
                if (tx.dirty) bumpVersion()
                result
            } catch (e: Throwable) {
                runCatching { connection.createStatement().use { it.execute("ROLLBACK") } }
                throw e
            }
        }
    }

    private suspend fun <T> withDb(isWrite: Boolean = false, block: (Connection) -> T): T =
        withContext(Dispatchers.IO) {
            val activeTx = coroutineContext[TxContext]
            if (activeTx != null) {
                val result = block(connection)
                if (isWrite) activeTx.dirty = true
                result
            } else {
                mutex.withLock {
                    val result = block(connection)
                    if (isWrite) bumpVersion()
                    result
                }
            }
        }

    private fun bumpVersion() {
        dataVersion.value = dataVersion.value + 1L
    }

    private fun <T> observeQuery(query: (Connection) -> T): Flow<T> =
        dataVersion.mapLatest {
            withDb(isWrite = false, block = query)
        }.flowOn(Dispatchers.IO)

    override fun observeAllWords(): Flow<List<WordEntry>> = observeQuery { conn ->
        conn.queryList("SELECT * FROM words ORDER BY updated_at DESC") { it.toWordEntry() }
    }

    override fun observeById(id: Long): Flow<WordEntry?> = observeQuery { conn ->
        conn.queryOne("SELECT * FROM words WHERE id = ? LIMIT 1", id) { it.toWordEntry() }
    }

    override fun observeFtsSearch(ftsQuery: String): Flow<List<WordEntry>> = observeQuery { conn ->
        conn.queryList(
            """
            SELECT words.* FROM words
            JOIN words_fts ON words.id = words_fts.rowid
            WHERE words_fts MATCH ?
            ORDER BY words.updated_at DESC
            """.trimIndent(),
            ftsQuery
        ) { it.toWordEntry() }
    }

    override fun observeTotalCount(): Flow<Int> = observeQuery { conn ->
        conn.queryInt("SELECT COUNT(*) FROM words")
    }

    override fun observeLearnedCount(): Flow<Int> = observeQuery { conn ->
        conn.queryInt("SELECT COUNT(*) FROM words WHERE learned = 1")
    }

    override fun observeDueCount(now: Long): Flow<Int> = observeQuery { conn ->
        conn.queryInt("SELECT COUNT(*) FROM words WHERE suspended = 0 AND due_at <= ?", now)
    }

    override fun observeDueReviewCount(now: Long): Flow<Int> = observeQuery { conn ->
        conn.queryInt(
            """
            SELECT COUNT(*) FROM words
            WHERE suspended = 0 AND due_at <= ?
              AND NOT (last_reviewed_at = 0 AND srs_reps = 0 AND learned = 0)
            """.trimIndent(),
            now
        )
    }

    override fun observeUnseenCount(now: Long): Flow<Int> = observeQuery { conn ->
        conn.queryInt(
            """
            SELECT COUNT(*) FROM words
            WHERE suspended = 0 AND due_at <= ?
              AND last_reviewed_at = 0 AND srs_reps = 0 AND learned = 0
            """.trimIndent(),
            now
        )
    }

    override fun observeIntroducedSince(since: Long): Flow<Int> = observeQuery { conn ->
        conn.queryInt(
            """
            SELECT COUNT(*) FROM (
                SELECT MIN(reviewed_at) AS first_at FROM reviews WHERE kind = 'review' GROUP BY word_id
            ) WHERE first_at >= ?
            """.trimIndent(),
            since
        )
    }

    override fun observeMostLooked(): Flow<List<WordEntry>> = observeQuery { conn ->
        conn.queryList("SELECT * FROM words ORDER BY lookup_count DESC, updated_at DESC LIMIT 5") { it.toWordEntry() }
    }

    override fun observeHardest(): Flow<List<WordEntry>> = observeQuery { conn ->
        conn.queryList("SELECT * FROM words WHERE wrong_count > 0 ORDER BY wrong_count DESC, correct_count ASC LIMIT 5") { it.toWordEntry() }
    }

    override fun observeNonEmptyTags(): Flow<List<String>> = observeQuery { conn ->
        conn.queryList("SELECT tags FROM words WHERE tags != ''") { it.getString(1).orEmpty() }
    }

    override fun observeDailyReviewStats(): Flow<List<DailyReviewStat>> = observeQuery { conn ->
        conn.queryList(
            """
            SELECT date(reviewed_at / 1000, 'unixepoch', 'localtime') AS day,
                   COUNT(*) AS total,
                   SUM(CASE WHEN correct = 1 THEN 1 ELSE 0 END) AS correct
            FROM reviews
            GROUP BY day
            ORDER BY day DESC
            """.trimIndent()
        ) { rs ->
            DailyReviewStat(
                day = rs.getString(1).orEmpty(),
                total = rs.getInt(2),
                correct = rs.getInt(3)
            )
        }
    }

    override fun observeWordCreationDays(): Flow<List<String>> = observeQuery { conn ->
        conn.queryList("SELECT DISTINCT date(created_at / 1000, 'unixepoch', 'localtime') FROM words ORDER BY 1 DESC") {
            it.getString(1).orEmpty()
        }
    }

    override suspend fun findByWordLower(wordLower: String): WordEntry? = withDb { conn ->
        conn.queryOne("SELECT * FROM words WHERE word_lower = ? LIMIT 1", wordLower) { it.toWordEntry() }
    }

    override suspend fun getById(id: Long): WordEntry? = withDb { conn ->
        conn.queryOne("SELECT * FROM words WHERE id = ? LIMIT 1", id) { it.toWordEntry() }
    }

    override suspend fun getPendingWordIds(before: Long, limit: Int): List<Long> = withDb { conn ->
        conn.queryList(
            """
            SELECT id FROM words
            WHERE enrich_state = 'PENDING' AND updated_at < ?
            ORDER BY updated_at ASC
            LIMIT ?
            """.trimIndent(),
            before,
            limit
        ) { it.getLong(1) }
    }

    override suspend fun requeueFailed() {
        withDb(isWrite = true) { conn ->
            conn.createStatement().use {
                it.executeUpdate("UPDATE words SET enrich_state = 'PENDING' WHERE enrich_state = 'FAILED'")
            }
        }
    }

    override suspend fun getAllWordsOnce(): List<WordEntry> = withDb { conn ->
        conn.queryList("SELECT * FROM words ORDER BY updated_at DESC") { it.toWordEntry() }
    }

    override suspend fun getDueWordsOnce(now: Long): List<WordEntry> = withDb { conn ->
        conn.queryList(
            "SELECT * FROM words WHERE suspended = 0 AND due_at <= ? ORDER BY due_at ASC",
            now
        ) { it.toWordEntry() }
    }

    override suspend fun getDueCountOnce(now: Long): Int = withDb { conn ->
        conn.queryInt("SELECT COUNT(*) FROM words WHERE suspended = 0 AND due_at <= ?", now)
    }

    override suspend fun getRandomWordExcluding(excludeId: Long): WordEntry? = withDb { conn ->
        conn.queryOne("SELECT * FROM words WHERE id != ? ORDER BY RANDOM() LIMIT 1", excludeId) { it.toWordEntry() }
    }

    override suspend fun getAnyRandomWord(): WordEntry? = withDb { conn ->
        conn.queryOne("SELECT * FROM words ORDER BY RANDOM() LIMIT 1") { it.toWordEntry() }
    }

    override suspend fun insertWord(entry: WordEntry): Long = withDb(isWrite = true) { conn ->
        val normalized = normalizeForWrite(entry)
        val hasExplicitId = normalized.id > 0L
        val sql = if (hasExplicitId) {
            """
            INSERT INTO words (
                id, word, word_lower, phonetic, part_of_speech, turkish, example_en, example_tr,
                synonyms, antonyms, level, note, tags, search_norm, learned, lookup_count,
                created_at, updated_at, srs_interval, srs_ease, srs_reps, due_at,
                last_reviewed_at, correct_count, wrong_count, enrich_state, suspended, context_sentence
            ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """.trimIndent()
        } else {
            """
            INSERT INTO words (
                word, word_lower, phonetic, part_of_speech, turkish, example_en, example_tr,
                synonyms, antonyms, level, note, tags, search_norm, learned, lookup_count,
                created_at, updated_at, srs_interval, srs_ease, srs_reps, due_at,
                last_reviewed_at, correct_count, wrong_count, enrich_state, suspended, context_sentence
            ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """.trimIndent()
        }
        conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS).use { ps ->
            var idx = 1
            if (hasExplicitId) ps.setLong(idx++, normalized.id)
            bindWordFields(ps, idx, normalized)
            ps.executeUpdate()
            if (hasExplicitId) {
                normalized.id
            } else {
                ps.generatedKeys.use { gk -> if (gk.next()) gk.getLong(1) else conn.lastInsertRowId() }
            }
        }
    }

    override suspend fun upsertRestore(entry: WordEntry): Long = withDb(isWrite = true) { conn ->
        val normalized = normalizeForWrite(entry)
        if (normalized.id <= 0L) {
            return@withDb insertWordInternal(conn, normalized)
        }
        val sql = """
            INSERT INTO words (
                id, word, word_lower, phonetic, part_of_speech, turkish, example_en, example_tr,
                synonyms, antonyms, level, note, tags, search_norm, learned, lookup_count,
                created_at, updated_at, srs_interval, srs_ease, srs_reps, due_at,
                last_reviewed_at, correct_count, wrong_count, enrich_state, suspended, context_sentence
            ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            ON CONFLICT(id) DO UPDATE SET
                word = excluded.word,
                word_lower = excluded.word_lower,
                phonetic = excluded.phonetic,
                part_of_speech = excluded.part_of_speech,
                turkish = excluded.turkish,
                example_en = excluded.example_en,
                example_tr = excluded.example_tr,
                synonyms = excluded.synonyms,
                antonyms = excluded.antonyms,
                level = excluded.level,
                note = excluded.note,
                tags = excluded.tags,
                search_norm = excluded.search_norm,
                learned = excluded.learned,
                lookup_count = excluded.lookup_count,
                created_at = excluded.created_at,
                updated_at = excluded.updated_at,
                srs_interval = excluded.srs_interval,
                srs_ease = excluded.srs_ease,
                srs_reps = excluded.srs_reps,
                due_at = excluded.due_at,
                last_reviewed_at = excluded.last_reviewed_at,
                correct_count = excluded.correct_count,
                wrong_count = excluded.wrong_count,
                enrich_state = excluded.enrich_state,
                suspended = excluded.suspended,
                context_sentence = excluded.context_sentence
        """.trimIndent()
        conn.prepareStatement(sql).use { ps ->
            ps.setLong(1, normalized.id)
            bindWordFields(ps, 2, normalized)
            ps.executeUpdate()
            normalized.id
        }
    }

    private fun insertWordInternal(conn: Connection, normalized: NormalizedWord): Long {
        val sql = """
            INSERT INTO words (
                word, word_lower, phonetic, part_of_speech, turkish, example_en, example_tr,
                synonyms, antonyms, level, note, tags, search_norm, learned, lookup_count,
                created_at, updated_at, srs_interval, srs_ease, srs_reps, due_at,
                last_reviewed_at, correct_count, wrong_count, enrich_state, suspended, context_sentence
            ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
        """.trimIndent()
        return conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS).use { ps ->
            bindWordFields(ps, 1, normalized)
            ps.executeUpdate()
            ps.generatedKeys.use { gk -> if (gk.next()) gk.getLong(1) else conn.lastInsertRowId() }
        }
    }

    override suspend fun updateWord(entry: WordEntry) {
        withDb(isWrite = true) { conn ->
            val n = normalizeForWrite(entry)
            val sql = """
                UPDATE words SET
                    word = ?, word_lower = ?, phonetic = ?, part_of_speech = ?, turkish = ?,
                    example_en = ?, example_tr = ?, synonyms = ?, antonyms = ?, level = ?,
                    note = ?, tags = ?, search_norm = ?, learned = ?, lookup_count = ?,
                    created_at = ?, updated_at = ?, srs_interval = ?, srs_ease = ?, srs_reps = ?,
                    due_at = ?, last_reviewed_at = ?, correct_count = ?, wrong_count = ?,
                    enrich_state = ?, suspended = ?, context_sentence = ?
                WHERE id = ?
            """.trimIndent()
            conn.prepareStatement(sql).use { ps ->
                val next = bindWordFields(ps, 1, n)
                ps.setLong(next, n.id)
                ps.executeUpdate()
            }
        }
    }

    override suspend fun deleteWordById(id: Long) {
        withDb(isWrite = true) { conn ->
            conn.prepareStatement("DELETE FROM words WHERE id = ?").use { ps ->
                ps.setLong(1, id)
                ps.executeUpdate()
            }
        }
    }

    override suspend fun getAllReviewsOnce(): List<ReviewRecord> = withDb { conn ->
        conn.queryList("SELECT id, word_id, reviewed_at, correct, kind, grade, prev_interval, ease FROM reviews ORDER BY reviewed_at ASC") { rs ->
            ReviewRecord(
                id = rs.getLong(1),
                wordId = rs.getLong(2),
                reviewedAt = rs.getLong(3),
                correct = rs.getInt(4) != 0,
                kind = rs.getString(5).orEmpty(),
                grade = rs.getString(6).orEmpty(),
                prevInterval = rs.getInt(7),
                ease = rs.getDouble(8)
            )
        }
    }

    override suspend fun countMatchingReview(wordId: Long, reviewedAt: Long, kind: String): Int = withDb { conn ->
        conn.queryInt(
            "SELECT COUNT(*) FROM reviews WHERE word_id = ? AND reviewed_at = ? AND kind = ?",
            wordId,
            reviewedAt,
            kind
        )
    }

    override suspend fun insertReview(review: ReviewRecord): Long = withDb(isWrite = true) { conn ->
        val sql = """
            INSERT INTO reviews (word_id, reviewed_at, correct, kind, grade, prev_interval, ease)
            VALUES (?,?,?,?,?,?,?)
        """.trimIndent()
        conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS).use { ps ->
            ps.setLong(1, review.wordId)
            ps.setLong(2, review.reviewedAt)
            ps.setInt(3, if (review.correct) 1 else 0)
            ps.setString(4, review.kind)
            ps.setString(5, review.grade)
            ps.setInt(6, review.prevInterval)
            ps.setDouble(7, review.ease)
            ps.executeUpdate()
            ps.generatedKeys.use { gk -> if (gk.next()) gk.getLong(1) else conn.lastInsertRowId() }
        }
    }

    override suspend fun deleteLatestReviewForWord(wordId: Long) {
        withDb(isWrite = true) { conn ->
            conn.prepareStatement(
                """
                DELETE FROM reviews WHERE id = (
                    SELECT id FROM reviews WHERE word_id = ? ORDER BY reviewed_at DESC, id DESC LIMIT 1
                )
                """.trimIndent()
            ).use { ps ->
                ps.setLong(1, wordId)
                ps.executeUpdate()
            }
        }
    }

    override suspend fun incrementCorrect(wordId: Long) {
        withDb(isWrite = true) { conn ->
            conn.executeUpdate("UPDATE words SET correct_count = correct_count + 1 WHERE id = ?", wordId)
        }
    }

    override suspend fun incrementWrong(wordId: Long) {
        withDb(isWrite = true) { conn ->
            conn.executeUpdate("UPDATE words SET wrong_count = wrong_count + 1 WHERE id = ?", wordId)
        }
    }

    override suspend fun decrementCorrect(wordId: Long) {
        withDb(isWrite = true) { conn ->
            conn.executeUpdate(
                "UPDATE words SET correct_count = CASE WHEN correct_count > 0 THEN correct_count - 1 ELSE 0 END WHERE id = ?",
                wordId
            )
        }
    }

    override suspend fun decrementWrong(wordId: Long) {
        withDb(isWrite = true) { conn ->
            conn.executeUpdate(
                "UPDATE words SET wrong_count = CASE WHEN wrong_count > 0 THEN wrong_count - 1 ELSE 0 END WHERE id = ?",
                wordId
            )
        }
    }

    override fun close() {
        runCatching { connection.close() }
    }

    private data class NormalizedWord(
        val id: Long,
        val word: String,
        val wordLower: String,
        val phonetic: String,
        val partOfSpeech: String,
        val turkish: String,
        val exampleEn: String,
        val exampleTr: String,
        val synonyms: String,
        val antonyms: String,
        val level: String,
        val note: String,
        val tags: String,
        val searchNorm: String,
        val learned: Boolean,
        val lookupCount: Int,
        val createdAt: Long,
        val updatedAt: Long,
        val srsInterval: Int,
        val srsEase: Double,
        val srsReps: Int,
        val dueAt: Long,
        val lastReviewedAt: Long,
        val correctCount: Int,
        val wrongCount: Int,
        val enrichState: String,
        val suspended: Boolean,
        val contextSentence: String
    )

    private fun normalizeForWrite(entry: WordEntry): NormalizedWord = NormalizedWord(
        id = entry.id,
        word = entry.word.trim(),
        wordLower = SearchFold.normalizeKey(entry.word),
        phonetic = entry.phonetic.trim(),
        partOfSpeech = entry.partOfSpeech.trim(),
        turkish = entry.turkish.trim(),
        exampleEn = entry.exampleEn.trim(),
        exampleTr = entry.exampleTr.trim(),
        synonyms = entry.synonyms.trim(),
        antonyms = entry.antonyms.trim(),
        level = entry.level.trim(),
        note = entry.note.trim(),
        tags = entry.tags.trim(),
        searchNorm = SearchFold.buildSearchNorm(entry.word, entry.turkish, entry.note, entry.tags, entry.synonyms),
        learned = entry.learned,
        lookupCount = entry.lookupCount,
        createdAt = entry.createdAt,
        updatedAt = entry.updatedAt,
        srsInterval = entry.srsInterval,
        srsEase = entry.srsEase,
        srsReps = entry.srsReps,
        dueAt = entry.dueAt,
        lastReviewedAt = entry.lastReviewedAt,
        correctCount = entry.correctCount,
        wrongCount = entry.wrongCount,
        enrichState = entry.enrichState,
        suspended = entry.suspended,
        contextSentence = entry.contextSentence.trim()
    )

    private fun bindWordFields(ps: PreparedStatement, startIndex: Int, n: NormalizedWord): Int {
        var i = startIndex
        ps.setString(i++, n.word)
        ps.setString(i++, n.wordLower)
        ps.setString(i++, n.phonetic)
        ps.setString(i++, n.partOfSpeech)
        ps.setString(i++, n.turkish)
        ps.setString(i++, n.exampleEn)
        ps.setString(i++, n.exampleTr)
        ps.setString(i++, n.synonyms)
        ps.setString(i++, n.antonyms)
        ps.setString(i++, n.level)
        ps.setString(i++, n.note)
        ps.setString(i++, n.tags)
        ps.setString(i++, n.searchNorm)
        ps.setInt(i++, if (n.learned) 1 else 0)
        ps.setInt(i++, n.lookupCount)
        ps.setLong(i++, n.createdAt)
        ps.setLong(i++, n.updatedAt)
        ps.setInt(i++, n.srsInterval)
        ps.setDouble(i++, n.srsEase)
        ps.setInt(i++, n.srsReps)
        ps.setLong(i++, n.dueAt)
        ps.setLong(i++, n.lastReviewedAt)
        ps.setInt(i++, n.correctCount)
        ps.setInt(i++, n.wrongCount)
        ps.setString(i++, n.enrichState)
        ps.setInt(i++, if (n.suspended) 1 else 0)
        ps.setString(i++, n.contextSentence)
        return i
    }

    private fun ResultSet.toWordEntry(): WordEntry = WordEntry(
        id = getLong("id"),
        word = getString("word").orEmpty(),
        phonetic = getString("phonetic").orEmpty(),
        partOfSpeech = getString("part_of_speech").orEmpty(),
        turkish = getString("turkish").orEmpty(),
        exampleEn = getString("example_en").orEmpty(),
        exampleTr = getString("example_tr").orEmpty(),
        synonyms = getString("synonyms").orEmpty(),
        antonyms = getString("antonyms").orEmpty(),
        level = getString("level").orEmpty(),
        note = getString("note").orEmpty(),
        tags = getString("tags").orEmpty(),
        learned = getInt("learned") != 0,
        lookupCount = getInt("lookup_count"),
        createdAt = getLong("created_at"),
        updatedAt = getLong("updated_at"),
        srsInterval = getInt("srs_interval"),
        srsEase = getDouble("srs_ease"),
        srsReps = getInt("srs_reps"),
        dueAt = getLong("due_at"),
        lastReviewedAt = getLong("last_reviewed_at"),
        correctCount = getInt("correct_count"),
        wrongCount = getInt("wrong_count"),
        contextSentence = getString("context_sentence").orEmpty(),
        suspended = getInt("suspended") != 0,
        enrichState = getString("enrich_state").orEmpty().ifBlank { WordEntry.ENRICH_DONE }
    )

    private fun PreparedStatement.bindArgs(args: Array<out Any>) {
        args.forEachIndexed { idx, arg ->
            when (arg) {
                is Long -> setLong(idx + 1, arg)
                is Int -> setInt(idx + 1, arg)
                is Double -> setDouble(idx + 1, arg)
                is String -> setString(idx + 1, arg)
                else -> setObject(idx + 1, arg)
            }
        }
    }

    private fun <T> Connection.queryList(sql: String, vararg args: Any, mapper: (ResultSet) -> T): List<T> =
        prepareStatement(sql).use { ps ->
            ps.bindArgs(args)
            ps.executeQuery().use { rs ->
                buildList { while (rs.next()) add(mapper(rs)) }
            }
        }

    private fun <T> Connection.queryOne(sql: String, vararg args: Any, mapper: (ResultSet) -> T): T? =
        queryList(sql, *args, mapper = mapper).firstOrNull()

    private fun Connection.queryInt(sql: String, vararg args: Any): Int =
        prepareStatement(sql).use { ps ->
            ps.bindArgs(args)
            ps.executeQuery().use { rs -> if (rs.next()) rs.getInt(1) else 0 }
        }

    private fun Connection.executeUpdate(sql: String, vararg args: Any): Int =
        prepareStatement(sql).use { ps ->
            ps.bindArgs(args)
            ps.executeUpdate()
        }

    private fun Connection.lastInsertRowId(): Long =
        createStatement().use { st ->
            st.executeQuery("SELECT last_insert_rowid()").use { rs -> if (rs.next()) rs.getLong(1) else 0L }
        }

    companion object {
        private const val SCHEMA_VERSION = 3

        // Room 3.json şemasından birebir alındı (FTS4 + içerik senkronizasyon tetikleyicileri dahil).
        private val SCHEMA_STATEMENTS = listOf(
            "CREATE TABLE IF NOT EXISTS `words` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `word` TEXT NOT NULL, `word_lower` TEXT NOT NULL, `phonetic` TEXT NOT NULL, `part_of_speech` TEXT NOT NULL, `turkish` TEXT NOT NULL, `example_en` TEXT NOT NULL, `example_tr` TEXT NOT NULL, `synonyms` TEXT NOT NULL, `antonyms` TEXT NOT NULL, `level` TEXT NOT NULL, `note` TEXT NOT NULL, `tags` TEXT NOT NULL, `search_norm` TEXT NOT NULL, `learned` INTEGER NOT NULL, `lookup_count` INTEGER NOT NULL, `created_at` INTEGER NOT NULL, `updated_at` INTEGER NOT NULL, `srs_interval` INTEGER NOT NULL, `srs_ease` REAL NOT NULL, `srs_reps` INTEGER NOT NULL, `due_at` INTEGER NOT NULL, `last_reviewed_at` INTEGER NOT NULL, `correct_count` INTEGER NOT NULL, `wrong_count` INTEGER NOT NULL, `enrich_state` TEXT NOT NULL DEFAULT 'DONE', `suspended` INTEGER NOT NULL DEFAULT 0, `context_sentence` TEXT NOT NULL DEFAULT '')",
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_words_word_lower` ON `words` (`word_lower`)",
            "CREATE INDEX IF NOT EXISTS `index_words_due_at` ON `words` (`due_at`)",
            "CREATE INDEX IF NOT EXISTS `index_words_search_norm` ON `words` (`search_norm`)",
            "CREATE INDEX IF NOT EXISTS `index_words_suspended_due_at` ON `words` (`suspended`, `due_at`)",
            "CREATE VIRTUAL TABLE IF NOT EXISTS `words_fts` USING FTS4(`search_norm` TEXT NOT NULL, content=`words`)",
            "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_words_fts_BEFORE_UPDATE BEFORE UPDATE ON `words` BEGIN DELETE FROM `words_fts` WHERE `docid`=OLD.`rowid`; END",
            "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_words_fts_BEFORE_DELETE BEFORE DELETE ON `words` BEGIN DELETE FROM `words_fts` WHERE `docid`=OLD.`rowid`; END",
            "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_words_fts_AFTER_UPDATE AFTER UPDATE ON `words` BEGIN INSERT INTO `words_fts`(`docid`, `search_norm`) VALUES (NEW.`rowid`, NEW.`search_norm`); END",
            "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_words_fts_AFTER_INSERT AFTER INSERT ON `words` BEGIN INSERT INTO `words_fts`(`docid`, `search_norm`) VALUES (NEW.`rowid`, NEW.`search_norm`); END",
            "CREATE TABLE IF NOT EXISTS `reviews` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `word_id` INTEGER NOT NULL, `reviewed_at` INTEGER NOT NULL, `correct` INTEGER NOT NULL, `kind` TEXT NOT NULL, `grade` TEXT NOT NULL DEFAULT '', `prev_interval` INTEGER NOT NULL DEFAULT 0, `ease` REAL NOT NULL DEFAULT 2.5)",
            "CREATE INDEX IF NOT EXISTS `index_reviews_word_id` ON `reviews` (`word_id`)",
            "CREATE INDEX IF NOT EXISTS `index_reviews_reviewed_at` ON `reviews` (`reviewed_at`)",
            "CREATE INDEX IF NOT EXISTS `index_reviews_word_id_reviewed_at` ON `reviews` (`word_id`, `reviewed_at`)",
            "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)",
            "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '4c079d98a8d03fa6ee340d7d7c038b63')"
        )
    }
}
