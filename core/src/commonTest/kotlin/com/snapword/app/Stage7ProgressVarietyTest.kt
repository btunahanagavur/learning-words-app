package com.snapword.app

import com.snapword.app.data.local.ReviewRecord
import com.snapword.app.data.remote.GeminiTranslator
import com.snapword.app.domain.Badges
import com.snapword.app.domain.DashboardStats
import com.snapword.app.domain.DayTotal
import com.snapword.app.domain.ExamplePair
import com.snapword.app.domain.Progress
import com.snapword.app.domain.ProgressAnalytics
import com.snapword.app.domain.ShareCardContent
import com.snapword.app.domain.ShareCardType
import com.snapword.app.domain.Streak
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.markedLearned
import com.snapword.app.domain.study.QuestionFactory
import com.snapword.app.domain.study.StoryPlan
import com.snapword.app.domain.study.StoryPlanner
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class Stage7ProgressVarietyTest {

    @Test
    fun streakAndPeriodComparisonsMatchSpecIncludingFreezes() {
        val t0 = LocalDate(2026, 12, 29)
        fun d(vararg ago: Int) = ago.map { DayTotal(t0.minus(it, DateTimeUnit.DAY), 10, 8) }
        fun s(vararg ago: Int) = Progress.streak(d(*ago), t0)

        assertEquals(Streak(0, 0, 0, false), s())
        assertEquals(Streak(3, 3, 0, true), s(0, 1, 2))
        assertEquals(3, s(1, 2, 3).current)
        assertEquals(0, s(2, 3, 4).current)
        // 7 active days (2..8) earn 1 freeze which covers missed day 1 -> streak continues to 8
        assertEquals(8, s(0, 2, 3, 4, 5, 6, 7, 8).current)
        // Fewer than 5 answers does NOT keep streak alive
        assertEquals(0, Progress.streak(listOf(DayTotal(t0, 4, 4)), t0).current)
        assertEquals(20 to 20, Progress.compareWeek(d(0, 1, 7, 8, 9), t0))
        assertEquals(
            5 to 7,
            Progress.compareMonth(
                listOf(DayTotal(LocalDate(2026, 3, 31), 5, 5), DayTotal(LocalDate(2026, 2, 28), 7, 7)),
                LocalDate(2026, 3, 31)
            )
        )
    }

    @Test
    fun manualMarkedLearnedExcludedFromBadgesAndNewlyEarnedDetectsLevelUp() {
        val today = LocalDate(2026, 12, 29)
        val manual = WordEntry(id = 1L, word = "manual", turkish = "elle").markedLearned(1000L)
        val rescued = WordEntry(
            id = 2L,
            word = "catalyst",
            turkish = "katalizör",
            learned = true,
            lastReviewedAt = 2000L,
            correctCount = 2,
            wrongCount = 3,
            tags = "yazarken"
        )
        val reviews = listOf(
            ReviewRecord(wordId = 2L, reviewedAt = 2000L, correct = true, prevInterval = 35, undone = false)
        )
        val facts = ProgressAnalytics.computeFacts(
            words = listOf(manual, rescued),
            reviews = reviews,
            days = listOf(DayTotal(today, 6, 5)),
            today = today,
            fieldByWord = mapOf("catalyst" to listOf("kimya")),
            trapWords = setOf("catalyst"),
            legacyBestStreak = 12
        )
        assertEquals(1, facts.learned) // manual excluded!
        assertEquals(1, facts.rescued)
        assertEquals(1, facts.writtenWords)
        assertEquals(1, facts.trapsLearned)
        assertEquals(35, facts.longestMemoryDays)
        assertEquals(12, facts.bestStreak)
        assertEquals("kimya", facts.topField)

        val before = Badges.evaluate(facts.copy(rescued = 0, bestStreak = 0, longestMemoryDays = 0))
        val after = Badges.evaluate(facts)
        val earned = Badges.newlyEarned(before, after).map { it.id }.toSet()
        assertTrue("rescue" in earned && "memory" in earned && "streak" in earned)
    }

    @Test
    fun shareCardOmitsWordsByDefaultAndIncludesOnlyWhenOptedIn() {
        val stats = DashboardStats(streak = 7, bestStreak = 12, freezesLeft = 1, weekCurrent = 40, weekPrevious = 30)
        val hidden = ShareCardContent.fromStats(
            type = ShareCardType.WEEKLY,
            stats = stats,
            badges = emptyList(),
            includeWords = false,
            sampleWords = listOf("secret", "private")
        )
        assertTrue(hidden.optionalWords.isEmpty())

        val shown = ShareCardContent.fromStats(
            type = ShareCardType.WEEKLY,
            stats = stats,
            badges = emptyList(),
            includeWords = true,
            sampleWords = listOf("resilient", "catalyst")
        )
        assertEquals(listOf("resilient", "catalyst"), shown.optionalWords)
    }

    @Test
    fun storyPlannerGeneratesHighVarietyWithoutConsecutiveGenreRepeats() {
        val rng = Random(42)
        val recent = mutableListOf<StoryPlan>()
        repeat(200) {
            val plan = StoryPlanner.next(setOf("kimya"), recent, rng)
            if (recent.isNotEmpty()) {
                assertNotEquals(recent.last().genre, plan.genre)
            }
            recent.add(plan)
        }
        assertTrue(recent.map { it.key }.distinct().size >= 180)
        assertEquals(recent.first(), StoryPlan.fromKey(recent.first().key))
    }

    @Test
    fun questionFactoryRotatesClozeSentenceAndGeminiParses4ExamplesAnd3StoryQuestions() {
        val entry = WordEntry(
            id = 10L,
            word = "apply",
            turkish = "başvurmak",
            srsInterval = 6,
            srsReps = 2,
            exampleEn = "You should apply today.\nThey apply new rules."
        )
        val factory = QuestionFactory(
            pool = listOf(entry),
            typingEnabled = true,
            random = Random(1),
            extraExamplesProvider = { listOf(ExamplePair("Please apply before Friday.", "Cumadan önce başvur.")) }
        )
        val q1 = factory.create(entry)
        val q2 = factory.create(entry)
        assertTrue(q1.cloze != null && q2.cloze != null)
        assertNotEquals(q1.cloze!!.masked, q2.cloze!!.masked)

        val fourExJson = """{
            "word":"apply","turkish":"başvurmak",
            "examples":[
                {"en":"e1","tr":"t1"},{"en":"e2","tr":"t2"},
                {"en":"e3","tr":"t3"},{"en":"e4","tr":"t4"},
                {"en":"e5","tr":"t5"}
            ]
        }"""
        val parsedWord = GeminiTranslator.parseResult(fourExJson, "apply")
        assertEquals(4, parsedWord.exampleEn.lines().size)

        val storyJson = """{
            "title":"Night Lab","storyEn":"Text with apply and catalyst.","storyTr":"Metin.",
            "questions":[
                {"prompt":"Q1","options":["apply","run"],"answerIndex":0},
                {"prompt":"Q2","options":["a","b","c"],"answerIndex":2},
                {"prompt":"Q3","options":["x","y"],"answerIndex":1}
            ]
        }"""
        val parsedStory = GeminiTranslator.parseStoryResult(storyJson)
        assertEquals(3, parsedStory.questions.size)
        assertEquals(2, parsedStory.questions[1].answerIndex)
        val prompt = GeminiTranslator.buildStoryPrompt(
            listOf("apply", "catalyst"),
            "B1",
            StoryPlan("mystery", "a chemistry lab after midnight", "someone keeps a surprising secret", "first person")
        )
        assertTrue(prompt.contains("Genre: mystery. Setting: a chemistry lab after midnight."))
    }
}
