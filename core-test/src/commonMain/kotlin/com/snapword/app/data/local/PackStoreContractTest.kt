package com.snapword.app.data.local

import com.snapword.app.domain.Pack
import com.snapword.app.domain.PackReview
import com.snapword.app.domain.PackWord
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.WordEntry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.BeforeTest
import kotlin.test.Test

abstract class PackStoreContractTest {

    data class StorePair(val wordStore: WordStore, val packStore: PackStore)

    protected lateinit var pair: StorePair

    protected abstract fun createStores(): StorePair
    protected open fun closeStores(pair: StorePair) = Unit

    @BeforeTest
    fun setUpPackContract() {
        pair = createStores()
    }

    @AfterTest
    fun tearDownPackContract() {
        closeStores(pair)
    }

    @Test
    fun packCrudUniqueWordKeyAndCascadeDelete() = runBlocking {
        val ps = pair.packStore
        val now = 1_700_000_000_000L
        val packId = ps.insertPack(Pack(name = "Elektronik", srcLang = "en", dstLang = "tr", createdAt = now))
        assertTrue(packId > 0L)
        assertEquals("Elektronik", ps.getPackById(packId)?.name)
        assertNotNull(ps.findPackByName("Elektronik"))

        val w1Id = ps.insertPackWord(
            PackWord(
                packId = packId,
                position = 0,
                word = "Resistor",
                wordKey = SearchFold.normalizeKey("Resistor"),
                meaning = "direnç",
                dueAt = 0L
            )
        )
        assertTrue(w1Id > 0L)
        // Duplicate word_key in same pack should be ignored or rejected without corrupting rows
        runCatching {
            ps.insertPackWord(
                PackWord(
                    packId = packId,
                    position = 1,
                    word = "resistor",
                    wordKey = SearchFold.normalizeKey("resistor"),
                    meaning = "farklı",
                    dueAt = 0L
                )
            )
        }
        assertEquals(1, ps.getPackWordsOnce(packId).size)
        assertNotNull(ps.findPackWordByKey(packId, "resistor"))

        ps.insertPackReview(PackReview(packWordId = w1Id, reviewedAt = now, correct = true))
        assertEquals(1, ps.getAllPackReviewsOnce().size)
        assertEquals(1, ps.countMatchingPackReview(w1Id, now))
        assertTrue(ps.observePackReviewDays().first().isNotEmpty())

        ps.updatePackName(packId, "Temel Elektronik")
        assertEquals("Temel Elektronik", ps.getPackById(packId)?.name)

        ps.deletePackCascade(packId)
        assertNull(ps.getPackById(packId))
        assertTrue(ps.getPackWordsOnce(packId).isEmpty())
        assertTrue(ps.getAllPackReviewsOnce().isEmpty())
    }

    @Test
    fun resetPackProgressClearsSrsAndReviewsWithoutDeletingWords() = runBlocking {
        val ps = pair.packStore
        val now = 1_700_000_000_000L
        val packId = ps.insertPack(Pack(name = "Sınav", createdAt = now))
        val wid = ps.insertPackWord(
            PackWord(
                packId = packId,
                position = 0,
                word = "circuit",
                wordKey = "circuit",
                meaning = "devre",
                srsInterval = 21,
                srsReps = 4,
                dueAt = now + 86_400_000L,
                lastReviewedAt = now,
                learned = true,
                correctCount = 5,
                wrongCount = 1
            )
        )
        ps.insertPackReview(PackReview(packWordId = wid, reviewedAt = now, correct = true))

        ps.resetPackProgress(packId, now)

        val after = ps.getPackWordById(wid)!!
        assertEquals(0, after.srsInterval)
        assertEquals(0, after.srsReps)
        assertEquals(0L, after.lastReviewedAt)
        assertEquals(false, after.learned)
        assertEquals(0, after.correctCount)
        assertEquals(0, after.wrongCount)
        assertTrue(ps.getAllPackReviewsOnce().isEmpty())
    }

