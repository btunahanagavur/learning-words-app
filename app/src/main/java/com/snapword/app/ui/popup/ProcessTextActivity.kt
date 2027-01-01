package com.snapword.app.ui.popup

import com.snapword.app.ui.components.VbIcons
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.snapword.app.SnapWordApp
import com.snapword.app.data.local.TrLink
import com.snapword.app.data.repository.LookupEvent
import com.snapword.app.data.repository.LookupSource
import com.snapword.app.data.repository.SentenceLookupEvent
import com.snapword.app.domain.Speaker
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordFormat
import com.snapword.app.ui.MainActivity
import com.snapword.app.ui.components.boltReveal
import com.snapword.app.ui.components.CefrBadge
import com.snapword.app.ui.components.PillBadge
import com.snapword.app.ui.components.TactileButton
import com.snapword.app.ui.components.TactileSecondaryButton
import com.snapword.app.ui.components.TurkishChoices
import com.snapword.app.ui.components.VbChoicePill
import com.snapword.app.ui.theme.IpaFontFamily
import com.snapword.app.ui.theme.SnapTheme
import com.snapword.app.ui.theme.SnapWordTheme
import com.snapword.app.worker.EnrichSweepWorker
import com.snapword.app.worker.EnrichWordWorker

/**
 * Herhangi bir uygulamada kelime seçilince, paylaşıldığında veya Quick Settings Tile'a dokunulduğunda
 * açılan transparan Compose Bottom Sheet popup (v4.2).
 * - LookupViewModel ile ekran döndürme/tema değişiminde state korunur.
 * - Pano odak kontrolü onNewIntent dahil her durumda takılmadan çalışır.
 * - Uzun mesajlarda "Tümünü çevir" gerçek cümle çevirisi + öğrenmeye değer 3 kelime üretir.
 * - Alt eylem çubuğu sabit (sticky) durur; "Geri Al" asla ekran dışına kaymaz.
 */
class ProcessTextActivity : ComponentActivity() {

    private lateinit var speaker: Speaker

