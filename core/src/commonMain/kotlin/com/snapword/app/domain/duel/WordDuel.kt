package com.snapword.app.domain.duel

import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.study.QuestionFactory
import kotlin.random.Random

/**
 * 10 soruluk çevrimdışı Kelime Düellosu (QR veya kod paylaşımı). Sunucu ve kişisel veri yoktur.
 * Meydan okuma: VBD1|kimlik|kurucu|dogru|-sure|baslik\nkelime\tdogruIndex\tsec0\tsec1\tsec2\tsec3
 * Sonuç:        VBDR1|kimlik|oyuncu|dogru|toplam|sure|yanlisIndexler
 */
data class DuelQuestion(
    val word: String,
    val answer: String,
    val options: List<String>
)

data class DuelChallenge(
    val id: String,
    val title: String,
    val creatorName: String,
    val questions: List<DuelQuestion>,
    val creatorCorrect: Int? = null,
    val creatorDurationSec: Int? = null
)

data class DuelResult(
    val duelId: String,
    val playerName: String,
    val correct: Int,
    val total: Int,
    val durationSec: Int,
    val wrongIndices: List<Int> = emptyList()
)

enum class DuelOutcome { WIN, LOSS, DRAW }

enum class DuelDifficulty(val label: String) {
    EASY("Kolay"),
    MEDIUM("Orta"),
    HARD("Zor"),
    MIXED("Karışık")
}

data class DuelComparison(
    val duelId: String,
    val myResult: DuelResult,
    val opponentResult: DuelResult,
    val outcome: DuelOutcome
)

object WordDuel {
    const val DEFAULT_QUESTIONS = 10
    const val MIN_QUESTIONS = 4
    const val MAX_QUESTIONS = 10
    const val MAX_CHALLENGE_CHARS = 3_000
    const val MAX_RESULT_CHARS = 200
    private const val MAX_WORD_CHARS = 48
    private const val MAX_OPTION_CHARS = 48
    private const val MAX_NAME_CHARS = 24
    private const val MAX_TITLE_CHARS = 40
    private val ID_REGEX = Regex("[0-9a-z]{1,13}")

    fun duelId(questions: List<DuelQuestion>): String {
        var h = -0x340d631b7bdddcdbL // FNV-1a 64
        for (q in questions) {
            val row = buildString {
                append(q.word).append('\t')
                append(q.answer).append('\t')
                append(q.options.joinToString("\t"))
                append('\n')
            }
            for (b in row.encodeToByteArray()) {
                h = (h xor (b.toLong() and 0xff)) * 0x100000001b3L
            }
        }
        return h.toULong().toString(36)
    }

    fun createFromWords(
        entries: List<Pair<String, String>>,
        title: String,
        creatorName: String = "",
        questionCount: Int = DEFAULT_QUESTIONS,
        trapProvider: (String) -> String? = { null },
        random: Random = Random.Default
    ): DuelChallenge? {
        val cleaned = entries
            .map { (w, m) -> clean(w, MAX_WORD_CHARS) to clean(QuestionFactory.shortMeaning(m), MAX_OPTION_CHARS) }
            .filter { it.first.isNotEmpty() && it.second.isNotEmpty() }
            .distinctBy { SearchFold.normalizeKey(it.first) }
        if (cleaned.size < MIN_QUESTIONS) return null

        val targetCount = questionCount.coerceIn(MIN_QUESTIONS, minOf(MAX_QUESTIONS, cleaned.size))
        val poolKeys = cleaned.associate { it.first to QuestionFactory.meaningKeys(it.second) }
        val selected = cleaned.shuffled(random).take(targetCount)

        val questions = ArrayList<DuelQuestion>(selected.size)
        for ((word, answer) in selected) {
            val ownWordKey = SearchFold.normalizeKey(word)
            val ownKeys = poolKeys[word].orEmpty()
            val distractors = cleaned
                .asSequence()
                .filter { SearchFold.normalizeKey(it.first) != ownWordKey }
                .filter { candidate ->
                    val cKeys = poolKeys[candidate.first].orEmpty()
                    cKeys.none { it in ownKeys } && SearchFold.fold(candidate.second) != SearchFold.fold(answer)
                }
                .map { it.second }
                .toList()
                .shuffled(random)
                .distinctBy { SearchFold.fold(it) }
                .take(3)
                .toMutableList()
            if (distractors.size < 3) continue

            val trap = trapProvider(word)?.let { clean(it, MAX_OPTION_CHARS) }?.takeIf { it.isNotEmpty() }
            if (trap != null) {
                val trapFold = SearchFold.fold(trap)
                val collides = trapFold == SearchFold.fold(answer) || trapFold in ownKeys
                val exists = distractors.any { SearchFold.fold(it) == trapFold }
                if (!collides && !exists) {
                    distractors[distractors.lastIndex] = trap
                }
            }

            val options = (distractors + answer).shuffled(random)
            questions += DuelQuestion(word = word, answer = answer, options = options)
        }

        if (questions.size < MIN_QUESTIONS) return null
        val id = duelId(questions)
        return DuelChallenge(
            id = id,
            title = clean(title, MAX_TITLE_CHARS).ifEmpty { "Kelime düellosu" },
            creatorName = clean(creatorName, MAX_NAME_CHARS),
            questions = questions
        )
    }

