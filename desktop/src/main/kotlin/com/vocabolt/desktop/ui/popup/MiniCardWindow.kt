package com.vocabolt.desktop.ui.popup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState
import com.snapword.app.design.DesignTokens
import com.vocabolt.desktop.ui.DesktopAppState
import com.vocabolt.desktop.ui.components.VbIcons
import com.vocabolt.desktop.ui.theme.VocaTheme
import java.awt.MouseInfo

@Composable
fun MiniCardWindow(appState: DesktopAppState) {
    val settings by appState.prefs.settings.collectAsState()
    if (!settings.miniCardEnabled) return

    val snap by appState.widgetSnapshot.collectAsState()
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    var showMeaning by remember(snap.wordId) { mutableStateOf(false) }

    val startX = if (settings.miniCardX >= 0) settings.miniCardX else 48
    val startY = if (settings.miniCardY >= 0) settings.miniCardY else 48
    val windowState = rememberWindowState(
        size = DpSize(280.dp, 120.dp),
        position = WindowPosition(startX.dp, startY.dp)
    )

    var dragAnchorX by remember { mutableStateOf(0) }
    var dragAnchorY by remember { mutableStateOf(0) }

    LaunchedEffect(settings.miniCardEnabled) {
        appState.refreshWidgetSnapshot()
    }

    Window(
        onCloseRequest = { appState.prefs.setMiniCardEnabled(false) },
        visible = true,
        state = windowState,
        title = s.miniCardTitle,
        undecorated = true,
        alwaysOnTop = settings.miniCardAlwaysOnTop,
        resizable = false,
        focusable = false
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = {
                            val pt = runCatching { MouseInfo.getPointerInfo().location }.getOrNull()
                            if (pt != null) {
                                dragAnchorX = pt.x - window.x
                                dragAnchorY = pt.y - window.y
                            }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val pt = runCatching { MouseInfo.getPointerInfo().location }.getOrNull()
                            if (pt != null) {
                                val nx = (pt.x - dragAnchorX).coerceAtLeast(0)
                                val ny = (pt.y - dragAnchorY).coerceAtLeast(0)
                                window.setLocation(nx, ny)
                            }
                        },
                        onDragEnd = {
                            appState.prefs.setMiniCardPosition(window.x.coerceAtLeast(0), window.y.coerceAtLeast(0))
                        }
                    )
                },
            color = c.panel,
            shape = RoundedCornerShape(DesignTokens.PANEL_RADIUS_DP.dp),
            border = BorderStroke(1.dp, c.line)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(VbIcons.Bolt, contentDescription = null, tint = c.accent, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${snap.streak}g · ${snap.todayAnswers}/${snap.goal} · ${snap.dueCount} sırada",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.dim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { appState.prefs.setMiniCardEnabled(false) },
                        modifier = Modifier.size(20.dp)
                    ) {
                        Icon(VbIcons.Close, contentDescription = s.actionClose, tint = c.dim, modifier = Modifier.size(14.dp))
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showMeaning = !showMeaning }
                ) {
                    Text(
                        text = snap.wordEn.ifBlank { "Boltfolio" },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = c.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (snap.wordEn.isBlank()) "Henüz kelime yok"
                        else if (showMeaning) snap.wordTr else s.widgetTapMeaning,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (showMeaning) c.accentText else c.dim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
