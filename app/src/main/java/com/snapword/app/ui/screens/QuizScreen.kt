package com.snapword.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.WordEntry
import com.snapword.app.ui.components.SnapCard
import com.snapword.app.ui.components.TactileButton
import com.snapword.app.ui.components.TactileSecondaryButton
import com.snapword.app.ui.theme.SnapTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class QuizMode(val label: String) {
    EN_TO_TR("EN → TR"),
    TR_TO_EN("TR → EN"),
    TYPING("Yazma")
}

data class QuizQuestion(
    val target: WordEntry,
    val options: List<WordEntry>
)

data class QuizUiState(
    val loading: Boolean = true,
    val mode: QuizMode = QuizMode.EN_TO_TR,
    val allTags: List<String> = emptyList(),
    val selectedTag: String? = null,
    val questions: List<QuizQuestion> = emptyList(),
    val index: Int = 0,
    val score: Int = 0,
    val selectedOptionId: Long? = null,
    val typingInput: String = "",
    val revealedHints: Int = 0,
    val answered: Boolean = false,
    val lastCorrect: Boolean = false,
    val notEnoughWords: Boolean = false
) {
    val current: QuizQuestion? get() = questions.getOrNull(index)
    val done: Boolean get() = !loading && !notEnoughWords && (questions.isEmpty() || index >= questions.size)
}

class QuizViewModel(
    private val repository: WordRepository
) : ViewModel() {
    private val _state = MutableStateFlow(QuizUiState())
    val state: StateFlow<QuizUiState> = _state.asStateFlow()

    init {
        start(QuizMode.EN_TO_TR, null)
    }

    fun start(mode: QuizMode, tag: String?) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, mode = mode, selectedTag = tag) }
            val all = repository.getAllWordsOnce()
            val tags = all.flatMap { it.tagList() }
                .distinctBy { SearchFold.fold(it) }
                .sortedBy { SearchFold.fold(it) }
            val tagFold = tag?.let { SearchFold.fold(it) }
            val pool = if (tagFold == null) all else all.filter { w ->
                w.tagList().any { SearchFold.fold(it) == tagFold }
            }
            val minNeeded = if (mode == QuizMode.TYPING) 1 else 4
            if (pool.size < minNeeded) {
                _state.update {
                    it.copy(
                        loading = false,
                        allTags = tags,
                        questions = emptyList(),
                        notEnoughWords = true
                    )
                }
                return@launch
            }
            val chosen = pool.shuffled().take(10)
            val qs = chosen.map { target ->
                val distractors = all.filter { it.id != target.id }.shuffled().take(3)
                QuizQuestion(target = target, options = (distractors + target).shuffled())
            }
            _state.update {
                it.copy(
                    loading = false,
                    allTags = tags,
                    questions = qs,
                    index = 0,
                    score = 0,
                    selectedOptionId = null,
                    typingInput = "",
                    revealedHints = 0,
                    answered = false,
                    lastCorrect = false,
                    notEnoughWords = false
                )
            }
        }
    }

    fun pickOption(option: WordEntry) {
        val s = _state.value
        if (s.answered) return
        val q = s.current ?: return
        val correct = option.id == q.target.id
        viewModelScope.launch { repository.logAnswer(q.target.id, correct, "quiz") }
        _state.update {
            it.copy(
                selectedOptionId = option.id,
                answered = true,
                lastCorrect = correct,
                score = it.score + if (correct) 1 else 0
            )
        }
    }

    fun updateTyping(value: String) {
        if (_state.value.answered) return
        _state.update { it.copy(typingInput = value) }
    }

    fun revealHint() {
        val q = _state.value.current ?: return
        _state.update {
            it.copy(revealedHints = (it.revealedHints + 1).coerceAtMost(q.target.word.length))
        }
    }

    fun submitTyping() {
        val s = _state.value
        if (s.answered) return
        val q = s.current ?: return
        val expected = q.target.word.trim().lowercase().replace(Regex("\\s+"), " ")
        val given = s.typingInput.trim().lowercase().replace(Regex("\\s+"), " ")
        val correct = given == expected
        viewModelScope.launch { repository.logAnswer(q.target.id, correct, "quiz") }
        _state.update {
            it.copy(
                answered = true,
                lastCorrect = correct,
                score = it.score + if (correct) 1 else 0
            )
        }
    }

    fun next() {
        _state.update {
            it.copy(
                index = it.index + 1,
                selectedOptionId = null,
                typingInput = "",
                revealedHints = 0,
                answered = false,
                lastCorrect = false
            )
        }
    }

    companion object {
        fun factory(repository: WordRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = QuizViewModel(repository) as T
            }
    }
}

