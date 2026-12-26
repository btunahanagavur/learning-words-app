package com.snapword.app.ui.popup

import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.snapword.app.domain.TextTokenizer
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
 * Herhangi bir uygulamada kelime seçilince, paylaşıldığında veya Quick Settings Tile'a dokunulduğunda
 * açılan transparan Compose Bottom Sheet popup.
 * - Uzun WhatsApp/Instagram mesajlarını tıklanabilir kelime chip'lerine böler.
 * - Android 10+ pano okuma kuralına uyarak pencere odağı kazanınca panoyu okur.
 */
class ProcessTextActivity : ComponentActivity() {

    private lateinit var speaker: Speaker
    private var incomingText by mutableStateOf("")
    private var pendingClipboardRead by mutableStateOf(false)
    private var clipboardChecked by mutableStateOf(false)
    private var triggerCounter by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val container = (application as SnapWordApp).container
        speaker = Speaker(this) { container.prefs.settings.value.speechRate }
        handleIncomingIntent(intent)

        setContent {
            val settings by container.prefs.settings.collectAsStateWithLifecycle()
            SnapWordTheme(themeMode = settings.themeMode, updateSystemBars = false) {
                PopupSheetContent(
                    rawInput = incomingText,
                    triggerKey = triggerCounter,
                    waitingForClipboard = pendingClipboardRead && !clipboardChecked,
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
        handleIncomingIntent(intent)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && pendingClipboardRead) {
            pendingClipboardRead = false
            val clipText = readClipboardText()
            if (clipText.isNotBlank()) {
                incomingText = clipText
                triggerCounter++
            }
            clipboardChecked = true
        }
    }

    override fun onDestroy() {
        speaker.shutdown()
        super.onDestroy()
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == ACTION_CLIPBOARD_POPUP) {
            incomingText = ""
            pendingClipboardRead = true
            clipboardChecked = false
            triggerCounter++
            return
        }
        val text = when (intent.action) {
            Intent.ACTION_PROCESS_TEXT -> intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString().orEmpty()
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
            else -> intent.getStringExtra(EXTRA_INITIAL_TEXT)
                ?: intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        }.trim()
        pendingClipboardRead = false
        clipboardChecked = true
        incomingText = text
        triggerCounter++
    }

    private fun readClipboardText(): String = runCatching {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return@runCatching ""
        val clip = cm.primaryClip ?: return@runCatching ""
        if (clip.itemCount <= 0) return@runCatching ""
        clip.getItemAt(0).coerceToText(this)?.toString()?.trim().orEmpty()
    }.getOrDefault("")

    companion object {
        const val ACTION_CLIPBOARD_POPUP = "com.snapword.app.ACTION_CLIPBOARD_POPUP"
        const val EXTRA_INITIAL_TEXT = "extra_initial_text"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PopupSheetContent(
    rawInput: String,
    triggerKey: Int,
    waitingForClipboard: Boolean,
    autoSave: Boolean,
    autoSpeak: Boolean,
    app: SnapWordApp,
    onSpeak: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val container = app.container
    val scope = rememberCoroutineScope()
    val colors = SnapTheme.colors

    val pickableWords = remember(rawInput) {
        if (TextTokenizer.shouldOfferWordPicker(rawInput)) TextTokenizer.extractPickableWords(rawInput)
        else emptyList()
    }
    var activeQuery by remember(rawInput, triggerKey) {
        mutableStateOf(if (pickableWords.isEmpty()) rawInput.trim() else "")
    }
    var manualBoxText by remember(triggerKey) { mutableStateOf("") }
    var event by remember { mutableStateOf<LookupEvent?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var savedManually by remember { mutableStateOf(false) }
    var undone by remember { mutableStateOf(false) }
    var lastUpsert by remember { mutableStateOf<UpsertResult?>(null) }
    var spokenKey by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { visible = true }

    LaunchedEffect(activeQuery, triggerKey, refreshKey) {
        val q = activeQuery.trim()
        if (q.isEmpty()) {
            event = null
            return@LaunchedEffect
        }
        savedManually = false
        undone = false
        lastUpsert = null
        event = LookupEvent.Loading(q)
        container.translationPipeline.lookupAndEnrich(
            rawText = q,
            forceRefresh = refreshKey > 0,
            autoSave = autoSave
        ).collect { incoming ->
            event = incoming
            if (incoming is LookupEvent.Ready) {
                incoming.upsertResult?.let { lastUpsert = it }
                val currentSpeakKey = "$triggerKey:$q"
                if (autoSpeak && spokenKey != currentSpeakKey) {
                    spokenKey = currentSpeakKey
                    onSpeak(incoming.entry.word)
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.44f))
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
                    .heightIn(max = 620.dp)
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
                        .imePadding()
                        .verticalScroll(rememberScrollState())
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

                    // Multi-word picker strip for copied WhatsApp / Instagram messages
                    if (pickableWords.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Mesajdan kelime seç",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            pickableWords.forEach { token ->
                                FilterChip(
                                    selected = activeQuery.equals(token, ignoreCase = true),
                                    onClick = {
                                        refreshKey = 0
                                        activeQuery = token
                                    },
                                    label = { Text(token) }
                                )
                            }
                            FilterChip(
                                selected = activeQuery == rawInput.trim(),
                                onClick = {
                                    refreshKey = 0
                                    activeQuery = rawInput.trim()
                                },
                                label = { Text("Tümünü çevir") }
                            )
                        }
                    }

                    // Empty clipboard / inline manual quick input
                    if (waitingForClipboard) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Text("Pano kontrol ediliyor...", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else if (pickableWords.isEmpty() && activeQuery.isBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SnapWord Hızlı Çeviri",
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                            }
                        }
                        Text(
                            text = "Panoda uygun metin bulunamadı. Çevirmek istediğin kelimeyi veya mesajı yaz:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = manualBoxText,
                            onValueChange = { manualBoxText = it },
                            placeholder = { Text("Örn: resilient, give up...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        TactileButton(
                            onClick = {
                                if (manualBoxText.isNotBlank()) {
                                    refreshKey = 0
                                    activeQuery = manualBoxText.trim()
                                }
                            },
                            enabled = manualBoxText.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Çevir & Kaydet")
                        }
                    }

                    // Active lookup state
                    when (val state = event) {
                        null -> Unit
                        is LookupEvent.Loading -> {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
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
                                showCloseIcon = pickableWords.isEmpty(),
                                onSpeak = onSpeak,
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
    showCloseIcon: Boolean,
    onSpeak: (String) -> Unit,
    onRefresh: () -> Unit,
    onSaveManual: () -> Unit,
    onUndo: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = SnapTheme.colors
    val examples = remember(entry.exampleEn, entry.exampleTr) { WordFormat.examples(entry) }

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
        IconButton(onClick = { onSpeak(entry.word) }) {
            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Seslendir", tint = MaterialTheme.colorScheme.primary)
        }
        IconButton(onClick = onRefresh) {
            Icon(Icons.Rounded.Refresh, contentDescription = "Yenile")
        }
        if (showCloseIcon) {
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Kapat")
            }
        }
    }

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

    Text(
        text = entry.turkish,
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary
    )

    if (examples.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            examples.forEach { ex ->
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
                        IconButton(onClick = { onSpeak(ex.en) }, modifier = Modifier.size(32.dp)) {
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
