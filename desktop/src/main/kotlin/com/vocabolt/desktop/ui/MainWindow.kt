package com.vocabolt.desktop.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ApplicationScope
import androidx.compose.ui.window.Notification
import androidx.compose.ui.window.Tray
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.rememberTrayState
import androidx.compose.ui.window.rememberWindowState
import com.vocabolt.desktop.ui.screens.LibraryDesktopScreen
import com.vocabolt.desktop.ui.screens.SettingsDesktopScreen
import com.vocabolt.desktop.ui.screens.StatsDesktopScreen
import com.vocabolt.desktop.ui.screens.TodayDesktopScreen
import com.vocabolt.desktop.ui.theme.VocaTheme
import java.awt.Dimension
import javax.imageio.ImageIO

import kotlinx.coroutines.launch

@Composable
fun ApplicationScope.VocaBoltMainWindowAndTray(
    appState: DesktopAppState,
    onExitCompletely: () -> Unit
) {
    val mainIcon = remember { loadIconPainter("/icons/vocabolt.png") }
    val trayIcon = remember { loadIconPainter("/icons/vocabolt_tray.png") ?: mainIcon }
    val trayState = rememberTrayState()
    val snackbarHostState = remember { SnackbarHostState() }
    val exiting = remember { java.util.concurrent.atomic.AtomicBoolean(false) }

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

    if (trayIcon != null) {
        Tray(
            state = trayState,
            icon = trayIcon,
            tooltip = "VocaBolt",
            onAction = { appState.showMainWindow() },
            menu = {
                Item("VocaBolt'u Aç", onClick = { appState.showMainWindow() })
                Item("Hızlı Çeviri", onClick = { appState.openQuickLookupManual() })
                Separator()
                Item("Tam Çıkış", onClick = {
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
        title = "VocaBolt",
        icon = mainIcon,
        onPreviewKeyEvent = { ev ->
            if (ev.type == KeyEventType.KeyDown && ev.isCtrlPressed && ev.key == Key.F) {
                appState.selectedTab = DesktopTab.LIBRARY
                appState.libraryFocusRequest++
                true
            } else false
        }
    ) {
        LaunchedEffect(window) {
            window.minimumSize = Dimension(860, 580)
        }
        LaunchedEffect(appState.mainWindowVisible, appState.mainWindowFocusRequest) {
            if (appState.mainWindowVisible) {
                windowState.isMinimized = false
                window.toFront()
                window.requestFocus()
            }
        }

        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight().padding(vertical = 12.dp),
                        containerColor = MaterialTheme.colorScheme.surface,
                        header = {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(bottom = 12.dp)
                            ) {
                                if (mainIcon != null) {
                                    Image(
                                        painter = mainIcon,
                                        contentDescription = "VocaBolt",
                                        modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp))
                                    )
                                } else {
                                    Icon(Icons.Rounded.Bolt, contentDescription = "VocaBolt", tint = VocaTheme.colors.streakOrange)
                                }
                                Text("VocaBolt", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    ) {
                        RailItem(DesktopTab.TODAY, Icons.Rounded.Home, appState)
                        RailItem(DesktopTab.LIBRARY, Icons.Rounded.AutoStories, appState)
                        RailItem(DesktopTab.STATS, Icons.Rounded.BarChart, appState)
                        RailItem(DesktopTab.SETTINGS, Icons.Rounded.Settings, appState)
                        Spacer(Modifier.weight(1f))
                        NavigationRailItem(
                            selected = false,
                            onClick = { appState.openQuickLookupManual() },
                            icon = { Icon(Icons.Rounded.Bolt, contentDescription = "Hızlı Çeviri", tint = VocaTheme.colors.streakOrange) },
                            label = { Text("Çevir") }
                        )
                    }

                    VerticalDivider(color = VocaTheme.colors.cardBorder)

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when (appState.selectedTab) {
                            DesktopTab.TODAY -> TodayDesktopScreen(appState)
                            DesktopTab.LIBRARY -> LibraryDesktopScreen(appState)
                            DesktopTab.STATS -> StatsDesktopScreen(appState)
                            DesktopTab.SETTINGS -> SettingsDesktopScreen(appState)
                        }
                    }
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(20.dp)
                )
            }
        }
    }
}

@Composable
private fun RailItem(
    tab: DesktopTab,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    appState: DesktopAppState
) {
    NavigationRailItem(
        selected = appState.selectedTab == tab,
        onClick = {
            if (tab != DesktopTab.TODAY && appState.sessionActive) {
                appState.exitDailySession()
            }
            appState.selectedTab = tab
        },
        icon = { Icon(icon, contentDescription = tab.label) },
        label = { Text(tab.label) }
    )
}

private fun loadIconPainter(resourcePath: String): BitmapPainter? = runCatching {
    val stream = DesktopAppState::class.java.getResourceAsStream(resourcePath) ?: return null
    stream.use { BitmapPainter(ImageIO.read(it).toComposeImageBitmap()) }
}.getOrNull()
