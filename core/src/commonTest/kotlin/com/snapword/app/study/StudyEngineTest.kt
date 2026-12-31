package com.snapword.app.study

import com.snapword.app.domain.Srs
import com.snapword.app.domain.TurkishRanker
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.study.AnswerChecker
import com.snapword.app.domain.study.ClozeBuilder
import com.snapword.app.domain.study.QuestionFactory
import com.snapword.app.domain.study.QuestionKind
import com.snapword.app.domain.study.SessionPlanner
import com.snapword.app.domain.study.StudyMode
import com.snapword.app.domain.study.Verdict
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.Test
import kotlin.random.Random

class StudyEngineTest {
    private val now = 1_800_000_000_000L

    private fun word(
        id: Long, word: String, tr: String, interval: Int = 0, reps: Int = 0, seen: Boolean = reps > 0,
        context: String = "", exampleEn: String = "", exampleTr: String = "", pos: String = "", lookups: Int = 1
    ) = WordEntry(
        id = id, word = word, turkish = tr, srsInterval = interval, srsReps = reps, partOfSpeech = pos,
        lastReviewedAt = if (seen) now - Srs.DAY_MS else 0L, contextSentence = context, exampleEn = exampleEn,
        exampleTr = exampleTr, dueAt = now - 1000 - id, createdAt = now - id, updatedAt = now, lookupCount = lookups
    )

    private val pool = listOf(
        word(1, "resilient", "dayanıklı, dirençli", pos = "sıfat"),
        word(2, "sturdy", "sağlam, dayanıklı", pos = "sıfat"),
        word(3, "vivid", "canlı, parlak", pos = "sıfat"),
        word(4, "anchor", "çapa", pos = "isim"),
        word(5, "borrow", "ödünç almak", pos = "fiil"),
        word(6, "shallow", "sığ", pos = "sıfat")
    )

    // --- Boşluk doldurma ---
    @Test fun clozePrefersUsersOwnSentenceAndFindsInflectedForm() {
        val c = ClozeBuilder.build(word(1, "run", "koşmak", context = "I was running late again", exampleEn = "I run daily now."))!!
        assertEquals("I was _____ late again", c.masked)
        assertEquals("running", c.surface)
        assertTrue(c.fromUser)
    }

    @Test fun clozeFallsBackToExampleWithItsTranslation() {
        val c = ClozeBuilder.build(
            word(1, "take", "almak", context = "tamam görüşürüz", exampleEn = "Hello.\nShe took the last train.", exampleTr = "Merhaba.\nSon trene bindi.")
        )!!
        assertEquals("She _____ the last train.", c.masked)
        assertEquals("Son trene bindi.", c.translation)
        assertFalse(c.fromUser)
    }

    @Test fun clozeHidesEveryOccurrenceAndPhrases() {
        assertEquals("_____ now or _____ later", ClozeBuilder.mask("Go now or go later", "go")!!.first)
        assertEquals("They _____ too early", ClozeBuilder.mask("They gave up too early", "give up")!!.first)
        assertEquals("He _____ very hard", ClozeBuilder.mask("He studied very hard", "study")!!.first)
    }

    @Test fun clozeRejectsPartialMatchesAndTooShortSentences() {
        assertNull(ClozeBuilder.mask("The article is good", "art"))
        assertNull(ClozeBuilder.mask("Run!", "run"))
        assertNull(ClozeBuilder.build(word(1, "run", "koşmak")))
    }

    // --- Yazılan cevap ---
    @Test fun answerIgnoresCaseArticlesAndTurkishKeyboard() {
        assertEquals(Verdict.CORRECT, AnswerChecker.check(" Resılıent ", listOf("resilient")))
        assertEquals(Verdict.CORRECT, AnswerChecker.check("İmportant", listOf("important")))
        assertEquals(Verdict.CORRECT, AnswerChecker.check("to borrow", listOf("borrow")))
        assertEquals(Verdict.CORRECT, AnswerChecker.check("don’t", listOf("don't")))
    }

