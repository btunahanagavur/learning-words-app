package com.snapword.app

import com.snapword.app.data.local.ReviewRecord
import com.snapword.app.domain.PackWord
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.duel.DuelOutcome
import com.snapword.app.domain.duel.DuelResult
import com.snapword.app.domain.duel.WordDuel
import com.snapword.app.domain.study.AudioPhase
import com.snapword.app.domain.study.AudioStudyConfig
import com.snapword.app.domain.study.AudioStudyController
import com.snapword.app.domain.study.AudioStudyPlanner
import com.snapword.app.domain.study.BestStudyHour
import com.snapword.app.domain.study.PackExamConfig
import com.snapword.app.domain.study.PackExamEngine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.ExperimentalTime

class Stage10FeaturesTest {

    private val samplePairs = listOf(
        "ubiquitous" to "her yerde bulunan",
        "mitigate" to "hafifletmek, azaltmak",
        "coherent" to "tutarlı, mantıklı",
        "deteriorate" to "kötüleşmek, bozulmak",
        "lucid" to "açık, anlaşılır",
        "pragmatic" to "gerçekçi, faydacı",
        "resilient" to "dayanıklı, esnek",
        "tentative" to "geçici, kesin olmayan",
        "ambiguous" to "belirsiz, muğlak",
        "allocate" to "tahsis etmek, ayırmak",
        "subsequent" to "sonraki, izleyen",
        "prevail" to "galip gelmek, baskın olmak"
    )

    @Test
    fun wordDuelRoundTripsAndFitsQrBudget() {
        val duel = WordDuel.createFromWords(
            entries = samplePairs,
            title = "Haftalık Düello",
            creatorName = "Ayşe",
            questionCount = 10,
            trapProvider = { w -> if (w == "lucid") "parlak" else null },
            random = Random(42)
        )
        assertNotNull(duel)
        assertEquals(10, duel.questions.size)
        val withCreator = duel.copy(creatorCorrect = 8, creatorDurationSec = 47)
        val encoded = WordDuel.encodeChallenge(withCreator)
        assertTrue(encoded.encodeToByteArray().size <= 1_100, "Encoded size=${encoded.encodeToByteArray().size}")

        val decoded = WordDuel.decodeChallenge(encoded)
        assertNotNull(decoded)
        assertEquals(duel.id, decoded.id)
        assertEquals("Haftalık Düello", decoded.title)
        assertEquals("Ayşe", decoded.creatorName)
        assertEquals(8, decoded.creatorCorrect)
        assertEquals(47, decoded.creatorDurationSec)
        assertEquals(10, decoded.questions.size)

        // Tampered word breaks FNV-1a id check
        val tampered = encoded.replace(duel.questions.first().word, "hackedword")
        assertNull(WordDuel.decodeChallenge(tampered))
        assertNull(WordDuel.decodeChallenge("VBP1|bad|1|1|x\na\tb"))
    }

