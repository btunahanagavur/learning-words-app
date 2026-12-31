package com.vocabolt.desktop.data

import com.snapword.app.data.local.DailyReviewStat
import com.snapword.app.data.local.DeletedWordRecord
import com.snapword.app.data.local.LookupEventRecord
import com.snapword.app.data.local.PackStore
import com.snapword.app.data.local.ReviewRecord
import com.snapword.app.data.local.WordStore
import com.snapword.app.data.repository.TransactionRunner
import com.snapword.app.domain.Pack
import com.snapword.app.domain.PackReview
import com.snapword.app.domain.PackSyncMark
import com.snapword.app.domain.PackWord
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordStatusCounts
import com.snapword.app.domain.classroom.ClassResultRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
 * Room v5 şemasının SQLite JDBC karşılığı.
 * Tek bağlantı + re-entrant `TxContext` + `Mutex` ile güvenli eşzamanlı yazma,
 * `dataVersion` sayacı ile reaktif Flow güncellemeleri sağlar.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SqliteWordStore(
    private val dbFile: File?
) : WordStore, PackStore, TransactionRunner, Closeable {

    private class TxContext : CoroutineContext.Element {
        override val key: CoroutineContext.Key<TxContext> get() = Key
        var dirty: Boolean = false

        companion object Key : CoroutineContext.Key<TxContext>
    }

    private val mutex = Mutex()
    private val _dataVersion = MutableStateFlow(0L)
    val dataVersion: StateFlow<Long> = _dataVersion.asStateFlow()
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
                    V5_TABLES_STATEMENTS.forEach { st.execute(it) }
                    PACK_SCHEMA_STATEMENTS.forEach { st.execute(it) }
                    V5_TO_V6_MIGRATION_STATEMENTS.forEach { st.execute(it) }
                    st.execute("PRAGMA user_version = $SCHEMA_VERSION")
                }
                version == 3 -> {
                    if (dbFile != null && dbFile.exists()) {
                        runCatching { st.execute("PRAGMA wal_checkpoint(TRUNCATE)") }
                        val backupFile = File("${dbFile.absolutePath}.v3.bak")
                        dbFile.copyTo(backupFile, overwrite = true)
                    }
                    st.execute("BEGIN IMMEDIATE")
                    try {
                        PACK_SCHEMA_STATEMENTS.forEach { st.execute(it) }
                        V4_TO_V5_MIGRATION_STATEMENTS.forEach { st.execute(it) }
                        V5_TO_V6_MIGRATION_STATEMENTS.forEach { st.execute(it) }
                        st.execute("PRAGMA user_version = $SCHEMA_VERSION")
                        st.execute("COMMIT")
                    } catch (t: Throwable) {
                        runCatching { st.execute("ROLLBACK") }
                        throw t
                    }
                }
                version == 4 || version == 5 -> {
                    if (dbFile != null && dbFile.exists()) {
                        runCatching { st.execute("PRAGMA wal_checkpoint(TRUNCATE)") }
                        val backupFile = File("${dbFile.absolutePath}.v$version.bak")
                        dbFile.copyTo(backupFile, overwrite = true)
                    }
                    st.execute("BEGIN IMMEDIATE")
                    try {
                        if (version == 4) V4_TO_V5_MIGRATION_STATEMENTS.forEach { st.execute(it) }
                        V5_TO_V6_MIGRATION_STATEMENTS.forEach { st.execute(it) }
                        st.execute("PRAGMA user_version = $SCHEMA_VERSION")
                        st.execute("COMMIT")
                    } catch (t: Throwable) {
                        runCatching { st.execute("ROLLBACK") }
                        throw t
                    }
                }
                version == SCHEMA_VERSION -> Unit
                version > SCHEMA_VERSION -> throw IllegalStateException(
                    "Veritabanı daha yeni bir Boltfolio sürümüne ait (şema v$version, desteklenen v$SCHEMA_VERSION). Uygulamayı güncelle."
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
        _dataVersion.value = _dataVersion.value + 1L
    }

    private fun <T> observeQuery(query: (Connection) -> T): Flow<T> =
        _dataVersion.mapLatest {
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

    override fun observeStatusCounts(now: Long): Flow<WordStatusCounts> = observeQuery { conn ->
        conn.queryOne(
            """
            SELECT
                COUNT(*) AS total,
                COALESCE(SUM(CASE WHEN suspended = 0 AND due_at <= ? THEN 1 ELSE 0 END), 0) AS queued,
                COALESCE(SUM(CASE WHEN suspended = 0 AND due_at > ? AND learned = 0 THEN 1 ELSE 0 END), 0) AS learning,
                COALESCE(SUM(CASE WHEN suspended = 0 AND due_at > ? AND learned = 1 THEN 1 ELSE 0 END), 0) AS learned,
                COALESCE(SUM(CASE WHEN suspended = 1 THEN 1 ELSE 0 END), 0) AS paused
            FROM words
            """.trimIndent(),
            now,
            now,
            now
        ) { rs ->
            WordStatusCounts(
                total = rs.getInt(1),
                queued = rs.getInt(2),
                learning = rs.getInt(3),
                learned = rs.getInt(4),
                paused = rs.getInt(5)
            )
        } ?: WordStatusCounts()
    }

    override fun observePausedUnseenCount(): Flow<Int> = observeQuery { conn ->
        conn.queryInt("SELECT COUNT(*) FROM words WHERE suspended = 1 AND last_reviewed_at = 0")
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
                SELECT MIN(reviewed_at) AS first_at FROM reviews WHERE kind = 'review' AND undone = 0 GROUP BY word_id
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
            WHERE undone = 0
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
                last_reviewed_at, correct_count, wrong_count, enrich_state, suspended, context_sentence,
                content_at, personal_at, srs_at
            ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """.trimIndent()
        } else {
            """
            INSERT INTO words (
                word, word_lower, phonetic, part_of_speech, turkish, example_en, example_tr,
                synonyms, antonyms, level, note, tags, search_norm, learned, lookup_count,
                created_at, updated_at, srs_interval, srs_ease, srs_reps, due_at,
                last_reviewed_at, correct_count, wrong_count, enrich_state, suspended, context_sentence,
                content_at, personal_at, srs_at
            ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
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
                last_reviewed_at, correct_count, wrong_count, enrich_state, suspended, context_sentence,
                content_at, personal_at, srs_at
            ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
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
                context_sentence = excluded.context_sentence,
                content_at = excluded.content_at,
                personal_at = excluded.personal_at,
                srs_at = excluded.srs_at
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
                last_reviewed_at, correct_count, wrong_count, enrich_state, suspended, context_sentence,
                content_at, personal_at, srs_at
            ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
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
                    enrich_state = ?, suspended = ?, context_sentence = ?,
                    content_at = ?, personal_at = ?, srs_at = ?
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
        conn.queryList("SELECT id, word_id, reviewed_at, correct, kind, grade, prev_interval, ease, undone FROM reviews ORDER BY reviewed_at ASC") { rs ->
            ReviewRecord(
                id = rs.getLong(1),
                wordId = rs.getLong(2),
                reviewedAt = rs.getLong(3),
                correct = rs.getInt(4) != 0,
                kind = rs.getString(5).orEmpty(),
                grade = rs.getString(6).orEmpty(),
                prevInterval = rs.getInt(7),
                ease = rs.getDouble(8),
                undone = rs.getInt(9) != 0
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
            INSERT INTO reviews (word_id, reviewed_at, correct, kind, grade, prev_interval, ease, undone)
            VALUES (?,?,?,?,?,?,?,?)
        """.trimIndent()
        conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS).use { ps ->
            ps.setLong(1, review.wordId)
            ps.setLong(2, review.reviewedAt)
            ps.setInt(3, if (review.correct) 1 else 0)
            ps.setString(4, review.kind)
            ps.setString(5, review.grade)
            ps.setInt(6, review.prevInterval)
            ps.setDouble(7, review.ease)
            ps.setInt(8, if (review.undone) 1 else 0)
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

    override suspend fun markLatestReviewUndone(wordId: Long) {
        withDb(isWrite = true) { conn ->
            conn.prepareStatement(
                """
                UPDATE reviews SET undone = 1 WHERE id = (
                    SELECT id FROM reviews WHERE word_id = ? AND undone = 0 ORDER BY reviewed_at DESC, id DESC LIMIT 1
                )
                """.trimIndent()
            ).use { ps ->
                ps.setLong(1, wordId)
                ps.executeUpdate()
            }
        }
    }

    override suspend fun markReviewUndone(wordId: Long, reviewedAt: Long, kind: String) {
        withDb(isWrite = true) { conn ->
            conn.prepareStatement(
                "UPDATE reviews SET undone = 1 WHERE word_id = ? AND reviewed_at = ? AND kind = ?"
            ).use { ps ->
                ps.setLong(1, wordId)
                ps.setLong(2, reviewedAt)
                ps.setString(3, kind)
                ps.executeUpdate()
            }
        }
    }

    override suspend fun insertLookupEvent(event: LookupEventRecord): Long = withDb(isWrite = true) { conn ->
        conn.executeUpdate(
            "INSERT INTO lookup_events (word_lower, at, source, result) VALUES (?,?,?,?)",
            event.wordLower,
            event.at,
            event.source,
            event.result
        )
        conn.lastInsertRowId()
    }

    override suspend fun getLastLookupEventAt(wordLower: String): Long = withDb { conn ->
        conn.prepareStatement(
            "SELECT COALESCE(MAX(at), 0) FROM lookup_events WHERE word_lower = ? AND result != 'missing'"
        ).use { ps ->
            ps.setString(1, wordLower)
            ps.executeQuery().use { rs -> if (rs.next()) rs.getLong(1) else 0L }
        }
    }

    override suspend fun getLookupEventsSince(since: Long): List<LookupEventRecord> = withDb { conn ->
        conn.queryList(
            "SELECT id, word_lower, at, source, result FROM lookup_events WHERE at >= ? ORDER BY at ASC, id ASC",
            since
        ) { rs ->
            LookupEventRecord(
                id = rs.getLong(1),
                wordLower = rs.getString(2).orEmpty(),
                at = rs.getLong(3),
                source = rs.getString(4).orEmpty(),
                result = rs.getString(5).orEmpty()
            )
        }
    }

    override fun observeLookupEventsSince(since: Long): Flow<List<LookupEventRecord>> = observeQuery { conn ->
        conn.queryList(
            "SELECT id, word_lower, at, source, result FROM lookup_events WHERE at >= ? ORDER BY at ASC, id ASC",
            since
        ) { rs ->
            LookupEventRecord(
                id = rs.getLong(1),
                wordLower = rs.getString(2).orEmpty(),
                at = rs.getLong(3),
                source = rs.getString(4).orEmpty(),
                result = rs.getString(5).orEmpty()
            )
        }
    }

    override fun observeMissingLookupWords(): Flow<List<String>> = observeQuery { conn ->
        conn.queryList(
            "SELECT word_lower FROM lookup_events WHERE result = 'missing' GROUP BY word_lower ORDER BY MAX(at) DESC"
        ) { rs -> rs.getString(1).orEmpty() }
    }

    override suspend fun clearMissingLookupWords(wordLower: String) {
        withDb(isWrite = true) { conn ->
            conn.executeUpdate(
                "DELETE FROM lookup_events WHERE word_lower = ? AND result = 'missing'",
                wordLower
            )
        }
    }

    override suspend fun recordDeletedWord(wordLower: String, deletedAt: Long) {
        withDb(isWrite = true) { conn ->
            conn.executeUpdate(
                "INSERT OR REPLACE INTO deleted_words (word_lower, deleted_at) VALUES (?, ?)",
                wordLower,
                deletedAt
            )
        }
    }

    override suspend fun removeDeletedWord(wordLower: String) {
        withDb(isWrite = true) { conn ->
            conn.executeUpdate("DELETE FROM deleted_words WHERE word_lower = ?", wordLower)
        }
    }

    override suspend fun getDeletedWordsOnce(): List<DeletedWordRecord> = withDb { conn ->
        conn.queryList("SELECT word_lower, deleted_at FROM deleted_words ORDER BY deleted_at DESC") { rs ->
            DeletedWordRecord(
                wordLower = rs.getString(1).orEmpty(),
                deletedAt = rs.getLong(2)
            )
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

    // --- PackStore (v4) ---

    override fun observePacks(): Flow<List<Pack>> = observeQuery { conn ->
        conn.queryList("SELECT * FROM packs ORDER BY created_at DESC, id DESC") { it.toPack() }
    }

    override fun observePackWords(packId: Long): Flow<List<PackWord>> = observeQuery { conn ->
        conn.queryList(
            "SELECT * FROM pack_words WHERE pack_id = ? ORDER BY position ASC, id ASC",
            packId
        ) { it.toPackWord() }
    }

    override fun observeAllPackWords(): Flow<List<PackWord>> = observeQuery { conn ->
        conn.queryList("SELECT * FROM pack_words ORDER BY pack_id ASC, position ASC, id ASC") { it.toPackWord() }
    }

    override fun observePackReviewDays(): Flow<List<String>> = observeQuery { conn ->
        conn.queryList(
            "SELECT DISTINCT date(reviewed_at / 1000, 'unixepoch', 'localtime') AS d FROM pack_reviews ORDER BY d DESC"
        ) { it.getString(1).orEmpty() }.filter { it.isNotEmpty() }
    }

    override fun observePackDailyStats(): Flow<List<DailyReviewStat>> = observeQuery { conn ->
        conn.queryList(
            """
            SELECT date(reviewed_at / 1000, 'unixepoch', 'localtime') AS day, COUNT(*) AS total,
                   COALESCE(SUM(CASE WHEN correct THEN 1 ELSE 0 END), 0) AS correct
            FROM pack_reviews GROUP BY day
            """.trimIndent()
        ) { DailyReviewStat(it.getString("day").orEmpty(), it.getInt("total"), it.getInt("correct")) }
    }

    override suspend fun getSyncMarksOnce(): List<PackSyncMark> = withDb { conn ->
        conn.queryList("SELECT item_key, updated_at, deleted_at FROM pack_sync_marks") {
            PackSyncMark(it.getString(1), it.getLong(2), it.getLong(3))
        }
    }

    override suspend fun putSyncMarks(marks: List<PackSyncMark>) {
        if (marks.isEmpty()) return
        withDb(isWrite = true) { conn ->
            conn.prepareStatement("INSERT OR REPLACE INTO pack_sync_marks (item_key, updated_at, deleted_at) VALUES (?, ?, ?)").use { ps ->
                for (m in marks) {
                    ps.setString(1, m.key)
                    ps.setLong(2, m.updatedAt)
                    ps.setLong(3, m.deletedAt)
                    ps.addBatch()
                }
                ps.executeBatch()
            }
        }
    }

    override suspend fun deletePackReviewsForWord(packWordId: Long) {
        withDb(isWrite = true) { conn -> conn.executeUpdate("DELETE FROM pack_reviews WHERE pack_word_id = ?", packWordId) }
    }

    override suspend fun updatePackDailyNew(packId: Long, dailyNew: Int) {
        withDb(isWrite = true) { conn -> conn.executeUpdate("UPDATE packs SET daily_new = ? WHERE id = ?", dailyNew, packId) }
    }

    override suspend fun getPacksOnce(): List<Pack> = withDb { conn ->
        conn.queryList("SELECT * FROM packs ORDER BY created_at DESC, id DESC") { it.toPack() }
    }

    override suspend fun getPackById(id: Long): Pack? = withDb { conn ->
        conn.queryOne("SELECT * FROM packs WHERE id = ? LIMIT 1", id) { it.toPack() }
    }

    override suspend fun findPackByName(name: String): Pack? = withDb { conn ->
        conn.queryOne("SELECT * FROM packs WHERE name = ? LIMIT 1", name) { it.toPack() }
    }

    override suspend fun insertPack(pack: Pack): Long = withDb(isWrite = true) { conn ->
        conn.executeUpdate(
            "INSERT INTO packs (name, src_lang, dst_lang, created_at, exam_day, exam_start_day, class_id, uid, daily_new) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
            pack.name.trim(),
            pack.srcLang.ifBlank { "en" },
            pack.dstLang.ifBlank { "tr" },
            pack.createdAt,
            pack.examDay,
            pack.examStartDay,
            pack.classId,
            pack.uid,
            pack.dailyNew
        )
        conn.lastInsertRowId()
    }

    override suspend fun updatePackName(packId: Long, name: String) {
        withDb(isWrite = true) { conn ->
            conn.executeUpdate("UPDATE packs SET name = ? WHERE id = ?", name.trim(), packId)
        }
    }

    override suspend fun deletePackCascade(packId: Long) {
        run {
            withDb(isWrite = true) { conn ->
                val classId = conn.queryOne("SELECT class_id FROM packs WHERE id = ? LIMIT 1", packId) {
                    it.getString(1).orEmpty()
                }.orEmpty()
                if (classId.isNotBlank()) {
                    conn.executeUpdate("DELETE FROM class_results WHERE class_id = ?", classId)
                }
                conn.executeUpdate(
                    "DELETE FROM pack_reviews WHERE pack_word_id IN (SELECT id FROM pack_words WHERE pack_id = ?)",
                    packId
                )
                conn.executeUpdate("DELETE FROM pack_words WHERE pack_id = ?", packId)
                conn.executeUpdate("DELETE FROM packs WHERE id = ?", packId)
            }
        }
    }

    override suspend fun getPackWordsOnce(packId: Long): List<PackWord> = withDb { conn ->
        conn.queryList(
            "SELECT * FROM pack_words WHERE pack_id = ? ORDER BY position ASC, id ASC",
            packId
        ) { it.toPackWord() }
    }

    override suspend fun getPackWordById(id: Long): PackWord? = withDb { conn ->
        conn.queryOne("SELECT * FROM pack_words WHERE id = ? LIMIT 1", id) { it.toPackWord() }
    }

    override suspend fun findPackWordByKey(packId: Long, wordKey: String): PackWord? = withDb { conn ->
        conn.queryOne(
            "SELECT * FROM pack_words WHERE pack_id = ? AND word_key = ? LIMIT 1",
            packId,
            wordKey
        ) { it.toPackWord() }
    }

    override suspend fun insertPackWord(word: PackWord): Long = withDb(isWrite = true) { conn ->
        val changed = conn.executeUpdate(
            """
            INSERT OR IGNORE INTO pack_words (
                pack_id, position, word, word_key, meaning, phonetic, part_of_speech,
                example_source, example_target, srs_interval, srs_ease, srs_reps,
                due_at, last_reviewed_at, learned, correct_count, wrong_count
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent(),
            word.packId,
            word.position,
            word.word.trim(),
            word.wordKey,
            word.meaning.trim(),
            word.phonetic.trim(),
            word.partOfSpeech.trim(),
            word.exampleSource.trim(),
            word.exampleTarget.trim(),
            word.srsInterval,
            word.srsEase,
            word.srsReps,
            word.dueAt,
            word.lastReviewedAt,
            if (word.learned) 1 else 0,
            word.correctCount,
            word.wrongCount
        )
        if (changed > 0) conn.lastInsertRowId() else 0L
    }

    override suspend fun insertPackWords(words: List<PackWord>) {
        if (words.isEmpty()) return
        withDb(isWrite = true) { conn ->
            conn.prepareStatement(
                """
                INSERT OR IGNORE INTO pack_words (
                    pack_id, position, word, word_key, meaning, phonetic, part_of_speech,
                    example_source, example_target, srs_interval, srs_ease, srs_reps,
                    due_at, last_reviewed_at, learned, correct_count, wrong_count
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """.trimIndent()
            ).use { ps ->
                for (w in words) {
                    ps.setLong(1, w.packId)
                    ps.setInt(2, w.position)
                    ps.setString(3, w.word.trim())
                    ps.setString(4, w.wordKey)
                    ps.setString(5, w.meaning.trim())
                    ps.setString(6, w.phonetic.trim())
                    ps.setString(7, w.partOfSpeech.trim())
                    ps.setString(8, w.exampleSource.trim())
                    ps.setString(9, w.exampleTarget.trim())
                    ps.setInt(10, w.srsInterval)
                    ps.setDouble(11, w.srsEase)
                    ps.setInt(12, w.srsReps)
                    ps.setLong(13, w.dueAt)
                    ps.setLong(14, w.lastReviewedAt)
                    ps.setInt(15, if (w.learned) 1 else 0)
                    ps.setInt(16, w.correctCount)
                    ps.setInt(17, w.wrongCount)
                    ps.addBatch()
                }
                ps.executeBatch()
            }
        }
    }

    override suspend fun updatePackWord(word: PackWord) {
        withDb(isWrite = true) { conn ->
            conn.executeUpdate(
                """
                UPDATE pack_words
                SET position = ?, word = ?, word_key = ?, meaning = ?, phonetic = ?, part_of_speech = ?,
                    example_source = ?, example_target = ?, srs_interval = ?, srs_ease = ?, srs_reps = ?,
                    due_at = ?, last_reviewed_at = ?, learned = ?, correct_count = ?, wrong_count = ?
                WHERE id = ?
                """.trimIndent(),
                word.position,
                word.word.trim(),
                word.wordKey,
                word.meaning.trim(),
                word.phonetic.trim(),
                word.partOfSpeech.trim(),
                word.exampleSource.trim(),
                word.exampleTarget.trim(),
                word.srsInterval,
                word.srsEase,
                word.srsReps,
                word.dueAt,
                word.lastReviewedAt,
                if (word.learned) 1 else 0,
                word.correctCount,
                word.wrongCount,
                word.id
            )
        }
    }

    override suspend fun deletePackWordById(id: Long) {
        withDb(isWrite = true) { conn ->
            conn.executeUpdate("DELETE FROM pack_reviews WHERE pack_word_id = ?", id)
            conn.executeUpdate("DELETE FROM pack_words WHERE id = ?", id)
        }
    }

    override suspend fun resetPackProgress(packId: Long, now: Long) {
        run {
            withDb(isWrite = true) { conn ->
                conn.executeUpdate(
                    "DELETE FROM pack_reviews WHERE pack_word_id IN (SELECT id FROM pack_words WHERE pack_id = ?)",
                    packId
                )
                conn.executeUpdate(
                    """
                    UPDATE pack_words
                    SET srs_interval = 0, srs_ease = 2.5, srs_reps = 0, due_at = 0,
                        last_reviewed_at = 0, learned = 0, correct_count = 0, wrong_count = 0
                    WHERE pack_id = ?
                    """.trimIndent(),
                    packId
                )
            }
        }
    }

    override suspend fun insertPackReview(review: PackReview): Long = withDb(isWrite = true) { conn ->
        conn.executeUpdate(
            "INSERT INTO pack_reviews (pack_word_id, reviewed_at, correct) VALUES (?, ?, ?)",
            review.packWordId,
            review.reviewedAt,
            if (review.correct) 1 else 0
        )
        conn.lastInsertRowId()
    }

    override suspend fun getAllPackReviewsOnce(): List<PackReview> = withDb { conn ->
        conn.queryList("SELECT * FROM pack_reviews ORDER BY reviewed_at DESC") { it.toPackReview() }
    }

    override suspend fun getPackReviewsForPackOnce(packId: Long): List<PackReview> = withDb { conn ->
        conn.queryList(
            """
            SELECT pack_reviews.* FROM pack_reviews
            JOIN pack_words ON pack_words.id = pack_reviews.pack_word_id
            WHERE pack_words.pack_id = ?
            ORDER BY pack_reviews.reviewed_at ASC
            """.trimIndent(),
            packId
        ) { it.toPackReview() }
    }

    override suspend fun countMatchingPackReview(packWordId: Long, reviewedAt: Long): Int = withDb { conn ->
        conn.queryInt(
            "SELECT COUNT(*) FROM pack_reviews WHERE pack_word_id = ? AND reviewed_at = ?",
            packWordId,
            reviewedAt
        )
    }

    override suspend fun updatePackExam(packId: Long, examDay: Long, examStartDay: Long) {
        withDb(isWrite = true) { conn ->
            conn.executeUpdate(
                "UPDATE packs SET exam_day = ?, exam_start_day = ? WHERE id = ?",
                examDay,
                examStartDay,
                packId
            )
        }
    }

    override suspend fun countPackWordsIntroducedSince(packId: Long, since: Long): Int = withDb { conn ->
        conn.queryInt(
            """
            SELECT COUNT(*) FROM (
                SELECT pr.pack_word_id FROM pack_reviews pr
                JOIN pack_words pw ON pw.id = pr.pack_word_id
                WHERE pw.pack_id = ?
                GROUP BY pr.pack_word_id
                HAVING MIN(pr.reviewed_at) >= ?
            )
            """.trimIndent(),
            packId,
            since
        )
    }

    override fun observeClassResults(classId: String): Flow<List<ClassResultRecord>> = observeQuery { conn ->
        conn.queryList(
            "SELECT class_id, number, payload, scanned_at FROM class_results WHERE class_id = ? ORDER BY scanned_at DESC",
            classId
        ) {
            ClassResultRecord(
                classId = it.getString("class_id").orEmpty(),
                number = it.getString("number").orEmpty(),
                payload = it.getString("payload").orEmpty(),
                scannedAt = it.getLong("scanned_at")
            )
        }
    }

    override suspend fun getClassResultsOnce(classId: String): List<ClassResultRecord> = withDb { conn ->
        conn.queryList(
            "SELECT class_id, number, payload, scanned_at FROM class_results WHERE class_id = ? ORDER BY scanned_at DESC",
            classId
        ) {
            ClassResultRecord(
                classId = it.getString("class_id").orEmpty(),
                number = it.getString("number").orEmpty(),
                payload = it.getString("payload").orEmpty(),
                scannedAt = it.getLong("scanned_at")
            )
        }
    }

    override suspend fun upsertClassResult(record: ClassResultRecord) {
        withDb(isWrite = true) { conn ->
            conn.executeUpdate(
                "INSERT OR REPLACE INTO class_results (class_id, number, payload, scanned_at) VALUES (?, ?, ?, ?)",
                record.classId,
                record.number,
                record.payload,
                record.scannedAt
            )
        }
    }

    override suspend fun deleteClassResults(classId: String) {
        withDb(isWrite = true) { conn ->
            conn.executeUpdate("DELETE FROM class_results WHERE class_id = ?", classId)
        }
    }

    override suspend fun updatePackClassId(packId: Long, classId: String) {
        withDb(isWrite = true) { conn ->
            conn.executeUpdate("UPDATE packs SET class_id = ? WHERE id = ?", classId, packId)
        }
    }

    private fun ResultSet.toPack(): Pack = Pack(
        id = getLong("id"),
        name = getString("name").orEmpty(),
        srcLang = getString("src_lang").orEmpty(),
        dstLang = getString("dst_lang").orEmpty(),
        createdAt = getLong("created_at"),
        examDay = getLong("exam_day"),
        examStartDay = getLong("exam_start_day"),
        classId = getString("class_id").orEmpty(),
        uid = getString("uid").orEmpty(),
        dailyNew = getInt("daily_new")
    )

    private fun ResultSet.toPackWord(): PackWord = PackWord(
        id = getLong("id"),
        packId = getLong("pack_id"),
        position = getInt("position"),
        word = getString("word").orEmpty(),
        wordKey = getString("word_key").orEmpty(),
        meaning = getString("meaning").orEmpty(),
        phonetic = getString("phonetic").orEmpty(),
        partOfSpeech = getString("part_of_speech").orEmpty(),
        exampleSource = getString("example_source").orEmpty(),
        exampleTarget = getString("example_target").orEmpty(),
        srsInterval = getInt("srs_interval"),
        srsEase = getDouble("srs_ease"),
        srsReps = getInt("srs_reps"),
        dueAt = getLong("due_at"),
        lastReviewedAt = getLong("last_reviewed_at"),
        learned = getInt("learned") != 0,
        correctCount = getInt("correct_count"),
        wrongCount = getInt("wrong_count")
    )

    private fun ResultSet.toPackReview(): PackReview = PackReview(
        id = getLong("id"),
        packWordId = getLong("pack_word_id"),
        reviewedAt = getLong("reviewed_at"),
        correct = getInt("correct") != 0
    )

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
        val contextSentence: String,
        val contentAt: Long,
        val personalAt: Long,
        val srsAt: Long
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
        contextSentence = entry.contextSentence.trim(),
        contentAt = entry.contentAt,
        personalAt = entry.personalAt,
        srsAt = entry.srsAt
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
        ps.setLong(i++, n.contentAt)
        ps.setLong(i++, n.personalAt)
        ps.setLong(i++, n.srsAt)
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
        enrichState = getString("enrich_state").orEmpty().ifBlank { WordEntry.ENRICH_DONE },
        contentAt = getLong("content_at"),
        personalAt = getLong("personal_at"),
        srsAt = getLong("srs_at")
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
        private const val SCHEMA_VERSION = 6

        // Room 4.json şemasından v4 baz tabloları (version 3 -> 4 -> 5 geçişinde tekrar sütun hatası olmaz).
        private val PACK_SCHEMA_STATEMENTS = listOf(
            """
            CREATE TABLE IF NOT EXISTS packs (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL,
                src_lang TEXT NOT NULL, dst_lang TEXT NOT NULL, created_at INTEGER NOT NULL)
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS pack_words (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, pack_id INTEGER NOT NULL, position INTEGER NOT NULL,
                word TEXT NOT NULL, word_key TEXT NOT NULL, meaning TEXT NOT NULL,
                phonetic TEXT NOT NULL, part_of_speech TEXT NOT NULL,
                example_source TEXT NOT NULL, example_target TEXT NOT NULL,
                srs_interval INTEGER NOT NULL, srs_ease REAL NOT NULL, srs_reps INTEGER NOT NULL,
                due_at INTEGER NOT NULL, last_reviewed_at INTEGER NOT NULL, learned INTEGER NOT NULL,
                correct_count INTEGER NOT NULL, wrong_count INTEGER NOT NULL)
            """.trimIndent(),
            "CREATE UNIQUE INDEX IF NOT EXISTS index_pack_words_pack_id_word_key ON pack_words (pack_id, word_key)",
            """
            CREATE TABLE IF NOT EXISTS pack_reviews (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, pack_word_id INTEGER NOT NULL,
                reviewed_at INTEGER NOT NULL, correct INTEGER NOT NULL)
            """.trimIndent(),
            "CREATE INDEX IF NOT EXISTS index_pack_reviews_reviewed_at ON pack_reviews (reviewed_at)"
        )

        // Room v5 şemasından birebir alındı (FTS4 + içerik senkronizasyon tetikleyicileri dahil).
        private val SCHEMA_STATEMENTS = listOf(
            "CREATE TABLE IF NOT EXISTS `words` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `word` TEXT NOT NULL, `word_lower` TEXT NOT NULL, `phonetic` TEXT NOT NULL, `part_of_speech` TEXT NOT NULL, `turkish` TEXT NOT NULL, `example_en` TEXT NOT NULL, `example_tr` TEXT NOT NULL, `synonyms` TEXT NOT NULL, `antonyms` TEXT NOT NULL, `level` TEXT NOT NULL, `note` TEXT NOT NULL, `tags` TEXT NOT NULL, `search_norm` TEXT NOT NULL, `learned` INTEGER NOT NULL, `lookup_count` INTEGER NOT NULL, `created_at` INTEGER NOT NULL, `updated_at` INTEGER NOT NULL, `srs_interval` INTEGER NOT NULL, `srs_ease` REAL NOT NULL, `srs_reps` INTEGER NOT NULL, `due_at` INTEGER NOT NULL, `last_reviewed_at` INTEGER NOT NULL, `correct_count` INTEGER NOT NULL, `wrong_count` INTEGER NOT NULL, `enrich_state` TEXT NOT NULL DEFAULT 'DONE', `suspended` INTEGER NOT NULL DEFAULT 0, `context_sentence` TEXT NOT NULL DEFAULT '', `content_at` INTEGER NOT NULL DEFAULT 0, `personal_at` INTEGER NOT NULL DEFAULT 0, `srs_at` INTEGER NOT NULL DEFAULT 0)",
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_words_word_lower` ON `words` (`word_lower`)",
            "CREATE INDEX IF NOT EXISTS `index_words_due_at` ON `words` (`due_at`)",
            "CREATE INDEX IF NOT EXISTS `index_words_search_norm` ON `words` (`search_norm`)",
            "CREATE INDEX IF NOT EXISTS `index_words_suspended_due_at` ON `words` (`suspended`, `due_at`)",
            "CREATE VIRTUAL TABLE IF NOT EXISTS `words_fts` USING FTS4(`search_norm` TEXT NOT NULL, content=`words`)",
            "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_words_fts_BEFORE_UPDATE BEFORE UPDATE ON `words` BEGIN DELETE FROM `words_fts` WHERE `docid`=OLD.`rowid`; END",
            "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_words_fts_BEFORE_DELETE BEFORE DELETE ON `words` BEGIN DELETE FROM `words_fts` WHERE `docid`=OLD.`rowid`; END",
            "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_words_fts_AFTER_UPDATE AFTER UPDATE ON `words` BEGIN INSERT INTO `words_fts`(`docid`, `search_norm`) VALUES (NEW.`rowid`, NEW.`search_norm`); END",
            "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_words_fts_AFTER_INSERT AFTER INSERT ON `words` BEGIN INSERT INTO `words_fts`(`docid`, `search_norm`) VALUES (NEW.`rowid`, NEW.`search_norm`); END",
            "CREATE TABLE IF NOT EXISTS `reviews` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `word_id` INTEGER NOT NULL, `reviewed_at` INTEGER NOT NULL, `correct` INTEGER NOT NULL, `kind` TEXT NOT NULL, `grade` TEXT NOT NULL DEFAULT '', `prev_interval` INTEGER NOT NULL DEFAULT 0, `ease` REAL NOT NULL DEFAULT 2.5, `undone` INTEGER NOT NULL DEFAULT 0)",
            "CREATE INDEX IF NOT EXISTS `index_reviews_word_id` ON `reviews` (`word_id`)",
            "CREATE INDEX IF NOT EXISTS `index_reviews_reviewed_at` ON `reviews` (`reviewed_at`)",
            "CREATE INDEX IF NOT EXISTS `index_reviews_word_id_reviewed_at` ON `reviews` (`word_id`, `reviewed_at`)",
            "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)",
            "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '7307fe719a476eaca5e5ff464fa6ed85')"
        )

        private val V5_TABLES_STATEMENTS = listOf(
            "CREATE TABLE IF NOT EXISTS packs (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, src_lang TEXT NOT NULL, dst_lang TEXT NOT NULL, created_at INTEGER NOT NULL, exam_day INTEGER NOT NULL DEFAULT 0, exam_start_day INTEGER NOT NULL DEFAULT 0, class_id TEXT NOT NULL DEFAULT '', uid TEXT NOT NULL DEFAULT '')",
            "CREATE TABLE IF NOT EXISTS deleted_words (word_lower TEXT NOT NULL PRIMARY KEY, deleted_at INTEGER NOT NULL)",
            "CREATE TABLE IF NOT EXISTS lookup_events (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, word_lower TEXT NOT NULL, at INTEGER NOT NULL, source TEXT NOT NULL, result TEXT NOT NULL DEFAULT '')",
            "CREATE INDEX IF NOT EXISTS index_lookup_events_word_lower_at ON lookup_events (word_lower, at)",
            "CREATE TABLE IF NOT EXISTS class_results (class_id TEXT NOT NULL, number TEXT NOT NULL, payload TEXT NOT NULL, scanned_at INTEGER NOT NULL, PRIMARY KEY (class_id, number))"
        )

        private val V5_TO_V6_MIGRATION_STATEMENTS = listOf(
            "ALTER TABLE packs ADD COLUMN daily_new INTEGER NOT NULL DEFAULT 0",
            "CREATE TABLE IF NOT EXISTS pack_sync_marks (item_key TEXT NOT NULL PRIMARY KEY, updated_at INTEGER NOT NULL, deleted_at INTEGER NOT NULL)"
        )

        private val V4_TO_V5_MIGRATION_STATEMENTS = listOf(
            "ALTER TABLE words ADD COLUMN content_at INTEGER NOT NULL DEFAULT 0",
            "ALTER TABLE words ADD COLUMN personal_at INTEGER NOT NULL DEFAULT 0",
            "ALTER TABLE words ADD COLUMN srs_at INTEGER NOT NULL DEFAULT 0",
            "UPDATE words SET content_at = updated_at, personal_at = updated_at, srs_at = MAX(last_reviewed_at, created_at)",
            "ALTER TABLE reviews ADD COLUMN undone INTEGER NOT NULL DEFAULT 0",
            "ALTER TABLE packs ADD COLUMN exam_day INTEGER NOT NULL DEFAULT 0",
            "ALTER TABLE packs ADD COLUMN exam_start_day INTEGER NOT NULL DEFAULT 0",
            "ALTER TABLE packs ADD COLUMN class_id TEXT NOT NULL DEFAULT ''",
            "ALTER TABLE packs ADD COLUMN uid TEXT NOT NULL DEFAULT ''",
            "UPDATE packs SET uid = lower(hex(randomblob(8))) WHERE uid = ''",
            "CREATE TABLE IF NOT EXISTS deleted_words (word_lower TEXT NOT NULL PRIMARY KEY, deleted_at INTEGER NOT NULL)",
            "CREATE TABLE IF NOT EXISTS lookup_events (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, word_lower TEXT NOT NULL, at INTEGER NOT NULL, source TEXT NOT NULL, result TEXT NOT NULL DEFAULT '')",
            "CREATE INDEX IF NOT EXISTS index_lookup_events_word_lower_at ON lookup_events (word_lower, at)",
            "CREATE TABLE IF NOT EXISTS class_results (class_id TEXT NOT NULL, number TEXT NOT NULL, payload TEXT NOT NULL, scanned_at INTEGER NOT NULL, PRIMARY KEY (class_id, number))"
        )
    }
}
