package com.snapword.app.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.snapword.app.data.repository.PackRepository
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.Speaker
import com.snapword.app.domain.study.AudioPhase
import com.snapword.app.domain.study.AudioStudyConfig
import com.snapword.app.domain.study.AudioStudyController
import com.snapword.app.domain.study.AudioStudyPlanner
import com.snapword.app.platform.nowMillis
import com.snapword.app.ui.components.SnapCard
import com.snapword.app.ui.components.VbButton
import com.snapword.app.ui.components.VbChoicePill
import com.snapword.app.ui.components.VbTextButton
import com.snapword.app.ui.theme.SnapTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AudioStudyScreen(
    repository: WordRepository,
    packRepository: PackRepository,
    speaker: Speaker,
    onBack: () -> Unit
) {
    val c = SnapTheme.colors
    val s = SnapTheme.strings
    val scope = rememberCoroutineScope()
    val packs by remember { packRepository.observePackSummaries() }.collectAsState(initial = emptyList())

    var selectedPackId by remember { mutableStateOf<Long?>(null) }
    var durationMin by remember { mutableIntStateOf(5) }
    var pauseSec by remember { mutableIntStateOf(3) }
    var includeExample by remember { mutableStateOf(false) }
    var repeatWord by remember { mutableStateOf(false) }

    val controller = remember {
        AudioStudyController(
            scope = scope,
            speakEn = { speaker.speakAndWait(it, turkish = false) },
            speakTr = { speaker.speakAndWait(it, turkish = true) },
            stopSpeech = { speaker.stop() }
        )
    }
    val state by controller.state.collectAsState()

    DisposableEffect(controller) {
        onDispose { controller.stop() }
    }

    // Arka plan servisi yok; ekran kapanınca Android sesi keser. Çalarken ekranı açık tut.
    val view = LocalView.current
    DisposableEffect(state.active) {
        view.keepScreenOn = state.active
        onDispose { view.keepScreenOn = false }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            VbTextButton(s.actionBackArrow, onClick = {
                controller.stop()
                onBack()
            })
            Spacer(Modifier.weight(1f))
            Text(s.audioTitle, style = MaterialTheme.typography.titleLarge, color = c.text)
        }
        Text(s.audioSubtitle, style = MaterialTheme.typography.bodyMedium, color = c.dim)

        if (!state.active) {
            SnapCard(contentPadding = PaddingValues(18.dp)) {
                Text(s.audioSource, style = MaterialTheme.typography.labelLarge, color = c.dim)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VbChoicePill(s.audioNotebook, selected = selectedPackId == null, onClick = { selectedPackId = null })
                    packs.filter { it.totalCount > 0 }.forEach { ps ->
                        VbChoicePill(
                            text = "${ps.pack.name} (${ps.totalCount})",
                            selected = selectedPackId == ps.pack.id,
                            onClick = { selectedPackId = ps.pack.id }
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(s.audioDuration, style = MaterialTheme.typography.labelLarge, color = c.dim)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 5, 10).forEach { m ->
                        VbChoicePill(s.audioMinShort.replace("{min}", m.toString()), selected = durationMin == m, onClick = { durationMin = m })
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(s.audioThinkPause, style = MaterialTheme.typography.labelLarge, color = c.dim)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 5).forEach { sec ->
                        VbChoicePill("$sec ${s.unitSec}", selected = pauseSec == sec, onClick = { pauseSec = sec })
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(s.audioRepeatWord, color = c.text, modifier = Modifier.weight(1f))
                    Switch(checked = repeatWord, onCheckedChange = { repeatWord = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(s.audioIncludeExample, color = c.text, modifier = Modifier.weight(1f))
                    Switch(checked = includeExample, onCheckedChange = { includeExample = it })
                }
                state.error?.let { err ->
                    Spacer(Modifier.height(6.dp))
                    Text(err, color = c.bad, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(12.dp))
                VbButton(
                    text = s.audioStart,
                    primary = true,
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
                                s.audioNotebook to AudioStudyPlanner.selectFromWords(repository.getAllWordsOnce(), nowMillis())
                            } else {
                                val name = packs.firstOrNull { it.pack.id == pid }?.pack?.name ?: s.audioPackFallback
                                name to AudioStudyPlanner.selectFromPack(packRepository.getPackWordsOnce(pid))
                            }
                            controller.start(cards, cfg, label)
                        }
                    }
                )
            }
        } else if (state.phase == AudioPhase.FINISHED) {
            SnapCard(contentPadding = PaddingValues(24.dp)) {
                Text(s.audioFinished, style = MaterialTheme.typography.headlineSmall, color = c.text)
                Spacer(Modifier.height(6.dp))
                Text(s.audioFinishedSub.replace("{count}", state.completedCards.toString()).replace("{label}", state.sourceLabel), color = c.dim)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    VbButton(s.actionRestart, primary = true, onClick = {
                        controller.start(state.cards, state.config, state.sourceLabel)
                    })
                    VbTextButton(s.actionGoBack, onClick = {
                        controller.stop()
                        onBack()
                    })
                }
            }
        } else {
            val card = state.currentCard
            val progress = if (state.totalSeconds > 0) {
                (state.elapsedSeconds.toFloat() / state.totalSeconds.toFloat()).coerceIn(0f, 1f)
            } else 0f
            val remMin = state.remainingSeconds / 60
            val remSec = state.remainingSeconds % 60
            val isSpeaking = state.phase in setOf(
                AudioPhase.SPEAKING_WORD,
                AudioPhase.SPEAKING_MEANING,
                AudioPhase.SPEAKING_EXAMPLE
            )
            val phaseLabel = when (state.phase) {
                AudioPhase.SPEAKING_WORD -> s.audioPhaseWord
                AudioPhase.THINKING -> s.audioPhaseThink.replace("{sec}", state.thinkCountdownSec.toString())
                AudioPhase.SPEAKING_MEANING -> s.audioPhaseMeaning
                AudioPhase.SPEAKING_EXAMPLE -> s.audioPhaseExample
                AudioPhase.BETWEEN_CARDS -> s.audioPhaseNext
                AudioPhase.PAUSED -> s.audioPhasePaused
                else -> ""
            }
            SnapCard(contentPadding = PaddingValues(22.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(phaseLabel, style = MaterialTheme.typography.labelLarge, color = c.accentText)
                    Spacer(Modifier.weight(1f))
                    Text(
                        s.audioCardsCount.replace("{time}", "${remMin.toString().padStart(2, '0')}:${remSec.toString().padStart(2, '0')}").replace("{count}", state.completedCards.toString()),
                        style = MaterialTheme.typography.labelMedium,
                        color = c.dim
                    )
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                    color = c.accent,
                    trackColor = c.raised
                )
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        if (card != null) {
                            Text(card.word, style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold), color = c.text)
                            if (card.phonetic.isNotBlank()) {
                                Text(card.phonetic, style = MaterialTheme.typography.bodyMedium, color = c.dim)
                            }
                        }
                    }
                    if (state.phase == AudioPhase.THINKING) {
                        ThinkCountdownRing(
                            remainingSec = state.thinkCountdownSec,
                            totalSec = state.config.thinkPauseSeconds.coerceAtLeast(1),
                            accentColor = c.accent,
                            trackColor = c.line,
                            textColor = c.text
                        )
                    } else {
                        AudioWaveformBars(
                            active = isSpeaking,
                            barColor = c.accent,
                            idleColor = c.line
                        )
                    }
                }
                if (card != null && (state.phase == AudioPhase.SPEAKING_MEANING || state.phase == AudioPhase.SPEAKING_EXAMPLE || state.phase == AudioPhase.BETWEEN_CARDS)) {
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = c.line)
                    Spacer(Modifier.height(12.dp))
                    Text(card.meaning, style = MaterialTheme.typography.titleLarge, color = c.accentText)
                    if (state.config.includeExample && card.exampleEn.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(card.exampleEn, style = MaterialTheme.typography.bodyMedium, color = c.text)
                    }
                }
                Spacer(Modifier.height(20.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VbTextButton(s.actionPreviousArrow, onClick = { controller.previous() })
                    VbButton(
                        text = if (state.phase == AudioPhase.PAUSED) s.audioResume else s.audioPause,
                        primary = true,
                        onClick = { if (state.phase == AudioPhase.PAUSED) controller.resume() else controller.pause() }
                    )
                    VbTextButton(s.actionRepeat, onClick = { controller.replayCurrent() })
                    VbTextButton(s.actionNextArrow, onClick = { controller.skipNext() })
                    VbTextButton(s.actionStop, onClick = { controller.stop() })
                }
            }
        }
    }
}

