package com.snapword.app.domain

import com.snapword.app.data.local.DictHit
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

data class PackLine(
    val word: String,
    val meaning: String = "",
    val example: String = "",
    val exampleMeaning: String = ""
)

/** Düz metin, CSV ve Excel'den kopyalanan listeyi okur. Ayırıcı bütün liste için seçilir; `=` olan satır her zaman kelime = anlam sayılır. */
object PackTextParser {
    private val NUMBERING = Regex("^\\d{1,4}[.)]\\s+")
    private val WORD_HEADERS = setOf("word", "kelime", "english", "ingilizce", "term", "terim")
    private val MEANING_HEADERS = setOf("turkish", "türkçe", "meaning", "anlam", "anlamı", "translation")
    private val EXAMPLE_HEADERS = setOf("example", "exampleen", "örnek")
    private val EXAMPLE_MEANING_HEADERS = setOf("exampletr", "örnek anlamı")
    private val DELIMITERS = listOf("\t", ";", "=", " - ", " – ", ":", ",")

    const val MAX_FILE_BYTES = 5 * 1024 * 1024
    const val MAX_WORDS_PER_PACK = 5_000
    const val SUSPECT_JOINED_LEN = 25

    fun parse(raw: String): List<PackLine> {
        val lines = raw.removePrefix("\uFEFF").lines().map { it.trim(' ', '\r') }.filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()
        val delimiter = DELIMITERS.firstOrNull { d -> lines.count { d in it } * 10 >= lines.size * 6 }
        val rows = lines.map { line -> cells(line.replace(NUMBERING, ""), delimiter) }
        val header = rows.first().map { it.lowercase() }
        val hasHeader = header.first() in WORD_HEADERS
        fun column(names: Set<String>, fallback: Int): Int {
            val found = header.indexOfFirst { it in names }
            return if (hasHeader && header.any { it in MEANING_HEADERS }) found else fallback
        }
        val meaningAt = column(MEANING_HEADERS, 1)
        val exampleAt = column(EXAMPLE_HEADERS, 2)
        val exampleMeaningAt = column(EXAMPLE_MEANING_HEADERS, 3)
        return rows.drop(if (hasHeader) 1 else 0).filter { it.first().isNotEmpty() }.map { c ->
            if (delimiter == "," && !hasHeader) {
                // "run, koşmak, çalıştırmak": başlık yoksa ilk virgülden sonrası bütünüyle anlamdır.
                PackLine(c[0], c.drop(1).filter { it.isNotEmpty() }.joinToString(", "))
            } else {
                PackLine(c[0], c.getOrElse(meaningAt) { "" }, c.getOrElse(exampleAt) { "" }, c.getOrElse(exampleMeaningAt) { "" })
            }
        }
    }

    private fun cells(line: String, delimiter: String?): List<String> {
        val equals = line.indexOf('=')
        val first = delimiter?.let { line.indexOf(it) } ?: -1
        val columns = (delimiter == "\t" || delimiter == ";") && first >= 0 // "ohm;direnç;V = IR" bölünmesin
        if (equals > 0 && !columns && (first < 0 || equals <= first)) {
            return line.split("=", limit = 2).map { it.trim() }
        }
        return when (delimiter) {
            null -> listOf(line.trim())
            "\t", ";", "," -> splitQuoted(line, delimiter[0])
            else -> line.split(delimiter, limit = 2).map { it.trim() }
        }
    }

