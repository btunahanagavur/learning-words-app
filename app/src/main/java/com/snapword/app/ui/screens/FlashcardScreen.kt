package com.snapword.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordFormat
import com.snapword.app.ui.components.CefrBadge
import com.snapword.app.ui.components.SnapCard
import com.snapword.app.ui.components.TactileButton
import com.snapword.app.ui.components.TactileSecondaryButton
import com.snapword.app.ui.theme.SnapTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FlashcardUndo(
    val previousEntry: WordEntry,
    val wasPractice: Boolean,
    val wasCorrect: Boolean,
    val reInsertedIndex: Int
)

data class FlashcardUiState(
    val loading: Boolean = true,
    val deck: List<WordEntry> = emptyList(),
    val index: Int = 0,
    val totalInitial: Int = 0,
    val flipped: Boolean = false,
    val reverse: Boolean = false,
    val requestedPractice: Boolean = false,
    val practiceMode: Boolean = false,
    val selectedTag: String? = null,
    val allTags: List<String> = emptyList(),
    val reviewedCount: Int = 0,
    val correctCount: Int = 0,
    val undoStack: List<FlashcardUndo> = emptyList()
) {
    val current: WordEntry? get() = deck.getOrNull(index)
    val done: Boolean get() = !loading && (deck.isEmpty() || index >= deck.size)
}

class FlashcardViewModel(
    private val repository: WordRepository,
    initialReverse: Boolean = false,
    private val onReverseChanged: (Boolean) -> Unit = {}
) : ViewModel() {

    constructor(repository: WordRepository, prefs: PrefsStore) : this(
        repository = repository,
        initialReverse = prefs.settings.value.flashReverse,
        onReverseChanged = { prefs.setFlashReverse(it) }
    )

    private val _state = MutableStateFlow(FlashcardUiState(reverse = initialReverse))
    val state: StateFlow<FlashcardUiState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var actionJob: Job? = null
    @Volatile
    private var actionBusy = false

    init {
        loadDeck(practice = false, tag = null)
    }

    fun loadDeck(practice: Boolean, tag: String?) {
        loadJob?.cancel()
        actionJob?.cancel()
        actionBusy = false
        loadJob = viewModelScope.launch {
            _state.update { it.copy(loading = true, flipped = false) }
            val all = repository.getAllWordsOnce()
            val tags = all.flatMap { it.tagList() }
                .distinctBy { SearchFold.fold(it) }
                .sortedBy { SearchFold.fold(it) }
            val tagFold = tag?.let { SearchFold.fold(it) }
            val byTag = if (tagFold == null) all else all.filter { w ->
                w.tagList().any { SearchFold.fold(it) == tagFold }
            }
            val activeByTag = byTag.filter { !it.suspended }
            val now = System.currentTimeMillis()
            val due = activeByTag.filter { it.dueAt <= now }.sortedBy { it.dueAt }
            val finalPractice = practice || (due.isEmpty() && activeByTag.isNotEmpty())
            val deck = if (finalPractice) activeByTag.shuffled() else due

            _state.update {
                it.copy(
                    loading = false,
                    deck = deck,
                    index = 0,
                    totalInitial = deck.size,
                    flipped = false,
                    requestedPractice = practice,
                    practiceMode = finalPractice,
                    selectedTag = tag,
                    allTags = tags,
                    reviewedCount = 0,
                    correctCount = 0,
                    undoStack = emptyList()
                )
            }
        }
    }

    fun flip() {
        _state.update { it.copy(flipped = !it.flipped) }
    }

    fun toggleReverse() {
        val next = !_state.value.reverse
        onReverseChanged(next)
        _state.update { it.copy(reverse = next, flipped = false) }
    }

    fun togglePractice() {
        loadDeck(practice = !_state.value.practiceMode, tag = _state.value.selectedTag)
    }

    fun selectTag(tag: String?) {
        loadDeck(practice = _state.value.requestedPractice, tag = tag)
    }

    fun grade(grade: Srs.Grade) {
        if (actionBusy) return
        val s = _state.value
        val card = s.current ?: return
        val isCorrect = grade != Srs.Grade.AGAIN
        actionBusy = true
        actionJob = viewModelScope.launch {
            try {
                val updated = if (s.practiceMode) {
                    repository.logAnswer(card.id, isCorrect, "practice")
                    card.copy(
                        correctCount = card.correctCount + if (isCorrect) 1 else 0,
                        wrongCount = card.wrongCount + if (isCorrect) 0 else 1
                    )
                } else {
                    repository.applyReview(card, grade)
                }
                val newDeck = s.deck.toMutableList()
                var reInsertedAt = -1
                if (grade == Srs.Grade.AGAIN && newDeck.size - s.index > 1) {
                    val insertIdx = minOf(newDeck.size, s.index + 3)
                    newDeck.add(insertIdx, updated)
                    reInsertedAt = insertIdx
                }
                actionBusy = false
                _state.update {
                    it.copy(
                        deck = newDeck,
                        index = s.index + 1,
                        flipped = false,
                        reviewedCount = s.reviewedCount + 1,
                        correctCount = s.correctCount + if (isCorrect) 1 else 0,
                        undoStack = s.undoStack + FlashcardUndo(card, s.practiceMode, isCorrect, reInsertedAt)
                    )
                }
            } finally {
                actionBusy = false
            }
        }
    }

    fun undo() {
        if (actionBusy) return
        val s = _state.value
        val last = s.undoStack.lastOrNull() ?: return
        actionBusy = true
        actionJob = viewModelScope.launch {
            try {
                if (last.wasPractice) {
                    repository.undoPracticeAnswer(last.previousEntry.id, last.wasCorrect)
                } else {
                    repository.undoReview(last.previousEntry)
                }
                val restoredDeck = s.deck.toMutableList()
                if (last.reInsertedIndex in restoredDeck.indices) {
                    restoredDeck.removeAt(last.reInsertedIndex)
                }
                actionBusy = false
                _state.update {
                    it.copy(
                        deck = restoredDeck,
                        index = (s.index - 1).coerceAtLeast(0),
                        flipped = true,
                        reviewedCount = (s.reviewedCount - 1).coerceAtLeast(0),
                        correctCount = (s.correctCount - if (last.wasCorrect) 1 else 0).coerceAtLeast(0),
                        undoStack = s.undoStack.dropLast(1)
                    )
                }
            } finally {
                actionBusy = false
            }
        }
    }

    companion object {
        fun factory(repository: WordRepository, prefs: PrefsStore): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    FlashcardViewModel(repository, prefs) as T
            }
    }
}

