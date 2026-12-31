package com.snapword.app.domain.classroom

import com.snapword.app.domain.PackTextParser

/**
 * Öğretmen paketi ve öğrenci sonucu için QR metinleri. Sunucu yoktur.
 * Paket:  VBP1|kimlik|parça|toplam|ad\nkelime\tanlam\n...
 * Sonuç:  VBR1|kimlik|numara|çalışılan|öğrenilen|doğru|yanlış|zor kelimelerin sırası
 */
data class ClassPack(val id: String, val name: String, val words: List<Pair<String, String>>)
data class PackPart(val id: String, val index: Int, val total: Int, val name: String, val words: List<Pair<String, String>>)
data class StudentResult(val packId: String, val number: String, val studied: Int, val learned: Int, val correct: Int, val wrong: Int, val hard: List<Int>)
data class ClassReport(val students: Int, val averagePercent: Int, val hardest: List<Pair<String, Int>>)

object ClassQr {
    const val WORDS_PER_QR = 40
    const val MAX_WORDS = 400
    private const val MAX_BYTES = 1_100 // Telefon kamerasının ekrandan rahat okuduğu sınırın altında
    private const val MAX_TEXT = 4_000

    fun packId(words: List<Pair<String, String>>): String {
        var h = -0x340d631b7bdddcdbL // FNV-1a 64
        for ((w, m) in words) for (b in "$w\t$m\n".encodeToByteArray()) h = (h xor (b.toLong() and 0xff)) * 0x100000001b3L
        return h.toULong().toString(36)
    }

    fun encodePack(name: String, raw: List<Pair<String, String>>): List<String> {
        val words = raw.map { (w, m) -> clean(w, 120) to clean(m, 200) }.filter { it.first.isNotEmpty() }
        require(words.isNotEmpty() && words.size <= MAX_WORDS) { "Bir sınıf paketi 1 ile $MAX_WORDS kelime arasında olmalı." }
        val id = packId(words)
        val title = clean(name, 60).replace('|', ' ').ifEmpty { "Sınıf paketi" }
        val chunks = mutableListOf(mutableListOf<Pair<String, String>>())
        var bytes = 0
        for (p in words) {
            val size = "${p.first}\t${p.second}\n".encodeToByteArray().size
            if (chunks.last().size >= WORDS_PER_QR || bytes + size > MAX_BYTES) { chunks += mutableListOf<Pair<String, String>>(); bytes = 0 }
            chunks.last() += p; bytes += size
        }
        return chunks.mapIndexed { i, c -> "VBP1|$id|${i + 1}|${chunks.size}|$title\n" + c.joinToString("\n") { "${it.first}\t${it.second}" } }
    }

    /** Tanınmayan veya bozuk metin için null. Asla hata fırlatmaz. */
    fun decodePart(text: String): PackPart? {
        if (text.length > MAX_TEXT || !text.startsWith("VBP1|")) return null
        val lines = text.split('\n')
        val h = lines[0].split('|')
        if (h.size != 5) return null
        val index = h[2].toIntOrNull() ?: return null
        val total = h[3].toIntOrNull() ?: return null
        if (total !in 1..MAX_WORDS || index !in 1..total || !h[1].matches(ID)) return null
        val words = lines.drop(1).map { l -> val c = l.split('\t'); if (c.size != 2 || c[0].isEmpty()) return null; clean(c[0], 120) to clean(c[1], 200) }
        return if (words.isEmpty()) null else PackPart(h[1], index, total, clean(h[4], 60), words)
    }

    /**
     * Başka bir QR oluşturucuyla yapılmış düz metin: her satırda "kelime = anlam".
     * Bağlantı, tek sözcük veya anlamı olmayan satır içeren metin paket sayılmaz.
     */
    fun plainTextPart(text: String): PackPart? {
        if (text.length > MAX_TEXT || "://" in text || text.startsWith("VB")) return null
        val lines = text.lines().filter { it.isNotBlank() }
        if (lines.isEmpty() || lines.any { '=' !in it && '\t' !in it }) return null
        val words = runCatching { PackTextParser.parse(text) }.getOrNull().orEmpty()
            .map { clean(it.word, 120) to clean(it.meaning, 200) }
        if (words.isEmpty() || words.size > MAX_WORDS || words.any { it.first.isEmpty() || it.second.isEmpty() }) return null
        return PackPart(packId(words), 1, 1, "QR paketi", words)
    }

    /** Bütün parçalar gelince paketi kurar. Kimlik kelimelerden hesaplandığı için bozuk veya karışık parça kabul edilmez. */
    fun assemble(parts: Collection<PackPart>): ClassPack? {
        val first = parts.firstOrNull() ?: return null
        val byIndex = parts.filter { it.id == first.id && it.total == first.total }.associateBy { it.index }
        if (byIndex.size != first.total) return null
        val words = (1..first.total).flatMap { byIndex.getValue(it).words }
        return if (words.size <= MAX_WORDS && packId(words) == first.id) ClassPack(first.id, first.name, words) else null
    }

    fun encodeResult(r: StudentResult): String =
        listOf("VBR1", r.packId, r.number.filter(Char::isDigit).take(4), r.studied, r.learned, r.correct, r.wrong, r.hard.take(10).joinToString(",")).joinToString("|")

    fun decodeResult(text: String, pack: ClassPack): StudentResult? {
        if (text.length > 200) return null
        val f = text.split('|')
        if (f.size != 8 || f[0] != "VBR1" || f[1] != pack.id || !f[2].matches(Regex("[0-9]{1,4}"))) return null
        val n = f.subList(3, 7).map { it.toIntOrNull() ?: return null }
        val hard = if (f[7].isEmpty()) emptyList() else f[7].split(',').map { it.toIntOrNull() ?: return null }
        val size = pack.words.size
        if (n.any { it !in 0..1_000_000 } || n[0] > size || n[1] > n[0] || hard.size > 10 || hard.any { it !in 0 until size }) return null
        return StudentResult(f[1], f[2], n[0], n[1], n[2], n[3], hard.distinct())
    }

    /** Aynı numaranın yalnızca son okutulan sonucu sayılır. */
    fun report(pack: ClassPack, results: List<StudentResult>): ClassReport {
        val last = results.filter { it.packId == pack.id }.associateBy { it.number }.values
        if (last.isEmpty()) return ClassReport(0, 0, emptyList())
        val percent = last.sumOf { it.learned * 100.0 / pack.words.size } / last.size
        val hardest = last.flatMap { it.hard }.groupingBy { it }.eachCount().entries
            .sortedWith(compareByDescending<Map.Entry<Int, Int>> { it.value }.thenBy { it.key }).take(10).map { pack.words[it.key].first to it.value }
        return ClassReport(last.size, percent.toInt(), hardest)
    }

    private val ID = Regex("[0-9a-z]{1,13}")
    private fun clean(s: String, max: Int): String = s.map { if (it < ' ') ' ' else it }.joinToString("").trim().take(max)
}
