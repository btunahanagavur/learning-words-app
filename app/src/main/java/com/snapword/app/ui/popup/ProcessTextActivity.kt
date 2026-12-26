package com.snapword.app.ui.popup

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.snapword.app.SnapWordApp
import com.snapword.app.data.repository.LookupEvent
import com.snapword.app.data.repository.LookupSource
import com.snapword.app.domain.Speaker
import com.snapword.app.domain.UpsertResult
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordFormat
import com.snapword.app.ui.components.CefrBadge
import com.snapword.app.ui.components.PillBadge
import com.snapword.app.ui.components.TactileButton
import com.snapword.app.ui.components.TactileSecondaryButton
import com.snapword.app.ui.theme.SnapTheme
import com.snapword.app.ui.theme.SnapWordTheme
import kotlinx.coroutines.launch

/**
 * Herhangi bir uygulamada kelime seçilince <30 ms içinde açılan transparan Compose Bottom Sheet popup.
 * Çevrimdışı sözlükten anında sonuç gösterir, arka planda AI/çevrimiçi ile sessizce zenginleştirir.
 */
class ProcessTextActivity : ComponentActivity() {

    private lateinit var speaker: Speaker
    private var incomingText by mutableStateOf("")
    private var triggerCounter by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val container = (application as SnapWordApp).container
        speaker = Speaker(this) { container.prefs.settings.value.speechRate }
        incomingText = extractSelectedText(intent)
        triggerCounter++

