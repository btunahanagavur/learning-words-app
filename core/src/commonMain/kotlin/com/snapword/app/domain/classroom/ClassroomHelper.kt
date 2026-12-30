package com.snapword.app.domain.classroom

import com.snapword.app.domain.Pack
import com.snapword.app.domain.PackWord
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.Srs

data class ClassResultRecord(
    val classId: String,
    val number: String,
    val payload: String,
    val scannedAt: Long
)

object ClassroomHelper {
    const val STALE_CLASS_DAYS = 180L

    fun buildStudentResult(classId: String, number: String, words: List<PackWord>): StudentResult {
        val cleanNum = number.filter(Char::isDigit).take(4)
        val studied = words.count { !it.isUnseen }
        val learned = words.count { it.learned }.coerceAtMost(studied)
        val correct = words.sumOf { it.correctCount }
        val wrong = words.sumOf { it.wrongCount }
        val hard = words
            .mapIndexedNotNull { idx, w -> if (w.wrongCount > 0) idx to w else null }
            .sortedWith(
                compareByDescending<Pair<Int, PackWord>> { it.second.wrongCount }
                    .thenBy { it.second.correctCount }
                    .thenBy { it.first }
            )
            .take(10)
            .map { it.first }
        return StudentResult(
            packId = classId,
            number = cleanNum,
            studied = studied,
            learned = learned,
            correct = correct,
            wrong = wrong,
            hard = hard
        )
    }

    fun toClassPack(pack: Pack, words: List<PackWord>): ClassPack {
        val ordered = words.sortedWith(compareBy<PackWord> { it.position }.thenBy { it.id })
        val pairs = ordered.map { it.word to it.meaning }
        val id = pack.classId.ifBlank { ClassQr.packId(pairs) }
        return ClassPack(id = id, name = pack.name, words = pairs)
    }

    fun isClassStale(pack: Pack, results: List<ClassResultRecord>, nowMillis: Long): Boolean {
        if (pack.classId.isBlank()) return false
        val lastActivity = maxOf(pack.createdAt, results.maxOfOrNull { it.scannedAt } ?: 0L)
        return (nowMillis - lastActivity) >= STALE_CLASS_DAYS * Srs.DAY_MS
    }

    fun hardestPackWords(words: List<PackWord>, report: ClassReport): List<PackWord> {
        if (report.hardest.isEmpty() || words.isEmpty()) return emptyList()
        val byKey = LinkedHashMap<String, PackWord>(words.size)
        for (w in words) {
            val k = SearchFold.normalizeKey(w.word)
            if (k !in byKey) byKey[k] = w
        }
        val out = ArrayList<PackWord>(report.hardest.size)
        val seen = HashSet<String>()
        for ((wordText, _) in report.hardest) {
            val key = SearchFold.normalizeKey(wordText)
            if (seen.add(key)) {
                byKey[key]?.let { out.add(it) }
            }
        }
        return out
    }
}
