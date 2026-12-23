package com.kelimekarti.app

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

enum class FilterMode {
    ALL,
    LEARNING,
    LEARNED,
    DUE
}

enum class SortMode(val label: String) {
    RECENT("En yeni"),
    ALPHABETIC("Alfabetik (A-Z)"),
    MOST_LOOKED("En çok bakılan"),
    DUE_SOON("Tekrar zamanı yakın"),
    HARDEST("En çok zorlanılan")
}

data class UpsertResult(
    val id: Long,
    val lookupCount: Int,
    val wasExisting: Boolean,
    /** Güncellemeden önceki satır; "Geri Al" ile tamamen eski hâline döndürmek için. */
    val previous: WordEntry? = null
)

data class Stats(
    val total: Int,
    val learned: Int,
    val due: Int
)

class VocabDbHelper private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_WORDS (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_WORD TEXT NOT NULL,
                $COL_WORD_LOWER TEXT NOT NULL UNIQUE,
                $COL_PHONETIC TEXT NOT NULL DEFAULT '',
                $COL_POS TEXT NOT NULL DEFAULT '',
                $COL_TURKISH TEXT NOT NULL,
                $COL_EXAMPLE_EN TEXT NOT NULL DEFAULT '',
                $COL_EXAMPLE_TR TEXT NOT NULL DEFAULT '',
                $COL_LEARNED INTEGER NOT NULL DEFAULT 0,
                $COL_LOOKUP_COUNT INTEGER NOT NULL DEFAULT 1,
                $COL_CREATED_AT INTEGER NOT NULL,
                $COL_UPDATED_AT INTEGER NOT NULL
            )
            """.trimIndent()
        )
        addV2Columns(db)
        addV3Columns(db)
        createReviewTable(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            addV2Columns(db)
            createReviewTable(db)
            // Eski kelimeler hemen tekrar listesine girsin; öğrenilmişler uzun aralıkla başlasın
            val now = System.currentTimeMillis()
            db.execSQL("UPDATE $TABLE_WORDS SET $COL_DUE_AT = $now WHERE $COL_LEARNED = 0")
            db.execSQL(
                "UPDATE $TABLE_WORDS SET $COL_SRS_INTERVAL = ${Srs.LEARNED_THRESHOLD_DAYS}, " +
                    "$COL_SRS_REPS = 3, $COL_DUE_AT = ${now + Srs.LEARNED_THRESHOLD_DAYS * DAY_MS} " +
                    "WHERE $COL_LEARNED = 1"
            )
        }
        if (oldVersion < 3) {
            addV3Columns(db)
        }
    }

    private fun addV2Columns(db: SQLiteDatabase) {
        val now = System.currentTimeMillis()
        val columns = listOf(
            "$COL_SYNONYMS TEXT NOT NULL DEFAULT ''",
            "$COL_ANTONYMS TEXT NOT NULL DEFAULT ''",
            "$COL_LEVEL TEXT NOT NULL DEFAULT ''",
            "$COL_NOTE TEXT NOT NULL DEFAULT ''",
            "$COL_SRS_INTERVAL INTEGER NOT NULL DEFAULT 0",
            "$COL_SRS_EASE REAL NOT NULL DEFAULT ${Srs.DEFAULT_EASE}",
            "$COL_SRS_REPS INTEGER NOT NULL DEFAULT 0",
            "$COL_DUE_AT INTEGER NOT NULL DEFAULT $now",
            "$COL_LAST_REVIEWED INTEGER NOT NULL DEFAULT 0",
            "$COL_CORRECT INTEGER NOT NULL DEFAULT 0",
            "$COL_WRONG INTEGER NOT NULL DEFAULT 0"
        )
        columns.forEach { db.execSQL("ALTER TABLE $TABLE_WORDS ADD COLUMN $it") }
    }

    private fun addV3Columns(db: SQLiteDatabase) {
        db.execSQL("ALTER TABLE $TABLE_WORDS ADD COLUMN $COL_TAGS TEXT NOT NULL DEFAULT ''")
    }

    private fun createReviewTable(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_REVIEWS (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_R_WORD_ID INTEGER NOT NULL,
                $COL_R_AT INTEGER NOT NULL,
                $COL_R_CORRECT INTEGER NOT NULL,
                $COL_R_KIND TEXT NOT NULL DEFAULT 'review'
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_reviews_at ON $TABLE_REVIEWS($COL_R_AT)")
    }

    // ---------------------------------------------------------------- okuma

    fun findByWord(word: String): WordEntry? {
        val lower = normalizeKey(word)
        if (lower.isEmpty()) return null
        readableDatabase.query(
            TABLE_WORDS, null, "$COL_WORD_LOWER = ?", arrayOf(lower), null, null, null
        ).use { c -> return if (c.moveToFirst()) c.toEntry() else null }
    }

    fun getById(id: Long): WordEntry? {
        readableDatabase.query(
            TABLE_WORDS, null, "$COL_ID = ?", arrayOf(id.toString()), null, null, null
        ).use { c -> return if (c.moveToFirst()) c.toEntry() else null }
    }

    fun getAllWords(): List<WordEntry> {
        val result = mutableListOf<WordEntry>()
        readableDatabase.query(TABLE_WORDS, null, null, null, null, null, "$COL_UPDATED_AT DESC")
            .use { c -> while (c.moveToNext()) result.add(c.toEntry()) }
        return result
    }

    /** Türkçe karakterleri de doğru eşleştiren (İ/ı/Ş...) bellek içi filtreleme + etiket + sıralama. */
    fun getWords(
        filter: FilterMode = FilterMode.ALL,
        query: String = "",
        sort: SortMode = SortMode.RECENT,
        tag: String = ""
    ): List<WordEntry> {
        val now = System.currentTimeMillis()
        val q = foldForSearch(query.trim())
        val tagFilter = tag.trim()
        val filtered = getAllWords().filter { e ->
            val passFilter = when (filter) {
                FilterMode.ALL -> true
                FilterMode.LEARNING -> !e.learned
                FilterMode.LEARNED -> e.learned
                FilterMode.DUE -> !e.learned && e.dueAt <= now
            }
            val passTag = tagFilter.isEmpty() || e.tagList().any { it.equals(tagFilter, ignoreCase = true) }
            passFilter && passTag && (q.isEmpty() || listOf(
                e.word, e.turkish, e.exampleEn, e.exampleTr, e.synonyms, e.note, e.tags
            ).any { foldForSearch(it).contains(q) })
        }
        val trCollator = java.text.Collator.getInstance(Locale("tr", "TR"))
        return when (sort) {
            SortMode.RECENT -> filtered.sortedByDescending { it.updatedAt }
            SortMode.ALPHABETIC -> filtered.sortedWith { a, b -> trCollator.compare(a.word, b.word) }
            SortMode.MOST_LOOKED -> filtered.sortedWith(
                compareByDescending<WordEntry> { it.lookupCount }.thenByDescending { it.updatedAt }
            )
            SortMode.DUE_SOON -> filtered.sortedWith(
                compareBy<WordEntry> { it.learned }.thenBy { it.dueAt }
            )
            SortMode.HARDEST -> filtered.sortedWith(
                compareByDescending<WordEntry> { it.wrongCount - it.correctCount / 2 }
                    .thenBy { it.srsEase }
            )
        }
    }

    fun getDueWords(now: Long = System.currentTimeMillis(), tag: String = ""): List<WordEntry> {
        val result = mutableListOf<WordEntry>()
        readableDatabase.query(
            TABLE_WORDS, null,
            "$COL_LEARNED = 0 AND $COL_DUE_AT <= ?", arrayOf(now.toString()),
            null, null, "$COL_DUE_AT ASC"
        ).use { c -> while (c.moveToNext()) result.add(c.toEntry()) }
        val tagFilter = tag.trim()
        return if (tagFilter.isEmpty()) result
        else result.filter { e -> e.tagList().any { it.equals(tagFilter, ignoreCase = true) } }
    }

    fun getAllTags(): List<String> {
        val trCollator = java.text.Collator.getInstance(Locale("tr", "TR"))
        return getAllWords()
            .flatMap { it.tagList() }
            .distinctBy { it.lowercase(Locale("tr", "TR")) }
            .sortedWith { a, b -> trCollator.compare(a, b) }
    }

    fun getStats(): Stats {
        val now = System.currentTimeMillis()
        readableDatabase.rawQuery(
            "SELECT COUNT(*), COALESCE(SUM($COL_LEARNED), 0), " +
                "COALESCE(SUM(CASE WHEN $COL_LEARNED = 0 AND $COL_DUE_AT <= ? THEN 1 ELSE 0 END), 0) " +
                "FROM $TABLE_WORDS",
            arrayOf(now.toString())
        ).use { c ->
            if (c.moveToFirst()) return Stats(c.getInt(0), c.getInt(1), c.getInt(2))
        }
        return Stats(0, 0, 0)
    }

    fun getRandomWord(excludeId: Long = -1L): WordEntry? {
        readableDatabase.rawQuery(
            "SELECT * FROM $TABLE_WORDS WHERE $COL_ID != ? ORDER BY $COL_LEARNED ASC, RANDOM() LIMIT 1",
            arrayOf(excludeId.toString())
        ).use { c -> if (c.moveToFirst()) return c.toEntry() }
        readableDatabase.rawQuery(
            "SELECT * FROM $TABLE_WORDS ORDER BY $COL_LEARNED ASC, RANDOM() LIMIT 1",
            null
        ).use { c -> return if (c.moveToFirst()) c.toEntry() else null }
    }

    data class ImportStats(val added: Int, val updated: Int, val skipped: Int)

    fun importWords(entries: List<WordEntry>, overwriteExisting: Boolean): ImportStats {
        var added = 0
        var updated = 0
        var skipped = 0
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (raw in entries) {
                val cleanWord = raw.word.trim()
                if (cleanWord.isEmpty() || raw.turkish.isBlank()) {
                    skipped++
                    continue
                }
                val existing = findByWord(cleanWord)
                if (existing == null) {
                    db.insertOrThrow(
                        TABLE_WORDS,
                        null,
                        raw.copy(id = 0L, word = cleanWord).toValues(includeId = false)
                    )
                    added++
                } else if (overwriteExisting) {
                    writeFull(db, raw.copy(id = existing.id, word = cleanWord))
                    updated++
                } else {
                    skipped++
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return ImportStats(added = added, updated = updated, skipped = skipped)
    }

    // ---------------------------------------------------------------- yazma

    /**
     * Yeni çeviriyi kaydeder. Kelime zaten varsa mevcut anlamı/örneği korur (boş alanları doldurur),
     * sayaç artırır ve öğrenilmişse tekrar listesine geri alır.
     */
    fun upsertWord(entry: WordEntry, overwriteContent: Boolean = false): UpsertResult {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val existing = findByWord(entry.word)
            val result = if (existing != null) {
                val mergedTags = (existing.tagList() + entry.tagList())
                    .distinctBy { it.lowercase(Locale("tr", "TR")) }
                    .joinToString(", ")
                val merged = if (overwriteContent) {
                    existing.copy(
                        word = entry.word.trim(),
                        phonetic = entry.phonetic, partOfSpeech = entry.partOfSpeech,
                        turkish = entry.turkish, exampleEn = entry.exampleEn, exampleTr = entry.exampleTr,
                        synonyms = entry.synonyms, antonyms = entry.antonyms, level = entry.level,
                        tags = mergedTags
                    )
                } else {
                    existing.copy(
                        phonetic = existing.phonetic.ifBlank { entry.phonetic },
                        partOfSpeech = existing.partOfSpeech.ifBlank { entry.partOfSpeech },
                        turkish = existing.turkish.ifBlank { entry.turkish },
                        exampleEn = existing.exampleEn.ifBlank { entry.exampleEn },
                        exampleTr = existing.exampleTr.ifBlank { entry.exampleTr },
                        synonyms = existing.synonyms.ifBlank { entry.synonyms },
                        antonyms = existing.antonyms.ifBlank { entry.antonyms },
                        level = existing.level.ifBlank { entry.level },
                        tags = mergedTags
                    )
                }
                val updated = registerLookupOn(merged)
                writeFull(db, updated)
                UpsertResult(existing.id, updated.lookupCount, true, existing)
            } else {
                val now = System.currentTimeMillis()
                val fresh = entry.copy(
                    id = 0, word = entry.word.trim(), learned = false, lookupCount = 1,
                    createdAt = now, updatedAt = now, dueAt = now,
                    srsInterval = 0, srsEase = Srs.DEFAULT_EASE, srsReps = 0
                )
                val id = db.insertOrThrow(TABLE_WORDS, null, fresh.toValues(includeId = false))
                UpsertResult(id, 1, false, null)
            }
            db.setTransactionSuccessful()
            return result
        } finally {
            db.endTransaction()
        }
    }

    /** Yerel kayıttan gösterilen kelime için sayaç artırma. */
    fun registerLookup(id: Long): UpsertResult? {
        val existing = getById(id) ?: return null
        val updated = registerLookupOn(existing)
        writeFull(writableDatabase, updated)
        return UpsertResult(id, updated.lookupCount, true, existing)
    }

    private fun registerLookupOn(e: WordEntry): WordEntry {
        val now = System.currentTimeMillis()
        // Öğrenilmiş bir kelimeye tekrar bakmak = unutulmuş demektir → tekrar listesine geri al
        return if (e.learned) {
            e.copy(
                lookupCount = e.lookupCount + 1, updatedAt = now, learned = false,
                srsInterval = 0, srsReps = 0, dueAt = now,
                srsEase = (e.srsEase - 0.2).coerceAtLeast(1.3)
            )
        } else {
            e.copy(lookupCount = e.lookupCount + 1, updatedAt = now, dueAt = minOf(e.dueAt, now))
        }
    }

    /** Geri al / düzenle: satırı verilen değerlerle tamamen yeniden yazar (silinmişse aynı id ile geri ekler). */
    fun restore(entry: WordEntry) {
        val db = writableDatabase
        val values = entry.toValues(includeId = true)
        db.insertWithOnConflict(TABLE_WORDS, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    /** Kullanıcı düzenlemesi. Kelime başka bir kayıtla çakışırsa false döner. */
    fun updateWordContent(entry: WordEntry): Boolean {
        val other = findByWord(entry.word)
        if (other != null && other.id != entry.id) return false
        writeFull(writableDatabase, entry.copy(updatedAt = System.currentTimeMillis()))
        return true
    }

    fun setLearned(id: Long, learned: Boolean) {
        val e = getById(id) ?: return
        val now = System.currentTimeMillis()
        val updated = if (learned) {
            e.copy(
                learned = true,
                srsInterval = maxOf(e.srsInterval, Srs.LEARNED_THRESHOLD_DAYS),
                dueAt = now + maxOf(e.srsInterval, Srs.LEARNED_THRESHOLD_DAYS) * DAY_MS
            )
        } else {
            e.copy(learned = false, srsInterval = 0, srsReps = 0, dueAt = now)
        }
        writeFull(writableDatabase, updated)
    }

    fun applyReview(entry: WordEntry, grade: Srs.Grade): WordEntry {
        val now = System.currentTimeMillis()
        val current = getById(entry.id) ?: entry
        val r = Srs.schedule(current, grade, now)
        val correct = grade != Srs.Grade.AGAIN
        val updated = current.copy(
            srsInterval = r.interval, srsEase = r.ease, srsReps = r.reps, dueAt = r.dueAt,
            learned = r.learned, lastReviewedAt = now,
            correctCount = current.correctCount + if (correct) 1 else 0,
            wrongCount = current.wrongCount + if (correct) 0 else 1
        )
        val db = writableDatabase
        writeFull(db, updated)
        logActivity(db, entry.id, correct, "review", now)
        return updated
    }

    /** Pratik modu: SRS aralığını veya öğrenildi durumunu değiştirmez, sadece istatistik/seri kaydeder. */
    fun logPracticeReview(wordId: Long, correct: Boolean) {
        val db = writableDatabase
        val col = if (correct) COL_CORRECT else COL_WRONG
        db.execSQL("UPDATE $TABLE_WORDS SET $col = $col + 1 WHERE $COL_ID = ?", arrayOf(wordId))
        logActivity(db, wordId, correct, "practice", System.currentTimeMillis())
    }

    fun deleteLatestReview(wordId: Long) {
        writableDatabase.execSQL(
            "DELETE FROM $TABLE_REVIEWS WHERE $COL_ID = (" +
                "SELECT $COL_ID FROM $TABLE_REVIEWS WHERE $COL_R_WORD_ID = ? ORDER BY $COL_R_AT DESC, $COL_ID DESC LIMIT 1" +
                ")",
            arrayOf(wordId)
        )
    }

    fun logQuizAnswer(wordId: Long, correct: Boolean) {
        val db = writableDatabase
        val col = if (correct) COL_CORRECT else COL_WRONG
        db.execSQL("UPDATE $TABLE_WORDS SET $col = $col + 1 WHERE $COL_ID = ?", arrayOf(wordId))
        logActivity(db, wordId, correct, "quiz", System.currentTimeMillis())
    }

    private fun logActivity(db: SQLiteDatabase, wordId: Long, correct: Boolean, kind: String, at: Long) {
        db.insert(TABLE_REVIEWS, null, ContentValues().apply {
            put(COL_R_WORD_ID, wordId)
            put(COL_R_AT, at)
            put(COL_R_CORRECT, if (correct) 1 else 0)
            put(COL_R_KIND, kind)
        })
    }

    fun deleteWord(id: Long) {
        writableDatabase.delete(TABLE_WORDS, "$COL_ID = ?", arrayOf(id.toString()))
    }

    private fun writeFull(db: SQLiteDatabase, e: WordEntry) {
        db.update(TABLE_WORDS, e.toValues(includeId = false), "$COL_ID = ?", arrayOf(e.id.toString()))
    }

    // ---------------------------------------------------------------- istatistik

    /** Son [days] gün için gün başına tekrar/quiz sayısı (en eski → bugün). */
    fun activityPerDay(days: Int): List<Pair<LocalDate, Int>> {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val start = today.minusDays((days - 1).toLong())
        val startMs = start.atStartOfDay(zone).toInstant().toEpochMilli()
        val counts = mutableMapOf<LocalDate, Int>()
        readableDatabase.rawQuery(
            "SELECT $COL_R_AT FROM $TABLE_REVIEWS WHERE $COL_R_AT >= ?", arrayOf(startMs.toString())
        ).use { c ->
            while (c.moveToNext()) {
                val d = Instant.ofEpochMilli(c.getLong(0)).atZone(zone).toLocalDate()
                counts[d] = (counts[d] ?: 0) + 1
            }
        }
        return (0 until days).map { i -> start.plusDays(i.toLong()).let { it to (counts[it] ?: 0) } }
    }

    /** Kelime ekleme veya tekrar yapılan ardışık gün sayısı (bugün henüz yoksa dünden sayar). */
    fun currentStreak(): Int {
        val zone = ZoneId.systemDefault()
        val activeDays = HashSet<LocalDate>()
        readableDatabase.rawQuery("SELECT $COL_R_AT FROM $TABLE_REVIEWS", null).use { c ->
            while (c.moveToNext()) activeDays.add(Instant.ofEpochMilli(c.getLong(0)).atZone(zone).toLocalDate())
        }
        readableDatabase.rawQuery("SELECT $COL_CREATED_AT FROM $TABLE_WORDS", null).use { c ->
            while (c.moveToNext()) activeDays.add(Instant.ofEpochMilli(c.getLong(0)).atZone(zone).toLocalDate())
        }
        var day = LocalDate.now(zone)
        if (!activeDays.contains(day)) day = day.minusDays(1)
        var streak = 0
        while (activeDays.contains(day)) {
            streak++
            day = day.minusDays(1)
        }
        return streak
    }

    fun totalReviews(): Pair<Int, Int> {
        readableDatabase.rawQuery(
            "SELECT COUNT(*), COALESCE(SUM($COL_R_CORRECT), 0) FROM $TABLE_REVIEWS", null
        ).use { c -> if (c.moveToFirst()) return c.getInt(0) to c.getInt(1) }
        return 0 to 0
    }

    fun wordsAddedSince(ms: Long): Int {
        readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM $TABLE_WORDS WHERE $COL_CREATED_AT >= ?", arrayOf(ms.toString())
        ).use { c -> if (c.moveToFirst()) return c.getInt(0) }
        return 0
    }

    fun getTodayReviewCount(): Int {
        val zone = ZoneId.systemDefault()
        val startMs = LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
        readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM $TABLE_REVIEWS WHERE $COL_R_AT >= ?", arrayOf(startMs.toString())
        ).use { c -> if (c.moveToFirst()) return c.getInt(0) }
        return 0
    }

    // ---------------------------------------------------------------- yardımcılar

    private fun Cursor.str(col: String) = getString(getColumnIndexOrThrow(col)) ?: ""
    private fun Cursor.int(col: String) = getInt(getColumnIndexOrThrow(col))
    private fun Cursor.long(col: String) = getLong(getColumnIndexOrThrow(col))

    private fun Cursor.toEntry() = WordEntry(
        id = long(COL_ID),
        word = str(COL_WORD),
        phonetic = str(COL_PHONETIC),
        partOfSpeech = str(COL_POS),
        turkish = str(COL_TURKISH),
        exampleEn = str(COL_EXAMPLE_EN),
        exampleTr = str(COL_EXAMPLE_TR),
        synonyms = str(COL_SYNONYMS),
        antonyms = str(COL_ANTONYMS),
        level = str(COL_LEVEL),
        note = str(COL_NOTE),
        tags = str(COL_TAGS),
        learned = int(COL_LEARNED) == 1,
        lookupCount = int(COL_LOOKUP_COUNT),
        createdAt = long(COL_CREATED_AT),
        updatedAt = long(COL_UPDATED_AT),
        srsInterval = int(COL_SRS_INTERVAL),
        srsEase = getDouble(getColumnIndexOrThrow(COL_SRS_EASE)),
        srsReps = int(COL_SRS_REPS),
        dueAt = long(COL_DUE_AT),
        lastReviewedAt = long(COL_LAST_REVIEWED),
        correctCount = int(COL_CORRECT),
        wrongCount = int(COL_WRONG)
    )

    private fun WordEntry.toValues(includeId: Boolean) = ContentValues().apply {
        if (includeId) put(COL_ID, id)
        put(COL_WORD, word.trim())
        put(COL_WORD_LOWER, normalizeKey(word))
        put(COL_PHONETIC, phonetic)
        put(COL_POS, partOfSpeech)
        put(COL_TURKISH, turkish)
        put(COL_EXAMPLE_EN, exampleEn)
        put(COL_EXAMPLE_TR, exampleTr)
        put(COL_SYNONYMS, synonyms)
        put(COL_ANTONYMS, antonyms)
        put(COL_LEVEL, level)
        put(COL_NOTE, note)
        put(COL_TAGS, tags)
        put(COL_LEARNED, if (learned) 1 else 0)
        put(COL_LOOKUP_COUNT, lookupCount)
        put(COL_CREATED_AT, createdAt)
        put(COL_UPDATED_AT, updatedAt)
        put(COL_SRS_INTERVAL, srsInterval)
        put(COL_SRS_EASE, srsEase)
        put(COL_SRS_REPS, srsReps)
        put(COL_DUE_AT, dueAt)
        put(COL_LAST_REVIEWED, lastReviewedAt)
        put(COL_CORRECT, correctCount)
        put(COL_WRONG, wrongCount)
    }

    companion object {
        private const val DB_NAME = "kelimekarti.db"
        private const val DB_VERSION = 3
        private const val DAY_MS = 24L * 60 * 60 * 1000

        private const val TABLE_WORDS = "words"
        private const val TABLE_REVIEWS = "reviews"

        private const val COL_ID = "id"
        private const val COL_WORD = "word"
        private const val COL_WORD_LOWER = "word_lower"
        private const val COL_PHONETIC = "phonetic"
        private const val COL_POS = "part_of_speech"
        private const val COL_TURKISH = "turkish"
        private const val COL_EXAMPLE_EN = "example_en"
        private const val COL_EXAMPLE_TR = "example_tr"
        private const val COL_LEARNED = "learned"
        private const val COL_LOOKUP_COUNT = "lookup_count"
        private const val COL_CREATED_AT = "created_at"
        private const val COL_UPDATED_AT = "updated_at"
        private const val COL_SYNONYMS = "synonyms"
        private const val COL_ANTONYMS = "antonyms"
        private const val COL_LEVEL = "level"
        private const val COL_NOTE = "note"
        private const val COL_TAGS = "tags"
        private const val COL_SRS_INTERVAL = "srs_interval"
        private const val COL_SRS_EASE = "srs_ease"
        private const val COL_SRS_REPS = "srs_reps"
        private const val COL_DUE_AT = "due_at"
        private const val COL_LAST_REVIEWED = "last_reviewed_at"
        private const val COL_CORRECT = "correct_count"
        private const val COL_WRONG = "wrong_count"

        private const val COL_R_WORD_ID = "word_id"
        private const val COL_R_AT = "reviewed_at"
        private const val COL_R_CORRECT = "correct"
        private const val COL_R_KIND = "kind"

        @Volatile
        private var instance: VocabDbHelper? = null

        fun getInstance(context: Context): VocabDbHelper =
            instance ?: synchronized(this) {
                instance ?: VocabDbHelper(context).also { instance = it }
            }

        fun normalizeKey(word: String): String = word.trim().lowercase(Locale.ROOT)

        /** Büyük/küçük harf ve Türkçe karakter farkını yok sayan arama anahtarı. */
        fun foldForSearch(s: String): String = s.lowercase(Locale("tr", "TR"))
            .replace("\u0307", "")
            .replace('ı', 'i')
            .replace('ş', 's').replace('ğ', 'g').replace('ç', 'c')
            .replace('ö', 'o').replace('ü', 'u')
    }
}
