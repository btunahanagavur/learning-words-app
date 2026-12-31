package com.vocabolt.ui.data

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.driver.bundled.SQLITE_OPEN_READONLY
import com.snapword.app.data.local.DictHit
import com.snapword.app.data.local.DictMeta
import com.snapword.app.data.local.DictionaryQueries
import com.snapword.app.data.local.DictionaryRow
import com.snapword.app.data.local.DictionarySqlExecutor
import com.snapword.app.domain.CopiedText
import platform.Foundation.NSBundle
import platform.Foundation.NSLock

/**
 * Uygulama paketindeki açılmış `snapword_dict.db` dosyasını salt okunur açar.
 * Hiçbir kopyalama veya çıkarma işlemi yapmaz.
 */
class IosOfflineDictionary(
    explicitPath: String? = null
) {
    private val driver = BundledSQLiteDriver()
    private val lock = NSLock()
    private val connection: SQLiteConnection?
    private val queries: DictionaryQueries?
    val loadError: String?

    init {
        val path = explicitPath ?: NSBundle.mainBundle.pathForResource("snapword_dict", ofType = "db")
        if (path.isNullOrBlank()) {
            connection = null
            queries = null
            loadError = "snapword_dict.db bulunamadı"
        } else {
            var opened: SQLiteConnection? = null
            var err: String? = null
            try {
                opened = driver.open(path, SQLITE_OPEN_READONLY)
            } catch (t: Throwable) {
                err = t.message ?: "Sözlük açılamadı"
            }
            connection = opened
            loadError = err
            queries = opened?.let { conn ->
                DictionaryQueries(object : DictionarySqlExecutor {
                    override fun <T> query(
                        sql: String,
                        args: Array<String>,
                        mapper: (DictionaryRow) -> T
                    ): List<T> {
                        lock.lock()
                        try {
                            val stmt = conn.prepare(sql)
                            return try {
                                args.forEachIndexed { idx, arg -> stmt.bindText(idx + 1, arg) }
                                val row = object : DictionaryRow {
                                    override fun getString(index: Int): String =
                                        if (stmt.isNull(index)) "" else stmt.getText(index)
                                }
                                buildList {
                                    while (stmt.step()) {
                                        add(mapper(row))
                                    }
                                }
                            } finally {
                                stmt.close()
                            }
                        } finally {
                            lock.unlock()
                        }
                    }
                })
            }
        }
    }

    fun getMeta(): DictMeta = queries?.getMeta() ?: DictMeta(error = loadError ?: "Sözlük yüklenmedi")

    fun lookup(rawQuery: String): DictHit? {
        val q = queries ?: return null
        val direct = q.lookup(rawQuery)
        if (direct != null) return direct
        val alts = CopiedText.hyphenAlternatives(rawQuery)
        val alt = alts[rawQuery.trim().lowercase()]
        if (alt != null) {
            return q.lookup(alt)
        }
        return null
    }

    fun turkishCandidates(rawQuery: String, limit: Int = 6): List<DictHit> =
        queries?.turkishCandidates(rawQuery, limit).orEmpty()

    fun spellSuggestions(rawQuery: String, limit: Int = 4): List<DictHit> =
        queries?.spellSuggestions(rawQuery, limit).orEmpty()

    fun lookupTrLink(rawWord: String): com.snapword.app.data.local.TrLink? =
        queries?.lookupTrLink(rawWord)

    fun fieldsForWords(words: Collection<String>): Map<String, List<String>> =
        queries?.fieldsForWords(words).orEmpty()

    fun trapWords(words: Collection<String>): Set<String> =
        queries?.trapWords(words).orEmpty()

    fun examplesForWord(rawWord: String, limit: Int = 5): List<com.snapword.app.domain.ExamplePair> =
        queries?.examplesForWord(rawWord, limit).orEmpty()

    fun duelWords(level: Int, limit: Int = 60): List<Pair<String, String>> =
        queries?.duelWords(level, limit).orEmpty()

    fun randomDuelWords(
        difficulty: com.snapword.app.domain.duel.DuelDifficulty = com.snapword.app.domain.duel.DuelDifficulty.MIXED,
        limit: Int = 40
    ): List<Pair<String, String>> = queries?.randomDuelWords(difficulty, limit).orEmpty()

    fun close() {
        lock.lock()
        try {
            runCatching { connection?.close() }
        } finally {
            lock.unlock()
        }
    }
}