    @Test
    fun wordDuelResultRoundTripAndComparison() {
        val resA = DuelResult(duelId = "abc123", playerName = "Ali", correct = 8, total = 10, durationSec = 55, wrongIndices = listOf(1, 4))
        val enc = WordDuel.encodeResult(resA)
        val dec = WordDuel.decodeResult(enc, expectedDuelId = "abc123")
        assertEquals(resA, dec)
        assertNull(WordDuel.decodeResult(enc, expectedDuelId = "other99"))

        val winByScore = WordDuel.compare(resA, resA.copy(playerName = "Veli", correct = 7, durationSec = 20))
        assertEquals(DuelOutcome.WIN, winByScore?.outcome)

        val winByTime = WordDuel.compare(resA, resA.copy(playerName = "Veli", correct = 8, durationSec = 65))
        assertEquals(DuelOutcome.WIN, winByTime?.outcome)

        val lossByTime = WordDuel.compare(resA, resA.copy(playerName = "Veli", correct = 8, durationSec = 40))
        assertEquals(DuelOutcome.LOSS, lossByTime?.outcome)

        val draw = WordDuel.compare(resA, resA.copy(playerName = "Veli", correct = 8, durationSec = 55))
        assertEquals(DuelOutcome.DRAW, draw?.outcome)

        assertNull(WordDuel.compare(resA, resA.copy(duelId = "diff1")))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun audioStudyControllerCyclesPausesSkipsAndFinishes() {
        val scheduler = TestCoroutineScheduler()
        val dispatcher = StandardTestDispatcher(scheduler)
        runTest(dispatcher) {
            val spokenEn = mutableListOf<String>()
            val spokenTr = mutableListOf<String>()
            var stops = 0

            val words = listOf(
                WordEntry(id = 1, word = "learned", turkish = "öğrenilmiş", learned = true, dueAt = 100L),
                WordEntry(id = 2, word = "due", turkish = "tekrar zamanı", learned = false, dueAt = 50L),
                WordEntry(id = 3, word = "future", turkish = "gelecek", learned = false, dueAt = 5000L)
            )
            val cards = AudioStudyPlanner.selectFromWords(words, now = 100L)
            assertEquals(listOf("due", "future", "learned"), cards.map { it.word })

            val controller = AudioStudyController(
                scope = backgroundScope,
                speakEn = { spokenEn += it },
                speakTr = { spokenTr += it },
                stopSpeech = { stops++ },
                tickDelayMs = 1_000L
            )
            controller.start(
                cards = cards,
                config = AudioStudyConfig(durationMinutes = 1, thinkPauseSeconds = 2, betweenCardsSeconds = 1),
                sourceLabel = "Defter"
            )
            runCurrent()
            assertEquals(AudioPhase.THINKING, controller.state.value.phase)
            assertEquals(listOf("due"), spokenEn)

            advanceTimeBy(2_000L)
            runCurrent()
            assertEquals(listOf("tekrar zamanı"), spokenTr)
            assertEquals(1, controller.state.value.completedCards)

            controller.pause()
            assertEquals(AudioPhase.PAUSED, controller.state.value.phase)
            val stopCountBeforeResume = stops
            assertTrue(stopCountBeforeResume >= 1)

            controller.resume()
            runCurrent()
            assertEquals(AudioPhase.THINKING, controller.state.value.phase)

            controller.skipNext()
            runCurrent()
            assertEquals("future", controller.state.value.currentCard?.word)

            advanceTimeBy(60_000L)
            runCurrent()
            assertEquals(AudioPhase.FINISHED, controller.state.value.phase)
        }
    }

    @OptIn(ExperimentalTime::class)
    @Test
    fun bestStudyHourUsesEmpiricalBayesAndExcludesUndone() {
        val tz = TimeZone.UTC
        fun at(dayOffset: Int, hour: Int): Long =
            LocalDateTime(2026, 12, (20 - dayOffset).coerceAtLeast(1), hour, 15, 0)
                .toInstant(tz)
                .toEpochMilliseconds()

        val now = at(0, 23)
        // Insufficient data (<20)
        val tiny = (0 until 10).map { ReviewRecord(wordId = 1, reviewedAt = at(1, 9), correct = true) }
        val tinyReport = BestStudyHour.compute(tiny, now, timeZone = tz)
        assertFalse(tinyReport.hasEnoughData)

        // Hour 20 has 12/12? No, make hour 20: 15/16 (93.75%), hour 8: 5/5 (100% small sample), hour 14: 2/10 (20%)
        // With globalAcc ~ 22/31 = 0.71, prior=5:
        // hour 20: (15 + 3.55) / 21 = 0.883
        // hour 8:  (5 + 3.55) / 10  = 0.855 -> Empirical Bayes correctly picks hour 20!
        val reviews = mutableListOf<ReviewRecord>()
        repeat(15) { reviews += ReviewRecord(wordId = 1, reviewedAt = at(it % 5, 20), correct = true) }
        reviews += ReviewRecord(wordId = 1, reviewedAt = at(2, 20), correct = false)
        repeat(5) { reviews += ReviewRecord(wordId = 2, reviewedAt = at(it % 5, 8), correct = true) }
        repeat(2) { reviews += ReviewRecord(wordId = 3, reviewedAt = at(it, 14), correct = true) }
        repeat(8) { reviews += ReviewRecord(wordId = 3, reviewedAt = at(it % 4, 14), correct = false) }
        // Undone & out-of-window should be ignored
        repeat(10) { reviews += ReviewRecord(wordId = 4, reviewedAt = at(0, 3), correct = true, undone = true) }
        repeat(10) { reviews += ReviewRecord(wordId = 4, reviewedAt = now - 120 * Srs.DAY_MS, correct = true) }

        val report = BestStudyHour.compute(reviews, now, timeZone = tz)
        assertTrue(report.hasEnoughData)
        assertEquals(31, report.totalReviewsAnalyzed)
        assertEquals(20, report.bestHour)
        assertEquals(20, report.windowStartHour)
        assertEquals(22, report.windowEndHour)
        assertEquals("20:00", BestStudyHour.formatHour(20))
    }

    @Test
    fun packExamGeneratesAndGradesProperly() {
        val packWords = samplePairs.mapIndexed { idx, (w, m) ->
            PackWord(id = idx + 1L, packId = 99L, word = w, meaning = m, position = idx)
        }
        val questions = PackExamEngine.generate(
            words = packWords,
            config = PackExamConfig(questionCount = 6, timeLimitMinutes = 5, useTraps = true),
            trapProvider = { w -> if (w == "lucid") "parlak" else null },
            random = Random(7)
        )
        assertEquals(6, questions.size)
        questions.forEach { q ->
            assertEquals(4, q.options.size)
            assertTrue(q.correctMeaning in q.options)
            assertEquals(4, q.options.distinct().size)
        }

        val answers = mapOf(
            0 to questions[0].correctMeaning,
            1 to questions[1].correctMeaning,
            2 to questions[2].options.first { it != questions[2].correctMeaning }
        )
        val report = PackExamEngine.grade("YDS", questions, answers, elapsedSeconds = 120, timedOut = false)
        assertEquals(6, report.totalQuestions)
        assertEquals(3, report.answered)
        assertEquals(2, report.correct)
        assertEquals(1, report.wrong)
        assertEquals(3, report.blank)
        assertEquals(33, report.scorePct)
        assertEquals(4, report.wrongWords.size)
    }

    @Test
    fun randomDuelWordsFiltersByDifficulty() {
        var capturedSql = ""
        val fakeExec = object : com.snapword.app.data.local.DictionarySqlExecutor {
            override fun <T> query(
                sql: String,
                args: Array<String>,
                mapper: (com.snapword.app.data.local.DictionaryRow) -> T
            ): List<T> {
                capturedSql = sql
                if (sql.contains("duel_words")) return emptyList()
                val rows = listOf(
                    "lucid" to "açık, berrak",
                    "two words" to "iki kelime",
                    "resilient" to "dayanıklı"
                )
                return rows.map { (w, m) ->
                    mapper(object : com.snapword.app.data.local.DictionaryRow {
                        override fun getString(index: Int): String = if (index == 0) w else m
                    })
                }
            }
        }
        val dq = com.snapword.app.data.local.DictionaryQueries(fakeExec)
        val easy = dq.randomDuelWords(com.snapword.app.domain.duel.DuelDifficulty.EASY, limit = 10)
        assertTrue(capturedSql.contains("BETWEEN 3 AND 6"))
        assertEquals(listOf("lucid" to "açık, berrak", "resilient" to "dayanıklı"), easy)
        val hard = dq.randomDuelWords(com.snapword.app.domain.duel.DuelDifficulty.HARD, limit = 10)
        assertTrue(capturedSql.contains("BETWEEN 9 AND 16"))
        assertEquals(2, hard.size)
    }

    @Test
    fun duelWordsAndRandomDuelWordsPreferCuratedPool() {
        var lastSql = ""
        val fakeExec = object : com.snapword.app.data.local.DictionarySqlExecutor {
            override fun <T> query(
                sql: String,
                args: Array<String>,
                mapper: (com.snapword.app.data.local.DictionaryRow) -> T
            ): List<T> {
                lastSql = sql
                if (!sql.contains("duel_words")) return emptyList()
                val rows = listOf(
                    "accept" to "kabul etmek",
                    "refuse" to "reddetmek",
                    "invite" to "davet etmek",
                    "trust" to "güvenmek"
                )
                return rows.map { (w, m) ->
                    mapper(object : com.snapword.app.data.local.DictionaryRow {
                        override fun getString(index: Int): String = if (index == 0) w else m
                    })
                }
            }
        }
        val dq = com.snapword.app.data.local.DictionaryQueries(fakeExec)
        assertEquals(4, dq.duelWords(1).size)
        assertTrue(lastSql.contains("FROM duel_words WHERE level = ?"))
        val picked = dq.randomDuelWords(com.snapword.app.domain.duel.DuelDifficulty.EASY, limit = 10)
        assertEquals(4, picked.size)
        assertTrue(lastSql.contains("FROM duel_words WHERE level = ?"))
    }

    @Test
    fun wordDuelEncodesIntoValidQrAndDecodesBack() {
        val duel = WordDuel.createFromWords(
            entries = samplePairs,
            title = "Türkçe Düello",
            creatorName = "Öğretmen",
            questionCount = 10,
            random = Random(7)
        )
        assertNotNull(duel)
        assertEquals(10, duel.questions.size)
        val payload = WordDuel.encodeChallenge(duel)
        val matrix = com.snapword.app.domain.classroom.QrEncoder.encode(payload)
        assertTrue(matrix.size >= 21)
        val decoded = WordDuel.decodeChallenge(payload)
        assertNotNull(decoded)
        assertEquals(duel.id, decoded.id)
        assertEquals(10, decoded.questions.size)
    }
}
