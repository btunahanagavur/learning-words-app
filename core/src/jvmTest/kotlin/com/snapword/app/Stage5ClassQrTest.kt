package com.snapword.app

import com.snapword.app.data.local.PackStore
import com.snapword.app.data.repository.PackRepository
import com.snapword.app.domain.BackupManager
import com.snapword.app.domain.Pack
import com.snapword.app.domain.PackLine
import com.snapword.app.domain.PackPreviewItem
import com.snapword.app.domain.PackReview
import com.snapword.app.domain.PackWord
import com.snapword.app.domain.Srs
import com.snapword.app.domain.classroom.ClassQr
import com.snapword.app.domain.classroom.ClassResultRecord
import com.snapword.app.domain.classroom.ClassroomHelper
import com.snapword.app.domain.classroom.QrEcc
import com.snapword.app.domain.classroom.QrEncoder
import com.snapword.app.domain.classroom.QrImageDecoder
import com.snapword.app.domain.classroom.QrMatrix
import com.snapword.app.domain.classroom.StudentResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class Stage5ClassQrTest {

    @Test
    fun classQrCoreAnd200kFuzzDoNotCrash() {
        val words = (1..100).map { "word number $it" to "kelime anlamı, açıklama $it" }
        val parts = ClassQr.encodePack("6-A | Ünite 3\n", words)
        assertTrue(parts.isNotEmpty())
        assertTrue(parts.maxOf { it.encodeToByteArray().size } <= 1_200)

        val decodedParts = parts.shuffled(Random(7)).map { ClassQr.decodePart(it)!! }
        val pack = ClassQr.assemble(decodedParts)
        assertNotNull(pack)
        assertEquals(words, pack.words)
        assertNull(ClassQr.assemble(decodedParts.drop(1)))
        assertNull(ClassQr.assemble(decodedParts.map { if (it.index == 1) it.copy(words = it.words.drop(1)) else it }))

        val res = StudentResult(pack.id, "12", 60, 30, 100, 20, listOf(3, 5))
        assertEquals(res, ClassQr.decodeResult(ClassQr.encodeResult(res), pack))

        val rep = ClassQr.report(
            pack,
            listOf(res, res.copy(learned = 50), res.copy(number = "13", learned = 10, hard = listOf(5)))
        )
        assertEquals(2, rep.students)
        assertEquals(30, rep.averagePercent)
        assertEquals("word number 6" to 2, rep.hardest.first())

        val r = Random(1)
        val seeds = parts + ClassQr.encodeResult(res)
        val alphabet = "|\t\n0-9aZ=,\u0000"
        repeat(200_000) {
            val s0 = seeds.random(r).toCharArray()
            repeat(1 + r.nextInt(4)) {
                s0[r.nextInt(s0.size)] = alphabet.random(r)
            }
            val t = String(s0)
            ClassQr.decodePart(t)?.let { ClassQr.assemble(listOf(it)) }
            ClassQr.decodeResult(t, pack)?.let {
                assertTrue(it.learned <= it.studied && it.studied <= 100)
            }
        }
        assertNull(ClassQr.decodePart(""))
        assertNull(ClassQr.decodePart("VBP1|a|1|999999999|x\na\tb"))
        assertNull(ClassQr.decodeResult("VBR1|${pack.id}|1|999|0|0|0|", pack))
    }

    @Test
    fun qrEncoderRoundTripsWithZxingAcrossVersionsAndUtf8Chunks() {
        val words = (1..100).map { "word_$it" to "türkçe anlamı şğıöüç $it" }
        val chunks = ClassQr.encodePack("6-A Ünite 3", words)
        val samples = listOf(
            "VBR1|abc123|12|60|30|100|20|3,5",
            "https://vocabolt.example/hello?q=şğıöüç",
            // Version >= 7 payload (~260 bytes) to exercise version info BCH bits
            "VBP1|testpack1|1|1|Test\n" + (1..18).joinToString("\n") { "vocabulary$it\tanlam$it" }
        ) + chunks

        for (ecc in listOf(QrEcc.LOW, QrEcc.MEDIUM)) {
            for (text in samples) {
                val matrix = QrEncoder.encode(text, ecc)
                val decoded = decodeMatrixWithZxing(matrix, modulePx = 4, quiet = 4, normalOnly = false)
                assertEquals(text, decoded, "QrImageDecoder mismatch for ecc=$ecc size=${matrix.size} len=${text.length}")
                val normalDecoded = decodeMatrixWithZxing(matrix, modulePx = 2, quiet = 4, normalOnly = true)
                assertEquals(text, normalDecoded, "Normal ZXing HybridBinarizer mismatch for ecc=$ecc size=${matrix.size} len=${text.length}")
            }
        }
    }

    @Test
    fun classroomHelperBuildsResultStalenessAndHardestWords() {
        val now = 200L * Srs.DAY_MS
        val pack = Pack(id = 1, name = "Sınıf", createdAt = now - 179L * Srs.DAY_MS, classId = "cls1")
        val words = listOf(
            PackWord(id = 1, packId = 1, position = 0, word = "alpha", wordKey = "alpha", meaning = "alfa", lastReviewedAt = now, srsReps = 2, learned = true, correctCount = 5, wrongCount = 0),
            PackWord(id = 2, packId = 1, position = 1, word = "beta", wordKey = "beta", meaning = "beta", lastReviewedAt = now, srsReps = 1, learned = false, correctCount = 1, wrongCount = 4),
            PackWord(id = 3, packId = 1, position = 2, word = "gamma", wordKey = "gamma", meaning = "gama", lastReviewedAt = now, srsReps = 0, learned = false, correctCount = 0, wrongCount = 2),
            PackWord(id = 4, packId = 1, position = 3, word = "delta", wordKey = "delta", meaning = "delta") // unseen
        )
        val res = ClassroomHelper.buildStudentResult("cls1", "a12b345", words)
        assertEquals("1234", res.number)
        assertEquals(3, res.studied)
        assertEquals(1, res.learned)
        assertEquals(6, res.correct)
        assertEquals(6, res.wrong)
        assertEquals(listOf(1, 2), res.hard)

        // 179 days -> not stale; 180 days -> stale unless recent result scanned
        assertFalse(ClassroomHelper.isClassStale(pack, emptyList(), now))
        val oldPack = pack.copy(createdAt = now - 180L * Srs.DAY_MS)
        assertTrue(ClassroomHelper.isClassStale(oldPack, emptyList(), now))
        assertFalse(
            ClassroomHelper.isClassStale(
                oldPack,
                listOf(ClassResultRecord("cls1", "12", "VBR1|...", now - 10L * Srs.DAY_MS)),
                now
            )
        )

        val cp = ClassroomHelper.toClassPack(pack, words)
        val rep = ClassQr.report(cp, listOf(res))
        assertEquals(listOf("beta", "gamma"), ClassroomHelper.hardestPackWords(words, rep).map { it.word })
    }

    @Test
    fun packRepositoryClassModeOrderLockCascadeAndBackupExclusion() = runBlocking {
        val store = Stage5MemoryPackStore()
        val repo = PackRepository(store)
        val packId = repo.createPackWithPreview(
            "6-A",
            listOf(
                PackPreviewItem("alpha", "alpha", "alfa"),
                PackPreviewItem("beta", "beta", "beta")
            )
        )
        val cp = repo.enableClassModeOnPack(packId)
        assertEquals(cp.id, repo.getPackById(packId)?.classId)

        // Order lock rejects addWordsToPack and updatePackPreservingProgress
        assertFailsWith<IllegalStateException> {
            repo.addWordsToPack(packId, listOf(PackPreviewItem("gamma", "gamma", "gama")))
        }
        assertFailsWith<IllegalStateException> {
            repo.updatePackPreservingProgress(packId, listOf(PackLine("gamma", "gama")))
        }

        val r1 = StudentResult(cp.id, "7", 2, 1, 3, 1, listOf(1))
        val r2 = StudentResult(cp.id, "7", 2, 2, 5, 1, emptyList())
        assertNotNull(repo.saveScannedStudentResult(packId, ClassQr.encodeResult(r1), now = 100L))
        assertNotNull(repo.saveScannedStudentResult(packId, ClassQr.encodeResult(r2), now = 200L))
        val stored = repo.getClassResultsOnce(cp.id)
        assertEquals(1, stored.size)
        assertEquals(ClassQr.encodeResult(r2), stored.first().payload)

        // Backup must never contain student class_results payloads
        val json = BackupManager.exportJson(
            words = emptyList(),
            reviews = emptyList(),
            now = 300L,
            packs = repo.exportPacksForBackup()
        )
        assertFalse(json.contains("VBR1|"))
        assertFalse(json.contains("class_results"))

        repo.deletePack(packId)
        assertTrue(repo.getClassResultsOnce(cp.id).isEmpty())
    }

    private fun decodeMatrixWithZxing(matrix: QrMatrix, modulePx: Int, quiet: Int, normalOnly: Boolean = false): String? {
        val side = (matrix.size + quiet * 2) * modulePx
        val pixels = IntArray(side * side) { 0xFFFFFFFF.toInt() }
        for (y in 0 until matrix.size) {
            for (x in 0 until matrix.size) {
                if (!matrix.get(x, y)) continue
                for (dy in 0 until modulePx) {
                    val py = (y + quiet) * modulePx + dy
                    val rowOff = py * side
                    for (dx in 0 until modulePx) {
                        pixels[rowOff + (x + quiet) * modulePx + dx] = 0xFF000000.toInt()
                    }
                }
            }
        }
        if (!normalOnly) return QrImageDecoder.decodeRgb(side, side, pixels)
        val source = com.google.zxing.RGBLuminanceSource(side, side, pixels)
        val hints = mapOf(
            com.google.zxing.DecodeHintType.CHARACTER_SET to "UTF-8",
            com.google.zxing.DecodeHintType.TRY_HARDER to true,
            com.google.zxing.DecodeHintType.POSSIBLE_FORMATS to listOf(com.google.zxing.BarcodeFormat.QR_CODE)
        )
        return runCatching {
            com.google.zxing.qrcode.QRCodeReader()
                .decode(com.google.zxing.BinaryBitmap(com.google.zxing.common.HybridBinarizer(source)), hints)
                .text
        }.getOrNull()
    }

    private class Stage5MemoryPackStore : PackStore {
        private val packs = MutableStateFlow<List<Pack>>(emptyList())
        private val words = MutableStateFlow<List<PackWord>>(emptyList())
        private val reviews = MutableStateFlow<List<PackReview>>(emptyList())
        private val results = MutableStateFlow<List<ClassResultRecord>>(emptyList())
        private var nextPackId = 1L
        private var nextWordId = 1L
        private var nextRevId = 1L

        override fun observePacks(): Flow<List<Pack>> = packs
        override fun observePackWords(packId: Long): Flow<List<PackWord>> = words.map { l -> l.filter { it.packId == packId } }
        override fun observeAllPackWords(): Flow<List<PackWord>> = words
        override fun observePackReviewDays(): Flow<List<String>> = MutableStateFlow(emptyList())
        override suspend fun getPacksOnce(): List<Pack> = packs.value
        override suspend fun getPackById(id: Long): Pack? = packs.value.firstOrNull { it.id == id }
        override suspend fun findPackByName(name: String): Pack? = packs.value.firstOrNull { it.name == name }
        override suspend fun insertPack(pack: Pack): Long {
            val id = nextPackId++
            packs.update { it + pack.copy(id = id) }
            return id
        }
        override suspend fun updatePackName(packId: Long, name: String) {
            packs.update { l -> l.map { if (it.id == packId) it.copy(name = name) else it } }
        }
        override suspend fun deletePackCascade(packId: Long) {
            val cid = packs.value.firstOrNull { it.id == packId }?.classId.orEmpty()
            if (cid.isNotBlank()) deleteClassResults(cid)
            val wids = words.value.filter { it.packId == packId }.map { it.id }.toSet()
            reviews.update { l -> l.filterNot { it.packWordId in wids } }
            words.update { l -> l.filterNot { it.packId == packId } }
            packs.update { l -> l.filterNot { it.id == packId } }
        }
        override suspend fun getPackWordsOnce(packId: Long): List<PackWord> = words.value.filter { it.packId == packId }
        override suspend fun getPackWordById(id: Long): PackWord? = words.value.firstOrNull { it.id == id }
        override suspend fun findPackWordByKey(packId: Long, wordKey: String): PackWord? =
            words.value.firstOrNull { it.packId == packId && it.wordKey == wordKey }
        override suspend fun insertPackWord(word: PackWord): Long {
            val id = nextWordId++
            words.update { it + word.copy(id = id) }
            return id
        }
        override suspend fun insertPackWords(words: List<PackWord>) {
            words.forEach { insertPackWord(it) }
        }
        override suspend fun updatePackWord(word: PackWord) {
            words.update { l -> l.map { if (it.id == word.id) word else it } }
        }
        override suspend fun deletePackWordById(id: Long) {
            words.update { l -> l.filterNot { it.id == id } }
        }
        override suspend fun resetPackProgress(packId: Long, now: Long) = Unit
        override suspend fun insertPackReview(review: PackReview): Long {
            val id = nextRevId++
            reviews.update { it + review.copy(id = id) }
            return id
        }
        override suspend fun getAllPackReviewsOnce(): List<PackReview> = reviews.value
        override suspend fun getPackReviewsForPackOnce(packId: Long): List<PackReview> = reviews.value
        override suspend fun countMatchingPackReview(packWordId: Long, reviewedAt: Long): Int =
            reviews.value.count { it.packWordId == packWordId && it.reviewedAt == reviewedAt }
        override fun observeClassResults(classId: String): Flow<List<ClassResultRecord>> =
            results.map { l -> l.filter { it.classId == classId } }
        override suspend fun getClassResultsOnce(classId: String): List<ClassResultRecord> =
            results.value.filter { it.classId == classId }
        override suspend fun upsertClassResult(record: ClassResultRecord) {
            results.update { l -> l.filterNot { it.classId == record.classId && it.number == record.number } + record }
        }
        override suspend fun deleteClassResults(classId: String) {
            results.update { l -> l.filterNot { it.classId == classId } }
        }
        override suspend fun updatePackClassId(packId: Long, classId: String) {
            packs.update { l -> l.map { if (it.id == packId) it.copy(classId = classId) else it } }
        }
    }
}