    fun encodeChallenge(challenge: DuelChallenge): String {
        val id = challenge.id.ifBlank { duelId(challenge.questions) }
        val creator = cleanField(challenge.creatorName, MAX_NAME_CHARS)
        val correct = challenge.creatorCorrect?.coerceIn(0, challenge.questions.size)?.toString() ?: "-"
        val sec = challenge.creatorDurationSec?.coerceIn(0, 3600)?.toString() ?: "-"
        val title = cleanField(challenge.title, MAX_TITLE_CHARS).ifEmpty { "Kelime duellosu" }
        val header = "VBD1|$id|$creator|$correct|$sec|$title"
        val lines = challenge.questions.map { q ->
            val idx = q.options.indexOf(q.answer).coerceIn(0, 3)
            val opts = q.options.take(4).joinToString("\t") { cleanOption(it) }
            "${cleanOption(q.word)}\t$idx\t$opts"
        }
        return (listOf(header) + lines).joinToString("\n")
    }

    /** Bozuk, eksik veya değiştirilmiş metin için null döner. Asla hata fırlatmaz. */
    fun decodeChallenge(raw: String): DuelChallenge? {
        val trimmed = raw.trim().replace("\r\n", "\n").replace('\r', '\n')
        if (trimmed.isEmpty() || trimmed.length > MAX_CHALLENGE_CHARS || !trimmed.startsWith("VBD1|")) return null
        val lines = trimmed.split('\n').filter { it.isNotBlank() }
        if (lines.size < MIN_QUESTIONS + 1 || lines.size > MAX_QUESTIONS + 1) return null
        val h = lines[0].split('|')
        if (h.size != 6) return null
        val id = h[1]
        if (!id.matches(ID_REGEX)) return null
        val creatorName = clean(h[2], MAX_NAME_CHARS)
        val creatorCorrect = if (h[3] == "-") null else h[3].toIntOrNull() ?: return null
        val creatorDuration = if (h[4] == "-") null else h[4].toIntOrNull() ?: return null
        val title = clean(h[5], MAX_TITLE_CHARS).ifEmpty { "Kelime düellosu" }

        val questions = ArrayList<DuelQuestion>(lines.size - 1)
        for (line in lines.drop(1)) {
            val cols = line.split('\t')
            if (cols.size != 6) return null
            val word = clean(cols[0], MAX_WORD_CHARS)
            val correctIdx = cols[1].toIntOrNull() ?: return null
            if (word.isEmpty() || correctIdx !in 0..3) return null
            val options = cols.subList(2, 6).map { clean(it, MAX_OPTION_CHARS) }
            if (options.any { it.isEmpty() }) return null
            if (options.map { SearchFold.fold(it) }.distinct().size != 4) return null
            questions += DuelQuestion(word = word, answer = options[correctIdx], options = options)
        }
        if (questions.size !in MIN_QUESTIONS..MAX_QUESTIONS) return null
        if (creatorCorrect != null && creatorCorrect !in 0..questions.size) return null
        if (creatorDuration != null && creatorDuration !in 0..3600) return null
        if (duelId(questions) != id) return null
        return DuelChallenge(
            id = id,
            title = title,
            creatorName = creatorName,
            questions = questions,
            creatorCorrect = creatorCorrect,
            creatorDurationSec = creatorDuration
        )
    }

    fun encodeResult(result: DuelResult): String {
        val player = cleanField(result.playerName, MAX_NAME_CHARS)
        val total = result.total.coerceIn(1, MAX_QUESTIONS)
        val correct = result.correct.coerceIn(0, total)
        val duration = result.durationSec.coerceIn(0, 3600)
        val wrong = result.wrongIndices.filter { it in 0 until total }.distinct().take(MAX_QUESTIONS).joinToString(",")
        return listOf("VBDR1", result.duelId, player, correct, total, duration, wrong).joinToString("|")
    }

    fun decodeResult(raw: String, expectedDuelId: String? = null): DuelResult? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_RESULT_CHARS || !trimmed.startsWith("VBDR1|")) return null
        val f = trimmed.split('|')
        if (f.size != 7) return null
        val id = f[1]
        if (!id.matches(ID_REGEX)) return null
        if (expectedDuelId != null && id != expectedDuelId) return null
        val player = clean(f[2], MAX_NAME_CHARS)
        val correct = f[3].toIntOrNull() ?: return null
        val total = f[4].toIntOrNull() ?: return null
        val duration = f[5].toIntOrNull() ?: return null
        if (total !in 1..MAX_QUESTIONS || correct !in 0..total || duration !in 0..3600) return null
        val wrong = if (f[6].isEmpty()) {
            emptyList()
        } else {
            f[6].split(',').map { it.toIntOrNull() ?: return null }.also { list ->
                if (list.size > MAX_QUESTIONS || list.any { it !in 0 until total }) return null
            }.distinct()
        }
        return DuelResult(
            duelId = id,
            playerName = player,
            correct = correct,
            total = total,
            durationSec = duration,
            wrongIndices = wrong
        )
    }

    fun compare(mine: DuelResult, opponent: DuelResult): DuelComparison? {
        if (mine.duelId != opponent.duelId) return null
        val outcome = when {
            mine.correct > opponent.correct -> DuelOutcome.WIN
            mine.correct < opponent.correct -> DuelOutcome.LOSS
            mine.durationSec > 0 && opponent.durationSec > 0 && mine.durationSec < opponent.durationSec -> DuelOutcome.WIN
            mine.durationSec > 0 && opponent.durationSec > 0 && mine.durationSec > opponent.durationSec -> DuelOutcome.LOSS
            else -> DuelOutcome.DRAW
        }
        return DuelComparison(
            duelId = mine.duelId,
            myResult = mine,
            opponentResult = opponent,
            outcome = outcome
        )
    }

    private fun clean(s: String, max: Int): String =
        s.map { if (it < ' ') ' ' else it }.joinToString("").trim().take(max)

    private fun cleanField(s: String, max: Int): String =
        clean(s, max).replace('|', ' ').replace('\t', ' ')

    private fun cleanOption(s: String): String =
        clean(s, MAX_OPTION_CHARS).replace('\t', ' ').replace('|', '/')
}
