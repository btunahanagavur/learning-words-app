package com.snapword.app.ui.screens

import com.snapword.app.ui.components.VbIcons
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import com.snapword.app.ui.components.VbChoicePill
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.snapword.app.data.local.OfflineDictionary
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.data.remote.GeminiTranslator
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.study.StoryPlan
import com.snapword.app.domain.study.StoryPlanner
import com.snapword.app.ui.components.SnapCard
import com.snapword.app.ui.components.TactileButton
import com.snapword.app.ui.components.TactileSecondaryButton
import com.snapword.app.ui.theme.SnapTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class StorySource(val label: String) {
    DUE("Tekrar Bekleyenler"),
    RECENT("Son Eklenenler"),
    HARDEST("Zorlandıklarım"),
    RANDOM("Rastgele")
}

private val STORY_LEVELS = listOf("A2", "B1", "B2", "C1")

data class StoryUiState(
    val source: StorySource = StorySource.DUE,
    val level: String = "B1",
    val preferredGenre: String? = null,
    val loading: Boolean = false,
    val targetWords: List<WordEntry> = emptyList(),
    val story: GeminiTranslator.StoryResult? = null,
    val error: String? = null,
    val showTurkish: Boolean = false,
    val pickedAnswers: Map<Int, Int> = emptyMap()
)

