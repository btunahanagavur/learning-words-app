package com.snapword.app.domain.study

import com.snapword.app.domain.ExamplePair
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.WordEntry
import kotlin.random.Random

/** Kelimenin olgunluğuna göre soru tipi seçer ve çeldiricileri hazırlar. */
class QuestionFactory(
    private val pool: List<WordEntry>,
    private val typingEnabled: Boolean = true,
    private val random: Random = Random.Default,
    private val trapLookalikeProvider: (String) -> String? = { null },
    private val extraExamplesProvider: (String) -> List<ExamplePair> = { emptyList() },
    private val studyMode: StudyMode = StudyMode.MIXED
) {
    private val meaningKeys: Map<Long, Set<String>> = pool.associate { it.id to meaningKeys(it.turkish) }
    private val lastAskedMasked = HashMap<Long, String>()

    val knownWords: Set<String> = pool.mapTo(HashSet()) { AnswerChecker.normalize(it.word) }

    fun create(entry: WordEntry): Question {
        val cloze = ClozeBuilder.build(
            entry = entry,
            extraExamples = extraExamplesProvider(entry.word),
            avoidSentence = lastAskedMasked[entry.id]
        )
        if (cloze != null) lastAskedMasked[entry.id] = cloze.masked
        if (studyMode == StudyMode.CARDS) {
            return Question(entry = entry, kind = QuestionKind.SELF, cloze = cloze)
        }
        val wanted = pickKind(entry, cloze)
        if (wanted.isTyped) {
            return Question(
                entry = entry,
                kind = wanted,
                accepted = listOfNotNull(entry.word, cloze?.surface.takeIf { wanted == QuestionKind.TYPE_CLOZE }),
                cloze = cloze.takeIf { wanted == QuestionKind.TYPE_CLOZE }
            )
        }
        val others = distractors(entry)
        if (others.size < OPTION_COUNT - 1) return Question(entry = entry, kind = QuestionKind.SELF, cloze = cloze)

        val label: (WordEntry) -> String =
            if (wanted == QuestionKind.MEANING_CHOICE) { e -> shortMeaning(e.turkish) } else { e -> e.word }
        val correct = label(entry)
        val distractorLabels = others.map(label).toMutableList()
        if (wanted == QuestionKind.MEANING_CHOICE) {
            val trap = trapLookalikeProvider(entry.word)?.trim()?.takeIf { it.isNotBlank() }
            if (trap != null) {
                val trapFold = SearchFold.fold(trap)
                val ownKeys = meaningKeys(entry.turkish)
                val collidesWithCorrect = trapFold == SearchFold.fold(correct) || trapFold in ownKeys
                val alreadyPresent = distractorLabels.any { SearchFold.fold(it) == trapFold }
                if (!collidesWithCorrect && !alreadyPresent && distractorLabels.isNotEmpty()) {
                    distractorLabels[distractorLabels.lastIndex] = trap
                }
            }
        }
        return Question(
            entry = entry,
            kind = wanted,
            options = (distractorLabels + correct).shuffled(random),
            correctOption = correct,
            cloze = cloze.takeIf { wanted == QuestionKind.CLOZE_CHOICE }
        )
    }

    private fun pickKind(entry: WordEntry, cloze: Cloze?): QuestionKind {
        val typable = typingEnabled && entry.word.length <= MAX_TYPED_LENGTH
        val recognition = if (cloze != null) QuestionKind.CLOZE_CHOICE else QuestionKind.WORD_CHOICE
        return when (studyMode) {
            StudyMode.MIXED -> when {
                entry.srsReps == 0 || entry.srsInterval <= 0 -> QuestionKind.MEANING_CHOICE
                entry.srsInterval < TYPING_FROM_DAYS || !typable -> recognition
                entry.srsInterval < RECALL_FROM_DAYS && cloze != null -> QuestionKind.TYPE_CLOZE
                else -> QuestionKind.TYPE_WORD
            }
            StudyMode.QUIZ -> when {
                entry.srsReps == 0 || entry.srsInterval <= 0 -> QuestionKind.MEANING_CHOICE
                random.nextBoolean() -> QuestionKind.WORD_CHOICE
                else -> QuestionKind.MEANING_CHOICE
            }
            StudyMode.CLOZE -> when {
                cloze != null && typable && entry.srsReps > 0 -> QuestionKind.TYPE_CLOZE
                cloze != null -> QuestionKind.CLOZE_CHOICE
                typable -> QuestionKind.TYPE_WORD
                else -> QuestionKind.WORD_CHOICE
            }
            StudyMode.TYPING -> if (cloze != null) QuestionKind.TYPE_CLOZE else QuestionKind.TYPE_WORD
            StudyMode.CARDS -> QuestionKind.SELF
        }
    }

    /** Anlamı kesişen kelimeler elenir; yoksa iki şık birden doğru olurdu. */
    private fun distractors(entry: WordEntry): List<WordEntry> {
        val ownMeanings = meaningKeys(entry.turkish)
        val ownWord = SearchFold.normalizeKey(entry.word)
        val synonyms = entry.synonyms.split(',').map { SearchFold.normalizeKey(it) }.toSet()
        val pos = SearchFold.fold(entry.partOfSpeech)
        return pool.asSequence()
            .filter { it.id != entry.id }
            .filter { SearchFold.normalizeKey(it.word).let { w -> w != ownWord && w !in synonyms } }
            .filter { it.turkish.isNotBlank() && meaningKeys[it.id].orEmpty().none { m -> m in ownMeanings } }
            .toList()
            .shuffled(random)
            .sortedByDescending { pos.isNotEmpty() && SearchFold.fold(it.partOfSpeech) == pos }
            .distinctBy { SearchFold.fold(shortMeaning(it.turkish)) }
            .take(OPTION_COUNT - 1)
    }

    companion object {
        const val OPTION_COUNT = 4
        const val TYPING_FROM_DAYS = 4
        const val RECALL_FROM_DAYS = 21
        private const val MAX_TYPED_LENGTH = 24

        fun shortMeaning(turkish: String): String =
            turkish.split(',', ';').map { it.trim() }.filter { it.isNotEmpty() }.take(2).joinToString(", ")
                .ifEmpty { turkish.trim() }

        internal fun meaningKeys(turkish: String): Set<String> =
            turkish.split(',', ';', '/').map { SearchFold.fold(it).trim() }.filter { it.isNotEmpty() }.toSet()
    }
}