@Composable
fun QuizScreen(
    viewModel: QuizViewModel,
    onSpeak: (String) -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = SnapTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.Close, contentDescription = "Kapat")
            }
            val progress = if (state.questions.isEmpty()) 0f
            else (state.index.toFloat() / state.questions.size.toFloat()).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .weight(1f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Skor: ${state.score}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }

        // Mode & tag chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuizMode.entries.forEach { mode ->
                FilterChip(
                    selected = state.mode == mode,
                    onClick = { viewModel.start(mode, state.selectedTag) },
                    label = { Text(mode.label) }
                )
            }
            state.allTags.forEach { tag ->
                FilterChip(
                    selected = state.selectedTag == tag,
                    onClick = { viewModel.start(state.mode, if (state.selectedTag == tag) null else tag) },
                    label = { Text("#$tag") }
                )
            }
        }

        when {
            state.loading -> {
                Text("Quiz hazırlanıyor...", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            state.notEnoughWords -> {
                SnapCard(contentPadding = PaddingValues(24.dp)) {
                    Text(
                        text = "Yeterli kelime yok",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Çoktan seçmeli quiz için en az 4 kelime gerekiyor. Yazma modunu deneyebilir veya yeni kelimeler ekleyebilirsin.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    TactileButton(
                        onClick = { viewModel.start(QuizMode.TYPING, state.selectedTag) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Yazma Modunu Dene") }
                }
            }
            state.done -> {
                val pct = if (state.questions.isEmpty()) 0 else (state.score * 100 / state.questions.size)
                SnapCard(contentPadding = PaddingValues(24.dp)) {
                    Text(
                        text = "Quiz Tamamlandı!",
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "${state.score} / ${state.questions.size} doğru (%$pct)",
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (pct >= 70) colors.successGreen else colors.streakOrange,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(18.dp))
                    TactileButton(
                        onClick = { viewModel.start(state.mode, state.selectedTag) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Yeniden Başlat")
                    }
                    Spacer(Modifier.height(8.dp))
                    TactileSecondaryButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                        Text("Geri Dön")
                    }
                }
            }
            else -> {
                val q = state.current ?: return@Column
                SnapCard(contentPadding = PaddingValues(22.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Soru ${state.index + 1} / ${state.questions.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (state.mode == QuizMode.EN_TO_TR || state.answered) {
                            IconButton(onClick = { onSpeak(q.target.word) }) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Seslendir", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    val promptText = if (state.mode == QuizMode.EN_TO_TR) q.target.word else q.target.turkish
                    Text(
                        text = promptText,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (state.mode == QuizMode.EN_TO_TR && q.target.phonetic.isNotBlank()) {
                        Text(
                            text = q.target.phonetic,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (state.mode == QuizMode.TYPING) {
                    val hintPreview = if (state.revealedHints > 0) {
                        q.target.word.mapIndexed { idx, ch ->
                            if (idx < state.revealedHints || ch == ' ') ch else '_'
                        }.joinToString(" ")
                    } else null

                    OutlinedTextField(
                        value = state.typingInput,
                        onValueChange = viewModel::updateTyping,
                        label = { Text("İngilizce karşılığını yaz") },
                        singleLine = true,
                        enabled = !state.answered,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (hintPreview != null) {
                        Text(
                            text = "İpucu: $hintPreview",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (!state.answered) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TactileSecondaryButton(
                                onClick = viewModel::revealHint,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Harf İpucu")
                            }
                            TactileButton(
                                onClick = viewModel::submitTyping,
                                enabled = state.typingInput.isNotBlank(),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Kontrol Et")
                            }
                        }
                    } else {
                        Text(
                            text = if (state.lastCorrect) "Doğru! ${q.target.word}" else "Doğru cevap: ${q.target.word}",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (state.lastCorrect) colors.successGreen else colors.dangerRed
                        )
                    }
                } else {
                    q.options.forEach { option ->
                        val isTarget = option.id == q.target.id
                        val isSelected = option.id == state.selectedOptionId
                        val bg = when {
                            !state.answered -> MaterialTheme.colorScheme.surface
                            isTarget -> colors.successGreen
                            isSelected -> colors.dangerRed
                            else -> MaterialTheme.colorScheme.surface
                        }
                        val shadow = when {
                            !state.answered -> colors.cardBorder
                            isTarget -> colors.successShadow
                            isSelected -> colors.dangerShadow
                            else -> colors.cardBorder
                        }
                        val fg = when {
                            state.answered && (isTarget || isSelected) -> Color.White
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        TactileButton(
                            onClick = { viewModel.pickOption(option) },
                            enabled = !state.answered || isTarget || isSelected,
                            containerColor = bg,
                            shadowColor = shadow,
                            contentColor = fg,
                            border = if (!state.answered) {
                                androidx.compose.foundation.BorderStroke(1.5.dp, colors.cardBorder)
                            } else null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (state.mode == QuizMode.EN_TO_TR) option.turkish else option.word,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                if (state.answered) {
                    Spacer(Modifier.height(4.dp))
                    TactileButton(
                        onClick = viewModel::next,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (state.index + 1 >= state.questions.size) "Sonucu Gör" else "Sonraki Soru")
                    }
                }
            }
        }
    }
}
