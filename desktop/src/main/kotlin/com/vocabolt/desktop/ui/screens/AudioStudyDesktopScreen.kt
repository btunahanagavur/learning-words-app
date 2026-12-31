package com.vocabolt.desktop.ui.screens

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.snapword.app.domain.study.AudioPhase
import com.snapword.app.domain.study.AudioStudyConfig
import com.snapword.app.domain.study.AudioStudyController
import com.snapword.app.domain.study.AudioStudyPlanner
import com.snapword.app.platform.nowMillis
import com.vocabolt.desktop.ui.DesktopAppState
import com.vocabolt.desktop.ui.components.VbButton
import com.vocabolt.desktop.ui.components.VbChoicePill
import com.vocabolt.desktop.ui.components.VbTextButton
import com.vocabolt.desktop.ui.theme.VocaTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AudioStudyDesktopScreen(
    appState: DesktopAppState,
    onBack: () -> Unit
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val scope = rememberCoroutineScope()
    val packs by remember { appState.packRepository.observePackSummaries() }.collectAsState(initial = emptyList())

    var selectedPackId by remember { mutableStateOf<Long?>(null) }
    var durationMin by remember { mutableStateOf(5) }
    var pauseSec by remember { mutableStateOf(3) }
    var includeExample by remember { mutableStateOf(false) }
    var repeatWord by remember { mutableStateOf(false) }

    val controller = remember {
        AudioStudyController(
            scope = scope,
            speakEn = { appState.speaker.speakAndWait(it, turkish = false) },
            speakTr = { appState.speaker.speakAndWait(it, turkish = true) },
            stopSpeech = { appState.speaker.stop() }
        )
    }
    val state by controller.state.collectAsState()

    DisposableEffect(controller) {
        onDispose { controller.stop() }
    }

    Box(
        modifier = Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 24.dp),
        contentAlignment = Alignment.TopStart
    ) {
        Column(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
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
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.panel).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(s.audioSource, style = MaterialTheme.typography.labelLarge, color = c.dim)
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

                    Text(s.audioDuration, style = MaterialTheme.typography.labelLarge, color = c.dim)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 5, 10).forEach { m ->
                            VbChoicePill(s.audioMinShort.replace("{min}", m.toString()), selected = durationMin == m, onClick = { durationMin = m })
                        }
                    }

                    Text(s.audioThinkPause, style = MaterialTheme.typography.labelLarge, color = c.dim)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2, 3, 5).forEach { sec ->
                            VbChoicePill("$sec ${s.unitSec}", selected = pauseSec == sec, onClick = { pauseSec = sec })
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(s.audioRepeatWord, color = c.text, style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(checked = repeatWord, onCheckedChange = { repeatWord = it })
                    }

                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(s.audioIncludeExample, color = c.text, style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(checked = includeExample, onCheckedChange = { includeExample = it })
                    }

                    state.error?.let { err ->
                        Text(err, color = c.bad, style = MaterialTheme.typography.bodySmall)
                    }

                    VbButton(
                        text = s.audioStart,
                        primary = true,
                        onClick = {
                            scope.launch {
                                val cfg = AudioStudyConfig(
                                    durationMinutes = durationMin,
                                    thinkPauseSeconds = pauseSec,
                                    betweenCardsSeconds = 2,
                                    includeExample = includeExample,
                                    repeatWord = repeatWord
                                )
                                val packId = selectedPackId
                                val (label, cards) = if (packId == null) {
                                    s.audioNotebook to AudioStudyPlanner.selectFromWords(appState.repository.getAllWordsOnce(), nowMillis())
                                } else {
                                    val pName = packs.firstOrNull { it.pack.id == packId }?.pack?.name ?: s.audioPackFallback
                                    pName to AudioStudyPlanner.selectFromPack(appState.packRepository.getPackWordsOnce(packId))
                                }
                                controller.start(cards, cfg, label)
                            }
                        }
                    )
                }
            } else if (state.phase == AudioPhase.FINISHED) {
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.panel).padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(s.audioFinished, style = MaterialTheme.typography.headlineSmall, color = c.text)
                    Text(s.audioFinishedSub.replace("{count}", state.completedCards.toString()).replace("{label}", state.sourceLabel), color = c.dim)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
                val phaseText = when (state.phase) {
                    AudioPhase.SPEAKING_WORD -> s.audioPhaseWord
                    AudioPhase.THINKING -> s.audioPhaseThink.replace("{sec}", state.thinkCountdownSec.toString())
                    AudioPhase.SPEAKING_MEANING -> s.audioPhaseMeaning
                    AudioPhase.SPEAKING_EXAMPLE -> s.audioPhaseExample
                    AudioPhase.BETWEEN_CARDS -> s.audioPhaseNext
                    AudioPhase.PAUSED -> s.audioPhasePaused
                    else -> ""
                }

                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.panel).padding(28.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(phaseText, style = MaterialTheme.typography.labelLarge, color = c.accentText)
                        Spacer(Modifier.weight(1f))
                        Text(
                            s.audioCardsLeft.replace("{time}", "${remMin.toString().padStart(2, '0')}:${remSec.toString().padStart(2, '0')}").replace("{count}", state.completedCards.toString()),
                            style = MaterialTheme.typography.labelMedium,
                            color = c.dim
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = c.accent,
                        trackColor = c.raised
                    )
                    if (card != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(card.word, style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold), color = c.text)
                                    if (card.phonetic.isNotBlank()) {
                                        Text(card.phonetic, style = MaterialTheme.typography.bodyMedium, color = c.dim)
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
                            if (state.phase == AudioPhase.SPEAKING_MEANING || state.phase == AudioPhase.SPEAKING_EXAMPLE || state.phase == AudioPhase.BETWEEN_CARDS) {
                                HorizontalDivider(color = c.line)
                                Text(card.meaning, style = MaterialTheme.typography.titleLarge, color = c.accentText)
                                if (state.config.includeExample && card.exampleEn.isNotBlank()) {
                                    Text(card.exampleEn, style = MaterialTheme.typography.bodyMedium, color = c.text)
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VbTextButton(s.actionPreviousArrow, onClick = { controller.previous() })
                        VbButton(
                            text = if (state.phase == AudioPhase.PAUSED) s.audioResume else s.audioPause,
                            primary = true,
                            onClick = { if (state.phase == AudioPhase.PAUSED) controller.resume() else controller.pause() }
                        )
                        VbTextButton(s.actionRepeat, onClick = { controller.replayCurrent() })
                        VbTextButton(s.actionNextArrow, onClick = { controller.skipNext() })
                        Spacer(Modifier.weight(1f))
                        VbTextButton(s.actionStop, onClick = { controller.stop() })
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioWaveformBars(active: Boolean, barColor: Color, idleColor: Color) {
    val transition = rememberInfiniteTransition(label = "desktopAudioWave")
    val offsets = listOf(0, 140, 280, 190, 60)
    val baseHeights = listOf(10f, 16f, 20f, 14f, 10f)
    val color = if (active) barColor else idleColor
    Row(
        modifier = Modifier.height(40.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        offsets.forEachIndexed { idx, delayMs ->
            val factor by transition.animateFloat(
                initialValue = 0.35f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 480 + delayMs, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "dBar$idx"
            )
            val h = if (active) (baseHeights[idx] + 20f * factor).dp else (baseHeights[idx] * 0.6f).dp
            Box(
                modifier = Modifier
                    .width(6.dp)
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
    Box(modifier = Modifier.size(52.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(52.dp)) {
            val strokeW = 5.dp.toPx()
            val arcSize = Size(size.width - strokeW, size.height - strokeW)
            val topLeft = Offset(strokeW / 2f, strokeW / 2f)
            val style = Stroke(width = strokeW, cap = StrokeCap.Round)
            drawArc(color = trackColor, startAngle = 0f, sweepAngle = 360f, useCenter = false, topLeft = topLeft, size = arcSize, style = style)
            drawArc(color = accentColor, startAngle = -90f, sweepAngle = 360f * fraction, useCenter = false, topLeft = topLeft, size = arcSize, style = style)
        }
        Text("${remainingSec}s", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = textColor)
    }
}
