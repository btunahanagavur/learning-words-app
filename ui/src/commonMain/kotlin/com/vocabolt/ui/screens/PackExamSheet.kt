package com.vocabolt.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.snapword.app.domain.PackWord
import com.snapword.app.domain.study.PackExamConfig
import com.snapword.app.domain.study.PackExamEngine
import com.snapword.app.domain.study.PackExamQuestion
import com.snapword.app.domain.study.PackExamReport
import com.vocabolt.ui.VocaIosHost
import com.vocabolt.ui.components.VbChoicePill
import com.vocabolt.ui.components.VbPrimaryButton
import com.vocabolt.ui.components.VbSecondaryButton
import com.vocabolt.ui.components.VbTextButton
import com.vocabolt.ui.theme.VocaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PackExamSheetDialog(
    host: VocaIosHost,
    packName: String,
    words: List<PackWord>,
    onDismiss: () -> Unit
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val scope = rememberCoroutineScope()

    var stage by remember { mutableStateOf(0) }
    var questionCount by remember { mutableStateOf(minOf(20, words.size).coerceAtLeast(PackExamEngine.MIN_WORDS)) }
    var timeLimitMin by remember { mutableStateOf(10) }
    var useTraps by remember { mutableStateOf(true) }
    var questions by remember { mutableStateOf<List<PackExamQuestion>>(emptyList()) }
    var currentIdx by remember { mutableStateOf(0) }
    var answers by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }
    var remainingSec by remember { mutableStateOf(600) }
    var report by remember { mutableStateOf<PackExamReport?>(null) }

    fun finishExam(timedOut: Boolean) {
        report = PackExamEngine.grade(
            packName = packName,
            questions = questions,
            answers = answers,
            elapsedSeconds = (timeLimitMin * 60 - remainingSec).coerceAtLeast(1),
            timedOut = timedOut
        )
        stage = 2
    }

    LaunchedEffect(stage) {
        if (stage != 1) return@LaunchedEffect
        while (remainingSec > 0 && stage == 1) {
            delay(1_000L)
            remainingSec--
            if (remainingSec <= 0) finishExam(timedOut = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.panel,
        title = { Text("${s.packExamTitle} · $packName", color = c.text) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (stage) {
                    0 -> {
                        Text("Soru sayısı", style = MaterialTheme.typography.labelLarge, color = c.dim)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(10, 20, 40).filter { it <= words.size || it == 10 }.forEach { n ->
                                val actual = minOf(n, words.size)
                                VbChoicePill("$actual", selected = questionCount == actual, onClick = { questionCount = actual })
                            }
                        }
                        Text("Süre", style = MaterialTheme.typography.labelLarge, color = c.dim)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(5, 10, 20).forEach { m ->
                                VbChoicePill("$m dk", selected = timeLimitMin == m, onClick = { timeLimitMin = m })
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Benzer kelime tuzakları", color = c.text, modifier = Modifier.weight(1f))
                            Switch(checked = useTraps, onCheckedChange = { useTraps = it })
                        }
                    }

                    1 -> {
                        val q = questions.getOrNull(currentIdx)
                        if (q != null) {
                            val mm = remainingSec / 60
                            val ss = remainingSec % 60
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("${currentIdx + 1}/${questions.size}", color = c.accentText)
                                Spacer(Modifier.weight(1f))
                                Text("${mm.toString().padStart(2, '0')}:${ss.toString().padStart(2, '0')}", color = if (remainingSec <= 60) c.bad else c.text, fontWeight = FontWeight.Bold)
                            }
                            Text(q.word, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = c.text)
                            q.options.forEach { opt ->
                                val selected = answers[q.index] == opt
                                Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(if (selected) c.accent.copy(alpha = 0.22f) else c.raised).padding(horizontal = 8.dp, vertical = 2.dp)) {
                                    VbTextButton(text = opt, accent = selected, onClick = { answers = answers + (q.index to opt) })
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                VbTextButton("← Önceki", onClick = { if (currentIdx > 0) currentIdx-- })
                                if (currentIdx + 1 < questions.size) {
                                    VbTextButton("Sonraki →", accent = true, onClick = { currentIdx++ })
                                } else {
                                    VbPrimaryButton(s.packExamFinish, onClick = { finishExam(timedOut = false) })
                                }
                            }
                        }
                    }

                    2 -> {
                        val rep = report
                        if (rep != null) {
                            Text("${if (rep.timedOut) "Süre doldu · " else ""}%${rep.scorePct} (${rep.correct} D · ${rep.wrong} Y · ${rep.blank} B)", color = c.text, style = MaterialTheme.typography.titleMedium)
                            if (rep.wrongWords.isNotEmpty()) {
                                HorizontalDivider(color = c.line)
                                rep.wrongWords.take(12).forEach { w ->
                                    Text("• ${w.word} — ${w.correctMeaning}", style = MaterialTheme.typography.bodySmall, color = c.text)
                                }
                                VbPrimaryButton(s.packExamAddWrongs, modifier = Modifier.fillMaxWidth(), onClick = {
                                    host.saveExamWrongWordsToNotebook(rep.wrongWords)
                                })
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (stage == 0) {
                VbPrimaryButton(s.packExamStart, onClick = {
                    scope.launch {
                        val traps = HashMap<String, String>()
                        for (pw in words.take(60)) {
                            val hint = host.lookupTrapHint(pw.word)
                            if (!hint.isNullOrBlank()) traps[pw.word] = hint
                        }
                        val generated = PackExamEngine.generate(
                            words = words,
                            config = PackExamConfig(questionCount = questionCount, timeLimitMinutes = timeLimitMin, useTraps = useTraps),
                            trapProvider = { traps[it] }
                        )
                        if (generated.isEmpty()) {
                            host.showToast("Sınav için en az 4 farklı kelime gerekiyor.")
                        } else {
                            questions = generated
                            currentIdx = 0
                            answers = emptyMap()
                            remainingSec = timeLimitMin * 60
                            stage = 1
                        }
                    }
                })
            } else if (stage == 1) {
                VbTextButton(s.packExamFinish, onClick = { finishExam(timedOut = false) })
            } else {
                VbSecondaryButton(s.actionClose, onClick = onDismiss)
            }
        },
        dismissButton = {
            if (stage == 0) VbTextButton("Vazgeç", onClick = onDismiss)
        }
    )
}