    private fun splitQuoted(line: String, delimiter: Char): List<String> {
        val out = mutableListOf(StringBuilder())
        var quoted = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && quoted && line.getOrNull(i + 1) == '"' -> { out.last().append('"'); i++ }
                c == '"' -> quoted = !quoted
                c == delimiter && !quoted -> out.add(StringBuilder())
                else -> out.last().append(c)
            }
            i++
        }
        return out.map { it.toString().trim() }
    }

    /** Maks. 5 MB denetimi yapar; önce katı UTF-8, geçersizse Windows-1254 dener. */
    fun decodePackBytes(bytes: ByteArray): String {
        require(bytes.size <= MAX_FILE_BYTES) { "Dosya boyutu 5 MB sınırını aşıyor." }
        return runCatching {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString()
        }.getOrElse {
            Charset.forName("windows-1254").decode(ByteBuffer.wrap(bytes)).toString()
        }
    }

    suspend fun buildPreview(
        lines: List<PackLine>,
        offlineLookup: suspend (String) -> DictHit?
    ): PackImportPreview {
        val seen = LinkedHashMap<String, PackPreviewItem>()
        var duplicateCount = 0
        var truncatedCount = 0
        for (raw in lines) {
            val word = raw.word.trim()
            if (word.isEmpty()) continue
            val key = SearchFold.normalizeKey(word)
            if (key.isEmpty()) continue
            if (seen.containsKey(key)) {
                duplicateCount++
                continue
            }
            if (seen.size >= MAX_WORDS_PER_PACK) {
                truncatedCount++
                continue
            }
            val userMeaning = raw.meaning.trim()
            val userExample = raw.example.trim()
            val userExampleTr = raw.exampleMeaning.trim()
            val hit = if (userMeaning.isEmpty() || userExample.isEmpty()) offlineLookup(word) else null
            // Kullanıcının yazdığı anlam hiçbir zaman ezilmez.
            val finalMeaning = userMeaning.ifEmpty { hit?.turkish.orEmpty().trim() }
            val finalExample = userExample.ifEmpty { hit?.exampleEn.orEmpty().trim() }
            val finalExampleTr = userExampleTr.ifEmpty { hit?.exampleTr.orEmpty().trim() }
            val suspectJoined = word.length > SUSPECT_JOINED_LEN && !word.contains(' ') && hit == null && userMeaning.isEmpty()
            seen[key] = PackPreviewItem(
                word = word,
                wordKey = key,
                meaning = finalMeaning,
                phonetic = hit?.ipa.orEmpty().trim(),
                partOfSpeech = hit?.pos.orEmpty().trim(),
                exampleSource = finalExample,
                exampleTarget = finalExampleTr,
                userProvidedMeaning = userMeaning.isNotEmpty(),
                suspectJoined = suspectJoined
            )
        }
        val items = seen.values.toList()
        val missingCount = items.count { it.meaning.isBlank() }
        return PackImportPreview(
            items = items,
            readyCount = items.size - missingCount,
            missingCount = missingCount,
            duplicateCount = duplicateCount,
            truncatedCount = truncatedCount
        )
    }

    const val EXAMPLE_FORMAT: String =
        "resistor = direnç\n" +
            "capacitor = kondansatör\n" +
            "short circuit = kısa devre"
}

/**
 * Kelimeler alt alta değil yan yana yazılmışsa ayrılmış hâlini önerir, emin değilse null döner.
 * Sonuç kendiliğinden uygulanmaz; önizlemede kullanıcıya sorulur.
 */
object WordListSplitter {
    private val PAIR_MARKS = listOf("\t", ";", "=", " - ", " – ", ":")

    fun suggest(raw: String): List<String>? {
        val lines = raw.removePrefix("\uFEFF").lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty() || lines.any { line -> PAIR_MARKS.any { it in line } || '"' in line }) return null
        val byComma = lines.map { line -> line.split(',').map { it.trim() }.filter { it.isNotEmpty() } }
        val bySpace = lines.map { line -> line.split(Regex("\\s+")) }
        val rows = when {
            byComma.sumOf { it.size } >= lines.size * 4 -> byComma
            lines.none { ',' in it } && bySpace.sumOf { it.size } >= lines.size * 4 -> bySpace
            else -> return null
        }
        return rows.flatten().distinctBy { it.lowercase() }
    }
}

data class PackPreviewItem(
    val word: String,
    val wordKey: String,
    val meaning: String = "",
    val phonetic: String = "",
    val partOfSpeech: String = "",
    val exampleSource: String = "",
    val exampleTarget: String = "",
    val userProvidedMeaning: Boolean = false,
    val suspectJoined: Boolean = false
)

data class PackImportPreview(
    val items: List<PackPreviewItem>,
    val readyCount: Int,
    val missingCount: Int,
    val duplicateCount: Int,
    val truncatedCount: Int = 0
)
