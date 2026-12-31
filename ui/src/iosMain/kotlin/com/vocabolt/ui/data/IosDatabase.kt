package com.vocabolt.ui.data

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.driver.bundled.SQLITE_OPEN_CREATE
import androidx.sqlite.driver.bundled.SQLITE_OPEN_READWRITE
import com.snapword.app.data.local.DailyReviewStat
import com.snapword.app.data.local.PackStore
import com.snapword.app.data.local.ReviewRecord
import com.snapword.app.data.local.WordStore
import com.snapword.app.data.repository.TransactionRunner
import com.snapword.app.domain.Pack
import com.snapword.app.domain.PackReview
import com.snapword.app.domain.PackSyncMark
import com.snapword.app.domain.PackWord
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.classroom.ClassResultRecord
import com.snapword.app.platform.ioDispatcher
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.coroutineContext

@OptIn(ExperimentalForeignApi::class)
fun defaultIosDatabasePath(): String {
    val fm = NSFileManager.defaultManager
    val base = (fm.URLsForDirectory(NSApplicationSupportDirectory, NSUserDomainMask).firstOrNull() as? NSURL)
        ?.path
        ?.removeSuffix("/")
        ?: return "vocabolt.db"
    val dir = "$base/VocaBolt"
    fm.createDirectoryAtPath(dir, withIntermediateDirectories = true, attributes = null, error = null)
    return "$dir/vocabolt.db"
}

