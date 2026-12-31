package com.snapword.app

import com.snapword.app.domain.classroom.ClassQr
import com.snapword.app.domain.study.ExamPlanner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class PlainQrAndDailyPlanTest {
    @Test
    fun ownQrWithPlainTextBecomesPack() {
        val part = assertNotNull(ClassQr.plainTextPart("apple = elma\nbook = kitap, betik\n\ncome up with = bulmak"))
        val pack = assertNotNull(ClassQr.assemble(listOf(part)))
        assertEquals(listOf("apple" to "elma", "book" to "kitap, betik", "come up with" to "bulmak"), pack.words)
    }

    @Test
    fun linksPlainSentencesAndHalfLinesAreRejected() {
        for (t in listOf("https://ornek.com/?a=b", "merhaba", "", "VBP1|x", "apple = elma\nyarım", "apple ="))
            assertNull(ClassQr.plainTextPart(t), t)
    }

    @Test
    fun userChosenDailyCountIsRespected() {
        val p = ExamPlanner.plan(unseen = 900, today = 0, examDay = 89, chosenPerDay = 5)!!
        assertEquals(5, p.newPerDay)
        assertEquals(900 - 5 * 75, p.wordsLeftOut)
        assertEquals(12, ExamPlanner.plan(unseen = 900, today = 0, examDay = 89)!!.newPerDay)
        assertEquals(3, ExamPlanner.plan(unseen = 3, today = 0, examDay = 89, chosenPerDay = 20)!!.newPerDay)
    }
}
