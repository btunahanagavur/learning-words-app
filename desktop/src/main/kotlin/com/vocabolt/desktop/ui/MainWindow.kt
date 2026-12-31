package com.vocabolt.desktop.ui

import com.vocabolt.desktop.ui.components.VbIcons
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.ApplicationScope
import androidx.compose.ui.window.Notification
import androidx.compose.ui.window.Tray
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.rememberTrayState
import androidx.compose.ui.window.rememberWindowState
import com.snapword.app.design.DesignTokens
import com.vocabolt.desktop.platform.WindowsFrameStyler
import com.vocabolt.desktop.ui.screens.LibraryDesktopScreen
import com.vocabolt.desktop.ui.screens.SettingsDesktopScreen
import com.vocabolt.desktop.ui.screens.StatsDesktopScreen
import com.vocabolt.desktop.ui.screens.TodayDesktopScreen
import com.vocabolt.desktop.ui.theme.VocaTheme
import kotlinx.coroutines.launch
import java.awt.Dimension
import java.awt.event.WindowStateListener
import java.util.concurrent.atomic.AtomicBoolean
import javax.imageio.ImageIO

@Composable
fun ApplicationScope.VocaBoltMainWindowAndTray(
    appState: DesktopAppState,
    onExitCompletely: () -> Unit
) {
    val mainIcon = remember { loadIconPainter("/icons/vocabolt.png") }
    val trayIcon = remember { loadIconPainter("/icons/vocabolt_tray.png") ?: mainIcon }
    val trayState = rememberTrayState()
    val snackbarHostState = remember { SnackbarHostState() }
    val exiting = remember { AtomicBoolean(false) }

    LaunchedEffect(appState.trayNotificationPending) {
        val pending = appState.trayNotificationPending ?: return@LaunchedEffect
        runCatching {
            trayState.sendNotification(Notification(pending.first, pending.second, Notification.Type.Info))
        }
        appState.trayNotificationPending = null
    }

    LaunchedEffect(appState.statusMessage) {
        val msg = appState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        appState.statusMessage = null
    }

    val strings = VocaTheme.strings
    if (trayIcon != null) {
        Tray(
            state = trayState,
            icon = trayIcon,
            tooltip = "Boltfolio",
            onAction = { appState.showMainWindow() },
            menu = {
                Item(strings.trayOpen, onClick = { appState.showMainWindow() })
                Item(strings.trayLookup, onClick = { appState.openQuickLookupManual() })
                Separator()
                Item(strings.trayExit, onClick = {
                    if (exiting.compareAndSet(false, true)) {
                        appState.scope.launch {
                            appState.flushBeforeClose()
                            onExitCompletely()
                            exitApplication()
                        }
                    }
                })
            }
        )
    }

    val windowState = rememberWindowState(size = DpSize(1120.dp, 740.dp))
    Window(
        onCloseRequest = { appState.hideMainWindowToTray() },
        visible = appState.mainWindowVisible,
        state = windowState,
        title = "Boltfolio",
        icon = mainIcon,
        undecorated = true,
        resizable = true,
        onPreviewKeyEvent = { ev ->
            if (ev.type == KeyEventType.KeyDown && ev.isCtrlPressed && ev.key == Key.F) {
                appState.selectedTab = DesktopTab.LIBRARY
                appState.libraryFocusRequest++
                true
            } else false
        }
    ) {
        val windowScope = this
        val c = VocaTheme.colors
        var maximized by remember { mutableStateOf(false) }
        var frameHandle by remember { mutableStateOf<AutoCloseable?>(null) }

        LaunchedEffect(window, c.bgArgb) {
            window.background = java.awt.Color(c.bgArgb.toInt())
        }

        DisposableEffect(window) {
            window.minimumSize = Dimension(860, 580)
            maximized = WindowsFrameStyler.isMaximized(window)
            val listener = WindowStateListener {
                maximized = WindowsFrameStyler.isMaximized(window)
            }
            window.addWindowStateListener(listener)
            onDispose {
                window.removeWindowStateListener(listener)
                frameHandle?.close()
                frameHandle = null
            }
        }

        LaunchedEffect(window, appState.mainWindowVisible) {
            if (appState.mainWindowVisible) {
                if (frameHandle == null || !WindowsFrameStyler.isInstalled(window)) {
                    frameHandle?.close()
                    var installed = WindowsFrameStyler.installMainFrame(
                        window = window,
                        isDark = c.isDark,
                        bgArgb = c.bgArgb,
                        borderArgb = c.lineArgb,
                        controlsWidthDp = 138,
                        titleBarHeightDp = 36
                    )
                    if (installed == null) {
                        kotlinx.coroutines.delay(30L)
                        installed = WindowsFrameStyler.installMainFrame(
                            window = window,
                            isDark = c.isDark,
                            bgArgb = c.bgArgb,
                            borderArgb = c.lineArgb,
                            controlsWidthDp = 138,
                            titleBarHeightDp = 36
                        )
                    }
                    frameHandle = installed
                }
                WindowsFrameStyler.applyTheme(window, c.isDark, c.bgArgb, c.lineArgb)
                WindowsFrameStyler.refreshChildren(window)
                maximized = WindowsFrameStyler.isMaximized(window)
                kotlinx.coroutines.delay(150L)
                WindowsFrameStyler.refreshChildren(window)
            }
        }

        LaunchedEffect(window, c.isDark, c.bgArgb, c.lineArgb) {
            WindowsFrameStyler.applyTheme(window, c.isDark, c.bgArgb, c.lineArgb)
        }

        LaunchedEffect(appState.mainWindowVisible, appState.mainWindowFocusRequest) {
            if (appState.mainWindowVisible) {
                windowState.isMinimized = false
                window.toFront()
                window.requestFocus()
                maximized = WindowsFrameStyler.isMaximized(window)
            }
        }

        Surface(modifier = Modifier.fillMaxSize(), color = c.bg) {
            Box(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.fillMaxSize()) {
                    // Logi Options+ tarzı sade 200dp sol kenar çubuğu
                    Column(
                        modifier = Modifier
                            .width(200.dp)
                            .fillMaxHeight()
                            .background(c.bg)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                VbIcons.Bolt,
                                contentDescription = null,
                                tint = c.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                "Boltfolio",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.2).sp
                                ),
                                color = c.text
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        DesktopTab.entries.forEach { tab ->
                            val tabLabel = when (tab) {
                                DesktopTab.TODAY -> strings.tabToday
                                DesktopTab.LIBRARY -> strings.tabLibrary
                                DesktopTab.PACKS -> strings.tabPacks
                                DesktopTab.STATS -> strings.tabStats
                                DesktopTab.SETTINGS -> strings.tabSettings
                            }
                            SidebarTabItem(
                                label = tabLabel,
                                selected = appState.selectedTab == tab,
                                onClick = {
                                    if (tab != DesktopTab.TODAY && appState.sessionActive) {
                                        appState.exitDailySession()
                                    }
                                    if (tab != DesktopTab.TODAY) {
                                        if (appState.storyActive) appState.storyActive = false
                                        if (appState.audioActive) appState.audioActive = false
                                        if (appState.duelActive) appState.duelActive = false
                                    }
                                    appState.selectedTab = tab
                                }
                            )
                        }

                        Spacer(Modifier.weight(1f))

                        HorizontalDivider(
                            color = c.line.copy(alpha = 0.6f),
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { appState.openQuickLookupManual() }
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                strings.actionQuickLookup,
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                color = c.accentText,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                            Text(
                                "EN → TR",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                color = c.dim
                            )
                        }
                    }

                    VerticalDivider(color = c.line, thickness = 1.dp)

                    // Sağ ana içerik (üstte 36dp kesintisiz sürükleme şeridi)
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        Box(modifier = Modifier.fillMaxSize().padding(top = 36.dp)) {
                            Crossfade(
                                targetState = appState.selectedTab,
                                animationSpec = tween(DesignTokens.MOTION_FAST_MS)
                            ) { tab ->
                                when (tab) {
                                    DesktopTab.TODAY -> TodayDesktopScreen(appState)
                                    DesktopTab.LIBRARY -> LibraryDesktopScreen(appState)
                                    DesktopTab.PACKS -> com.vocabolt.desktop.ui.screens.PacksDesktopScreen(appState)
                                    DesktopTab.STATS -> StatsDesktopScreen(appState)
                                    DesktopTab.SETTINGS -> SettingsDesktopScreen(appState)
                                }
                            }
                        }

                        // Sağ üst native pencere kontrolleri (3 x 46dp = 138dp)
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .height(36.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WindowControlButton(
                                icon = VbIcons.Remove,
                                description = "Küçült",
                                hoverBg = c.raised,
                                hoverIcon = c.text,
                                onClick = { WindowsFrameStyler.minimize(window) }
                            )
                            WindowControlButton(
                                icon = if (maximized) VbIcons.FilterNone else VbIcons.CropSquare,
                                description = if (maximized) "Geri al" else "Ekranı kapla",
                                hoverBg = c.raised,
                                hoverIcon = c.text,
                                iconSize = if (maximized) 12 else 13,
                                onClick = {
                                    WindowsFrameStyler.toggleMaximize(window)
                                    maximized = WindowsFrameStyler.isMaximized(window)
                                }
                            )
                            WindowControlButton(
                                icon = VbIcons.Close,
                                description = "Tepsiye gizle",
                                hoverBg = Color(0xFFC42B1C),
                                hoverIcon = Color.White,
                                onClick = { appState.hideMainWindowToTray() }
                            )
                        }
                    }
                }

                if (frameHandle == null) {
                    with(windowScope) {
                        WindowDraggableArea(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .fillMaxWidth()
                                .padding(end = 138.dp)
                                .height(36.dp)
                        ) {
                            Box(Modifier.fillMaxSize())
                        }
                    }
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(20.dp)
                )

                val currentSettings by appState.prefs.settings.collectAsState()
                if (!currentSettings.onlineConsentAsked) {
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { appState.prefs.setOnlineConsent(false) },
                        containerColor = c.panel,
                        title = { Text(strings.consentOnlineTitle, color = c.text) },
                        text = { Text(strings.consentOnlineBody, color = c.dim, style = MaterialTheme.typography.bodyMedium) },
                        confirmButton = {
                            com.vocabolt.desktop.ui.components.VbButton(
                                text = strings.consentOnlineAllow,
                                primary = true,
                                onClick = { appState.prefs.setOnlineConsent(true) }
                            )
                        },
                        dismissButton = {
                            com.vocabolt.desktop.ui.components.VbTextButton(
                                text = strings.consentOnlineDeny,
                                onClick = { appState.prefs.setOnlineConsent(false) }
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SidebarTabItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val c = VocaTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .background(
                when {
                    selected -> c.panel
                    hovered -> c.panel.copy(alpha = 0.5f)
                    else -> Color.Transparent
                }
            )
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(if (selected) c.accent else Color.Transparent)
        )
        Spacer(Modifier.width(17.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 14.sp
            ),
            color = if (selected) c.text else if (hovered) c.text.copy(alpha = 0.9f) else c.dim,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun WindowControlButton(
    icon: ImageVector,
    description: String,
    hoverBg: Color,
    hoverIcon: Color,
    iconSize: Int = 15,
    onClick: () -> Unit
) {
    val c = VocaTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Box(
        modifier = Modifier
            .width(46.dp)
            .height(36.dp)
            .background(if (hovered) hoverBg else Color.Transparent)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = if (hovered) hoverIcon else c.dim,
            modifier = Modifier.size(iconSize.dp)
        )
    }
}

private fun loadIconPainter(resourcePath: String): BitmapPainter? = runCatching {
    val stream = DesktopAppState::class.java.getResourceAsStream(resourcePath) ?: return null
    stream.use { BitmapPainter(ImageIO.read(it).toComposeImageBitmap()) }
}.getOrNull()