@Composable
fun FlashcardScreen(
    viewModel: FlashcardViewModel,
    autoSpeak: Boolean,
    onSpeak: (String) -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = SnapTheme.colors
    val card = state.current

    LaunchedEffect(state.index, card?.id, state.reverse) {
        if (autoSpeak && !state.reverse && card != null && !state.done) {
            onSpeak(card.word)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.Close, contentDescription = "Kapat")
            }
            val progress = if (state.deck.isEmpty()) 1f
            else (state.index.toFloat() / state.deck.size.toFloat()).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .weight(1f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "${minOf(state.index, state.deck.size)}/${state.deck.size}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            IconButton(
                onClick = viewModel::undo,
                enabled = state.undoStack.isNotEmpty()
            ) {
                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Son kartı geri al")
            }
        }

        // Control chips (Reverse / Practice / Tags)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = state.reverse,
                onClick = viewModel::toggleReverse,
                leadingIcon = { Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(if (state.reverse) "TR → EN" else "EN → TR") }
            )
            FilterChip(
                selected = state.practiceMode,
                onClick = viewModel::togglePractice,
                label = { Text(if (state.practiceMode) "Pratik Modu" else "SRS Modu") }
            )
            state.allTags.forEach { tag ->
                FilterChip(
                    selected = state.selectedTag == tag,
                    onClick = { viewModel.selectTag(if (state.selectedTag == tag) null else tag) },
                    label = { Text("#$tag") }
                )
            }
        }

        if (state.loading) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Kartlar hazırlanıyor...", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else if (state.done || card == null) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                SnapCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(24.dp)
                ) {
                    Text(
                        text = if (state.totalInitial == 0) "Henüz kelime yok" else "Oturum tamamlandı!",
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    val acc = if (state.reviewedCount > 0) (state.correctCount * 100 / state.reviewedCount) else 0
                    Text(
                        text = if (state.reviewedCount > 0) {
                            "${state.reviewedCount} kart çalıştın • %$acc doğruluk"
                        } else {
                            "Tekrar bekleyen kelime kalmadı. İstersen serbest pratik modunda devam edebilirsin."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(18.dp))
                    TactileButton(
                        onClick = { viewModel.loadDeck(practice = true, tag = state.selectedTag) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Pratik Modunda Devam Et")
                    }
                    Spacer(Modifier.height(8.dp))
                    TactileSecondaryButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                        Text("Ana Sayfaya Dön")
                    }
                }
            }
        } else {
            // 3D Flip Card (S7: reset rotation animation cleanly per card)
            key(state.index, card.id) {
                val rotation by animateFloatAsState(
                    targetValue = if (state.flipped) 180f else 0f,
                    animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
                    label = "cardFlip"
                )
                val density = LocalDensity.current.density

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .graphicsLayer {
                            rotationY = rotation
                            cameraDistance = 12f * density
                        }
                        .clickable { viewModel.flip() },
                    contentAlignment = Alignment.Center
                ) {
                    if (rotation <= 90f) {
                        // Front face
                        SnapCard(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(24.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (card.level.isNotBlank()) CefrBadge(card.level) else Spacer(Modifier.width(1.dp))
                                if (!state.reverse) {
                                    IconButton(onClick = { onSpeak(card.word) }) {
                                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Seslendir", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = if (state.reverse) card.turkish else card.word,
                                    style = MaterialTheme.typography.displaySmall,
                                    textAlign = TextAlign.Center
                                )
                                if (!state.reverse) {
                                    val meta = WordFormat.meta(card)
                                    if (meta.isNotEmpty()) {
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Çevirmek için karta dokun",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        // Back face (counter-rotated so text never mirrors)
                        SnapCard(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { rotationY = 180f },
                            contentPadding = PaddingValues(24.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (card.level.isNotBlank()) CefrBadge(card.level) else Spacer(Modifier.width(1.dp))
                                IconButton(onClick = { onSpeak(card.word) }) {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Seslendir", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = card.word,
                                    style = MaterialTheme.typography.headlineMedium,
                                    textAlign = TextAlign.Center
                                )
                                val meta = WordFormat.meta(card)
                                if (meta.isNotEmpty()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = card.turkish,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center
                                )
                                if (card.contextSentence.isNotBlank()) {
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = "Bağlam: \"${card.contextSentence}\"",
                                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                val examples = WordFormat.examples(card)
                                if (examples.isNotEmpty()) {
                                    Spacer(Modifier.height(14.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        examples.forEach { ex ->
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(modifier = Modifier.padding(12.dp)) {
                                                    Text(
                                                        text = ex.en,
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic)
                                                    )
                                                    if (ex.tr.isNotBlank()) {
                                                        Spacer(Modifier.height(4.dp))
                                                        Text(
                                                            text = ex.tr,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                val extra = WordFormat.extra(card)
                                if (extra.isNotBlank()) {
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = extra,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Actions
            if (!state.flipped) {
                TactileButton(
                    onClick = viewModel::flip,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cevabı Göster")
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GradeButton(
                        label = "Bilemedim",
                        preview = if (state.practiceMode) "Tekrar" else Srs.preview(card, Srs.Grade.AGAIN),
                        bg = colors.dangerRed,
                        shadow = colors.dangerShadow,
                        onClick = { viewModel.grade(Srs.Grade.AGAIN) },
                        modifier = Modifier.weight(1f)
                    )
                    GradeButton(
                        label = "Zor",
                        preview = if (state.practiceMode) "Geç" else Srs.preview(card, Srs.Grade.HARD),
                        bg = colors.streakOrange,
                        shadow = Color(0xFFB45309),
                        onClick = { viewModel.grade(Srs.Grade.HARD) },
                        modifier = Modifier.weight(1f)
                    )
                    GradeButton(
                        label = "İyi",
                        preview = if (state.practiceMode) "Biliyorum" else Srs.preview(card, Srs.Grade.GOOD),
                        bg = MaterialTheme.colorScheme.primary,
                        shadow = if (colors.isDark) Color(0xFF3E359E) else Color(0xFF4536E0),
                        onClick = { viewModel.grade(Srs.Grade.GOOD) },
                        modifier = Modifier.weight(1f)
                    )
                    GradeButton(
                        label = "Kolay",
                        preview = if (state.practiceMode) "Çok iyi" else Srs.preview(card, Srs.Grade.EASY),
                        bg = colors.successGreen,
                        shadow = colors.successShadow,
                        onClick = { viewModel.grade(Srs.Grade.EASY) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun GradeButton(
    label: String,
    preview: String,
    bg: Color,
    shadow: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    TactileButton(
        onClick = onClick,
        modifier = modifier,
        containerColor = bg,
        shadowColor = shadow,
        contentColor = Color.White,
        cornerRadius = 14.dp,
        depth = 4.dp,
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold), maxLines = 1)
            Text(text = preview, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f), maxLines = 1)
        }
    }
}
