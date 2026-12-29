package com.snapword.app.domain

import com.snapword.app.data.local.DictHit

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
        val delimiter = DELIMITERS.firstOrNull { d ->
            if (d == "=") {
                lines.count { '=' in it && !it.startsWith("'=") && !it.startsWith("\"'=") } * 10 >= lines.size * 6
            } else {
                lines.count { d in it } * 10 >= lines.size * 6
            }
        }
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
        val escapedFormula = line.startsWith("'=") || line.startsWith("\"'=")
        val first = delimiter?.let { line.indexOf(it) } ?: -1
        val columns = (delimiter == "\t" || delimiter == ";") && first >= 0 // "ohm;direnç;V = IR" bölünmesin
        val raw = if (equals > 0 && !columns && !escapedFormula && (first < 0 || equals <= first)) {
            line.split("=", limit = 2).map { it.trim() }
        } else {
            when (delimiter) {
                null -> listOf(line.trim())
                "\t", ";", "," -> splitQuoted(line, delimiter[0])
                else -> line.split(delimiter, limit = 2).map { it.trim() }
            }
        }
        return raw.map { unescapeCsvCell(it) }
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

    private val WIN1254_HIGH = charArrayOf(
        '\u20AC', '\uFFFD', '\u201A', '\u0192', '\u201E', '\u2026', '\u2020', '\u2021',
        '\u02C6', '\u2030', '\u0160', '\u2039', '\u0152', '\uFFFD', '\uFFFD', '\uFFFD',
        '\uFFFD', '\u2018', '\u2019', '\u201C', '\u201D', '\u2022', '\u2013', '\u2014',
        '\u02DC', '\u2122', '\u0161', '\u203A', '\u0153', '\uFFFD', '\uFFFD', '\u0178',
        '\u00A0', '\u00A1', '\u00A2', '\u00A3', '\u00A4', '\u00A5', '\u00A6', '\u00A7',
        '\u00A8', '\u00A9', '\u00AA', '\u00AB', '\u00AC', '\u00AD', '\u00AE', '\u00AF',
        '\u00B0', '\u00B1', '\u00B2', '\u00B3', '\u00B4', '\u00B5', '\u00B6', '\u00B7',
        '\u00B8', '\u00B9', '\u00BA', '\u00BB', '\u00BC', '\u00BD', '\u00BE', '\u00BF',
        '\u00C0', '\u00C1', '\u00C2', '\u00C3', '\u00C4', '\u00C5', '\u00C6', '\u00C7',
        '\u00C8', '\u00C9', '\u00CA', '\u00CB', '\u00CC', '\u00CD', '\u00CE', '\u00CF',
        '\u011E', '\u00D1', '\u00D2', '\u00D3', '\u00D4', '\u00D5', '\u00D6', '\u00D7',
        '\u00D8', '\u00D9', '\u00DA', '\u00DB', '\u00DC', '\u0130', '\u015E', '\u00DF',
        '\u00E0', '\u00E1', '\u00E2', '\u00E3', '\u00E4', '\u00E5', '\u00E6', '\u00E7',
        '\u00E8', '\u00E9', '\u00EA', '\u00EB', '\u00EC', '\u00ED', '\u00EE', '\u00EF',
        '\u011F', '\u00F1', '\u00F2', '\u00F3', '\u00F4', '\u00F5', '\u00F6', '\u00F7',
        '\u00F8', '\u00F9', '\u00FA', '\u00FB', '\u00FC', '\u0131', '\u015F', '\u00FF'
    )

    internal fun isValidUtf8(bytes: ByteArray): Boolean {
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i].toInt() and 0xFF
            when {
                b0 <= 0x7F -> i++
                b0 in 0xC2..0xDF -> {
                    if (i + 1 >= bytes.size) return false
                    val b1 = bytes[i + 1].toInt() and 0xFF
                    if (b1 and 0xC0 != 0x80) return false
                    i += 2
                }
                b0 in 0xE0..0xEF -> {
                    if (i + 2 >= bytes.size) return false
                    val b1 = bytes[i + 1].toInt() and 0xFF
                    val b2 = bytes[i + 2].toInt() and 0xFF
                    if (b1 and 0xC0 != 0x80 || b2 and 0xC0 != 0x80) return false
                    if (b0 == 0xE0 && b1 < 0xA0) return false
                    if (b0 == 0xED && b1 >= 0xA0) return false
                    i += 3
                }
                b0 in 0xF0..0xF4 -> {
                    if (i + 3 >= bytes.size) return false
                    val b1 = bytes[i + 1].toInt() and 0xFF
                    val b2 = bytes[i + 2].toInt() and 0xFF
                    val b3 = bytes[i + 3].toInt() and 0xFF
                    if (b1 and 0xC0 != 0x80 || b2 and 0xC0 != 0x80 || b3 and 0xC0 != 0x80) return false
                    if (b0 == 0xF0 && b1 < 0x90) return false
                    if (b0 == 0xF4 && b1 >= 0x90) return false
                    i += 4
                }
                else -> return false
            }
        }
        return true
    }

    internal fun decodeWindows1254(bytes: ByteArray): String {
        val out = CharArray(bytes.size)
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            out[i] = if (v < 0x80) v.toChar() else WIN1254_HIGH[v - 0x80]
        }
        return out.concatToString()
    }

    /** Maks. 5 MB denetimi yapar; önce katı UTF-8, geçersizse Windows-1254 dener. */
    fun decodePackBytes(bytes: ByteArray): String {
        require(bytes.size <= MAX_FILE_BYTES) { "Dosya boyutu 5 MB sınırını aşıyor." }
        return if (isValidUtf8(bytes)) {
            bytes.decodeToString()
        } else {
            decodeWindows1254(bytes)
        }
    }

    suspend fun buildPreview(
        lines: List<PackLine>,
        offlineLookup: suspend (String) -> DictHit?
    ): PackImportPreview {
        val seen = LinkedHashMap<String, PackPreviewItem>()
        var duplicateCount = 0
        var truncatedCount = 0
        var truncatedFieldCount = 0
        fun capField(value: String, maxLen: Int): String {
            val trimmed = value.trim()
            return if (trimmed.length > maxLen) {
                truncatedFieldCount++
                trimmed.take(maxLen)
            } else {
                trimmed
            }
        }
        for (raw in lines) {
            val word = capField(raw.word, BackupManager.MAX_WORD_LEN)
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
            val userMeaning = capField(raw.meaning, BackupManager.MAX_MEANING_LEN)
            val userExample = capField(raw.example, BackupManager.MAX_EXAMPLE_LEN)
            val userExampleTr = capField(raw.exampleMeaning, BackupManager.MAX_EXAMPLE_LEN)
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
            truncatedCount = truncatedCount,
            truncatedFieldCount = truncatedFieldCount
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
    val truncatedCount: Int = 0,
    val truncatedFieldCount: Int = 0
)
