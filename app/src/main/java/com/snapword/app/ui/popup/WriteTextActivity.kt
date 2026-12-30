package com.snapword.app.ui.popup

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.snapword.app.SnapWordApp
import com.snapword.app.data.repository.MixedResult
import com.snapword.app.data.repository.QueuedMixedWord
import com.snapword.app.ui.components.TactileButton
import com.snapword.app.ui.components.TactileSecondaryButton
import com.snapword.app.ui.components.VbIcons
import com.snapword.app.ui.theme.SnapTheme
import com.snapword.app.ui.theme.SnapWordTheme
import kotlinx.coroutines.launch

/**
 * Android `PROCESS_TEXT` menüsünde "İngilizceye tamamla" seçeneği.
 * `ProcessTextActivity` (`singleTask`) dokunulmadan bırakılmıştır; bu etkinlik `standard` açılır.
 * Yazılabilir alanda `RESULT_OK` + `EXTRA_PROCESS_TEXT` ile metni değiştirir; salt okunurda yalnızca Kopyala gösterir.
 */
class WriteTextActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val rawText = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString().orEmpty()
        val readOnly = intent.getBooleanExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, false)
        val app = application as SnapWordApp
        val container = app.container

        setContent {
            val settings by container.prefs.settings.collectAsState()
            SnapWordTheme(themeMode = settings.themeMode, appLanguage = settings.appLanguage) {
                WriteTextSheet(
                    initialText = rawText,
                    readOnly = readOnly,
                    onRun = { text, allowSensitive ->
                        container.mixedWriter.complete(text, allowSensitiveOnce = allowSensitive)
                    },
                    onSaveWords = { done ->
                        container.mixedWriter.queueWords(done.words, done.text)
                    },
                    onUndoQueued = { queued ->
                        container.mixedWriter.undoQueuedWords(queued)
                    },
                    onReplace = { replacement ->
                        setResult(RESULT_OK, Intent().putExtra(Intent.EXTRA_PROCESS_TEXT, replacement))
                        finish()
                    },
                    onDismiss = { finish() }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WriteTextSheet(
    initialText: String,
    readOnly: Boolean,
    onRun: suspend (String, Boolean) -> MixedResult,
    onSaveWords: suspend (MixedResult.Done) -> List<QueuedMixedWord>,
    onUndoQueued: suspend (List<QueuedMixedWord>) -> Int,
    onReplace: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val c = SnapTheme.colors
    val s = SnapTheme.strings
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var loading by remember { mutableStateOf(true) }
    var result by remember { mutableStateOf<MixedResult?>(null) }
    var statusNote by remember { mutableStateOf<String?>(null) }
    var savedOnce by remember { mutableStateOf(false) }

    LaunchedEffect(initialText) {
        loading = true
        result = onRun(initialText, false)
        loading = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = c.bg,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(VbIcons.Bolt, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(s.writeTitle, style = MaterialTheme.typography.titleMedium, color = c.text, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(VbIcons.Close, contentDescription = s.actionClose, tint = c.dim)
                    }
                }
                HorizontalDivider(color = c.line)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (loading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(vertical = 20.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = c.accent, strokeWidth = 2.dp)
                            Text(s.writeLoading, style = MaterialTheme.typography.bodyMedium, color = c.dim)
                        }
                    } else {
                        when (val current = result) {
                            is MixedResult.Done -> {
                                Surface(
                                    color = c.panel,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = current.text,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = c.text,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                                if (current.words.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        current.words.forEach { pair ->
                                            Surface(color = c.raised, shape = RoundedCornerShape(999.dp)) {
                                                Text(
                                                    text = if (pair.tr.isNotBlank()) "${pair.tr} → ${pair.en}" else pair.en,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = c.text,
                                                    fontWeight = FontWeight.Medium,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            is MixedResult.Suggestions -> {
                                Text(s.writeOfflineSuggestions, style = MaterialTheme.typography.labelMedium, color = c.accentText)
                                if (current.byWord.isEmpty()) {
                                    Text(s.writeSelectFirst, style = MaterialTheme.typography.bodyMedium, color = c.dim)
                                } else {
                                    current.byWord.forEach { (trWord, hits) ->
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(trWord, style = MaterialTheme.typography.titleSmall, color = c.text)
                                            Text(hits.joinToString(" · ") { it.word }, style = MaterialTheme.typography.bodyMedium, color = c.dim)
                                        }
                                    }
                                }
                            }
                            is MixedResult.NeedsConsent -> {
                                Text(
                                    s.writeSensitiveTitle.replace("{reason}", current.reason),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.bad
                                )
                            }
                            is MixedResult.Failed -> {
                                Text(current.message, style = MaterialTheme.typography.bodyMedium, color = c.bad)
                            }
                            null -> Unit
                        }
                        statusNote?.let { note ->
                            Text(note, style = MaterialTheme.typography.bodySmall, color = c.accentText)
                        }
                    }
                }

                if (!loading) {
                    when (val current = result) {
                        is MixedResult.Done -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!savedOnce && current.queued.isEmpty() && current.words.isNotEmpty()) {
                                    val savedMsg = s.writeQueuedSummary
                                    TactileSecondaryButton(
                                        onClick = {
                                            scope.launch {
                                                val queued = onSaveWords(current)
                                                savedOnce = true
                                                result = current.copy(queued = queued)
                                                queued.firstOrNull()?.let { first ->
                                                    statusNote = savedMsg.replace("{tr}", first.tr).replace("{en}", first.word)
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(s.writeSaveWords)
                                    }
                                } else if (current.queued.any { it.newlyCreated }) {
                                    val undoneLabel = s.actionUndo
                                    TextButton(onClick = {
                                        scope.launch {
                                            val count = onUndoQueued(current.queued)
                                            result = current.copy(queued = emptyList())
                                            statusNote = "$undoneLabel ($count)"
                                        }
                                    }) {
                                        Text(s.actionUndo, color = c.accentText)
                                    }
                                }
                                if (readOnly) {
                                    val copiedMsg = s.writeCopied
                                    TactileButton(
                                        onClick = {
                                            copyToClipboard(context, current.text)
                                            statusNote = copiedMsg
                                            onDismiss()
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(s.actionCopy)
                                    }
                                } else {
                                    TactileButton(
                                        onClick = { onReplace(current.text) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(s.writeReplaceAction)
                                    }
                                }
                            }
                        }
                        is MixedResult.NeedsConsent -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TactileSecondaryButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(s.actionCancel)
                                }
                                TactileButton(
                                    onClick = {
                                        scope.launch {
                                            loading = true
                                            result = onRun(current.text, true)
                                            loading = false
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(s.writeSendAnyway)
                                }
                            }
                        }
                        else -> {
                            TactileSecondaryButton(
                                onClick = onDismiss,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(s.actionClose)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("VocaBolt", text))
}
