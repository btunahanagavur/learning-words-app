package com.snapword.app.domain

/** Defterdeki kelime yeniden arandığında önce hatırlatmayı dener. */
object RecallGate {
    private const val MIN_GAP_MS = 12L * 60 * 60 * 1000

    fun shouldAsk(entry: WordEntry, lastSeenAt: Long, now: Long): Boolean =
        !entry.suspended && lastSeenAt > 0L && now - lastSeenAt >= MIN_GAP_MS

    /** null: tekrar durumu değişmez, yalnızca kayıt tutulur. */
    fun gradeFor(entry: WordEntry, remembered: Boolean, now: Long): Srs.Grade? = when {
        !remembered -> Srs.Grade.AGAIN
        entry.dueAt <= now -> Srs.Grade.GOOD
        else -> null // Zamanı gelmeden bilinen kelimenin aralığını şişirme
    }
}