    @Test fun answerToleratesTyposButNotOtherRealWords() {
        assertEquals(Verdict.TYPO, AnswerChecker.check("resileint", listOf("resilient")))
        assertEquals(Verdict.TYPO, AnswerChecker.check("borow", listOf("borrow")))
        assertEquals(Verdict.WRONG, AnswerChecker.check("form", listOf("from"), setOf("form", "from")))
        assertEquals(Verdict.WRONG, AnswerChecker.check("cat", listOf("cut")))
        assertEquals(Verdict.WRONG, AnswerChecker.check("  ", listOf("cut")))
    }

    // --- Soru seçimi ---
    @Test fun kindGetsHarderAsWordMatures() {
        val f = QuestionFactory(pool, random = Random(1))
        fun kind(interval: Int, reps: Int, ctx: String = "") =
            f.create(word(1, "resilient", "dayanıklı, dirençli", interval, reps, context = ctx)).kind
        val ctx = "Kids are more resilient than adults"
        assertEquals(QuestionKind.MEANING_CHOICE, kind(0, 0))
        assertEquals(QuestionKind.WORD_CHOICE, kind(1, 1))
        assertEquals(QuestionKind.CLOZE_CHOICE, kind(3, 2, ctx))
        assertEquals(QuestionKind.TYPE_CLOZE, kind(8, 3, ctx))
        assertEquals(QuestionKind.TYPE_WORD, kind(8, 3))
        assertEquals(QuestionKind.TYPE_WORD, kind(30, 4, ctx))
    }

    @Test fun typingCanBeTurnedOff() {
        val f = QuestionFactory(pool, typingEnabled = false, random = Random(1))
        assertEquals(QuestionKind.WORD_CHOICE, f.create(word(1, "resilient", "dayanıklı", 30, 5)).kind)
    }

    @Test fun studyModeRespectsAllFiveModes() {
        val ctx = "Kids are more resilient than adults"
        val mature = word(1, "resilient", "dayanıklı, dirençli", 10, 3, context = ctx)
        val fresh = word(1, "resilient", "dayanıklı, dirençli", 0, 0, context = ctx)

        assertEquals(QuestionKind.MEANING_CHOICE, QuestionFactory(pool, studyMode = StudyMode.MIXED, random = Random(1)).create(fresh).kind)
        assertEquals(QuestionKind.TYPE_CLOZE, QuestionFactory(pool, studyMode = StudyMode.MIXED, random = Random(1)).create(mature).kind)

        val quizKind = QuestionFactory(pool, studyMode = StudyMode.QUIZ, random = Random(2)).create(mature).kind
        assertTrue(quizKind == QuestionKind.MEANING_CHOICE || quizKind == QuestionKind.WORD_CHOICE)
        assertEquals(QuestionKind.MEANING_CHOICE, QuestionFactory(pool, studyMode = StudyMode.QUIZ, random = Random(2)).create(fresh).kind)

        assertEquals(QuestionKind.TYPE_CLOZE, QuestionFactory(pool, studyMode = StudyMode.CLOZE, random = Random(1)).create(mature).kind)
        assertEquals(QuestionKind.CLOZE_CHOICE, QuestionFactory(pool, studyMode = StudyMode.CLOZE, random = Random(1)).create(fresh).kind)

        assertEquals(QuestionKind.TYPE_CLOZE, QuestionFactory(pool, studyMode = StudyMode.TYPING, random = Random(1)).create(mature).kind)
        assertEquals(QuestionKind.TYPE_WORD, QuestionFactory(pool, studyMode = StudyMode.TYPING, random = Random(1)).create(word(1, "resilient", "dayanıklı", 10, 3)).kind)

        assertEquals(QuestionKind.SELF, QuestionFactory(pool, studyMode = StudyMode.CARDS, random = Random(1)).create(mature).kind)
        assertEquals(QuestionKind.SELF, QuestionFactory(pool, studyMode = StudyMode.CARDS, random = Random(1)).create(fresh).kind)
    }

