package com.snapword.app.ui.screens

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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.snapword.app.data.local.OfflineDictionary
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.PackWord
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.study.PackExamConfig
import com.snapword.app.domain.study.PackExamEngine
import com.snapword.app.domain.study.PackExamQuestion
import com.snapword.app.domain.study.PackExamReport
import com.snapword.app.ui.components.VbButton
import com.snapword.app.ui.components.VbChoicePill
import com.snapword.app.ui.components.VbTextButton
import com.snapword.app.ui.theme.SnapTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PackExamDialog(
    packName: String,
    words: List<PackWord>,
    wordRepository: WordRepository,
    offlineDictionary: OfflineDictionary,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val c = SnapTheme.colors
    val s = SnapTheme.strings
    val scope = rememberCoroutineScope()

    var stage by remember { mutableIntStateOf(0) }
    var questionCount by remember { mutableIntStateOf(minOf(20, words.size).coerceAtLeast(PackExamEngine.MIN_WORDS)) }
    var timeLimitMin by remember { mutableIntStateOf(10) }
    var useTraps by remember { mutableStateOf(true) }

    var questions by remember { mutableStateOf<List<PackExamQuestion>>(emptyList()) }
    var currentIdx by remember { mutableIntStateOf(0) }
    var answers by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }
    var remainingSec by remember { mutableIntStateOf(600) }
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
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (stage) {
                    0 -> {
                        Text(s.examQCount, style = MaterialTheme.typography.labelLarge, color = c.dim)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(10, 20, 40).filter { it <= words.size || it == 10 }.forEach { n ->
                                val actual = minOf(n, words.size)
                                VbChoicePill("$actual soru", selected = questionCount == actual, onClick = { questionCount = actual })
                            }
                        }
                        Text(s.audioDuration, style = MaterialTheme.typography.labelLarge, color = c.dim)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 10, 20).forEach { m ->
                                VbChoicePill("$m dk", selected = timeLimitMin == m, onClick = { timeLimitMin = m })
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(s.examIncludeTraps, color = c.text, modifier = Modifier.weight(1f))
                            Switch(checked = useTraps, onCheckedChange = { useTraps = it })
                        }
                    }

                    1 -> {
                        val q = questions.getOrNull(currentIdx)
                        if (q != null) {
                            val mm = remainingSec / 60
                            val ss = remainingSec % 60
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("Soru ${currentIdx + 1}/${questions.size}", color = c.accentText, style = MaterialTheme.typography.labelLarge)
                                Spacer(Modifier.weight(1f))
                                Text(
                                    "${mm.toString().padStart(2, '0')}:${ss.toString().padStart(2, '0')}",
                                    color = if (remainingSec <= 60) c.bad else c.text,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(q.word, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = c.text)
                            q.options.forEach { opt ->
                                val selected = answers[q.index] == opt
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) c.accent.copy(alpha = 0.22f) else c.raised)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    VbTextButton(text = opt, accent = selected, onClick = { answers = answers + (q.index to opt) })
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                VbTextButton(s.actionPreviousArrow, onClick = { if (currentIdx > 0) currentIdx-- })
                                if (currentIdx + 1 < questions.size) {
                                    VbTextButton("Sonraki →", accent = true, onClick = { currentIdx++ })
                                } else {
                                    VbButton(s.packExamFinish, primary = true, onClick = { finishExam(timedOut = false) })
                                }
                            }
                        }
                    }

                    2 -> {
                        val rep = report
                        if (rep != null) {
                            Text(
                                (if (rep.timedOut) s.examTimedOut else "") + s.examResultLine.replace("{pct}", rep.scorePct.toString()).replace("{ok}", rep.correct.toString()).replace("{wrong}", rep.wrong.toString()).replace("{blank}", rep.blank.toString()),
                                style = MaterialTheme.typography.titleMedium,
                                color = c.text
                            )
                            Text(s.examElapsed.replace("{sec}", rep.elapsedSeconds.toString()), style = MaterialTheme.typography.bodySmall, color = c.dim)
                            if (rep.wrongWords.isNotEmpty()) {
                                HorizontalDivider(color = c.line)
                                rep.wrongWords.take(15).forEach { w ->
                                    Text("• ${w.word} — ${w.correctMeaning}", style = MaterialTheme.typography.bodySmall, color = c.text)
                                }
                                VbButton(s.packExamAddWrongs, primary = true, onClick = {
                                    val wrongs = rep.wrongWords
                                    scope.launch {
                                        for (wq in wrongs) {
                                            wordRepository.upsertWord(
                                                WordEntry(
                                                    word = wq.word,
                                                    turkish = wq.correctMeaning,
                                                    tags = "sinav-yanlis",
                                                    enrichState = WordEntry.ENRICH_DONE
                                                ),
                                                overwriteContent = false,
                                                incrementLookup = false
                                            )
                                        }
                                        onShowMessage("${wrongs.size} kelime deftere eklendi.")
                                    }
                                })
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (stage == 0) {
                VbButton(s.packExamStart, primary = true, onClick = {
                    scope.launch {
                        val traps = withContext(Dispatchers.IO) {
                            buildMap<String, String> {
                                for (pw in words) {
                                    val link = offlineDictionary.lookupTrLink(pw.word)
                                    if (link != null && link.isTrap && link.lookalike.isNotBlank()) put(pw.word, link.lookalike)
                                }
                            }
                        }
                        val generated = PackExamEngine.generate(
                            words = words,
                            config = PackExamConfig(questionCount = questionCount, timeLimitMinutes = timeLimitMin, useTraps = useTraps),
                            trapProvider = { traps[it] }
                        )
                        if (generated.isEmpty()) {
                            onShowMessage(s.examMin4Words)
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
                VbButton(s.actionClose, primary = false, onClick = onDismiss)
            }
        },
        dismissButton = {
            if (stage == 0) VbTextButton(s.actionDismissShort, onClick = onDismiss)
        }
    )
}