    @Test
    fun adding200WordPackDoesNotChangeNotebookCounts() = runBlocking {
        val ws = pair.wordStore
        val ps = pair.packStore
        val now = 1_700_000_000_000L

        repeat(19) { idx ->
            ws.insertWord(
                WordEntry(
                    word = "word$idx",
                    turkish = "anlam$idx",
                    createdAt = now,
                    updatedAt = now,
                    dueAt = now
                )
            )
        }
        assertEquals(19, ws.observeTotalCount().first())
        assertEquals(19, ws.observeDueCount(now).first())

        val packId = ps.insertPack(Pack(name = "200 Liste", createdAt = now))
        val bulk = (0 until 200).map { i ->
            PackWord(
                packId = packId,
                position = i,
                word = "packword$i",
                wordKey = "packword$i",
                meaning = "p_anlam$i",
                dueAt = 0L
            )
        }
        ps.insertPackWords(bulk)

        assertEquals(200, ps.getPackWordsOnce(packId).size)
        assertEquals(19, ws.observeTotalCount().first())
        assertEquals(19, ws.observeDueCount(now).first())
        assertEquals(0, ws.observeLearnedCount().first())
    }

    @Test
    fun examDateUpdateAndCountIntroducedSinceWorkAcrossStores() = runBlocking {
        val ps = pair.packStore
        val dayMs = 86_400_000L
        val todayStart = 1_700_000_000_000L
        val packId = ps.insertPack(Pack(name = "YDS Test", createdAt = todayStart - dayMs))
        val wToday = ps.insertPackWord(
            PackWord(packId = packId, position = 0, word = "alpha", wordKey = "alpha", meaning = "alfa")
        )
        val wYesterday = ps.insertPackWord(
            PackWord(packId = packId, position = 1, word = "beta", wordKey = "beta", meaning = "beta")
        )

        ps.updatePackExam(packId, examDay = 20_900L, examStartDay = 20_810L)
        val saved = ps.getPackById(packId)!!
        assertEquals(20_900L, saved.examDay)
        assertEquals(20_810L, saved.examStartDay)

        // wYesterday reviewed yesterday and again today -> NOT introduced today
        ps.insertPackReview(PackReview(packWordId = wYesterday, reviewedAt = todayStart - 3_600_000L, correct = true))
        ps.insertPackReview(PackReview(packWordId = wYesterday, reviewedAt = todayStart + 1_000L, correct = true))
        // wToday reviewed twice today -> counted once
        ps.insertPackReview(PackReview(packWordId = wToday, reviewedAt = todayStart + 2_000L, correct = false))
        ps.insertPackReview(PackReview(packWordId = wToday, reviewedAt = todayStart + 3_000L, correct = true))

        assertEquals(1, ps.countPackWordsIntroducedSince(packId, todayStart))

        ps.updatePackExam(packId, examDay = 0L, examStartDay = 0L)
        val cleared = ps.getPackById(packId)!!
        assertEquals(0L, cleared.examDay)
        assertEquals(0L, cleared.examStartDay)
    }

    @Test
    fun classResultsUpsertReplaceAndCascadeDeleteWorkAcrossStores() = runBlocking {
        val ps = pair.packStore
        val now = 1_700_000_000_000L
        val packId = ps.insertPack(Pack(name = "6-A Sınıfı", createdAt = now))
        val cid = "abc123def45"
        ps.updatePackClassId(packId, cid)
        assertEquals(cid, ps.getPackById(packId)?.classId)

        ps.upsertClassResult(com.snapword.app.domain.classroom.ClassResultRecord(cid, "12", "VBR1|$cid|12|5|2|6|1|0", now))
        ps.upsertClassResult(com.snapword.app.domain.classroom.ClassResultRecord(cid, "13", "VBR1|$cid|13|4|1|4|2|1", now + 10))
        // Replacing same student number keeps newest payload
        ps.upsertClassResult(com.snapword.app.domain.classroom.ClassResultRecord(cid, "12", "VBR1|$cid|12|5|4|8|1|", now + 20))

        val once = ps.getClassResultsOnce(cid)
        assertEquals(2, once.size)
        assertEquals("VBR1|$cid|12|5|4|8|1|", once.first { it.number == "12" }.payload)
        assertEquals(2, ps.observeClassResults(cid).first().size)

        ps.deletePackCascade(packId)
        assertTrue(ps.getClassResultsOnce(cid).isEmpty())
    }
}