class StoryViewModel(
    private val repository: WordRepository,
    private val prefs: PrefsStore,
    private val offlineDictionary: OfflineDictionary? = null
) : ViewModel() {
    private val _state = MutableStateFlow(StoryUiState())
    val state: StateFlow<StoryUiState> = _state.asStateFlow()

    fun setSource(source: StorySource) = _state.update { it.copy(source = source) }
    fun setLevel(level: String) = _state.update { it.copy(level = level) }
    fun setGenre(genre: String?) = _state.update { it.copy(preferredGenre = genre) }
    fun toggleTurkish() = _state.update { it.copy(showTurkish = !it.showTurkish) }
    fun answerQuestion(questionIdx: Int, optionIdx: Int) =
        _state.update { it.copy(pickedAnswers = it.pickedAnswers + (questionIdx to optionIdx)) }

    fun generate() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null, showTurkish = false, pickedAnswers = emptyMap()) }
            val all = repository.getAllWordsOnce()
            val chosen = when (_state.value.source) {
                StorySource.DUE -> {
                    val now = System.currentTimeMillis()
                    all.filter { !it.suspended && it.dueAt <= now }.take(6).ifEmpty { all.take(6) }
                }
                StorySource.RECENT -> all.sortedByDescending { it.createdAt }.take(6)
                StorySource.HARDEST -> all.filter { it.wrongCount > 0 }.sortedByDescending { it.wrongCount }.take(6)
                    .ifEmpty { all.take(6) }
                StorySource.RANDOM -> all.shuffled().take(6)
            }
            if (chosen.size < 2) {
                _state.update {
                    it.copy(
                        loading = false,
                        error = com.snapword.app.i18n.stringsFor(prefs.settings.value.appLanguage).storyMinWordsErr
                    )
                }
                return@launch
            }
            if (!prefs.settings.value.effectiveOnlineEnrichment) {
                _state.update {
                    it.copy(
                        loading = false,
                        error = com.snapword.app.i18n.stringsFor(prefs.settings.value.appLanguage).storyOnlineErr
                    )
                }
                return@launch
            }
            val safeChosen = chosen.filter {
                com.snapword.app.domain.SensitiveText.find(it.word) == null &&
                    com.snapword.app.domain.SensitiveText.find(it.turkish) == null
            }
            if (safeChosen.size < 2) {
                _state.update {
                    it.copy(
                        loading = false,
                        error = com.snapword.app.i18n.stringsFor(prefs.settings.value.appLanguage).storySensitiveErr
                    )
                }
                return@launch
            }
            val fields = offlineDictionary?.fieldsForWords(safeChosen.map { it.word })
                ?.values?.flatten()?.toSet().orEmpty()
            val recent = prefs.settings.value.recentStoryPlanKeys.mapNotNull { StoryPlan.fromKey(it) }
            val plan = StoryPlanner.next(
                fields = fields,
                recent = recent,
                random = Random.Default,
                preferredGenre = _state.value.preferredGenre
            )
            runCatching {
                GeminiTranslator.generateStory(
                    words = safeChosen,
                    level = _state.value.level,
                    apiKey = prefs.getApiKey(),
                    model = prefs.getModel(),
                    plan = plan
                )
            }.onSuccess { res ->
                prefs.addRecentStoryPlanKey(plan.key)
                _state.update {
                    it.copy(
                        loading = false,
                        targetWords = safeChosen,
                        story = res,
                        error = null
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        loading = false,
                        error = err.message ?: com.snapword.app.i18n.stringsFor(prefs.settings.value.appLanguage).storyFailErr
                    )
                }
            }
        }
    }

    companion object {
        fun factory(
            repository: WordRepository,
            prefs: PrefsStore,
            offlineDictionary: OfflineDictionary? = null
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    StoryViewModel(repository, prefs, offlineDictionary) as T
            }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoryScreen(
    viewModel: StoryViewModel,
    isSpeaking: Boolean,
    onSpeak: (String) -> Unit,
    onStopSpeak: () -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = SnapTheme.colors
    val s = SnapTheme.strings
    var selectedChipWord by remember { mutableStateOf<WordEntry?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {
                onStopSpeak()
                onBack()
            }) {
                Icon(VbIcons.Close, contentDescription = s.actionClose)
            }
            Text(
                text = s.storyTitle,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f)
            )
        }

        SnapCard(contentPadding = PaddingValues(16.dp)) {
            Text(text = s.storySourceLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StorySource.entries.forEach { src ->
                    VbChoicePill(
                        text = when (src) { StorySource.DUE -> s.storySourceDue; StorySource.RECENT -> s.storySourceRecent; StorySource.HARDEST -> s.storySourceHardest; StorySource.RANDOM -> s.storySourceRandom },
                        selected = state.source == src,
                        onClick = { viewModel.setSource(src) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(text = s.storyCefrLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                STORY_LEVELS.forEach { lv ->
                    VbChoicePill(
                        text = lv,
                        selected = state.level == lv,
                        onClick = { viewModel.setLevel(lv) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(text = s.storyGenreLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VbChoicePill(
                    text = s.storyGenreAuto,
                    selected = state.preferredGenre == null,
                    onClick = { viewModel.setGenre(null) }
                )
                StoryPlanner.GENRES.forEach { g ->
                    VbChoicePill(
                        text = g,
                        selected = state.preferredGenre == g,
                        onClick = { viewModel.setGenre(g) }
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            TactileButton(
                onClick = {
                    selectedChipWord = null
                    viewModel.generate()
                },
                enabled = !state.loading,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.loading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                }
                Text(if (state.loading) s.storyGenerating else if (state.story != null) s.storyAnother else s.storyGenerate)
            }
        }

        state.error?.let { err ->
            SnapCard(containerColor = colors.dangerSoftBg, borderColor = colors.dangerRed.copy(alpha = 0.35f)) {
                Text(text = err, color = colors.dangerRed, style = MaterialTheme.typography.bodyMedium)
            }
        }

        state.story?.let { story ->
            SnapCard(contentPadding = PaddingValues(18.dp)) {
                Text(text = story.title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
                Spacer(Modifier.height(4.dp))
                val planHint = story.plan?.let { " • ${it.genre}" }.orEmpty()
                Text(
                    text = "Model: ${story.usedModel} • ${state.level}$planHint",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                val highlighted = remember(story.storyEn, state.targetWords) {
                    buildAnnotatedString {
                        append(story.storyEn)
                        val lowerStory = story.storyEn.lowercase()
                        for (w in state.targetWords) {
                            val needle = w.word.trim().lowercase()
                            if (needle.length < 2) continue
                            var idx = lowerStory.indexOf(needle)
                            while (idx >= 0) {
                                addStyle(
                                    SpanStyle(
                                        color = colors.violetAccent,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    start = idx,
                                    end = (idx + needle.length).coerceAtMost(story.storyEn.length)
                                )
                                idx = lowerStory.indexOf(needle, idx + needle.length)
                            }
                        }
                    }
                }
                Text(text = highlighted, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TactileSecondaryButton(
                        onClick = { if (isSpeaking) onStopSpeak() else onSpeak(story.storyEn) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            if (isSpeaking) VbIcons.Stop else VbIcons.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(if (isSpeaking) s.actionStop else s.actionListen)
                    }
                    TactileSecondaryButton(
                        onClick = viewModel::toggleTurkish,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(VbIcons.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(if (state.showTurkish) s.actionHide else s.storyShowTr)
                    }
                }
                AnimatedVisibility(visible = state.showTurkish && story.storyTr.isNotBlank()) {
                    Column {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = story.storyTr,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            if (story.questions.isNotEmpty()) {
                SnapCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        text = s.storyQuestionsTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(Modifier.height(10.dp))
                    story.questions.forEachIndexed { qIdx, q ->
                        val picked = state.pickedAnswers[qIdx]
                        Text(
                            text = "${qIdx + 1}. ${q.prompt}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                    onClick = { if (picked == null) viewModel.answerQuestion(qIdx, optIdx) }
                                )
                            }
                        }
                        if (qIdx < story.questions.lastIndex) Spacer(Modifier.height(12.dp))
                    }
                }
            }

            if (state.targetWords.isNotEmpty()) {
                SnapCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        text = s.storyWordsHint,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.targetWords.forEach { w ->
                            AssistChip(
                                onClick = {
                                    selectedChipWord = w
                                    onSpeak(w.word)
                                },
                                label = { Text(w.word) }
                            )
                        }
                    }
                    selectedChipWord?.let { w ->
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = colors.softAccentBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${w.word}: ",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = w.turkish,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
