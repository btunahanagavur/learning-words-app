package com.vocabolt.desktop.ui.popup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState
import com.snapword.app.data.repository.MixedResult
import com.snapword.app.design.DesignTokens
import com.vocabolt.desktop.ui.DesktopAppState
import com.vocabolt.desktop.ui.components.VbButton
import com.vocabolt.desktop.ui.components.VbIcons
import com.vocabolt.desktop.ui.components.VbTextButton
import com.vocabolt.desktop.ui.theme.VocaTheme
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

@Composable
fun MixedWritePopupWindow(appState: DesktopAppState) {
    val notice = appState.writeNotice
    if (notice != null) {
        val c = VocaTheme.colors
        val s = VocaTheme.strings
        val windowState = rememberWindowState(
            size = DpSize(420.dp, 88.dp),
            position = WindowPosition(appState.writeNoticeOrigin.first.dp, appState.writeNoticeOrigin.second.dp)
        )
        LaunchedEffect(appState.writeNoticeOrigin) {
            windowState.position = WindowPosition(appState.writeNoticeOrigin.first.dp, appState.writeNoticeOrigin.second.dp)
        }
        Window(
            onCloseRequest = { appState.dismissWriteNotice() },
            visible = true,
            state = windowState,
            title = s.writeTitle,
            undecorated = true,
            alwaysOnTop = true,
            resizable = false,
            focusable = false
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = c.panel,
                shape = RoundedCornerShape(DesignTokens.PANEL_RADIUS_DP.dp),
                border = BorderStroke(1.dp, c.line)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(VbIcons.Bolt, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp))
                    Text(
                        text = notice.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier.weight(1f),
                        maxLines = 2
                    )
                    if (notice.queued.any { it.newlyCreated }) {
                        VbTextButton(
                            text = s.actionUndo,
                            onClick = { appState.undoWriteQueued(notice.queued) }
                        )
                    }
                    IconButton(onClick = { appState.dismissWriteNotice() }, modifier = Modifier.size(28.dp)) {
                        Icon(VbIcons.Close, contentDescription = s.actionClose, tint = c.dim, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }

    val popup = appState.mixedPopup
    if (popup != null) {
        MixedFallbackPopup(appState = appState, result = popup.result, origin = popup.origin)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MixedFallbackPopup(
    appState: DesktopAppState,
    result: MixedResult,
    origin: Pair<Int, Int>
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val windowState = rememberWindowState(
        size = DpSize(440.dp, 360.dp),
        position = WindowPosition(origin.first.dp, origin.second.dp)
    )
    LaunchedEffect(origin) {
        windowState.position = WindowPosition(origin.first.dp, origin.second.dp)
    }

    Window(
        onCloseRequest = { appState.dismissMixedPopup() },
        visible = true,
        state = windowState,
        title = s.writeTitle,
        undecorated = true,
        alwaysOnTop = true,
        resizable = false,
        focusable = true
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = c.bg,
            shape = RoundedCornerShape(DesignTokens.PANEL_RADIUS_DP.dp),
            border = BorderStroke(1.dp, c.line)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(VbIcons.Bolt, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(s.writeTitle, style = MaterialTheme.typography.titleMedium, color = c.text, modifier = Modifier.weight(1f))
                    IconButton(onClick = { appState.dismissMixedPopup() }, modifier = Modifier.size(28.dp)) {
                        Icon(VbIcons.Close, contentDescription = s.actionClose, tint = c.dim, modifier = Modifier.size(18.dp))
                    }
                }
                HorizontalDivider(color = c.line)

                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (result) {
                        is MixedResult.Done -> {
                            Surface(
                                color = c.panel,
                                shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp),
                                border = BorderStroke(1.dp, c.line),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = result.text,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = c.text,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                            if (result.words.isNotEmpty()) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    result.words.forEach { pair ->
                                        Surface(
                                            color = c.raised,
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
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
                            if (result.byWord.isEmpty()) {
                                Text(s.writeSelectFirst, style = MaterialTheme.typography.bodyMedium, color = c.dim)
                            } else {
                                result.byWord.forEach { (trWord, hits) ->
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(trWord, style = MaterialTheme.typography.titleSmall, color = c.text)
                                        Text(
                                            hits.joinToString(" · ") { it.word },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = c.dim
                                        )
                                    }
                                }
                            }
                        }
                        is MixedResult.NeedsConsent -> {
                            Text(
                                s.writeSensitiveTitle.replace("{reason}", result.reason),
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.bad
                            )
                        }
                        is MixedResult.Failed -> {
                            Text(result.message, style = MaterialTheme.typography.bodyMedium, color = c.bad)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    when (result) {
                        is MixedResult.Done -> {
                            if (result.queued.isEmpty() && result.words.isNotEmpty()) {
                                VbButton(
                                    text = s.writeSaveWords,
                                    primary = false,
                                    onClick = { appState.saveMixedWordsManually(result.words, result.text) }
                                )
                            }
                            if (result.queued.any { it.newlyCreated }) {
                                VbTextButton(
                                    text = s.actionUndo,
                                    onClick = { appState.undoWriteQueued(result.queued) }
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            VbButton(
                                text = s.actionCopy,
                                onClick = {
                                    runCatching {
                                        Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(result.text), null)
                                    }
                                    appState.showToast(s.writeCopied)
                                    appState.dismissMixedPopup()
                                }
                            )
                        }
                        is MixedResult.NeedsConsent -> {
                            Spacer(Modifier.weight(1f))
                            VbButton(
                                text = s.actionCancel,
                                primary = false,
                                onClick = { appState.dismissMixedPopup() }
                            )
                            VbButton(
                                text = s.writeSendAnyway,
                                onClick = { appState.retryMixedWriteAllowSensitive(result.text) }
                            )
                        }
                        else -> {
                            Spacer(Modifier.weight(1f))
                            VbButton(
                                text = s.actionClose,
                                primary = false,
                                onClick = { appState.dismissMixedPopup() }
                            )
                        }
                    }
                }
            }
        }
    }
}