@Composable
private fun AudioWaveformBars(active: Boolean, barColor: Color, idleColor: Color) {
    val transition = rememberInfiniteTransition(label = "audioWave")
    val offsets = listOf(0, 140, 280, 190, 60)
    val baseHeights = listOf(10f, 16f, 20f, 14f, 10f)
    val color = if (active) barColor else idleColor
    Row(
        modifier = Modifier.height(38.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        offsets.forEachIndexed { idx, delayMs ->
            val factor by transition.animateFloat(
                initialValue = 0.35f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 480 + delayMs, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "bar$idx"
            )
            val h = if (active) (baseHeights[idx] + 18f * factor).dp else (baseHeights[idx] * 0.6f).dp
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(h)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun ThinkCountdownRing(
    remainingSec: Int,
    totalSec: Int,
    accentColor: Color,
    trackColor: Color,
    textColor: Color
) {
    val fraction = (remainingSec.toFloat() / totalSec.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(48.dp)) {
            val strokeW = 4.5.dp.toPx()
            val arcSize = Size(size.width - strokeW, size.height - strokeW)
            val topLeft = Offset(strokeW / 2f, strokeW / 2f)
            val style = Stroke(width = strokeW, cap = StrokeCap.Round)
            drawArc(color = trackColor, startAngle = 0f, sweepAngle = 360f, useCenter = false, topLeft = topLeft, size = arcSize, style = style)
            drawArc(color = accentColor, startAngle = -90f, sweepAngle = 360f * fraction, useCenter = false, topLeft = topLeft, size = arcSize, style = style)
        }
        Text("${remainingSec}s", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = textColor)
    }
}
