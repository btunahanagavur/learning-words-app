package com.snapword.app.domain.study

import com.snapword.app.domain.WordEntry

/** Sorular kolaydan zora sıralıdır. SELF, yeterli çeldirici olmadığında kullanılan klasik karttır. */
enum class QuestionKind {
    MEANING_CHOICE,
    WORD_CHOICE,
    CLOZE_CHOICE,
    TYPE_CLOZE,
    TYPE_WORD,
    SELF;

    val isTyped: Boolean get() = this == TYPE_CLOZE || this == TYPE_WORD
    val isChoice: Boolean get() = this == MEANING_CHOICE || this == WORD_CHOICE || this == CLOZE_CHOICE
}

enum class StudyMode {
    MIXED,
    QUIZ,
    CLOZE,
    TYPING,
    CARDS
}

data class Cloze(
    val masked: String,
    /** Cümlede geçen biçim, ör. "running". */
    val surface: String,
    val translation: String = "",
    /** true ise cümle kullanıcının kendi mesajından gelir. */
    val fromUser: Boolean = false
)

data class Question(
    val entry: WordEntry,
    val kind: QuestionKind,
    val options: List<String> = emptyList(),
    val correctOption: String = "",
    val accepted: List<String> = emptyList(),
    val cloze: Cloze? = null
)

enum class Verdict { CORRECT, TYPO, WRONG }

data class SessionItem(
    val entry: WordEntry,
    val isNew: Boolean,
    val failures: Int = 0
)

data class SessionCounts(
    val reviews: Int = 0,
    val fresh: Int = 0,
    val totalQueued: Int = reviews + fresh
) {
    val total: Int get() = reviews + fresh
    val minutes: Int get() = maxOf(1, (total * 25 + 59) / 60)
    val remainingAfterRound: Int get() = (totalQueued - total).coerceAtLeast(0)
}

val WordEntry.isUnseen: Boolean
    get() = lastReviewedAt == 0L && srsReps == 0 && !learned
