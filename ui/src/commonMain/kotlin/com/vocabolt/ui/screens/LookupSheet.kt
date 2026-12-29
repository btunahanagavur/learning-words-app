package com.vocabolt.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
                            Text(
                                text = "Hassas bilgi algılandı (${sev.kind.label}). Çevrimiçi gönderilmedi.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.accentText
                            )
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
                            Text(
                                text = "Hassas bilgi algılandı (${ev.kind.label}). Çevrimiçi gönderilmedi.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.accentText
                            )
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
                            Text(text = e.turkish, style = MaterialTheme.typography.titleLarge, color = c.accentText)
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
                            if (!ev.enrichmentNote.isNullOrBlank()) {
                                VbBanner(
                                    text = ev.enrichmentNote.orEmpty(),
                                    dotColor = if (ev.isConfigWarning) c.accent else c.dim
                                )
                            }
                            HorizontalDivider(color = c.line)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val needsManualSave = (ev.skippedAutoSave || state.lastUpsert == null) && !state.savedManually && !state.undone
                                if (needsManualSave) {
                                    VbPrimaryButton(text = s.actionSave, onClick = { host.lookupSaveManual() })
                                }
                                if (state.lastUpsert != null && !state.undone) {
                                    VbSecondaryButton(text = s.actionUndo, onClick = { host.lookupUndo() })
                                }
                                IconButton(onClick = { host.lookupRefresh() }) {
                                    Icon(VbIcons.Refresh, contentDescription = "Yenile", tint = c.dim)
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
                            Text(text = ev.message, style = MaterialTheme.typography.bodyMedium, color = c.bad)
                            VbPrimaryButton(text = "Tekrar dene", onClick = { host.lookupRetry() })
                        }
                        null -> {
                            if (state.pickableWords.isEmpty()) {
                                Text(
                                    text = "İngilizce veya Türkçe kelime yazıp ara.",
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
