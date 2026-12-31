package com.vocabolt.desktop.ui.popup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState
import com.vocabolt.desktop.platform.WindowsFrameStyler
import com.vocabolt.desktop.ui.DesktopAppState
import com.vocabolt.desktop.ui.components.VbIcons
import com.vocabolt.desktop.ui.theme.VocaTheme
import kotlinx.coroutines.delay

/**
 * Seçimin yanında çıkan şimşek.
 * Cold-start ve Windows layered-window gecikmesini önlemek için ayar açıkken
 * tek bir kalıcı, opak (`transparent = false`) pencere olarak canlı tutulur.
 * Odak almaz, yoksa diğer uygulamadaki seçim kaybolur.
 */
@Composable
fun SelectionBoltWindow(appState: DesktopAppState) {
    val settings by appState.prefs.settings.collectAsState()
    LaunchedEffect(settings.selectionBoltEnabled) { appState.updateSelectionBolt(settings.selectionBoltEnabled) }
    if (!settings.selectionBoltEnabled) return

    val bolt = appState.selectionBoltAt
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val state = rememberWindowState(
        size = DpSize(36.dp, 36.dp),
        position = if (bolt != null) WindowPosition(bolt.x.dp, bolt.y.dp) else WindowPosition(0.dp, 0.dp)
    )

    LaunchedEffect(bolt?.seq) {
        val current = bolt ?: return@LaunchedEffect
        delay(5_000)
        if (appState.selectionBoltAt?.seq == current.seq) {
            appState.selectionBoltAt = null
        }
    }

    Window(
        onCloseRequest = { appState.selectionBoltAt = null },
        visible = bolt != null,
        state = state,
        title = "Boltfolio",
        undecorated = true,
        transparent = false,
        resizable = false,
        focusable = false,
        alwaysOnTop = true
    ) {
        LaunchedEffect(window, bolt?.seq, c.isDark, c.panelArgb, c.lineArgb) {
            val current = bolt ?: return@LaunchedEffect
            state.position = WindowPosition(current.x.dp, current.y.dp)
            window.setLocation(current.x, current.y)
            window.isAlwaysOnTop = true
            WindowsFrameStyler.stylePopupWindow(window, c.isDark, c.panelArgb, c.lineArgb)
            window.toFront()
        }

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .clickable {
                    appState.selectionBoltAt = null
                    appState.handleHotkeyTrigger()
                },
            shape = RoundedCornerShape(8.dp),
            color = c.panel,
            border = BorderStroke(1.5.dp, c.accent.copy(alpha = 0.85f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    VbIcons.Bolt,
                    contentDescription = s.actionTranslateSelection,
                    tint = c.accent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
