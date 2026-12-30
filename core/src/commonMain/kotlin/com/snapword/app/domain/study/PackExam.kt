package com.snapword.app.domain.study

import com.snapword.app.domain.PackWord
import com.snapword.app.domain.SearchFold
import kotlin.math.roundToInt
import kotlin.random.Random

data class PackExamConfig(
    val questionCount: Int = 20,
    val timeLimitMinutes: Int = 10,
    val useTraps: Boolean = true
)

data class PackExamQuestion(
    val index: Int,
    val wordId: Long,
    val word: String,
    val correctMeaning: String,
    val options: List<String>,
    val trapHint: String? = null
)

data class PackExamReport(
    val packName: String,
    val totalQuestions: Int,
    val answered: Int,
    val correct: Int,
    val wrong: Int,
    val blank: Int,
    val scorePct: Int,
    val elapsedSeconds: Int,
    val timedOut: Boolean,
    val wrongWords: List<PackExamQuestion>
)

object PackExamEngine {
    const val MIN_WORDS = 4

    fun generate(
        words: List<PackWord>,
        config: PackExamConfig = PackExamConfig(),
        trapProvider: (String) -> String? = { null },
        random: Random = Random.Default
    ): List<PackExamQuestion> {
        val usable = words
            .filter { it.word.isNotBlank() && it.meaning.isNotBlank() }
            .distinctBy { SearchFold.normalizeKey(it.word) }
        if (usable.size < MIN_WORDS) return emptyList()

        val targetCount = config.questionCount.coerceIn(1, usable.size)
        val keysById = usable.associate { it.id to QuestionFactory.meaningKeys(it.meaning) }
        val chosen = usable.shuffled(random).take(targetCount)

        val out = ArrayList<PackExamQuestion>(chosen.size)
        for ((idx, item) in chosen.withIndex()) {
            val ownWordKey = SearchFold.normalizeKey(item.word)
            val ownKeys = keysById[item.id].orEmpty()
            val correct = QuestionFactory.shortMeaning(item.meaning)
            val distractors = usable
                .asSequence()
                .filter { it.id != item.id && SearchFold.normalizeKey(it.word) != ownWordKey }
                .filter { cand ->
                    val cKeys = keysById[cand.id].orEmpty()
                    cKeys.none { it in ownKeys } &&
                        SearchFold.fold(QuestionFactory.shortMeaning(cand.meaning)) != SearchFold.fold(correct)
                }
                .map { QuestionFactory.shortMeaning(it.meaning) }
                .toList()
                .shuffled(random)
                .distinctBy { SearchFold.fold(it) }
                .take(3)
                .toMutableList()
            if (distractors.size < 3) continue

            var trapUsed: String? = null
            if (config.useTraps) {
                val trap = trapProvider(item.word)?.trim()?.takeIf { it.isNotEmpty() }
                if (trap != null) {
                    val trapFold = SearchFold.fold(trap)
                    val collides = trapFold == SearchFold.fold(correct) || trapFold in ownKeys
                    val exists = distractors.any { SearchFold.fold(it) == trapFold }
                    if (!collides && !exists) {
                        distractors[distractors.lastIndex] = trap
                        trapUsed = trap
                    }
                }
            }
            out += PackExamQuestion(
                index = out.size,
                wordId = item.id,
                word = item.word.trim(),
                correctMeaning = correct,
                options = (distractors + correct).shuffled(random),
                trapHint = trapUsed
            )
        }
        return out
    }

    fun grade(
        packName: String,
        questions: List<PackExamQuestion>,
        answers: Map<Int, String>,
        elapsedSeconds: Int,
        timedOut: Boolean
    ): PackExamReport {
        val total = questions.size
        var correct = 0
        var wrong = 0
        var blank = 0
        val wrongWords = ArrayList<PackExamQuestion>()
        for (q in questions) {
            val picked = answers[q.index]
            when {
                picked.isNullOrBlank() -> {
                    blank++
                    wrongWords += q
                }
                picked == q.correctMeaning -> correct++
                else -> {
                    wrong++
                    wrongWords += q
                }
            }
        }
        val answered = correct + wrong
        val scorePct = if (total > 0) ((correct * 100.0) / total).roundToInt().coerceIn(0, 100) else 0
        return PackExamReport(
            packName = packName,
            totalQuestions = total,
            answered = answered,
            correct = correct,
            wrong = wrong,
            blank = blank,
            scorePct = scorePct,
            elapsedSeconds = elapsedSeconds.coerceAtLeast(0),
            timedOut = timedOut,
            wrongWords = wrongWords
        )
    }
}
