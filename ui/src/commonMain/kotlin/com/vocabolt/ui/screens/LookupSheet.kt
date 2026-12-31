package com.vocabolt.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.vocabolt.ui.components.VbIcons
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.snapword.app.data.repository.LookupEvent
import com.snapword.app.data.repository.SentenceLookupEvent
import com.vocabolt.ui.VocaIosHost
import com.vocabolt.ui.components.VbBanner
import com.vocabolt.ui.components.VbChoicePill
import com.vocabolt.ui.components.VbPrimaryButton
import com.vocabolt.ui.components.VbSearchField
import com.vocabolt.ui.components.VbSecondaryButton
import com.vocabolt.ui.components.VbTextButton
import com.vocabolt.ui.theme.VocaTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LookupSheet(
    host: VocaIosHost,
    modifier: Modifier = Modifier
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val state by host.lookupState.collectAsState()
    val settings by host.settings.collectAsState()
    var queryText by remember { mutableStateOf(state.activeQuery.ifBlank { state.rawInput }) }

    LaunchedEffect(state.requestSeq) {
        queryText = state.activeQuery.ifBlank { state.rawInput }
    }

    Box(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(onClick = { host.closeLookup() })
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .heightIn(max = 680.dp)
                .imePadding()
                .clickable(enabled = false, onClick = {}),
            shape = RoundedCornerShape(18.dp),
            color = c.panel,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = s.actionQuickLookup,
                        style = MaterialTheme.typography.titleLarge,
                        color = c.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { host.closeLookup() }) {
                        Icon(VbIcons.Close, contentDescription = s.actionClose, tint = c.dim)
                    }
                }

                VbSearchField(
                    value = queryText,
                    onValueChange = { queryText = it },
                    placeholder = s.actionSearch,
                    onSubmit = { host.lookupSubmitManual(queryText) }
                )

                if (!state.clipboardNote.isNullOrBlank()) {
                    VbBanner(text = state.clipboardNote.orEmpty(), dotColor = c.accent)
                }

                if (state.pickableWords.isNotEmpty()) {
                    Text(
                        text = "Bir kelime seç veya tüm metni çevir:",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.dim
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.pickableWords.forEach { w ->
                            VbChoicePill(
                                text = w,
                                selected = !state.sentenceMode && state.activeQuery.equals(w, ignoreCase = true),
                                onClick = { host.lookupSelectWord(w) }
                            )
                        }
                    }
                    VbSecondaryButton(
                        text = "Tüm metni çevir",
                        onClick = { host.lookupTranslateSentence() },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (state.sentenceMode) {
                    when (val sev = state.sentenceEvent) {
                        is SentenceLookupEvent.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(color = c.accent, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("Çevriliyor…", style = MaterialTheme.typography.bodyMedium, color = c.dim)
                            }
                        }
                        is SentenceLookupEvent.Ready -> {
                            BadgePill(text = s.badge(sev.source), isAccent = true)
                            Text(text = sev.result.translation, style = MaterialTheme.typography.bodyLarge, color = c.text)
                            if (sev.result.keyWords.isNotEmpty()) {
                                HorizontalDivider(color = c.line)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    sev.result.keyWords.forEach { kw ->
                                        VbChoicePill(
                                            text = "${kw.word}: ${kw.turkish}",
                                            selected = false,
                                            onClick = { host.lookupSelectWord(kw.word) }
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                VbTextButton(
                                    text = s.actionCopy,
                                    onClick = { host.copyToClipboard(sev.result.translation) }
                                )
                                VbTextButton(
                                    text = "Yenile",
                                    onClick = { host.lookupRefresh() }
                                )
                            }
                        }
                        is SentenceLookupEvent.Glossary -> {
                            Text(
                                text = s.popupGlossaryTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = c.accentText
                            )
                            if (!sev.reason.isNullOrBlank()) {
                                Text(text = sev.reason.orEmpty(), style = MaterialTheme.typography.bodySmall, color = c.dim)
                            }
                            sev.words.forEach { hit ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(c.raised)
                                        .clickable { host.lookupSelectWord(hit.word) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(hit.word, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = c.text)
                                    Text(hit.turkish, style = MaterialTheme.typography.bodyMedium, color = c.dim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        is SentenceLookupEvent.Error -> {
                            Text(text = sev.message, style = MaterialTheme.typography.bodyMedium, color = c.bad)
                            VbPrimaryButton(text = "Tekrar dene", onClick = { host.lookupRetry() })
                        }
                        is SentenceLookupEvent.NeedsConsent -> {
                            VbBanner(
                                text = "Hassas bilgi algılandı (${sev.kind.label}). Çevrimiçi gönderilmedi.",
                                dotColor = c.accent
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VbSecondaryButton(
                                    text = s.actionCancel,
                                    onClick = { host.lookupDeclineSensitive() },
                                    modifier = Modifier.weight(1f)
                                )
                                VbPrimaryButton(
                                    text = s.sensitiveSendAnyway,
                                    onClick = { host.lookupConfirmSensitive() },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        null -> Unit
                    }
                } else {
                    when (val ev = state.event) {
                        is LookupEvent.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(color = c.accent, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text(ev.query, style = MaterialTheme.typography.bodyMedium, color = c.dim)
                            }
                        }
                        is LookupEvent.NeedsConsent -> {
                            VbBanner(
                                text = "Hassas bilgi algılandı (${ev.kind.label}). Çevrimiçi gönderilmedi.",
                                dotColor = c.accent
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VbSecondaryButton(
                                    text = s.actionCancel,
                                    onClick = { host.lookupDeclineSensitive() },
                                    modifier = Modifier.weight(1f)
                                )
                                VbPrimaryButton(
                                    text = s.sensitiveSendAnyway,
                                    onClick = { host.lookupConfirmSensitive() },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        is LookupEvent.Choices -> {
                            Text(
                                text = "Hangi karşılığı arıyorsun?",
                                style = MaterialTheme.typography.titleSmall,
                                color = c.dim
                            )
                            ev.candidates.forEach { hit ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(c.raised)
                                        .border(1.dp, c.line, RoundedCornerShape(10.dp))
                                        .clickable { host.lookupSelectCandidate(hit.word) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(hit.word, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = c.text)
                                        Text(hit.turkish, style = MaterialTheme.typography.bodySmall, color = c.dim, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                    Icon(VbIcons.VolumeUp, contentDescription = null, tint = c.accentText, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        is LookupEvent.Ready -> {
                            val e = ev.entry
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BadgePill(text = s.badge(ev.source), isAccent = ev.source.name == "AI")
                                if (ev.isEnriching) {
                                    CircularProgressIndicator(color = c.accent, modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = e.word, style = MaterialTheme.typography.headlineMedium, color = c.text)
                                    val meta = listOf(e.phonetic, e.partOfSpeech, e.level).filter { it.isNotBlank() }.joinToString(" · ")
                                    if (meta.isNotBlank()) {
                                        Text(text = meta, style = MaterialTheme.typography.bodySmall, color = c.dim)
                                    }
                                }
                                IconButton(onClick = { host.speak(e.word) }) {
                                    Icon(VbIcons.VolumeUp, contentDescription = null, tint = c.accentText)
                                }
                            }
                            val gateHidden = ev.recallGate && !state.recallRevealed
                            AnimatedContent(
                                targetState = gateHidden,
                                transitionSpec = {
                                    (fadeIn(animationSpec = tween(220)) + scaleIn(
                                        initialScale = 0.96f,
                                        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
                                    )) togetherWith fadeOut(animationSpec = tween(120))
                                },
                                label = "iosRecallReveal"
                            ) { hidden ->
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (hidden) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = c.accent.copy(alpha = 0.08f),
                                            border = BorderStroke(1.5.dp, c.accent.copy(alpha = 0.55f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(VbIcons.Bolt, contentDescription = null, tint = c.accent, modifier = Modifier.size(26.dp))
                                                Text(
                                                    text = if (ev.recallDaysAgo > 0) {
                                                        s.recallPromptDays.replace("{days}", ev.recallDaysAgo.toString())
                                                    } else {
                                                        s.recallPromptToday
                                                    },
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = c.text
                                                )
                                                VbPrimaryButton(
                                                    text = s.recallRevealTap,
                                                    onClick = {
                                                        if (!settings.recallGateIntroSeen) {
                                                            host.markRecallGateIntroSeen()
                                                        }
                                                        host.lookupRevealRecall()
                                                    },
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                if (!settings.recallGateIntroSeen) {
                                                    VbTextButton(
                                                        text = s.recallDisableLink,
                                                        onClick = {
                                                            host.markRecallGateIntroSeen()
                                                            host.lookupDisableRecallGate()
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        Text(text = e.turkish, style = MaterialTheme.typography.titleLarge, color = c.accentText)
                                        if (ev.recallGate) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                VbSecondaryButton(
                                                    text = s.recallForgot,
                                                    onClick = { host.lookupAnswerRecall(false) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                                VbPrimaryButton(
                                                    text = s.recallKnew,
                                                    onClick = { host.lookupAnswerRecall(true) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                        ev.trLink?.let { link ->
                                            val msg = if (link.isTrap) {
                                                val head = s.trLinkTrapPrefix
                                                    .replace("{lookalike}", link.lookalike)
                                                    .replace("{meaning}", link.realMeaning.ifBlank { e.turkish })
                                                if (link.useInstead.isNotBlank()) {
                                                    "$head " + s.trLinkTrapUse
                                                        .replace("{lookalike}", link.lookalike)
                                                        .replace("{instead}", link.useInstead)
                                                } else head
                                            } else {
                                                s.trLinkSame.replace("{word}", link.lookalike)
                                            }
                                            VbBanner(text = msg, dotColor = if (link.isTrap) c.bad else c.accent)
                                        }
                                        if (e.exampleEn.isNotBlank()) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(c.raised)
                                                    .padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(text = e.exampleEn, style = MaterialTheme.typography.bodyMedium, color = c.text)
                                                if (e.exampleTr.isNotBlank()) {
                                                    Text(text = e.exampleTr, style = MaterialTheme.typography.bodySmall, color = c.dim)
                                                }
                                            }
                                        }
                                        if (e.synonyms.isNotBlank()) {
                                            Text("Eş anlam: ${e.synonyms}", style = MaterialTheme.typography.bodySmall, color = c.dim)
                                        }
                                        if (e.antonyms.isNotBlank()) {
                                            Text("Zıt anlam: ${e.antonyms}", style = MaterialTheme.typography.bodySmall, color = c.dim)
                                        }
                                    }
                                }
                            }
                            if (!ev.enrichmentNote.isNullOrBlank()) {
                                VbBanner(
                                    text = ev.enrichmentNote.orEmpty(),
                                    dotColor = if (ev.isConfigWarning) c.accent else c.dim
                                )
                            }
                            HorizontalDivider(color = c.line)
                            val savedActive = state.lastUpsert != null && !state.undone
                            var iosPulse by remember(e.word, savedActive) { mutableStateOf(false) }
                            LaunchedEffect(e.word, savedActive) {
                                if (savedActive) {
                                    iosPulse = true
                                    kotlinx.coroutines.delay(240)
                                    iosPulse = false
                                }
                            }
                            val iosScale by animateFloatAsState(
                                targetValue = if (iosPulse) 1.14f else 1f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                                label = "iosSavePulse"
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val needsManualSave = (ev.skippedAutoSave || state.lastUpsert == null) && !state.savedManually && !state.undone
                                if (needsManualSave) {
                                    VbPrimaryButton(text = s.actionSave, onClick = { host.lookupSaveManual() })
                                }
                                if (savedActive) {
                                    Box(modifier = Modifier.graphicsLayer { scaleX = iosScale; scaleY = iosScale }) {
                                        VbSecondaryButton(text = s.actionUndo, onClick = { host.lookupUndo() })
                                    }
                                }
                                IconButton(onClick = { host.lookupRefresh() }) {
                                    Icon(VbIcons.Refresh, contentDescription = s.actionRefresh, tint = c.dim)
                                }
                                IconButton(onClick = { host.copyToClipboard("${e.word} — ${e.turkish}") }) {
                                    Icon(VbIcons.ContentCopy, contentDescription = s.actionCopy, tint = c.dim)
                                }
                                if (state.undone) {
                                    IconButton(onClick = { host.lookupSaveManual() }) {
                                        Icon(VbIcons.BookmarkAdd, contentDescription = s.actionSave, tint = c.accentText)
                                    }
                                }
                                Spacer(Modifier.size(1.dp))
                            }
                        }
                        is LookupEvent.Error -> {
                            var manualMeaning by remember(state.requestSeq) { mutableStateOf("") }
                            Text(text = ev.message, style = MaterialTheme.typography.bodyMedium, color = c.bad)
                            VbPrimaryButton(text = s.actionRetry, onClick = { host.lookupRetry() })
                            val targetWord = queryText.ifBlank { state.activeQuery }.trim()
                            if (targetWord.isNotEmpty()) {
                                HorizontalDivider(color = c.line)
                                androidx.compose.material3.OutlinedTextField(
                                    value = manualMeaning,
                                    onValueChange = { manualMeaning = it },
                                    label = { Text(s.popupWriteMeaning) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = c.accent,
                                        unfocusedBorderColor = c.line,
                                        focusedTextColor = c.text,
                                        unfocusedTextColor = c.text
                                    )
                                )
                                VbSecondaryButton(
                                    text = s.actionSave,
                                    enabled = manualMeaning.isNotBlank(),
                                    onClick = { host.lookupSaveCustomMeaning(targetWord, manualMeaning) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        null -> {
                            if (state.pickableWords.isEmpty()) {
                                Text(
                                    text = s.todayEmptyHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.dim
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgePill(text: String, isAccent: Boolean) {
    val c = VocaTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (isAccent) c.accent.copy(alpha = 0.16f) else c.raised)
            .border(1.dp, if (isAccent) c.accent.copy(alpha = 0.5f) else c.line, RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (isAccent) c.accentText else c.dim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