    private val vm: LookupViewModel by viewModels {
        val app = application as SnapWordApp
        val c = app.container
        LookupViewModel.factory(
            repository = c.repository,
            pipeline = c.translationPipeline,
            autoSaveProvider = { c.prefs.settings.value.autoSave },
            onScheduleDeferredEnrich = { id -> EnrichWordWorker.enqueue(app, id) },
            onScheduleDelayedSweep = { EnrichSweepWorker.enqueueDelayed(app) }
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val container = (application as SnapWordApp).container
        speaker = Speaker(this) { container.prefs.settings.value.speechRate }
        if (savedInstanceState == null || !vm.hasRequest) {
            handleIncomingIntent(intent)
        } else if (hasWindowFocus()) {
            // N6: Handle configuration change while waitingForClipboard is still true in ViewModel.
            consumeClipboard()
        }

        setContent {
            val settings by container.prefs.settings.collectAsStateWithLifecycle()
            val uiState by vm.state.collectAsStateWithLifecycle()
            var spokenKey by rememberSaveable { mutableStateOf("") }

            LaunchedEffect(uiState.event, settings.autoSpeak, uiState.requestSeq) {
                val ready = uiState.event as? LookupEvent.Ready ?: return@LaunchedEffect
                val key = "${uiState.requestSeq}:${uiState.activeQuery}"
                if (settings.autoSpeak && spokenKey != key) {
                    spokenKey = key
                    speaker.speak(ready.entry.word)
                }
            }

            SnapWordTheme(
                themeMode = settings.themeMode,
                appLanguage = settings.appLanguage,
                updateSystemBars = false
            ) {
                PopupSheetContent(
                    uiState = uiState,
                    hasApiKey = settings.hasApiKey,
                    recallGateIntroSeen = settings.recallGateIntroSeen,
                    onSpeak = { speaker.speak(it) },
                    onSelectWord = vm::selectWordFromMessage,
                    onSelectCandidate = vm::selectCandidate,
                    onTranslateSentence = vm::translateWholeMessage,
                    onSubmitManual = vm::submitManualQuery,
                    onRefresh = vm::refreshCurrent,
                    onRetry = vm::retryCurrent,
                    onSaveManual = vm::saveManual,
                    onUndo = vm::undo,
                    onRevealRecall = vm::revealRecall,
                    onAnswerRecall = { remembered ->
                        container.prefs.setRecallGateIntroSeen(true)
                        vm.answerRecall(remembered)
                    },
                    onDisableRecallGate = {
                        container.prefs.setRecallGateEnabled(false)
                        container.prefs.setRecallGateIntroSeen(true)
                        vm.disableRecallGateAndReveal()
                    },
                    onSaveCustomMeaning = vm::saveCustomMeaning,
                    onConfirmSensitive = vm::confirmSensitiveLookup,
                    onDeclineSensitive = vm::declineSensitiveLookup,
                    onOpenSettings = {
                        vm.onDismissed()
                        startActivity(
                            Intent(this, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                putExtra(MainActivity.EXTRA_START_ROUTE, MainActivity.ROUTE_SETTINGS)
                            }
                        )
                        finish()
                    },
                    onDismiss = {
                        vm.onDismissed()
                        finish()
                    }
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
        if (hasFocus) consumeClipboard()
    }

    override fun onDestroy() {
        val container = (application as SnapWordApp).container
        if (container.prefs.settings.value.syncEnabled && vm.state.value.lastUpsert != null) {
            container.syncManager.scheduleDebouncedSync()
        }
        speaker.shutdown()
        super.onDestroy()
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == ACTION_CLIPBOARD_POPUP) {
            vm.startWaitingForClipboard()
            // P0-7 & N6: Popup already focused onNewIntent won't emit onWindowFocusChanged again
            if (hasWindowFocus()) consumeClipboard()
            return
        }
        val resolved = resolvePopupIntent(intent)
        vm.startWithText(resolved.text, allowAutoSave = resolved.allowAutoSave)
    }

    private fun consumeClipboard() {
        if (!vm.state.value.waitingForClipboard) return
        vm.onClipboardResolved(ClipboardReader.readText(this))
    }

    companion object {
        const val ACTION_CLIPBOARD_POPUP = "com.snapword.app.ACTION_CLIPBOARD_POPUP"
        const val EXTRA_INITIAL_TEXT = "extra_initial_text"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PopupSheetContent(
    uiState: LookupUiState,
    hasApiKey: Boolean,
    recallGateIntroSeen: Boolean,
    onSpeak: (String) -> Unit,
    onSelectWord: (String) -> Unit,
    onSelectCandidate: (String) -> Unit,
    onTranslateSentence: () -> Unit,
    onSubmitManual: (String) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onSaveManual: () -> Unit,
    onUndo: () -> Unit,
    onRevealRecall: () -> Unit,
    onAnswerRecall: (Boolean) -> Unit,
    onDisableRecallGate: () -> Unit,
    onSaveCustomMeaning: (String, String) -> Unit,
    onConfirmSensitive: () -> Unit,
    onDeclineSensitive: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = SnapTheme.colors
    val s = SnapTheme.strings
    var manualBoxText by remember(uiState.requestSeq) { mutableStateOf("") }
    var writingCustomMeaning by remember(uiState.requestSeq, uiState.event) { mutableStateOf(false) }
    var customMeaningInput by remember(uiState.requestSeq, uiState.event) { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var wordsExpanded by remember(uiState.requestSeq) { mutableStateOf(true) }
    val scrollState = rememberScrollState()
    val chipRowState = rememberLazyListState()

    LaunchedEffect(Unit) { visible = true }
    LaunchedEffect(uiState.requestSeq, uiState.activeQuery, uiState.sentenceMode) {
        if (uiState.activeQuery.isNotBlank() || uiState.sentenceMode) {
            wordsExpanded = false
            scrollState.scrollTo(0)
            val idx = uiState.pickableWords.indexOfFirst { it.equals(uiState.activeQuery, ignoreCase = true) }
            if (idx >= 0) {
                runCatching { chipRowState.animateScrollToItem(idx + 1) }
            }
        }
    }

    val readyEvent = uiState.event as? LookupEvent.Ready
    val showStickyWordFooter = readyEvent != null && !readyEvent.recallGate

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
            enter = EnterTransition.None
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 640.dp)
                    .boltReveal(Unit)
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
                ) {
                    // Scrollable main content
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(scrollState)
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Drag handle indicator
                        Box(
                            modifier = Modifier
                                .width(42.dp)
                                .height(4.dp)
                                .background(colors.cardBorder, RoundedCornerShape(999.dp))
                                .align(Alignment.CenterHorizontally)
                        )

                        // Multi-word picker strip for copied WhatsApp / Instagram messages
                        if (uiState.pickableWords.isNotEmpty()) {
                            val hasResultView = uiState.event != null || uiState.sentenceMode
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (hasResultView) {
                                    TextButton(
                                        onClick = { wordsExpanded = !wordsExpanded },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = if (wordsExpanded) "Kelimeleri gizle (${uiState.pickableWords.size}) ▴" else "Kelimeler (${uiState.pickableWords.size}) ▾",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colors.accentText,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "Mesajdan kelime seç",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                                    Icon(VbIcons.Close, contentDescription = "Kapat")
                                }
                            }
                            if (wordsExpanded) {
                                val gridModifier = if (hasResultView) {
                                    Modifier.fillMaxWidth().heightIn(max = 180.dp).verticalScroll(rememberScrollState())
                                } else {
                                    Modifier.fillMaxWidth()
                                }
                                FlowRow(
                                    modifier = gridModifier,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    uiState.pickableWords.forEach { token ->
                                        VbChoicePill(
                                            text = token,
                                            selected = !uiState.sentenceMode && uiState.activeQuery.equals(token, ignoreCase = true),
                                            onClick = {
                                                wordsExpanded = false
                                                onSelectWord(token)
                                            }
                                        )
                                    }
                                    VbChoicePill(
                                        text = "Tümünü çevir",
                                        selected = uiState.sentenceMode,
                                        onClick = {
                                            wordsExpanded = false
                                            onTranslateSentence()
                                        }
                                    )
                                }
                            } else {
                                LazyRow(
                                    state = chipRowState,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    item {
                                        VbChoicePill(
                                            text = "Tümünü çevir",
                                            selected = uiState.sentenceMode,
                                            onClick = {
                                                wordsExpanded = false
                                                onTranslateSentence()
                                            }
                                        )
                                    }
                                    items(uiState.pickableWords) { token ->
                                        VbChoicePill(
                                            text = token,
                                            selected = !uiState.sentenceMode && uiState.activeQuery.equals(token, ignoreCase = true),
                                            onClick = {
                                                wordsExpanded = false
                                                onSelectWord(token)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Empty clipboard / inline manual quick input
                        if (uiState.waitingForClipboard) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                Text("Pano kontrol ediliyor...", style = MaterialTheme.typography.bodyMedium)
                            }
                        } else if (uiState.pickableWords.isEmpty() && uiState.activeQuery.isBlank() && !uiState.sentenceMode) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Boltfolio Hızlı Çeviri",
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = onDismiss) {
                                    Icon(VbIcons.Close, contentDescription = "Kapat")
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
                                leadingIcon = { Icon(VbIcons.Search, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            TactileButton(
                                onClick = { onSubmitManual(manualBoxText) },
                                enabled = manualBoxText.isNotBlank(),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Çevir ve kaydet")
                            }
                        }

                        // Sentence translation mode (P2-2 + Stage 2.2 Glossary fallback)
                        if (uiState.sentenceMode) {
                            when (val sev = uiState.sentenceEvent) {
                                null, is SentenceLookupEvent.Loading -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 18.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
                                        Text("Cümle çevriliyor...", style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                                is SentenceLookupEvent.Glossary -> {
                                    Text(
                                        text = SnapTheme.strings.popupGlossaryTitle,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.text
                                    )
                                    sev.reason?.takeIf { it.isNotBlank() }?.let {
                                        Text(it, style = MaterialTheme.typography.bodySmall, color = colors.dim)
                                    }
                                    sev.words.forEach { hit ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onSelectWord(hit.word) }
                                                .padding(vertical = 6.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Text(hit.word, fontWeight = FontWeight.SemiBold, color = colors.text)
                                            Text(
                                                hit.turkish,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.dim,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        androidx.compose.material3.HorizontalDivider(color = colors.line.copy(alpha = 0.55f))
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (!hasApiKey) {
                                            TactileButton(onClick = onOpenSettings, modifier = Modifier.weight(1f)) {
                                                Text("Gemini anahtarı ekle")
                                            }
                                        }
                                        TactileSecondaryButton(onClick = onRetry, modifier = Modifier.weight(1f)) {
                                            Icon(VbIcons.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Text("Tekrar Dene")
                                        }
                                    }
                                }
                                is SentenceLookupEvent.NeedsConsent -> {
                                    val s = SnapTheme.strings
                                    val kindLabel = when (sev.kind) {
                                        com.snapword.app.domain.SensitiveText.Kind.CARD -> s.sensitiveKindCard
                                        com.snapword.app.domain.SensitiveText.Kind.IBAN -> s.sensitiveKindIban
                                        com.snapword.app.domain.SensitiveText.Kind.NATIONAL_ID -> s.sensitiveKindNationalId
                                        com.snapword.app.domain.SensitiveText.Kind.EMAIL -> s.sensitiveKindEmail
                                        com.snapword.app.domain.SensitiveText.Kind.SECRET -> s.sensitiveKindSecret
                                        com.snapword.app.domain.SensitiveText.Kind.PHONE -> s.sensitiveKindPhone
                                    }
                                    Text(s.sensitiveWarningTitle, style = MaterialTheme.typography.titleSmall, color = colors.streakOrange)
                                    Text(s.sensitiveWarningBody.replace("{kind}", kindLabel), style = MaterialTheme.typography.bodyMedium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TactileSecondaryButton(onClick = onConfirmSensitive, modifier = Modifier.weight(1f)) {
                                            Text(s.sensitiveSendAnyway)
                                        }
                                        TactileButton(onClick = onDeclineSensitive, modifier = Modifier.weight(1f)) {
                                            Text(s.actionCancel)
                                        }
                                    }
                                }
                                is SentenceLookupEvent.Error -> {
                                    Text(
                                        text = sev.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.dangerRed
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (!hasApiKey || sev.isConfigError) {
                                            TactileSecondaryButton(
                                                onClick = onOpenSettings,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(VbIcons.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Text(SnapTheme.strings.actionAddGeminiKey)
                                            }
                                        }
                                        TactileButton(onClick = onRetry, modifier = Modifier.weight(1f)) {
                                            Icon(VbIcons.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Text(SnapTheme.strings.actionRetry)
                                        }
                                    }
                                }
                                is SentenceLookupEvent.Ready -> {
                                    val res = sev.result
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        PillBadge(
                                            text = SnapTheme.strings.badge(sev.source),
                                            backgroundColor = if (sev.source == LookupSource.AI) colors.violetSoftBg else colors.softAccentBg,
                                            contentColor = if (sev.source == LookupSource.AI) colors.violetAccent else MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Deftere otomatik kaydedilmez",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = res.translation,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = res.original,
                                                style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (res.wasTruncated) {
                                                Text(
                                                    text = "Metin uzun olduğu için ilk bölümü çevrildi.",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.streakOrange
                                                )
                                            }
                                        }
                                    }
                                    if (res.keyWords.isNotEmpty()) {
                                        Text(
                                            text = "Öğrenmeye değer kelimeler (kaydetmek için dokun)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            res.keyWords.forEach { kw ->
                                                AssistChip(
                                                    onClick = { onSelectWord(kw.word) },
                                                    label = {
                                                        Text(
                                                            if (kw.turkish.isNotBlank()) "${kw.word} · ${kw.turkish}" else kw.word
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // Single-word lookup state
                            when (val state = uiState.event) {
                                null -> Unit
                                is LookupEvent.Loading -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 18.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 3.dp)
                                        Column {
                                            Text(text = state.query, style = MaterialTheme.typography.titleLarge)
                                            Text(
                                                text = SnapTheme.strings.popupTranslating,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                is LookupEvent.Choices -> TurkishChoices(
                                    query = state.query,
                                    candidates = state.candidates,
                                    onPick = onSelectCandidate
                                )

                                is LookupEvent.NeedsConsent -> {
                                    val s = SnapTheme.strings
                                    val kindLabel = when (state.kind) {
                                        com.snapword.app.domain.SensitiveText.Kind.CARD -> s.sensitiveKindCard
                                        com.snapword.app.domain.SensitiveText.Kind.IBAN -> s.sensitiveKindIban
                                        com.snapword.app.domain.SensitiveText.Kind.NATIONAL_ID -> s.sensitiveKindNationalId
                                        com.snapword.app.domain.SensitiveText.Kind.EMAIL -> s.sensitiveKindEmail
                                        com.snapword.app.domain.SensitiveText.Kind.SECRET -> s.sensitiveKindSecret
                                        com.snapword.app.domain.SensitiveText.Kind.PHONE -> s.sensitiveKindPhone
                                    }
                                    Text(s.sensitiveWarningTitle, style = MaterialTheme.typography.titleSmall, color = colors.streakOrange)
                                    Text(s.sensitiveWarningBody.replace("{kind}", kindLabel), style = MaterialTheme.typography.bodyMedium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TactileSecondaryButton(onClick = onConfirmSensitive, modifier = Modifier.weight(1f)) {
                                            Text(s.sensitiveSendAnyway)
                                        }
                                        TactileButton(onClick = onDeclineSensitive, modifier = Modifier.weight(1f)) {
                                            Text(s.actionCancel)
                                        }
                                    }
                                }

                                is LookupEvent.Error -> {
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.dangerRed
                                    )
                                    if (writingCustomMeaning) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = customMeaningInput,
                                                onValueChange = { customMeaningInput = it },
                                                label = { Text(s.popupWriteMeaning) },
                                                singleLine = true,
                                                shape = RoundedCornerShape(6.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                TactileButton(
                                                    onClick = {
                                                        val targetWord = uiState.activeQuery.ifBlank { uiState.rawInput }
                                                        onSaveCustomMeaning(targetWord, customMeaningInput)
                                                        writingCustomMeaning = false
                                                        customMeaningInput = ""
                                                    },
                                                    enabled = customMeaningInput.isNotBlank(),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text(s.actionSave)
                                                }
                                                TactileSecondaryButton(
                                                    onClick = { writingCustomMeaning = false },
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text(s.actionCancel)
                                                }
                                            }
                                        }
                                    } else {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            TactileButton(
                                                onClick = { writingCustomMeaning = true },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(s.popupWriteMeaning)
                                            }
                                            TactileSecondaryButton(
                                                onClick = onRetry,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(VbIcons.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Text(s.actionRetry)
                                            }
                                        }
                                        if (!hasApiKey || state.isConfigError) {
                                            TextButton(onClick = onOpenSettings) {
                                                Icon(VbIcons.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(s.actionAddGeminiKey)
                                            }
                                        }
                                    }
                                }

                                is LookupEvent.Ready -> {
                                    PopupWordDetails(
                                        entry = state.entry,
                                        source = state.source,
                                        isEnriching = state.isEnriching,
                                        enrichingWithAi = state.enrichingWithAi,
                                        enrichmentNote = state.enrichmentNote,
                                        isConfigWarning = state.isConfigWarning,
                                        recallGate = state.recallGate,
                                        recallDaysAgo = state.recallDaysAgo,
                                        recallRevealed = uiState.recallRevealed,
                                        recallGateIntroSeen = recallGateIntroSeen,
                                        trLink = state.trLink,
                                        showCloseIcon = uiState.pickableWords.isEmpty(),
                                        canRefresh = !uiState.undone,
                                        onSpeak = onSpeak,
                                        onRefresh = onRefresh,
                                        onRevealRecall = onRevealRecall,
                                        onAnswerRecall = onAnswerRecall,
                                        onDisableRecallGate = onDisableRecallGate,
                                        onOpenSettings = onOpenSettings,
                                        onDismiss = onDismiss
                                    )
                                }
                            }
                        }
                    }

                    // Sticky bottom action bar (P2-4)
                    if (showStickyWordFooter) {
                        val readyEvent = uiState.event as? LookupEvent.Ready
                        HorizontalDivider(color = colors.cardBorder.copy(alpha = 0.7f))
                        PopupStickyFooter(
                            hasSavedUpsert = uiState.lastUpsert != null,
                            wasExistingUpsert = uiState.lastUpsert?.wasExisting == true,
                            skippedAutoSave = readyEvent?.skippedAutoSave == true,
                            alreadyInNotebook = readyEvent?.source == LookupSource.SAVED &&
                                uiState.lastUpsert == null &&
                                !uiState.savedManually &&
                                !uiState.undone,
                            savedManually = uiState.savedManually,
                            undone = uiState.undone,
                            onSaveManual = onSaveManual,
                            onUndo = onUndo,
                            onDismiss = onDismiss
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PopupWordDetails(
    entry: WordEntry,
    source: LookupSource,
    isEnriching: Boolean,
    enrichingWithAi: Boolean,
    enrichmentNote: String?,
    isConfigWarning: Boolean,
    recallGate: Boolean,
    recallDaysAgo: Int,
    recallRevealed: Boolean,
    recallGateIntroSeen: Boolean,
    trLink: TrLink?,
    showCloseIcon: Boolean,
    canRefresh: Boolean,
    onSpeak: (String) -> Unit,
    onRefresh: () -> Unit,
    onRevealRecall: () -> Unit,
    onAnswerRecall: (Boolean) -> Unit,
    onDisableRecallGate: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = SnapTheme.colors
    val s = SnapTheme.strings
    val showMeaning = !recallGate || recallRevealed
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
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = IpaFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        IconButton(onClick = { onSpeak(entry.word) }) {
            Icon(VbIcons.VolumeUp, contentDescription = "Seslendir", tint = MaterialTheme.colorScheme.primary)
        }
        if (canRefresh && showMeaning) {
            IconButton(onClick = onRefresh) {
                Icon(VbIcons.Refresh, contentDescription = "Yenile")
            }
        }
        if (showCloseIcon) {
            IconButton(onClick = onDismiss) {
                Icon(VbIcons.Close, contentDescription = "Kapat")
            }
        }
    }

    AnimatedContent(
        targetState = showMeaning,
        transitionSpec = {
            (fadeIn(animationSpec = tween(220)) + scaleIn(
                initialScale = 0.96f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
            )) togetherWith fadeOut(animationSpec = tween(120))
        },
        label = "recallGateReveal"
    ) { revealed ->
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!revealed) {
                val promptText = if (recallDaysAgo > 0) {
                    s.recallPromptDays.replace("{days}", recallDaysAgo.toString())
                } else {
                    s.recallPromptToday
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.softAccentBg.copy(alpha = 0.35f),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = VbIcons.Bolt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = promptText,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        TactileButton(onClick = onRevealRecall, modifier = Modifier.fillMaxWidth()) {
                            Icon(VbIcons.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.recallRevealTap)
                        }
                        if (!recallGateIntroSeen) {
                            TextButton(onClick = onDisableRecallGate) {
                                Text(s.recallDisableLink, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PillBadge(
                        text = s.badge(source),
                        backgroundColor = if (source == LookupSource.AI) colors.violetSoftBg else colors.softAccentBg,
                        contentColor = if (source == LookupSource.AI) colors.violetAccent else MaterialTheme.colorScheme.primary
                    )
                    if (isEnriching) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp)
                            Text(
                                text = if (enrichingWithAi) "AI ile zenginleştiriliyor..." else "Örnekler zenginleştiriliyor...",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else if (!enrichmentNote.isNullOrBlank()) {
                        Text(
                            text = enrichmentNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isConfigWarning) colors.dangerRed else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isConfigWarning) {
                            TextButton(onClick = onOpenSettings) {
                                Text("Ayarlar", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                Text(
                    text = entry.turkish,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )

                trLink?.let { link ->
                    if (link.isSame) {
                        Text(
                            text = s.trLinkSame.replace("{word}", TrLink.capitalizeTr(link.lookalike)),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.dim
                        )
                    } else if (link.isTrap) {
                        val prefix = s.trLinkTrapPrefix
                            .replace("{lookalike}", link.lookalike)
                            .replace("{meaning}", link.realMeaning)
                        val suffix = if (link.useInstead.isNotBlank()) {
                            " " + s.trLinkTrapUse
                                .replace("{lookalike}", link.lookalike)
                                .replace("{instead}", link.useInstead)
                        } else ""
                        Text(
                            text = prefix + suffix,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.streakOrange
                        )
                    }
                }

                if (recallGate) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TactileButton(onClick = { onAnswerRecall(true) }, modifier = Modifier.weight(1f)) {
                            Text(s.recallKnew)
                        }
                        TactileSecondaryButton(onClick = { onAnswerRecall(false) }, modifier = Modifier.weight(1f)) {
                            Text(s.recallForgot)
                        }
                    }
                }

                if (entry.contextSentence.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.softAccentBg.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Bağlam: \"${entry.contextSentence}\"",
                            style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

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
                                            VbIcons.VolumeUp,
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
            }
        }
    }
}

@Composable
private fun PopupStickyFooter(
    hasSavedUpsert: Boolean,
    wasExistingUpsert: Boolean,
    skippedAutoSave: Boolean,
    alreadyInNotebook: Boolean,
    savedManually: Boolean,
    undone: Boolean,
    onSaveManual: () -> Unit,
    onUndo: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = SnapTheme.colors
    val effectivelySaved = isPopupEffectivelySaved(hasSavedUpsert = hasSavedUpsert, savedManually = savedManually)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (alreadyInNotebook) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    VbIcons.CheckCircle,
                    contentDescription = null,
                    tint = colors.successGreen,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = SnapTheme.strings.badge(LookupSource.SAVED),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.successGreen
                )
            }
            TactileButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Tamam")
            }
        } else if (effectivelySaved) {
            if (!undone) {
                var pulseTrigger by remember(effectivelySaved, undone) { mutableStateOf(false) }
                LaunchedEffect(effectivelySaved, undone) {
                    pulseTrigger = true
                    kotlinx.coroutines.delay(240)
                    pulseTrigger = false
                }
                val badgeScale by animateFloatAsState(
                    targetValue = if (pulseTrigger) 1.18f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                    label = "androidSavePulse"
                )
                val badgeTint = if (pulseTrigger) MaterialTheme.colorScheme.primary else colors.successGreen
                Row(
                    modifier = Modifier.graphicsLayer {
                        scaleX = badgeScale
                        scaleY = badgeScale
                    },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        VbIcons.CheckCircle,
                        contentDescription = null,
                        tint = badgeTint,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (wasExistingUpsert && !savedManually) SnapTheme.strings.badge(LookupSource.SAVED) else "Sıraya eklendi",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = badgeTint
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!undone) {
                    TactileSecondaryButton(onClick = onUndo, modifier = Modifier.weight(1f)) {
                        Icon(VbIcons.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Geri al")
                    }
                } else {
                    TactileButton(onClick = onSaveManual, modifier = Modifier.weight(1f)) {
                        Icon(VbIcons.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Tekrar kaydet")
                    }
                }
                TactileButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text(if (undone) "Kapat" else "Tamam")
                }
            }
        } else {
            if (skippedAutoSave) {
                Text(
                    text = "Sık kullanılan sözcük · otomatik kaydedilmedi",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.dim
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TactileSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Kapat")
                }
                TactileButton(onClick = onSaveManual, modifier = Modifier.weight(1f)) {
                    Text("Kaydet")
                }
            }
        }
    }
}

internal data class ResolvedPopupIntent(
    val text: String,
    val allowAutoSave: Boolean
)

internal fun resolvePopupIntent(intent: Intent): ResolvedPopupIntent {
    val text = when (intent.action) {
        Intent.ACTION_PROCESS_TEXT -> intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString().orEmpty()
        Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        else -> intent.getStringExtra(ProcessTextActivity.EXTRA_INITIAL_TEXT)
            ?: intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
    }.trim().take(LookupController.MAX_INPUT_CHARS)
    return ResolvedPopupIntent(text = text, allowAutoSave = true)
}

internal fun isPopupEffectivelySaved(hasSavedUpsert: Boolean, savedManually: Boolean): Boolean =
    hasSavedUpsert || savedManually
