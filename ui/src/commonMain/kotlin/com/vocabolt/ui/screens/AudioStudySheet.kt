package com.vocabolt.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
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
import com.snapword.app.domain.study.AudioPhase
import com.snapword.app.domain.study.AudioStudyConfig
import com.snapword.app.domain.study.AudioStudyController
import com.snapword.app.domain.study.AudioStudyPlanner
import com.snapword.app.platform.nowMillis
import com.vocabolt.ui.VocaIosHost
import com.vocabolt.ui.components.VbChoicePill
import com.vocabolt.ui.components.VbPrimaryButton
import com.vocabolt.ui.components.VbSecondaryButton
import com.vocabolt.ui.components.VbSectionCard
import com.vocabolt.ui.components.VbTextButton
import com.vocabolt.ui.theme.VocaTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AudioStudySheet(
    host: VocaIosHost,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val scope = rememberCoroutineScope()
    val packs by host.packSummaries.collectAsState()

    var selectedPackId by remember { mutableStateOf<Long?>(null) }
    var durationMin by remember { mutableStateOf(5) }
    var pauseSec by remember { mutableStateOf(3) }
    var includeExample by remember { mutableStateOf(false) }
    var repeatWord by remember { mutableStateOf(false) }

    val controller = remember {
        AudioStudyController(
            scope = scope,
            speakEn = { host.speakAndWait(it, turkish = false) },
            speakTr = { host.speakAndWait(it, turkish = true) },
            stopSpeech = { host.stopSpeaking() }
        )
    }
    val state by controller.state.collectAsState()

    DisposableEffect(controller) {
        onDispose { controller.stop() }
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            VbTextButton("← Geri", onClick = {
                controller.stop()
                onBack()
            })
            Spacer(Modifier.weight(1f))
            Text(s.audioTitle, style = MaterialTheme.typography.titleMedium, color = c.text)
        }
        Text(s.audioSubtitle, style = MaterialTheme.typography.bodySmall, color = c.dim)

        if (!state.active) {
            VbSectionCard {
                Text("Kaynak", style = MaterialTheme.typography.labelLarge, color = c.dim)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    VbChoicePill("Defterim", selected = selectedPackId == null, onClick = { selectedPackId = null })
                    packs.filter { it.totalCount > 0 }.forEach { ps ->
                        VbChoicePill("${ps.pack.name} (${ps.totalCount})", selected = selectedPackId == ps.pack.id, onClick = { selectedPackId = ps.pack.id })
                    }
                }
                Text("Süre", style = MaterialTheme.typography.labelLarge, color = c.dim)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(3, 5, 10).forEach { m ->
                        VbChoicePill("$m dk", selected = durationMin == m, onClick = { durationMin = m })
                    }
                }
                Text("Düşünme beklemesi", style = MaterialTheme.typography.labelLarge, color = c.dim)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(2, 3, 5).forEach { sec ->
                        VbChoicePill("$sec sn", selected = pauseSec == sec, onClick = { pauseSec = sec })
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Kelimeyi iki kez oku", color = c.text, modifier = Modifier.weight(1f))
                    Switch(checked = repeatWord, onCheckedChange = { repeatWord = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Varsa örnek cümleyi oku", color = c.text, modifier = Modifier.weight(1f))
                    Switch(checked = includeExample, onCheckedChange = { includeExample = it })
                }
                state.error?.let { Text(it, color = c.bad, style = MaterialTheme.typography.bodySmall) }
                VbPrimaryButton(
                    text = s.audioStart,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        scope.launch {
                            val cfg = AudioStudyConfig(
                                durationMinutes = durationMin,
                                thinkPauseSeconds = pauseSec,
                                betweenCardsSeconds = 2,
                                includeExample = includeExample,
                                repeatWord = repeatWord
                            )
                            val pid = selectedPackId
                            val (label, cards) = if (pid == null) {
                                "Defterim" to AudioStudyPlanner.selectFromWords(host.getAllWordsOnce(), nowMillis())
                            } else {
                                val pName = packs.firstOrNull { it.pack.id == pid }?.pack?.name ?: "Paket"
                                pName to AudioStudyPlanner.selectFromPack(host.getPackWordsOnce(pid))
                            }
                            controller.start(cards, cfg, label)
                        }
                    }
                )
            }
        } else if (state.phase == AudioPhase.FINISHED) {
            VbSectionCard {
                Text(s.audioFinished, style = MaterialTheme.typography.titleLarge, color = c.text)
                Text("${state.completedCards} kart · ${state.sourceLabel}", color = c.dim)
                VbPrimaryButton("Yeniden başlat", onClick = { controller.start(state.cards, state.config, state.sourceLabel) }, modifier = Modifier.fillMaxWidth())
                VbSecondaryButton("Geri dön", onClick = { controller.stop(); onBack() }, modifier = Modifier.fillMaxWidth())
            }
        } else {
            val card = state.currentCard
            val progress = if (state.totalSeconds > 0) (state.elapsedSeconds.toFloat() / state.totalSeconds.toFloat()).coerceIn(0f, 1f) else 0f
            val remMin = state.remainingSeconds / 60
            val remSec = state.remainingSeconds % 60
            val phaseLabel = when (state.phase) {
                AudioPhase.SPEAKING_WORD -> "İngilizce okunuyor"
                AudioPhase.THINKING -> "Düşün… ${state.thinkCountdownSec} sn"
                AudioPhase.SPEAKING_MEANING -> "Anlam okunuyor"
                AudioPhase.SPEAKING_EXAMPLE -> "Örnek cümle"
                AudioPhase.BETWEEN_CARDS -> "Sonraki kart…"
                AudioPhase.PAUSED -> "Duraklatıldı"
                else -> ""
            }
            VbSectionCard {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(phaseLabel, style = MaterialTheme.typography.labelLarge, color = c.accentText)
                    Spacer(Modifier.weight(1f))
                    Text("${remMin.toString().padStart(2, '0')}:${remSec.toString().padStart(2, '0')}", color = c.dim, style = MaterialTheme.typography.labelMedium)
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                    color = c.accent,
                    trackColor = c.raised
                )
                if (card != null) {
                    Text(card.word, style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold), color = c.text)
                    if (state.phase == AudioPhase.SPEAKING_MEANING || state.phase == AudioPhase.SPEAKING_EXAMPLE || state.phase == AudioPhase.BETWEEN_CARDS) {
                        HorizontalDivider(color = c.line)
                        Text(card.meaning, style = MaterialTheme.typography.titleMedium, color = c.accentText)
                        if (state.config.includeExample && card.exampleEn.isNotBlank()) {
                            Text(card.exampleEn, style = MaterialTheme.typography.bodySmall, color = c.text)
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VbTextButton("← Önceki", onClick = { controller.previous() })
                    VbPrimaryButton(
                        text = if (state.phase == AudioPhase.PAUSED) s.audioResume else s.audioPause,
                        onClick = { if (state.phase == AudioPhase.PAUSED) controller.resume() else controller.pause() }
                    )
                    VbTextButton("Tekrar", onClick = { controller.replayCurrent() })
                    VbTextButton("Sonraki →", onClick = { controller.skipNext() })
                    VbTextButton("Durdur", onClick = { controller.stop() })
                }
            }
        }
    }
}