    @Test fun choicesNeverContainASecondCorrectAnswer() {
        repeat(50) { seed ->
            val q = QuestionFactory(pool, random = Random(seed)).create(pool[0])
            assertEquals(4, q.options.size)
            assertEquals(4, q.options.toSet().size)
            assertTrue(q.correctOption in q.options)
            // "sturdy" de "dayanıklı" demek; şık olarak çıkmamalı
            assertFalse(q.options.any { it.startsWith("sağlam") })
        }
    }

    @Test fun smallNotebookFallsBackToSelfGrading() {
        assertEquals(QuestionKind.SELF, QuestionFactory(pool.take(3), random = Random(1)).create(pool[0]).kind)
    }

    // --- Oturum planı ---
    @Test fun planMixesReviewsWithLimitedNewWords() {
        val reviews = (1L..20L).map { word(it, "r$it", "a$it", 5, 3) }
        val fresh = (100L..160L).map { word(it, "n$it", "b$it", lookups = (it % 7).toInt()) }
        val plan = SessionPlanner.plan(reviews + fresh, now, newLeftToday = 5, size = 12)
        assertEquals(12, plan.size)
        assertEquals(4, plan.count { it.isNew })
        assertFalse(plan.first().isNew)
        assertTrue(plan.filter { it.isNew }.all { it.entry.lookupCount == 6 }, "En çok aranan yeni kelimeler önce gelmeli")
    }

    @Test fun backlogStopsNewWordsAndDailyLimitHolds() {
        assertEquals(0, SessionPlanner.counts(dueReviews = 24, unseen = 50, newLeftToday = 5, size = 12).fresh)
        assertEquals(0, SessionPlanner.counts(dueReviews = 3, unseen = 50, newLeftToday = -2, size = 12).fresh)
        val calm = SessionPlanner.counts(dueReviews = 0, unseen = 50, newLeftToday = 5, size = 12)
        assertEquals(5, calm.fresh)
        assertEquals(5, calm.total)
    }

    @Test fun planSkipsSuspendedAndFutureWords() {
        val plan = SessionPlanner.plan(
            listOf(pool[0].copy(suspended = true), pool[1].copy(dueAt = now + 1), pool[2]), now, 5, 12
        )
        assertEquals(listOf(3L), plan.map { it.entry.id })
    }

    @Test fun gradesFollowEffort() {
        assertEquals(Srs.Grade.AGAIN, SessionPlanner.gradeFor(Verdict.WRONG, usedHint = false))
        assertEquals(Srs.Grade.HARD, SessionPlanner.gradeFor(Verdict.CORRECT, usedHint = true))
        assertEquals(Srs.Grade.HARD, SessionPlanner.gradeFor(Verdict.TYPO, usedHint = false))
        assertEquals(Srs.Grade.GOOD, SessionPlanner.gradeFor(Verdict.CORRECT, usedHint = false))
        assertEquals(Srs.Grade.EASY, SessionPlanner.gradeFor(Verdict.CORRECT, usedHint = false, alreadyKnown = true))
    }

    // --- Türkçe arama ---
    @Test fun turkishRankerPutsPrimaryMeaningFirst() {
        val hits = listOf(
            Triple("crayon", "mum boya, kalem", true),
            Triple("item", "madde, kalem", true),
            Triple("pencil", "kurşun kalem, kalem", true),
            Triple("pen", "kalem", true),
            Triple("pen", "kalem", true)
        )
        val ranked = TurkishRanker.rank("Kalem", hits, 3, { it.first }, { it.second }, { it.third })
        assertEquals("pen", ranked.first().first)
        assertEquals(3, ranked.size)
        assertEquals(3, ranked.map { it.first }.toSet().size)
        assertNotNull(ranked.find { it.first == "item" })
    }
}