/**
 * Room v4 şemasının `androidx.sqlite:sqlite-bundled` iOS karşılığı.
 * FTS4 sanal tablosu sürücüde destekleniyorsa etkinleştirilir, desteklenmiyorsa
 * otomatik olarak `search_norm LIKE` aramasına düşer.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class IosDatabase(
    private val dbPath: String
) : WordStore, PackStore, TransactionRunner {

    private class TxContext : CoroutineContext.Element {
        override val key: CoroutineContext.Key<TxContext> get() = Key
        var dirty: Boolean = false

        companion object Key : CoroutineContext.Key<TxContext>
    }

    private val mutex = Mutex()
    private val dataVersion = MutableStateFlow(0L)
    private val driver = BundledSQLiteDriver()
    private val connection: SQLiteConnection
    val ftsAvailable: Boolean

    init {
        connection = driver.open(dbPath, SQLITE_OPEN_READWRITE or SQLITE_OPEN_CREATE)
        try {
            ftsAvailable = initSchema(connection)
            println("IOS_SQLITE_FTS4_AVAILABLE=$ftsAvailable path=$dbPath")
        } catch (t: Throwable) {
            runCatching { connection.close() }
            throw t
        }
    }

    private fun initSchema(conn: SQLiteConnection): Boolean {
        runCatching { conn.execSQL("PRAGMA journal_mode = WAL") }
        runCatching { conn.execSQL("PRAGMA foreign_keys = ON") }
        runCatching { conn.execSQL("PRAGMA busy_timeout = 5000") }

        val version = conn.queryInt("PRAGMA user_version")
        var hasFts = false
        when {
            version == 0 -> {
                CORE_SCHEMA_STATEMENTS.forEach { conn.execSQL(it) }
                hasFts = trySetupFts4(conn)
                PACK_SCHEMA_STATEMENTS.forEach { conn.execSQL(it) }
                V5_TABLES_STATEMENTS.forEach { conn.execSQL(it) }
                V5_TO_V6_MIGRATION_STATEMENTS.forEach { conn.execSQL(it) }
                conn.execSQL("PRAGMA user_version = $SCHEMA_VERSION")
            }
            version == 3 -> {
                conn.execSQL("BEGIN IMMEDIATE")
                try {
                    PACK_SCHEMA_STATEMENTS.forEach { conn.execSQL(it) }
                    V4_TO_V5_MIGRATION_STATEMENTS.forEach { conn.execSQL(it) }
                    V5_TO_V6_MIGRATION_STATEMENTS.forEach { conn.execSQL(it) }
                    conn.execSQL("PRAGMA user_version = $SCHEMA_VERSION")
                    conn.execSQL("COMMIT")
                } catch (t: Throwable) {
                    runCatching { conn.execSQL("ROLLBACK") }
                    throw t
                }
                hasFts = checkFtsTableExists(conn)
            }
            version == 4 || version == 5 -> {
                conn.execSQL("BEGIN IMMEDIATE")
                try {
                    if (version == 4) {
                        V4_TO_V5_MIGRATION_STATEMENTS.forEach { conn.execSQL(it) }
                    }
                    V5_TO_V6_MIGRATION_STATEMENTS.forEach { conn.execSQL(it) }
                    conn.execSQL("PRAGMA user_version = $SCHEMA_VERSION")
                    conn.execSQL("COMMIT")
                } catch (t: Throwable) {
                    runCatching { conn.execSQL("ROLLBACK") }
                    throw t
                }
                hasFts = checkFtsTableExists(conn)
            }
            version == SCHEMA_VERSION -> {
                hasFts = checkFtsTableExists(conn)
            }
            version > SCHEMA_VERSION -> throw IllegalStateException(
                "Bu veritabanı daha yeni bir VocaBolt sürümüne ait (v$version > v$SCHEMA_VERSION)."
            )
            else -> throw IllegalStateException("Desteklenmeyen veritabanı şema sürümü: v$version")
        }
        return hasFts
    }

    private fun trySetupFts4(conn: SQLiteConnection): Boolean = runCatching {
        FTS_SCHEMA_STATEMENTS.forEach { conn.execSQL(it) }
        true
    }.getOrElse { false }

    private fun checkFtsTableExists(conn: SQLiteConnection): Boolean = runCatching {
        conn.queryInt("SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name = 'words_fts'") > 0
    }.getOrDefault(false)

    fun close() {
        runCatching { connection.close() }
    }

    override suspend fun <T> run(block: suspend () -> T): T {
        if (coroutineContext[TxContext] != null) return block()
        return mutex.withLock {
            val tx = TxContext()
            connection.execSQL("BEGIN IMMEDIATE")
            try {
                val result = withContext(tx) { block() }
                connection.execSQL("COMMIT")
                if (tx.dirty) bumpVersion()
                result
            } catch (e: Throwable) {
                runCatching { connection.execSQL("ROLLBACK") }
                throw e
            }
        }
    }

    private suspend fun <T> withDb(isWrite: Boolean = false, block: (SQLiteConnection) -> T): T =
        withContext(ioDispatcher) {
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

    private fun <T> observeQuery(query: (SQLiteConnection) -> T): Flow<T> =
        dataVersion.mapLatest { withDb(isWrite = false, block = query) }.flowOn(ioDispatcher)

    // --- WordStore ---

    override fun observeAllWords(): Flow<List<WordEntry>> = observeQuery { conn ->
        conn.queryList("SELECT $WORD_COLS FROM words ORDER BY updated_at DESC") { it.toWordEntry() }
    }

    override fun observeById(id: Long): Flow<WordEntry?> = observeQuery { conn ->
        conn.queryOne("SELECT $WORD_COLS FROM words WHERE id = ? LIMIT 1", listOf(id)) { it.toWordEntry() }
    }

    override fun observeFtsSearch(ftsQuery: String): Flow<List<WordEntry>> = observeQuery { conn ->
        if (ftsAvailable) {
            val result = runCatching {
                conn.queryList(
                    """
                    SELECT $WORD_COLS_PREFIXED FROM words
                    JOIN words_fts ON words.id = words_fts.rowid
                    WHERE words_fts MATCH ?
                    ORDER BY words.updated_at DESC
                    """.trimIndent(),
                    listOf(ftsQuery)
                ) { it.toWordEntry() }
            }
            if (result.isSuccess) return@observeQuery result.getOrThrow()
        }
        val tokens = ftsQuery.split(Regex("\\s+")).map { it.trim().trimEnd('*') }.filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return@observeQuery emptyList()
        val whereClause = tokens.joinToString(" AND ") { "search_norm LIKE ?" }
        val args = tokens.map { "%$it%" }
        conn.queryList(
            "SELECT $WORD_COLS FROM words WHERE $whereClause ORDER BY updated_at DESC",
            args
        ) { it.toWordEntry() }
    }

    override fun observeTotalCount(): Flow<Int> = observeQuery { conn ->
        conn.queryInt("SELECT COUNT(*) FROM words")
    }

    override fun observeLearnedCount(): Flow<Int> = observeQuery { conn ->
        conn.queryInt("SELECT COUNT(*) FROM words WHERE learned = 1")
    }

    override fun observeDueCount(now: Long): Flow<Int> = observeQuery { conn ->
        conn.queryInt("SELECT COUNT(*) FROM words WHERE suspended = 0 AND due_at <= ?", listOf(now))
    }

    override fun observeDueReviewCount(now: Long): Flow<Int> = observeQuery { conn ->
        conn.queryInt(
            """
            SELECT COUNT(*) FROM words
            WHERE suspended = 0 AND due_at <= ?
              AND NOT (last_reviewed_at = 0 AND srs_reps = 0 AND learned = 0)
            """.trimIndent(),
            listOf(now)
        )
    }

    override fun observeUnseenCount(now: Long): Flow<Int> = observeQuery { conn ->
        conn.queryInt(
            """
            SELECT COUNT(*) FROM words
            WHERE suspended = 0 AND due_at <= ?
              AND last_reviewed_at = 0 AND srs_reps = 0 AND learned = 0
            """.trimIndent(),
            listOf(now)
        )
    }

    override fun observeIntroducedSince(since: Long): Flow<Int> = observeQuery { conn ->
        conn.queryInt(
            """
            SELECT COUNT(*) FROM (
                SELECT MIN(reviewed_at) AS first_at FROM reviews WHERE kind = 'review' AND undone = 0 GROUP BY word_id
            ) WHERE first_at >= ?
            """.trimIndent(),
            listOf(since)
        )
    }

    override fun observeMostLooked(): Flow<List<WordEntry>> = observeQuery { conn ->
        conn.queryList("SELECT $WORD_COLS FROM words ORDER BY lookup_count DESC, updated_at DESC LIMIT 5") { it.toWordEntry() }
    }

    override fun observeHardest(): Flow<List<WordEntry>> = observeQuery { conn ->
        conn.queryList("SELECT $WORD_COLS FROM words WHERE wrong_count > 0 ORDER BY wrong_count DESC, correct_count ASC LIMIT 5") { it.toWordEntry() }
    }

    override fun observeNonEmptyTags(): Flow<List<String>> = observeQuery { conn ->
        conn.queryList("SELECT tags FROM words WHERE tags != ''") { it.getText(0) }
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
        ) { stmt ->
            DailyReviewStat(
                day = stmt.getText(0),
                total = stmt.getLong(1).toInt(),
                correct = stmt.getLong(2).toInt()
            )
        }
    }

    override fun observeWordCreationDays(): Flow<List<String>> = observeQuery { conn ->
        conn.queryList("SELECT DISTINCT date(created_at / 1000, 'unixepoch', 'localtime') FROM words ORDER BY 1 DESC") {
            it.getText(0)
        }
    }

    override suspend fun findByWordLower(wordLower: String): WordEntry? = withDb { conn ->
        conn.queryOne("SELECT $WORD_COLS FROM words WHERE word_lower = ? LIMIT 1", listOf(wordLower)) { it.toWordEntry() }
    }

    override suspend fun getById(id: Long): WordEntry? = withDb { conn ->
        conn.queryOne("SELECT $WORD_COLS FROM words WHERE id = ? LIMIT 1", listOf(id)) { it.toWordEntry() }
    }

    override suspend fun getPendingWordIds(before: Long, limit: Int): List<Long> = withDb { conn ->
        conn.queryList(
            "SELECT id FROM words WHERE enrich_state = 'PENDING' AND updated_at < ? ORDER BY updated_at ASC LIMIT ?",
            listOf(before, limit.toLong())
        ) { it.getLong(0) }
    }

    override suspend fun requeueFailed() {
        withDb(isWrite = true) { conn ->
            conn.execSQL("UPDATE words SET enrich_state = 'PENDING' WHERE enrich_state = 'FAILED'")
        }
    }

    override suspend fun getAllWordsOnce(): List<WordEntry> = withDb { conn ->
        conn.queryList("SELECT $WORD_COLS FROM words ORDER BY updated_at DESC") { it.toWordEntry() }
    }

    override suspend fun getDueWordsOnce(now: Long): List<WordEntry> = withDb { conn ->
        conn.queryList(
            "SELECT $WORD_COLS FROM words WHERE suspended = 0 AND due_at <= ? ORDER BY due_at ASC",
            listOf(now)
        ) { it.toWordEntry() }
    }

    override suspend fun getDueCountOnce(now: Long): Int = withDb { conn ->
        conn.queryInt("SELECT COUNT(*) FROM words WHERE suspended = 0 AND due_at <= ?", listOf(now))
    }

    override suspend fun getRandomWordExcluding(excludeId: Long): WordEntry? = withDb { conn ->
        conn.queryOne("SELECT $WORD_COLS FROM words WHERE id != ? ORDER BY RANDOM() LIMIT 1", listOf(excludeId)) { it.toWordEntry() }
    }

    override suspend fun getAnyRandomWord(): WordEntry? = withDb { conn ->
        conn.queryOne("SELECT $WORD_COLS FROM words ORDER BY RANDOM() LIMIT 1") { it.toWordEntry() }
    }

    override suspend fun insertWord(entry: WordEntry): Long = withDb(isWrite = true) { conn ->
        val n = normalize(entry)
        if (n.id > 0L) {
            conn.execUpdate(
                """
                INSERT INTO words (
                    id, word, word_lower, phonetic, part_of_speech, turkish, example_en, example_tr,
                    synonyms, antonyms, level, note, tags, search_norm, learned, lookup_count,
                    created_at, updated_at, srs_interval, srs_ease, srs_reps, due_at,
                    last_reviewed_at, correct_count, wrong_count, enrich_state, suspended, context_sentence
                ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
                """.trimIndent(),
                listOf(n.id) + wordBindArgs(n)
            )
            n.id
        } else {
            insertWordInternal(conn, n)
        }
    }

    override suspend fun upsertRestore(entry: WordEntry): Long = withDb(isWrite = true) { conn ->
        val n = normalize(entry)
        if (n.id <= 0L) return@withDb insertWordInternal(conn, n)
        conn.execUpdate(
            """
            INSERT INTO words (
                id, word, word_lower, phonetic, part_of_speech, turkish, example_en, example_tr,
                synonyms, antonyms, level, note, tags, search_norm, learned, lookup_count,
                created_at, updated_at, srs_interval, srs_ease, srs_reps, due_at,
                last_reviewed_at, correct_count, wrong_count, enrich_state, suspended, context_sentence
            ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            ON CONFLICT(id) DO UPDATE SET
                word = excluded.word, word_lower = excluded.word_lower, phonetic = excluded.phonetic,
                part_of_speech = excluded.part_of_speech, turkish = excluded.turkish,
                example_en = excluded.example_en, example_tr = excluded.example_tr,
                synonyms = excluded.synonyms, antonyms = excluded.antonyms, level = excluded.level,
                note = excluded.note, tags = excluded.tags, search_norm = excluded.search_norm,
                learned = excluded.learned, lookup_count = excluded.lookup_count,
                created_at = excluded.created_at, updated_at = excluded.updated_at,
                srs_interval = excluded.srs_interval, srs_ease = excluded.srs_ease,
                srs_reps = excluded.srs_reps, due_at = excluded.due_at,
                last_reviewed_at = excluded.last_reviewed_at, correct_count = excluded.correct_count,
                wrong_count = excluded.wrong_count, enrich_state = excluded.enrich_state,
                suspended = excluded.suspended, context_sentence = excluded.context_sentence
            """.trimIndent(),
            listOf(n.id) + wordBindArgs(n)
        )
        n.id
    }

    private fun insertWordInternal(conn: SQLiteConnection, n: NormalizedWord): Long {
        conn.execUpdate(
            """
            INSERT INTO words (
                word, word_lower, phonetic, part_of_speech, turkish, example_en, example_tr,
                synonyms, antonyms, level, note, tags, search_norm, learned, lookup_count,
                created_at, updated_at, srs_interval, srs_ease, srs_reps, due_at,
                last_reviewed_at, correct_count, wrong_count, enrich_state, suspended, context_sentence
            ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """.trimIndent(),
            wordBindArgs(n)
        )
        return conn.lastInsertRowId()
    }

    override suspend fun updateWord(entry: WordEntry) {
        withDb(isWrite = true) { conn ->
            val n = normalize(entry)
            conn.execUpdate(
                """
                UPDATE words SET
                    word = ?, word_lower = ?, phonetic = ?, part_of_speech = ?, turkish = ?,
                    example_en = ?, example_tr = ?, synonyms = ?, antonyms = ?, level = ?,
                    note = ?, tags = ?, search_norm = ?, learned = ?, lookup_count = ?,
                    created_at = ?, updated_at = ?, srs_interval = ?, srs_ease = ?, srs_reps = ?,
                    due_at = ?, last_reviewed_at = ?, correct_count = ?, wrong_count = ?,
                    enrich_state = ?, suspended = ?, context_sentence = ?
                WHERE id = ?
                """.trimIndent(),
                wordBindArgs(n) + listOf(n.id)
            )
        }
    }

    override suspend fun deleteWordById(id: Long) {
        withDb(isWrite = true) { conn ->
            conn.execUpdate("DELETE FROM words WHERE id = ?", listOf(id))
        }
    }

    override suspend fun getAllReviewsOnce(): List<ReviewRecord> = withDb { conn ->
        conn.queryList("SELECT id, word_id, reviewed_at, correct, kind, grade, prev_interval, ease, undone FROM reviews ORDER BY reviewed_at ASC") { s ->
            ReviewRecord(
                id = s.getLong(0),
                wordId = s.getLong(1),
                reviewedAt = s.getLong(2),
                correct = s.getLong(3) != 0L,
                kind = s.getText(4),
                grade = s.getText(5),
                prevInterval = s.getLong(6).toInt(),
                ease = s.getDouble(7),
                undone = s.getLong(8) != 0L
            )
        }
    }

    override suspend fun countMatchingReview(wordId: Long, reviewedAt: Long, kind: String): Int = withDb { conn ->
        conn.queryInt(
            "SELECT COUNT(*) FROM reviews WHERE word_id = ? AND reviewed_at = ? AND kind = ?",
            listOf(wordId, reviewedAt, kind)
        )
    }

    override suspend fun insertReview(review: ReviewRecord): Long = withDb(isWrite = true) { conn ->
        conn.execUpdate(
            "INSERT INTO reviews (word_id, reviewed_at, correct, kind, grade, prev_interval, ease, undone) VALUES (?,?,?,?,?,?,?,?)",
            listOf(
                review.wordId,
                review.reviewedAt,
                if (review.correct) 1L else 0L,
                review.kind,
                review.grade,
                review.prevInterval.toLong(),
                review.ease,
                if (review.undone) 1L else 0L
            )
        )
        conn.lastInsertRowId()
    }

    override suspend fun deleteLatestReviewForWord(wordId: Long) {
        withDb(isWrite = true) { conn ->
            conn.execUpdate(
                "DELETE FROM reviews WHERE id = (SELECT id FROM reviews WHERE word_id = ? ORDER BY reviewed_at DESC, id DESC LIMIT 1)",
                listOf(wordId)
            )
        }
    }

    override suspend fun markLatestReviewUndone(wordId: Long) {
        withDb(isWrite = true) { conn ->
            conn.execUpdate(
                "UPDATE reviews SET undone = 1 WHERE id = (SELECT id FROM reviews WHERE word_id = ? AND undone = 0 ORDER BY reviewed_at DESC, id DESC LIMIT 1)",
                listOf(wordId)
            )
        }
    }

    override suspend fun markReviewUndone(wordId: Long, reviewedAt: Long, kind: String) {
        withDb(isWrite = true) { conn ->
            conn.execUpdate(
                "UPDATE reviews SET undone = 1 WHERE word_id = ? AND reviewed_at = ? AND kind = ?",
                listOf(wordId, reviewedAt, kind)
            )
        }
    }

    override suspend fun incrementCorrect(wordId: Long) {
        withDb(isWrite = true) { conn ->
            conn.execUpdate("UPDATE words SET correct_count = correct_count + 1 WHERE id = ?", listOf(wordId))
        }
    }

    override suspend fun incrementWrong(wordId: Long) {
        withDb(isWrite = true) { conn ->
            conn.execUpdate("UPDATE words SET wrong_count = wrong_count + 1 WHERE id = ?", listOf(wordId))
        }
    }

    override suspend fun decrementCorrect(wordId: Long) {
        withDb(isWrite = true) { conn ->
            conn.execUpdate(
                "UPDATE words SET correct_count = CASE WHEN correct_count > 0 THEN correct_count - 1 ELSE 0 END WHERE id = ?",
                listOf(wordId)
            )
        }
    }

    override suspend fun decrementWrong(wordId: Long) {
        withDb(isWrite = true) { conn ->
            conn.execUpdate(
                "UPDATE words SET wrong_count = CASE WHEN wrong_count > 0 THEN wrong_count - 1 ELSE 0 END WHERE id = ?",
                listOf(wordId)
            )
        }
    }

    override suspend fun insertLookupEvent(event: com.snapword.app.data.local.LookupEventRecord): Long = withDb(isWrite = true) { conn ->
        conn.execUpdate(
            "INSERT INTO lookup_events (word_lower, at, source, result) VALUES (?,?,?,?)",
            listOf(event.wordLower, event.at, event.source, event.result)
        )
        conn.lastInsertRowId()
    }

    override suspend fun getLastLookupEventAt(wordLower: String): Long = withDb { conn ->
        conn.queryOne(
            "SELECT COALESCE(MAX(at), 0) FROM lookup_events WHERE word_lower = ? AND result != 'missing'",
            listOf(wordLower)
        ) { it.getLong(0) } ?: 0L
    }

    override suspend fun getLookupEventsSince(since: Long): List<com.snapword.app.data.local.LookupEventRecord> = withDb { conn ->
        conn.queryList(
            "SELECT id, word_lower, at, source, result FROM lookup_events WHERE at >= ? ORDER BY at ASC, id ASC",
            listOf(since)
        ) { stmt ->
            com.snapword.app.data.local.LookupEventRecord(
                id = stmt.getLong(0),
                wordLower = stmt.getText(1),
                at = stmt.getLong(2),
                source = stmt.getText(3),
                result = stmt.getText(4)
            )
        }
    }

    override fun observeLookupEventsSince(since: Long): Flow<List<com.snapword.app.data.local.LookupEventRecord>> = observeQuery { conn ->
        conn.queryList(
            "SELECT id, word_lower, at, source, result FROM lookup_events WHERE at >= ? ORDER BY at ASC, id ASC",
            listOf(since)
        ) { stmt ->
            com.snapword.app.data.local.LookupEventRecord(
                id = stmt.getLong(0),
                wordLower = stmt.getText(1),
                at = stmt.getLong(2),
                source = stmt.getText(3),
                result = stmt.getText(4)
            )
        }
    }

    override fun observeMissingLookupWords(): Flow<List<String>> = observeQuery { conn ->
        conn.queryList(
            "SELECT word_lower FROM lookup_events WHERE result = 'missing' GROUP BY word_lower ORDER BY MAX(at) DESC"
        ) { stmt -> stmt.getText(0) }
    }

    override suspend fun clearMissingLookupWords(wordLower: String) {
        withDb(isWrite = true) { conn ->
            conn.execUpdate(
                "DELETE FROM lookup_events WHERE word_lower = ? AND result = 'missing'",
                listOf(wordLower)
            )
        }
    }

    override suspend fun recordDeletedWord(wordLower: String, deletedAt: Long) {
        withDb(isWrite = true) { conn ->
            conn.execUpdate(
                "INSERT OR REPLACE INTO deleted_words (word_lower, deleted_at) VALUES (?, ?)",
                listOf(wordLower, deletedAt)
            )
        }
    }

    override suspend fun removeDeletedWord(wordLower: String) {
        withDb(isWrite = true) { conn ->
            conn.execUpdate("DELETE FROM deleted_words WHERE word_lower = ?", listOf(wordLower))
        }
    }

    override suspend fun getDeletedWordsOnce(): List<com.snapword.app.data.local.DeletedWordRecord> = withDb { conn ->
        conn.queryList("SELECT word_lower, deleted_at FROM deleted_words ORDER BY deleted_at DESC") { stmt ->
            com.snapword.app.data.local.DeletedWordRecord(
                wordLower = stmt.getText(0),
                deletedAt = stmt.getLong(1)
            )
        }
    }

    // --- PackStore ---

    override fun observePacks(): Flow<List<Pack>> = observeQuery { conn ->
        conn.queryList("SELECT $PACK_COLS FROM packs ORDER BY created_at DESC, id DESC") { it.toPack() }
    }

    override fun observePackWords(packId: Long): Flow<List<PackWord>> = observeQuery { conn ->
        conn.queryList(
            "SELECT $PACK_WORD_COLS FROM pack_words WHERE pack_id = ? ORDER BY position ASC, id ASC",
            listOf(packId)
        ) { it.toPackWord() }
    }

    override fun observeAllPackWords(): Flow<List<PackWord>> = observeQuery { conn ->
        conn.queryList("SELECT $PACK_WORD_COLS FROM pack_words ORDER BY pack_id ASC, position ASC, id ASC") { it.toPackWord() }
    }

    override fun observePackReviewDays(): Flow<List<String>> = observeQuery { conn ->
        conn.queryList(
            "SELECT DISTINCT date(reviewed_at / 1000, 'unixepoch', 'localtime') AS d FROM pack_reviews ORDER BY d DESC"
        ) { it.getText(0) }.filter { it.isNotEmpty() }
    }

    override fun observePackDailyStats(): Flow<List<DailyReviewStat>> = observeQuery { conn ->
        conn.queryList(
            """
            SELECT date(reviewed_at / 1000, 'unixepoch', 'localtime') AS day, COUNT(*) AS total,
                   COALESCE(SUM(CASE WHEN correct THEN 1 ELSE 0 END), 0) AS correct
            FROM pack_reviews GROUP BY day
            """.trimIndent()
        ) { DailyReviewStat(it.getText(0), it.getLong(1).toInt(), it.getLong(2).toInt()) }
    }

    override suspend fun getSyncMarksOnce(): List<PackSyncMark> = withDb { conn ->
        conn.queryList("SELECT item_key, updated_at, deleted_at FROM pack_sync_marks") {
            PackSyncMark(it.getText(0), it.getLong(1), it.getLong(2))
        }
    }

    override suspend fun putSyncMarks(marks: List<PackSyncMark>) {
        if (marks.isEmpty()) return
        withDb(isWrite = true) { conn ->
            for (m in marks) {
                conn.execUpdate(
                    "INSERT OR REPLACE INTO pack_sync_marks (item_key, updated_at, deleted_at) VALUES (?, ?, ?)",
                    listOf(m.key, m.updatedAt, m.deletedAt)
                )
            }
        }
    }

    override suspend fun deletePackReviewsForWord(packWordId: Long) {
        withDb(isWrite = true) { conn ->
            conn.execUpdate("DELETE FROM pack_reviews WHERE pack_word_id = ?", listOf(packWordId))
        }
    }

    override suspend fun updatePackDailyNew(packId: Long, dailyNew: Int) {
        withDb(isWrite = true) { conn ->
            conn.execUpdate("UPDATE packs SET daily_new = ? WHERE id = ?", listOf(dailyNew, packId))
        }
    }

    override suspend fun getPacksOnce(): List<Pack> = withDb { conn ->
        conn.queryList("SELECT $PACK_COLS FROM packs ORDER BY created_at DESC, id DESC") { it.toPack() }
    }

    override suspend fun getPackById(id: Long): Pack? = withDb { conn ->
        conn.queryOne("SELECT $PACK_COLS FROM packs WHERE id = ? LIMIT 1", listOf(id)) { it.toPack() }
    }

    override suspend fun findPackByName(name: String): Pack? = withDb { conn ->
        conn.queryOne("SELECT $PACK_COLS FROM packs WHERE name = ? LIMIT 1", listOf(name)) { it.toPack() }
    }

    override suspend fun insertPack(pack: Pack): Long = withDb(isWrite = true) { conn ->
        conn.execUpdate(
            "INSERT INTO packs (name, src_lang, dst_lang, created_at, exam_day, exam_start_day, class_id, uid, daily_new) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
            listOf(pack.name.trim(), pack.srcLang.ifBlank { "en" }, pack.dstLang.ifBlank { "tr" }, pack.createdAt, pack.examDay, pack.examStartDay, pack.classId, pack.uid, pack.dailyNew)
        )
        conn.lastInsertRowId()
    }

    override suspend fun updatePackName(packId: Long, name: String) {
        withDb(isWrite = true) { conn ->
            conn.execUpdate("UPDATE packs SET name = ? WHERE id = ?", listOf(name.trim(), packId))
        }
    }

    override suspend fun deletePackCascade(packId: Long) {
        run {
            withDb(isWrite = true) { conn ->
                val classId = conn.queryOne("SELECT class_id FROM packs WHERE id = ? LIMIT 1", listOf(packId)) {
                    it.getText(0)
                }.orEmpty()
                if (classId.isNotBlank()) {
                    conn.execUpdate("DELETE FROM class_results WHERE class_id = ?", listOf(classId))
                }
                conn.execUpdate(
                    "DELETE FROM pack_reviews WHERE pack_word_id IN (SELECT id FROM pack_words WHERE pack_id = ?)",
                    listOf(packId)
                )
                conn.execUpdate("DELETE FROM pack_words WHERE pack_id = ?", listOf(packId))
                conn.execUpdate("DELETE FROM packs WHERE id = ?", listOf(packId))
            }
        }
    }

    override suspend fun getPackWordsOnce(packId: Long): List<PackWord> = withDb { conn ->
        conn.queryList(
            "SELECT $PACK_WORD_COLS FROM pack_words WHERE pack_id = ? ORDER BY position ASC, id ASC",
            listOf(packId)
        ) { it.toPackWord() }
    }

    override suspend fun getPackWordById(id: Long): PackWord? = withDb { conn ->
        conn.queryOne("SELECT $PACK_WORD_COLS FROM pack_words WHERE id = ? LIMIT 1", listOf(id)) { it.toPackWord() }
    }

    override suspend fun findPackWordByKey(packId: Long, wordKey: String): PackWord? = withDb { conn ->
        conn.queryOne(
            "SELECT $PACK_WORD_COLS FROM pack_words WHERE pack_id = ? AND word_key = ? LIMIT 1",
            listOf(packId, wordKey)
        ) { it.toPackWord() }
    }

    override suspend fun insertPackWord(word: PackWord): Long = withDb(isWrite = true) { conn ->
        conn.execUpdate(
            """
            INSERT OR IGNORE INTO pack_words (
                pack_id, position, word, word_key, meaning, phonetic, part_of_speech,
                example_source, example_target, srs_interval, srs_ease, srs_reps,
                due_at, last_reviewed_at, learned, correct_count, wrong_count
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent(),
            packWordBindArgs(word)
        )
        val changed = conn.queryInt("SELECT changes()")
        if (changed > 0) conn.lastInsertRowId() else 0L
    }

    override suspend fun insertPackWords(words: List<PackWord>) {
        if (words.isEmpty()) return
        withDb(isWrite = true) { conn ->
            val stmt = conn.prepare(
                """
                INSERT OR IGNORE INTO pack_words (
                    pack_id, position, word, word_key, meaning, phonetic, part_of_speech,
                    example_source, example_target, srs_interval, srs_ease, srs_reps,
                    due_at, last_reviewed_at, learned, correct_count, wrong_count
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """.trimIndent()
            )
            try {
                for (w in words) {
                    stmt.reset()
                    stmt.clearBindings()
                    bindArgs(stmt, packWordBindArgs(w))
                    stmt.step()
                }
            } finally {
                stmt.close()
            }
        }
    }

    override suspend fun updatePackWord(word: PackWord) {
        withDb(isWrite = true) { conn ->
            conn.execUpdate(
                """
                UPDATE pack_words
                SET position = ?, word = ?, word_key = ?, meaning = ?, phonetic = ?, part_of_speech = ?,
                    example_source = ?, example_target = ?, srs_interval = ?, srs_ease = ?, srs_reps = ?,
                    due_at = ?, last_reviewed_at = ?, learned = ?, correct_count = ?, wrong_count = ?
                WHERE id = ?
                """.trimIndent(),
                packWordBindArgs(word).drop(1) + listOf(word.id)
            )
        }
    }

    override suspend fun deletePackWordById(id: Long) {
        withDb(isWrite = true) { conn ->
            conn.execUpdate("DELETE FROM pack_reviews WHERE pack_word_id = ?", listOf(id))
            conn.execUpdate("DELETE FROM pack_words WHERE id = ?", listOf(id))
        }
    }

    override suspend fun resetPackProgress(packId: Long, now: Long) {
        run {
            withDb(isWrite = true) { conn ->
                conn.execUpdate(
                    "DELETE FROM pack_reviews WHERE pack_word_id IN (SELECT id FROM pack_words WHERE pack_id = ?)",
                    listOf(packId)
                )
                conn.execUpdate(
                    """
                    UPDATE pack_words
                    SET srs_interval = 0, srs_ease = 2.5, srs_reps = 0, due_at = 0,
                        last_reviewed_at = 0, learned = 0, correct_count = 0, wrong_count = 0
                    WHERE pack_id = ?
                    """.trimIndent(),
                    listOf(packId)
                )
            }
        }
    }

    override suspend fun insertPackReview(review: PackReview): Long = withDb(isWrite = true) { conn ->
        conn.execUpdate(
            "INSERT INTO pack_reviews (pack_word_id, reviewed_at, correct) VALUES (?, ?, ?)",
            listOf(review.packWordId, review.reviewedAt, if (review.correct) 1L else 0L)
        )
        conn.lastInsertRowId()
    }

    override suspend fun getAllPackReviewsOnce(): List<PackReview> = withDb { conn ->
        conn.queryList("SELECT id, pack_word_id, reviewed_at, correct FROM pack_reviews ORDER BY reviewed_at DESC") { it.toPackReview() }
    }

    override suspend fun getPackReviewsForPackOnce(packId: Long): List<PackReview> = withDb { conn ->
        conn.queryList(
            """
            SELECT pr.id, pr.pack_word_id, pr.reviewed_at, pr.correct
            FROM pack_reviews pr
            JOIN pack_words pw ON pw.id = pr.pack_word_id
            WHERE pw.pack_id = ?
            ORDER BY pr.reviewed_at ASC
            """.trimIndent(),
            listOf(packId)
        ) { it.toPackReview() }
    }

    override suspend fun countMatchingPackReview(packWordId: Long, reviewedAt: Long): Int = withDb { conn ->
        conn.queryInt(
            "SELECT COUNT(*) FROM pack_reviews WHERE pack_word_id = ? AND reviewed_at = ?",
            listOf(packWordId, reviewedAt)
        )
    }

    override suspend fun updatePackExam(packId: Long, examDay: Long, examStartDay: Long) {
        withDb(isWrite = true) { conn ->
            conn.execUpdate(
                "UPDATE packs SET exam_day = ?, exam_start_day = ? WHERE id = ?",
                listOf(examDay, examStartDay, packId)
            )
        }
    }

    override suspend fun countPackWordsIntroducedSince(packId: Long, sinceMillis: Long): Int = withDb { conn ->
        conn.queryInt(
            """
            SELECT COUNT(*) FROM (
                SELECT pr.pack_word_id
                FROM pack_reviews pr
                JOIN pack_words pw ON pw.id = pr.pack_word_id
                WHERE pw.pack_id = ?
                GROUP BY pr.pack_word_id
                HAVING MIN(pr.reviewed_at) >= ?
            )
            """.trimIndent(),
            listOf(packId, sinceMillis)
        )
    }

    override fun observeClassResults(classId: String): Flow<List<ClassResultRecord>> = observeQuery { conn ->
        conn.queryList(
            "SELECT class_id, number, payload, scanned_at FROM class_results WHERE class_id = ? ORDER BY scanned_at DESC",
            listOf(classId)
        ) {
            ClassResultRecord(
                classId = it.getText(0),
                number = it.getText(1),
                payload = it.getText(2),
                scannedAt = it.getLong(3)
            )
        }
    }

    override suspend fun getClassResultsOnce(classId: String): List<ClassResultRecord> = withDb { conn ->
        conn.queryList(
            "SELECT class_id, number, payload, scanned_at FROM class_results WHERE class_id = ? ORDER BY scanned_at DESC",
            listOf(classId)
        ) {
            ClassResultRecord(
                classId = it.getText(0),
                number = it.getText(1),
                payload = it.getText(2),
                scannedAt = it.getLong(3)
            )
        }
    }

    override suspend fun upsertClassResult(record: ClassResultRecord) {
        withDb(isWrite = true) { conn ->
            conn.execUpdate(
                "INSERT OR REPLACE INTO class_results (class_id, number, payload, scanned_at) VALUES (?, ?, ?, ?)",
                listOf(record.classId, record.number, record.payload, record.scannedAt)
            )
        }
    }

    override suspend fun deleteClassResults(classId: String) {
        withDb(isWrite = true) { conn ->
            conn.execUpdate("DELETE FROM class_results WHERE class_id = ?", listOf(classId))
        }
    }

    override suspend fun updatePackClassId(packId: Long, classId: String) {
        withDb(isWrite = true) { conn ->
            conn.execUpdate("UPDATE packs SET class_id = ? WHERE id = ?", listOf(classId, packId))
        }
    }

    // --- Helpers ---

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

    private fun normalize(entry: WordEntry) = NormalizedWord(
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

    private fun wordBindArgs(n: NormalizedWord): List<Any> = listOf(
        n.word, n.wordLower, n.phonetic, n.partOfSpeech, n.turkish,
        n.exampleEn, n.exampleTr, n.synonyms, n.antonyms, n.level,
        n.note, n.tags, n.searchNorm, if (n.learned) 1L else 0L, n.lookupCount.toLong(),
        n.createdAt, n.updatedAt, n.srsInterval.toLong(), n.srsEase, n.srsReps.toLong(),
        n.dueAt, n.lastReviewedAt, n.correctCount.toLong(), n.wrongCount.toLong(),
        n.enrichState, if (n.suspended) 1L else 0L, n.contextSentence
    )

    private fun packWordBindArgs(w: PackWord): List<Any> = listOf(
        w.packId, w.position.toLong(), w.word.trim(), w.wordKey, w.meaning.trim(),
        w.phonetic.trim(), w.partOfSpeech.trim(), w.exampleSource.trim(), w.exampleTarget.trim(),
        w.srsInterval.toLong(), w.srsEase, w.srsReps.toLong(), w.dueAt, w.lastReviewedAt,
        if (w.learned) 1L else 0L, w.correctCount.toLong(), w.wrongCount.toLong()
    )

    private fun SQLiteStatement.toWordEntry(): WordEntry = WordEntry(
        id = getLong(0),
        word = getText(1),
        phonetic = getText(2),
        partOfSpeech = getText(3),
        turkish = getText(4),
        exampleEn = getText(5),
        exampleTr = getText(6),
        synonyms = getText(7),
        antonyms = getText(8),
        level = getText(9),
        note = getText(10),
        tags = getText(11),
        learned = getLong(12) != 0L,
        lookupCount = getLong(13).toInt(),
        createdAt = getLong(14),
        updatedAt = getLong(15),
        srsInterval = getLong(16).toInt(),
        srsEase = getDouble(17),
        srsReps = getLong(18).toInt(),
        dueAt = getLong(19),
        lastReviewedAt = getLong(20),
        correctCount = getLong(21).toInt(),
        wrongCount = getLong(22).toInt(),
        contextSentence = getText(23),
        suspended = getLong(24) != 0L,
        enrichState = getText(25).ifBlank { WordEntry.ENRICH_DONE }
    )

    private fun SQLiteStatement.toPack(): Pack = Pack(
        id = getLong(0),
        name = getText(1),
        srcLang = getText(2),
        dstLang = getText(3),
        createdAt = getLong(4),
        examDay = getLong(5),
        examStartDay = getLong(6),
        classId = getText(7),
        uid = getText(8),
        dailyNew = getLong(9).toInt()
    )

    private fun SQLiteStatement.toPackWord(): PackWord = PackWord(
        id = getLong(0),
        packId = getLong(1),
        position = getLong(2).toInt(),
        word = getText(3),
        wordKey = getText(4),
        meaning = getText(5),
        phonetic = getText(6),
        partOfSpeech = getText(7),
        exampleSource = getText(8),
        exampleTarget = getText(9),
        srsInterval = getLong(10).toInt(),
        srsEase = getDouble(11),
        srsReps = getLong(12).toInt(),
        dueAt = getLong(13),
        lastReviewedAt = getLong(14),
        learned = getLong(15) != 0L,
        correctCount = getLong(16).toInt(),
        wrongCount = getLong(17).toInt()
    )

    private fun SQLiteStatement.toPackReview(): PackReview = PackReview(
        id = getLong(0),
        packWordId = getLong(1),
        reviewedAt = getLong(2),
        correct = getLong(3) != 0L
    )

    private fun bindArgs(stmt: SQLiteStatement, args: List<Any>) {
        args.forEachIndexed { idx, arg ->
            val p = idx + 1
            when (arg) {
                is Long -> stmt.bindLong(p, arg)
                is Int -> stmt.bindLong(p, arg.toLong())
                is Double -> stmt.bindDouble(p, arg)
                is String -> stmt.bindText(p, arg)
                else -> stmt.bindText(p, arg.toString())
            }
        }
    }

    private fun SQLiteConnection.execSQL(sql: String) {
        val stmt = prepare(sql)
        try {
            stmt.step()
        } finally {
            stmt.close()
        }
    }

    private fun SQLiteConnection.execUpdate(sql: String, args: List<Any> = emptyList()) {
        val stmt = prepare(sql)
        try {
            bindArgs(stmt, args)
            stmt.step()
        } finally {
            stmt.close()
        }
    }

    private fun <T> SQLiteConnection.queryList(
        sql: String,
        args: List<Any> = emptyList(),
        mapper: (SQLiteStatement) -> T
    ): List<T> {
        val stmt = prepare(sql)
        return try {
            bindArgs(stmt, args)
            buildList {
                while (stmt.step()) {
                    add(mapper(stmt))
                }
            }
        } finally {
            stmt.close()
        }
    }

    private fun <T> SQLiteConnection.queryOne(
        sql: String,
        args: List<Any> = emptyList(),
        mapper: (SQLiteStatement) -> T
    ): T? = queryList(sql, args, mapper).firstOrNull()

    private fun SQLiteConnection.queryInt(sql: String, args: List<Any> = emptyList()): Int {
        val stmt = prepare(sql)
        return try {
            bindArgs(stmt, args)
            if (stmt.step()) stmt.getLong(0).toInt() else 0
        } finally {
            stmt.close()
        }
    }

    private fun SQLiteConnection.lastInsertRowId(): Long {
        val stmt = prepare("SELECT last_insert_rowid()")
        return try {
            if (stmt.step()) stmt.getLong(0) else 0L
        } finally {
            stmt.close()
        }
    }

    companion object {
        private const val SCHEMA_VERSION = 6

        private const val PACK_COLS =
            "id, name, src_lang, dst_lang, created_at, exam_day, exam_start_day, class_id, uid, daily_new"

        private const val WORD_COLS =
            "id, word, phonetic, part_of_speech, turkish, example_en, example_tr, " +
                "synonyms, antonyms, level, note, tags, learned, lookup_count, created_at, " +
                "updated_at, srs_interval, srs_ease, srs_reps, due_at, last_reviewed_at, " +
                "correct_count, wrong_count, context_sentence, suspended, enrich_state"

        private const val WORD_COLS_PREFIXED =
            "words.id, words.word, words.phonetic, words.part_of_speech, words.turkish, words.example_en, words.example_tr, " +
                "words.synonyms, words.antonyms, words.level, words.note, words.tags, words.learned, words.lookup_count, words.created_at, " +
                "words.updated_at, words.srs_interval, words.srs_ease, words.srs_reps, words.due_at, words.last_reviewed_at, " +
                "words.correct_count, words.wrong_count, words.context_sentence, words.suspended, words.enrich_state"

        private const val PACK_WORD_COLS =
            "id, pack_id, position, word, word_key, meaning, phonetic, part_of_speech, " +
                "example_source, example_target, srs_interval, srs_ease, srs_reps, due_at, " +
                "last_reviewed_at, learned, correct_count, wrong_count"

        private val CORE_SCHEMA_STATEMENTS = listOf(
            "CREATE TABLE IF NOT EXISTS `words` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `word` TEXT NOT NULL, `word_lower` TEXT NOT NULL, `phonetic` TEXT NOT NULL, `part_of_speech` TEXT NOT NULL, `turkish` TEXT NOT NULL, `example_en` TEXT NOT NULL, `example_tr` TEXT NOT NULL, `synonyms` TEXT NOT NULL, `antonyms` TEXT NOT NULL, `level` TEXT NOT NULL, `note` TEXT NOT NULL, `tags` TEXT NOT NULL, `search_norm` TEXT NOT NULL, `learned` INTEGER NOT NULL, `lookup_count` INTEGER NOT NULL, `created_at` INTEGER NOT NULL, `updated_at` INTEGER NOT NULL, `srs_interval` INTEGER NOT NULL, `srs_ease` REAL NOT NULL, `srs_reps` INTEGER NOT NULL, `due_at` INTEGER NOT NULL, `last_reviewed_at` INTEGER NOT NULL, `correct_count` INTEGER NOT NULL, `wrong_count` INTEGER NOT NULL, `enrich_state` TEXT NOT NULL DEFAULT 'DONE', `suspended` INTEGER NOT NULL DEFAULT 0, `context_sentence` TEXT NOT NULL DEFAULT '', `content_at` INTEGER NOT NULL DEFAULT 0, `personal_at` INTEGER NOT NULL DEFAULT 0, `srs_at` INTEGER NOT NULL DEFAULT 0)",
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_words_word_lower` ON `words` (`word_lower`)",
            "CREATE INDEX IF NOT EXISTS `index_words_due_at` ON `words` (`due_at`)",
            "CREATE INDEX IF NOT EXISTS `index_words_search_norm` ON `words` (`search_norm`)",
            "CREATE INDEX IF NOT EXISTS `index_words_suspended_due_at` ON `words` (`suspended`, `due_at`)",
            "CREATE TABLE IF NOT EXISTS `reviews` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `word_id` INTEGER NOT NULL, `reviewed_at` INTEGER NOT NULL, `correct` INTEGER NOT NULL, `kind` TEXT NOT NULL, `grade` TEXT NOT NULL DEFAULT '', `prev_interval` INTEGER NOT NULL DEFAULT 0, `ease` REAL NOT NULL DEFAULT 2.5, `undone` INTEGER NOT NULL DEFAULT 0)",
            "CREATE INDEX IF NOT EXISTS `index_reviews_word_id` ON `reviews` (`word_id`)",
            "CREATE INDEX IF NOT EXISTS `index_reviews_reviewed_at` ON `reviews` (`reviewed_at`)",
            "CREATE INDEX IF NOT EXISTS `index_reviews_word_id_reviewed_at` ON `reviews` (`word_id`, `reviewed_at`)",
            "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)",
            "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '7307fe719a476eaca5e5ff464fa6ed85')"
        )

        private val FTS_SCHEMA_STATEMENTS = listOf(
            "CREATE VIRTUAL TABLE IF NOT EXISTS `words_fts` USING FTS4(`search_norm` TEXT NOT NULL, content=`words`)",
            "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_words_fts_BEFORE_UPDATE BEFORE UPDATE ON `words` BEGIN DELETE FROM `words_fts` WHERE `docid`=OLD.`rowid`; END",
            "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_words_fts_BEFORE_DELETE BEFORE DELETE ON `words` BEGIN DELETE FROM `words_fts` WHERE `docid`=OLD.`rowid`; END",
            "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_words_fts_AFTER_UPDATE AFTER UPDATE ON `words` BEGIN INSERT INTO `words_fts`(`docid`, `search_norm`) VALUES (NEW.`rowid`, NEW.`search_norm`); END",
            "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_words_fts_AFTER_INSERT AFTER INSERT ON `words` BEGIN INSERT INTO `words_fts`(`docid`, `search_norm`) VALUES (NEW.`rowid`, NEW.`search_norm`); END"
        )

        private val PACK_SCHEMA_STATEMENTS = listOf(
            """
            CREATE TABLE IF NOT EXISTS packs (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL,
                src_lang TEXT NOT NULL, dst_lang TEXT NOT NULL, created_at INTEGER NOT NULL,
                exam_day INTEGER NOT NULL DEFAULT 0, exam_start_day INTEGER NOT NULL DEFAULT 0,
                class_id TEXT NOT NULL DEFAULT '', uid TEXT NOT NULL DEFAULT '')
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

        private val V5_TABLES_STATEMENTS = listOf(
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
            "UPDATE packs SET uid = lower(hex(randomblob(8))) WHERE uid = ''"
        ) + V5_TABLES_STATEMENTS
    }
}
