package com.vocabolt.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import com.vocabolt.ui.components.VbIcons
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vocabolt.ui.components.VbPrimaryButton
import com.vocabolt.ui.components.VbSecondaryButton
import com.vocabolt.ui.components.VbTextButton
import com.vocabolt.ui.screens.LibraryScreen
import com.vocabolt.ui.screens.LookupSheet
import com.vocabolt.ui.screens.PacksScreen
import com.vocabolt.ui.screens.SettingsScreen
import com.vocabolt.ui.screens.StatsScreen
import com.vocabolt.ui.screens.TodayScreen
import com.vocabolt.ui.theme.VocaIosTheme
import com.vocabolt.ui.theme.VocaTheme
import kotlinx.coroutines.delay

@Composable
fun VocaBoltIosApp(host: VocaIosHost) {
    val settings by host.settings.collectAsState()
    val selectedTab by host.selectedTab.collectAsState()
    val lookupSheetOpen by host.lookupSheetOpen.collectAsState()
    val toast by host.toastMessage.collectAsState()
    val duplicatePack by host.pendingDuplicatePack.collectAsState()

    LaunchedEffect(toast) {
        if (toast != null) {
            delay(3000)
            host.clearToast()
        }
    }

    VocaIosTheme(
        themeMode = settings.themeMode,
        appLanguage = settings.appLanguage
    ) {
        val c = VocaTheme.colors
        val s = VocaTheme.strings

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = c.bg
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .imePadding()
            ) {
                val isWide = maxWidth >= 700.dp

                if (isWide) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .width(220.dp)
                                .fillMaxHeight()
                                .background(c.panel)
                                .padding(horizontal = 12.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "VocaBolt",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = c.text,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                            Spacer(Modifier.height(4.dp))
                            SidebarItem(s.tabToday, selectedTab == IosTab.TODAY) { host.selectTab(IosTab.TODAY) }
                            SidebarItem(s.tabLibrary, selectedTab == IosTab.LIBRARY) { host.selectTab(IosTab.LIBRARY) }
                            SidebarItem(s.tabPacks, selectedTab == IosTab.PACKS) { host.selectTab(IosTab.PACKS) }
                            SidebarItem(s.tabStats, selectedTab == IosTab.STATS) { host.selectTab(IosTab.STATS) }
                            SidebarItem(s.tabSettings, selectedTab == IosTab.SETTINGS) { host.selectTab(IosTab.SETTINGS) }
                            Spacer(Modifier.weight(1f))
                            VbPrimaryButton(
                                text = s.actionQuickLookup,
                                onClick = { host.openManualLookup() },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(c.line))
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            TabContent(tab = selectedTab, host = host, isWide = true)
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(c.bg)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (selectedTab == IosTab.SETTINGS) {
                                IconButton(onClick = { host.selectTab(IosTab.TODAY) }) {
                                    Icon(VbIcons.ArrowBack, contentDescription = s.actionBack, tint = c.text)
                                }
                            }
                            Text(
                                text = when (selectedTab) {
                                    IosTab.TODAY -> "VocaBolt"
                                    IosTab.LIBRARY -> s.tabLibrary
                                    IosTab.PACKS -> s.tabPacks
                                    IosTab.STATS -> s.tabStats
                                    IosTab.SETTINGS -> s.tabSettings
                                },
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = c.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(start = 4.dp)
                            )
                            IconButton(onClick = { host.openManualLookup() }) {
                                Icon(VbIcons.Search, contentDescription = s.actionQuickLookup, tint = c.text)
                            }
                            if (selectedTab != IosTab.SETTINGS) {
                                IconButton(onClick = { host.selectTab(IosTab.SETTINGS) }) {
                                    Icon(VbIcons.Settings, contentDescription = s.tabSettings, tint = c.text)
                                }
                            }
                        }
                        HorizontalDivider(color = c.line, thickness = 1.dp)

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            TabContent(tab = selectedTab, host = host, isWide = false)
                        }

                        HorizontalDivider(color = c.line, thickness = 1.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(c.panel)
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BottomTabButton(s.tabToday, selectedTab == IosTab.TODAY, Modifier.weight(1f)) { host.selectTab(IosTab.TODAY) }
                            BottomTabButton(s.tabLibrary, selectedTab == IosTab.LIBRARY, Modifier.weight(1f)) { host.selectTab(IosTab.LIBRARY) }
                            BottomTabButton(s.tabPacks, selectedTab == IosTab.PACKS, Modifier.weight(1f)) { host.selectTab(IosTab.PACKS) }
                            BottomTabButton(s.tabStats, selectedTab == IosTab.STATS, Modifier.weight(1f)) { host.selectTab(IosTab.STATS) }
                        }
                    }
                }

                if (lookupSheetOpen) {
                    LookupSheet(
                        host = host,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (toast != null) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 20.dp, vertical = 68.dp)
                            .clickable { host.clearToast() },
                        shape = RoundedCornerShape(12.dp),
                        color = c.raised,
                        shadowElevation = 6.dp
                    ) {
                        Text(
                            text = toast.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.text,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        if (duplicatePack != null) {
            val (existing, incoming) = duplicatePack!!
            AlertDialog(
                onDismissRequest = { host.dismissDuplicatePack() },
                containerColor = c.panel,
                title = { Text(s.packsDuplicateTitle, color = c.text) },
                text = {
                    Text(
                        "\"${existing.name}\" (${incoming.words.size} kelime)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.dim
                    )
                },
                dismissButton = {
                    VbTextButton(text = s.actionCancel, onClick = { host.dismissDuplicatePack() })
                },
                confirmButton = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.End) {
                        VbSecondaryButton(text = s.packsDuplicateSeparate, onClick = { host.resolveDuplicatePack(false) })
                        VbPrimaryButton(text = s.packsDuplicateUpdate, onClick = { host.resolveDuplicatePack(true) })
                    }
                }
            )
        }

        if (!settings.onlineConsentAsked) {
            AlertDialog(
                onDismissRequest = {},
                containerColor = c.panel,
                title = { Text(s.consentOnlineTitle, color = c.text) },
                text = {
                    Text(
                        text = s.consentOnlineBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.dim
                    )
                },
                dismissButton = {
                    VbSecondaryButton(
                        text = s.consentOnlineDeny,
                        onClick = { host.completeOnlineConsent(false) }
                    )
                },
                confirmButton = {
                    VbPrimaryButton(
                        text = s.consentOnlineAllow,
                        onClick = { host.completeOnlineConsent(true) }
                    )
                }
            )
        }
    }
}

@Composable
private fun TabContent(tab: IosTab, host: VocaIosHost, isWide: Boolean) {
    when (tab) {
        IosTab.TODAY -> TodayScreen(host = host)
        IosTab.LIBRARY -> LibraryScreen(host = host)
        IosTab.PACKS -> PacksScreen(host = host, isWide = isWide)
        IosTab.STATS -> StatsScreen(host = host)
        IosTab.SETTINGS -> SettingsScreen(host = host)
    }
}

@Composable
private fun SidebarItem(label: String, selected: Boolean, onClick: () -> Unit) {
    val c = VocaTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) c.accent.copy(alpha = 0.16f) else c.panel)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) c.accentText else c.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BottomTabButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val c = VocaTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) c.accentText else c.dim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .width(if (selected) 20.dp else 0.dp)
                .height(2.dp)
                .background(if (selected) c.accent else c.panel)
        )
    }
}
