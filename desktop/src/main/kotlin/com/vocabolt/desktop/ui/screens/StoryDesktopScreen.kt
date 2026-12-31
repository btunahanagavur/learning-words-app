package com.vocabolt.desktop.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.snapword.app.data.remote.GeminiTranslator
import com.snapword.app.domain.SensitiveText
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.study.StoryPlan
import com.snapword.app.domain.study.StoryPlanner
import com.vocabolt.desktop.ui.DesktopAppState
import com.vocabolt.desktop.ui.components.VbBanner
import com.vocabolt.desktop.ui.components.VbButton
import com.vocabolt.desktop.ui.components.VbChoicePill
import com.vocabolt.desktop.ui.components.VbIcons
import com.vocabolt.desktop.ui.components.VbTextButton
import com.vocabolt.desktop.ui.theme.VocaTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

private enum class DesktopStorySource(val label: String) {
    DUE("Tekrar Bekleyenler"),
    RECENT("Son Eklenenler"),
    HARDEST("Zorlandıklarım"),
    RANDOM("Rastgele")
}

private val DESKTOP_STORY_LEVELS = listOf("A2", "B1", "B2", "C1")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoryDesktopScreen(
    appState: DesktopAppState,
    onBack: () -> Unit
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val scope = rememberCoroutineScope()
    val isSpeaking by appState.speaker.isSpeaking.collectAsState()

    var source by remember { mutableStateOf(DesktopStorySource.DUE) }
    var level by remember { mutableStateOf("B1") }
    var preferredGenre by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var targetWords by remember { mutableStateOf<List<WordEntry>>(emptyList()) }
    var story by remember { mutableStateOf<GeminiTranslator.StoryResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var showTurkish by remember { mutableStateOf(false) }
    var pickedAnswers by remember { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var selectedChipWord by remember { mutableStateOf<WordEntry?>(null) }

    fun generate() {
        if (loading) return
        selectedChipWord = null
        loading = true
        error = null
        showTurkish = false
        pickedAnswers = emptyMap()
        scope.launch {
            val outcome = withContext(Dispatchers.IO) {
                val all = appState.repository.getAllWordsOnce()
                val now = System.currentTimeMillis()
                val chosen = when (source) {
                    DesktopStorySource.DUE -> all.filter { !it.suspended && it.dueAt <= now }.take(6).ifEmpty { all.take(6) }
                    DesktopStorySource.RECENT -> all.sortedByDescending { it.createdAt }.take(6)
                    DesktopStorySource.HARDEST -> all.filter { it.wrongCount > 0 }.sortedByDescending { it.wrongCount }.take(6)
                        .ifEmpty { all.take(6) }
                    DesktopStorySource.RANDOM -> all.shuffled().take(6)
                }
                if (chosen.size < 2) {
                    return@withContext Result.failure<Pair<List<WordEntry>, GeminiTranslator.StoryResult>>(
                        IllegalStateException(s.storyMinWordsErr)
                    )
                }
                val settings = appState.prefs.settings.value
                if (!settings.effectiveOnlineEnrichment) {
                    return@withContext Result.failure(
                        IllegalStateException(s.storyOnlineErr)
                    )
                }
                val apiKey = appState.prefs.getApiKey().trim()
                if (apiKey.isEmpty()) {
                    return@withContext Result.failure(
                        IllegalStateException(s.msgMissingApiKey)
                    )
                }
                val safeChosen = chosen.filter {
                    SensitiveText.find(it.word) == null && SensitiveText.find(it.turkish) == null
                }
                if (safeChosen.size < 2) {
                    return@withContext Result.failure(
                        IllegalStateException(s.storySensitiveErr)
                    )
                }
                val fields = appState.dictionary.fieldsForWords(safeChosen.map { it.word })
                    .values.flatten().toSet()
                val recent = settings.recentStoryPlanKeys.mapNotNull { StoryPlan.fromKey(it) }
                val plan = StoryPlanner.next(
                    fields = fields,
                    recent = recent,
                    random = Random.Default,
                    preferredGenre = preferredGenre
                )
                runCatching {
                    val generated = GeminiTranslator.generateStory(
                        words = safeChosen,
                        level = level,
                        apiKey = apiKey,
                        model = appState.prefs.getModel(),
                        plan = plan
                    )
                    appState.prefs.addRecentStoryPlanKey(plan.key)
                    safeChosen to generated
                }
            }
            outcome.fold(
                onSuccess = { (wordsUsed, result) ->
                    loading = false
                    targetWords = wordsUsed
                    story = result
                    error = null
                },
                onFailure = { err ->
                    loading = false
                    error = err.message ?: s.storyFailErr
                }
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 48.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 780.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = {
                    appState.speaker.stop()
                    onBack()
                }) {
                    Icon(VbIcons.ArrowBack, contentDescription = s.actionBack, tint = c.dim)
                }
                Text(
                    text = s.storyTitle,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = c.text
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = c.panel,
                border = BorderStroke(1.dp, c.line)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(s.storySourceLabel, style = MaterialTheme.typography.labelMedium, color = c.dim)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DesktopStorySource.entries.forEach { src ->
                            VbChoicePill(text = when (src) { DesktopStorySource.DUE -> s.storySourceDue; DesktopStorySource.RECENT -> s.storySourceRecent; DesktopStorySource.HARDEST -> s.storySourceHardest; DesktopStorySource.RANDOM -> s.storySourceRandom }, selected = source == src, onClick = { source = src })
                        }
                    }
                    Text(s.storyCefrLabel, style = MaterialTheme.typography.labelMedium, color = c.dim)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DESKTOP_STORY_LEVELS.forEach { lv ->
                            VbChoicePill(text = lv, selected = level == lv, onClick = { level = lv })
                        }
                    }
                    Text(s.storyGenreLabel, style = MaterialTheme.typography.labelMedium, color = c.dim)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VbChoicePill(
                            text = s.storyGenreAuto,
                            selected = preferredGenre == null,
                            onClick = { preferredGenre = null }
                        )
                        StoryPlanner.GENRES.forEach { g ->
                            VbChoicePill(text = g, selected = preferredGenre == g, onClick = { preferredGenre = g })
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VbButton(
                            text = if (loading) s.storyGenerating else if (story != null) s.storyAnother else s.storyGenerate,
                            onClick = { generate() },
                            primary = true,
                            enabled = !loading
                        )
                        if (loading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = c.accent)
                        }
                    }
                }
            }

            error?.let { err ->
                VbBanner(text = err, dotColor = c.bad) {}
            }

            story?.let { st ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = c.panel,
                    border = BorderStroke(1.dp, c.line)
                ) {
                    Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = st.title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = c.text
                        )
                        val planHint = st.plan?.let { " · ${it.genre}" }.orEmpty()
                        Text(
                            text = "Model: ${st.usedModel} · $level$planHint",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.dim
                        )
                        val highlighted = remember(st.storyEn, targetWords, c.accentText) {
                            buildAnnotatedString {
                                append(st.storyEn)
                                val lowerStory = st.storyEn.lowercase()
                                for (w in targetWords) {
                                    val needle = w.word.trim().lowercase()
                                    if (needle.length < 2) continue
                                    var idx = lowerStory.indexOf(needle)
                                    while (idx >= 0) {
                                        addStyle(
                                            SpanStyle(color = c.accentText, fontWeight = FontWeight.Bold),
                                            start = idx,
                                            end = (idx + needle.length).coerceAtMost(st.storyEn.length)
                                        )
                                        idx = lowerStory.indexOf(needle, idx + needle.length)
                                    }
                                }
                            }
                        }
                        Text(text = highlighted, style = MaterialTheme.typography.bodyLarge, color = c.text)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            VbButton(
                                text = if (isSpeaking) s.actionStop else s.actionListen,
                                onClick = { if (isSpeaking) appState.speaker.stop() else appState.speaker.speak(st.storyEn) },
                                primary = false
                            )
                            VbButton(
                                text = if (showTurkish) s.actionHide else s.storyShowTr,
                                onClick = { showTurkish = !showTurkish },
                                primary = false
                            )
                        }
                        AnimatedVisibility(visible = showTurkish && st.storyTr.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = c.raised,
                                border = BorderStroke(1.dp, c.line),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = st.storyTr,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.dim,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                }

                if (st.questions.isNotEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = c.panel,
                        border = BorderStroke(1.dp, c.line)
                    ) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = s.storyQuestionsTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = c.text
                            )
                            st.questions.forEachIndexed { qIdx, q ->
                                val picked = pickedAnswers[qIdx]
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "${qIdx + 1}. ${q.prompt}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = c.text
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        q.options.forEachIndexed { optIdx, opt ->
                                            val isCorrect = picked != null && optIdx == q.answerIndex
                                            val isWrong = picked == optIdx && optIdx != q.answerIndex
                                            val suffix = when {
                                                isCorrect -> " ✓"
                                                isWrong -> " ✗"
                                                else -> ""
                                            }
                                            VbChoicePill(
                                                text = opt + suffix,
                                                selected = isCorrect || picked == optIdx,
                                                onClick = {
                                                    if (picked == null) {
                                                        pickedAnswers = pickedAnswers + (qIdx to optIdx)
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                                if (qIdx < st.questions.lastIndex) HorizontalDivider(color = c.line)
                            }
                        }
                    }
                }

                if (targetWords.isNotEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = c.panel,
                        border = BorderStroke(1.dp, c.line)
                    ) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = s.storyWordsHint,
                                style = MaterialTheme.typography.labelMedium,
                                color = c.dim
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                targetWords.forEach { w ->
                                    VbChoicePill(
                                        text = w.word,
                                        selected = selectedChipWord?.word == w.word,
                                        onClick = {
                                            selectedChipWord = w
                                            appState.speaker.speak(w.word)
                                        }
                                    )
                                }
                            }
                            selectedChipWord?.let { w ->
                                VbBanner(text = "${w.word}: ${w.turkish}", dotColor = c.accent) {
                                    VbTextButton(s.actionListen, onClick = { appState.speaker.speak(w.word) })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