        setContent {
            val settings by container.prefs.settings.collectAsStateWithLifecycle()
            SnapWordTheme(themeMode = settings.themeMode, updateSystemBars = false) {
                PopupSheetContent(
                    query = incomingText,
                    triggerKey = triggerCounter,
                    autoSave = settings.autoSave,
                    autoSpeak = settings.autoSpeak,
                    app = application as SnapWordApp,
                    onSpeak = { speaker.speak(it) },
                    onDismiss = { finish() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val fresh = extractSelectedText(intent)
        if (fresh.isNotBlank()) {
            incomingText = fresh
            triggerCounter++
        }
    }

    override fun onDestroy() {
        speaker.shutdown()
        super.onDestroy()
    }

    private fun extractSelectedText(intent: Intent?): String {
        if (intent == null) return ""
        return when (intent.action) {
            Intent.ACTION_PROCESS_TEXT -> intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString().orEmpty()
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
            else -> intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        }.trim()
    }
}

@Composable
private fun PopupSheetContent(
    query: String,
    triggerKey: Int,
    autoSave: Boolean,
    autoSpeak: Boolean,
    app: SnapWordApp,
    onSpeak: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val container = app.container
    val scope = rememberCoroutineScope()
    val colors = SnapTheme.colors

    var event by remember { mutableStateOf<LookupEvent>(LookupEvent.Loading(query)) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var savedManually by remember { mutableStateOf(false) }
    var undone by remember { mutableStateOf(false) }
    var lastUpsert by remember { mutableStateOf<UpsertResult?>(null) }
    var spokenForTrigger by remember { mutableIntStateOf(-1) }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { visible = true }

    LaunchedEffect(query, triggerKey, refreshKey) {
        if (query.isBlank()) {
            event = LookupEvent.Error("Geçerli bir kelime seçilmedi.")
            return@LaunchedEffect
        }
        savedManually = false
        undone = false
        lastUpsert = null
        val force = refreshKey > 0
        container.translationPipeline.lookupAndEnrich(
            rawText = query,
            forceRefresh = force,
            autoSave = autoSave
        ).collect { incoming ->
            event = incoming
            if (incoming is LookupEvent.Ready) {
                incoming.upsertResult?.let { lastUpsert = it }
                if (autoSpeak && spokenForTrigger != triggerKey) {
                    spokenForTrigger = triggerKey
                    onSpeak(incoming.entry.word)
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Drag handle
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(4.dp)
                            .background(colors.cardBorder, RoundedCornerShape(999.dp))
                            .align(Alignment.CenterHorizontally)
                    )

                    when (val state = event) {
                        is LookupEvent.Loading -> {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 3.dp)
                                Column {
                                    Text(text = state.query, style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        text = "Çevriliyor...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        is LookupEvent.Error -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Çeviri alınamadı",
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = onDismiss) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                                }
                            }
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.dangerRed
                            )
                            TactileButton(onClick = { refreshKey++ }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("Tekrar Dene")
                            }
                        }

                        is LookupEvent.Ready -> {
                            val entry = state.entry
                            PopupWordBody(
                                entry = entry,
                                source = state.source,
                                isEnriching = state.isEnriching,
                                enrichmentNote = state.enrichmentNote,
                                autoSave = autoSave,
                                savedManually = savedManually,
                                undone = undone,
                                onSpeakWord = { onSpeak(entry.word) },
                                onSpeakExample = { if (entry.exampleEn.isNotBlank()) onSpeak(entry.exampleEn) },
                                onRefresh = { refreshKey++ },
                                onSaveManual = {
                                    scope.launch {
                                        val res = container.repository.upsertWord(
                                            entry = entry,
                                            overwriteContent = false,
                                            incrementLookup = true
                                        )
                                        lastUpsert = res
                                        savedManually = true
                                        undone = false
                                    }
                                },
                                onUndo = {
                                    val u = lastUpsert ?: return@PopupWordBody
                                    scope.launch {
                                        if (u.previous != null) {
                                            container.repository.restoreWord(u.previous)
                                        } else {
                                            container.repository.deleteWord(u.id)
                                        }
                                        undone = true
                                        savedManually = false
                                    }
                                },
                                onDismiss = onDismiss
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PopupWordBody(
    entry: WordEntry,
    source: LookupSource,
    isEnriching: Boolean,
    enrichmentNote: String?,
    autoSave: Boolean,
    savedManually: Boolean,
    undone: Boolean,
    onSpeakWord: () -> Unit,
    onSpeakExample: () -> Unit,
    onRefresh: () -> Unit,
    onSaveManual: () -> Unit,
    onUndo: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = SnapTheme.colors

    // Top row: Word + actions
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = entry.word,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
                if (entry.level.isNotBlank()) CefrBadge(entry.level)
            }
            val meta = WordFormat.meta(entry)
            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        IconButton(onClick = onSpeakWord) {
            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Seslendir", tint = MaterialTheme.colorScheme.primary)
        }
        IconButton(onClick = onRefresh) {
            Icon(Icons.Rounded.Refresh, contentDescription = "Yenile")
        }
        IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "Kapat")
        }
    }

    // Source / enriching pill
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PillBadge(
            text = source.badge,
            backgroundColor = if (source == LookupSource.AI) colors.violetSoftBg else colors.softAccentBg,
            contentColor = if (source == LookupSource.AI) colors.violetAccent else MaterialTheme.colorScheme.primary
        )
        if (isEnriching) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp)
                Text(
                    text = "AI ile zenginleştiriliyor...",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else if (!enrichmentNote.isNullOrBlank()) {
            Text(
                text = enrichmentNote,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    // Turkish meaning
    Text(
        text = entry.turkish,
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary
    )

    // Example sentence
    if (entry.exampleEn.isNotBlank()) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.exampleEn,
                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic)
                    )
                    if (entry.exampleTr.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = entry.exampleTr,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onSpeakExample, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Örneği seslendir",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    val extra = WordFormat.extra(entry)
    if (extra.isNotBlank()) {
        Text(
            text = extra,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    // Action row
    Spacer(Modifier.height(2.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (autoSave || savedManually) {
            if (!undone) {
                TactileSecondaryButton(onClick = onUndo, modifier = Modifier.weight(1f)) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Geri Al")
                }
            } else {
                TactileButton(onClick = onSaveManual, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Tekrar Kaydet")
                }
            }
            TactileButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                Text(if (undone) "Kapat" else "Kaydedildi ✓")
            }
        } else {
            TactileSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                Text("Kapat")
            }
            TactileButton(onClick = onSaveManual, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Defterime Kaydet")
            }
        }
    }
}
