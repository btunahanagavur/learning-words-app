package com.vocabolt.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.study.StoryPlanner
import com.vocabolt.ui.IosStorySource
import com.vocabolt.ui.VocaIosHost
import com.vocabolt.ui.components.VbBanner
import com.vocabolt.ui.components.VbChoicePill
import com.vocabolt.ui.components.VbIcons
import com.vocabolt.ui.components.VbPrimaryButton
import com.vocabolt.ui.components.VbSecondaryButton
import com.vocabolt.ui.components.VbSectionCard
import com.vocabolt.ui.theme.VocaTheme

private val IOS_STORY_LEVELS = listOf("A2", "B1", "B2", "C1")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StorySheet(
    host: VocaIosHost,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val state by host.storyState.collectAsState()
    var selectedChipWord by remember { mutableStateOf<WordEntry?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(onClick = {
                host.stopSpeaking()
                onBack()
            }) {
                Icon(VbIcons.ArrowBack, contentDescription = s.actionBack, tint = c.text)
            }
            Text(
                text = "AI Mini Hikâye",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = c.text,
                modifier = Modifier.weight(1f)
            )
        }

        VbSectionCard {
            Text("Kelime Kaynağı", style = MaterialTheme.typography.labelMedium, color = c.dim)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IosStorySource.entries.forEach { src ->
                    VbChoicePill(
                        text = src.label,
                        selected = state.source == src,
                        onClick = { host.setStorySource(src) }
                    )
                }
            }
            Text("CEFR seviyesi", style = MaterialTheme.typography.labelMedium, color = c.dim)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IOS_STORY_LEVELS.forEach { lv ->
                    VbChoicePill(
                        text = lv,
                        selected = state.level == lv,
                        onClick = { host.setStoryLevel(lv) }
                    )
                }
            }
            Text("Tür", style = MaterialTheme.typography.labelMedium, color = c.dim)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VbChoicePill(
                    text = s.storyGenreAuto,
                    selected = state.preferredGenre == null,
                    onClick = { host.setStoryGenre(null) }
                )
                StoryPlanner.GENRES.forEach { g ->
                    VbChoicePill(
                        text = g,
                        selected = state.preferredGenre == g,
                        onClick = { host.setStoryGenre(g) }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VbPrimaryButton(
                    text = if (state.loading) "Hikâye yazılıyor…" else if (state.story != null) s.storyAnother else "Hikâye üret",
                    enabled = !state.loading,
                    onClick = {
                        selectedChipWord = null
                        host.generateStory()
                    },
                    modifier = Modifier.weight(1f)
                )
                if (state.loading) {
                    CircularProgressIndicator(color = c.accent, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                }
            }
        }

        state.error?.let { err ->
            VbBanner(text = err, dotColor = c.bad)
        }

        state.story?.let { story ->
            VbSectionCard {
                Text(
                    text = story.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = c.text
                )
                val planHint = story.plan?.let { " · ${it.genre}" }.orEmpty()
                Text(
                    text = "Model: ${story.usedModel} · ${state.level}$planHint",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.dim
                )
                val highlighted = remember(story.storyEn, state.targetWords, c.accentText) {
                    buildAnnotatedString {
                        append(story.storyEn)
                        val lower = story.storyEn.lowercase()
                        for (w in state.targetWords) {
                            val needle = w.word.trim().lowercase()
                            if (needle.length < 2) continue
                            var idx = lower.indexOf(needle)
                            while (idx >= 0) {
                                addStyle(
                                    SpanStyle(color = c.accentText, fontWeight = FontWeight.Bold),
                                    start = idx,
                                    end = (idx + needle.length).coerceAtMost(story.storyEn.length)
                                )
                                idx = lower.indexOf(needle, idx + needle.length)
                            }
                        }
                    }
                }
                Text(text = highlighted, style = MaterialTheme.typography.bodyLarge, color = c.text)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VbSecondaryButton(
                        text = "Dinle",
                        onClick = { host.speak(story.storyEn) },
                        modifier = Modifier.weight(1f)
                    )
                    VbSecondaryButton(
                        text = if (state.showTurkish) "Gizle" else "Türkçesi",
                        onClick = { host.toggleStoryTurkish() },
                        modifier = Modifier.weight(1f)
                    )
                }
                AnimatedVisibility(visible = state.showTurkish && story.storyTr.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = c.raised,
                        border = BorderStroke(1.dp, c.line),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = story.storyTr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.dim,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            if (story.questions.isNotEmpty()) {
                VbSectionCard {
                    Text(
                        text = s.storyQuestionsTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = c.text
                    )
                    story.questions.forEachIndexed { qIdx, q ->
                        val picked = state.pickedAnswers[qIdx]
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "${qIdx + 1}. ${q.prompt}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = c.text
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                q.options.forEachIndexed { optIdx, opt ->
                                    val isCorrect = picked != null && optIdx == q.answerIndex
                                    val isWrong = picked == optIdx && optIdx != q.answerIndex
                                    VbChoicePill(
                                        text = opt + when {
                                            isCorrect -> " ✓"
                                            isWrong -> " ✗"
                                            else -> ""
                                        },
                                        selected = isCorrect || picked == optIdx,
                                        onClick = { if (picked == null) host.answerStoryQuestion(qIdx, optIdx) }
                                    )
                                }
                            }
                        }
                        if (qIdx < story.questions.lastIndex) HorizontalDivider(color = c.line)
                    }
                }
            }

            if (state.targetWords.isNotEmpty()) {
                VbSectionCard {
                    Text(
                        text = "Hikâyedeki Kelimeler (dinlemek ve anlamı görmek için dokun)",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.dim
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.targetWords.forEach { w ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selectedChipWord?.word == w.word) c.accent.copy(alpha = 0.2f) else c.raised)
                                    .clickable {
                                        selectedChipWord = w
                                        host.speak(w.word)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(w.word, style = MaterialTheme.typography.labelMedium, color = c.text)
                            }
                        }
                    }
                    selectedChipWord?.let { w ->
                        VbBanner(text = "${w.word}: ${w.turkish}", dotColor = c.accent)
                    }
                }
            }
        }
    }
}
