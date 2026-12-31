package com.vocabolt.desktop.ui.popup

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState
import com.vocabolt.desktop.ui.DesktopAppState
import com.vocabolt.desktop.ui.components.VbIcons
import com.vocabolt.desktop.ui.theme.VocaTheme
import kotlinx.coroutines.delay

/** Seçimin yanında çıkan şimşek. Odak almaz, yoksa diğer uygulamadaki seçim kaybolur. */
@Composable
fun SelectionBoltWindow(appState: DesktopAppState) {
    val settings by appState.prefs.settings.collectAsState()
    LaunchedEffect(settings.selectionBoltEnabled) { appState.updateSelectionBolt(settings.selectionBoltEnabled) }
    val at = appState.selectionBoltAt ?: return
    LaunchedEffect(at) {
        delay(5_000)
        if (appState.selectionBoltAt == at) appState.selectionBoltAt = null
    }
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val state = rememberWindowState(size = DpSize(34.dp, 34.dp), position = WindowPosition(at.x.dp, at.y.dp))
    LaunchedEffect(at) { state.position = WindowPosition(at.x.dp, at.y.dp) }
    Window(
        onCloseRequest = { appState.selectionBoltAt = null },
        state = state,
        title = "Boltfolio",
        undecorated = true,
        transparent = true,
        resizable = false,
        focusable = false,
        alwaysOnTop = true
    ) {
        Box(
            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)).background(c.panel).clickable {
                appState.selectionBoltAt = null
                appState.handleHotkeyTrigger()
            },
            contentAlignment = Alignment.Center
        ) {
            Icon(VbIcons.Bolt, contentDescription = s.actionTranslateSelection, tint = c.accent, modifier = Modifier.size(20.dp))
        }
    }
}
