package com.snapword.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.snapword.app.data.local.AppSettings
import com.snapword.app.domain.DashboardStats
import com.snapword.app.domain.TextTokenizer
import com.snapword.app.ui.components.DailyGoalRing
import com.snapword.app.ui.components.SnapCard
import com.snapword.app.ui.components.TactileButton
import com.snapword.app.ui.theme.Indigo500
import com.snapword.app.ui.theme.SnapTheme
import com.snapword.app.ui.theme.Violet500

@Composable
fun StudyHomeScreen(
    stats: DashboardStats,
    settings: AppSettings,
    clipboardSuggestion: String? = null,
    onUseClipboard: (String) -> Unit = {},
    onDismissClipboard: () -> Unit = {},
    onOpenFlashcards: () -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenStory: () -> Unit,
    onOpenAdd: (initialTab: Int) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissBanner: () -> Unit
) {
    val colors = SnapTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header with brand logo + streak chip + quick add
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        Brush.linearGradient(listOf(Indigo500, Violet500)),
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SnapWord",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
                Text(
                    text = "${stats.total} kelime • ${stats.learned} öğrenildi",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = colors.streakSoftBg
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = colors.streakOrange,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "${stats.streak}",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.streakOrange
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Surface(
                onClick = { onOpenAdd(0) },
                shape = CircleShape,
                color = colors.softAccentBg
            ) {
                Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Kelime Ekle",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Smart in-app clipboard banner (zero intrusive background notifications)
        if (!clipboardSuggestion.isNullOrBlank()) {
            SnapCard(
                containerColor = colors.softAccentBg.copy(alpha = 0.8f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                onClick = { onUseClipboard(clipboardSuggestion) },
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Panoda: \"${TextTokenizer.preview(clipboardSuggestion)}\"",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (TextTokenizer.shouldOfferWordPicker(clipboardSuggestion)) {
                                "Mesajdan kelime seçmek için dokun"
                            } else {
                                "Anında çevirmek için dokun"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismissClipboard, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Gizle",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Hero Daily Goal Card
        SnapCard(contentPadding = PaddingValues(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                DailyGoalRing(
                    current = stats.todayCount,
                    goal = stats.dailyGoal
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val goalDone = stats.todayCount >= stats.dailyGoal
                    Text(
                        text = if (goalDone) "Günlük hedef tamam!" else "Günlük hedef",
                        style = MaterialTheme.typography.titleLarge,
                        color = if (goalDone) colors.successGreen else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = when {
                            stats.total == 0 -> "İlk kelimeni ekleyerek öğrenmeye başla."
                            stats.due > 0 -> "${stats.due} kelime tekrar bekliyor."
                            else -> "Harika! Bekleyen tekrar yok, pratik yapabilirsin."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            TactileButton(
                onClick = { if (stats.total == 0) onOpenAdd(0) else onOpenFlashcards() },
                modifier = Modifier.fillMaxWidth(),
                containerColor = if (stats.due > 0) MaterialTheme.colorScheme.primary else colors.successGreen,
                shadowColor = if (stats.due > 0) {
                    if (colors.isDark) Color(0xFF3E359E) else Color(0xFF4536E0)
                } else colors.successShadow
            ) {
                Icon(
                    imageVector = if (stats.total == 0) Icons.Rounded.Add else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    when {
                        stats.total == 0 -> "İlk Kelimeni Ekle"
                        stats.due > 0 -> "Tekrar Et (${stats.due})"
                        else -> "Pratik Yap"
                    }
                )
            }
        }

        // Quick Actions 2x2 Grid
        Text(
            text = "Çalışma Modları",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ActionTile(
                title = "Quiz",
                subtitle = "Çoktan seçmeli & yazma",
                icon = Icons.Rounded.Quiz,
                iconBg = colors.infoSoftBg,
                iconTint = colors.infoSky,
                onClick = onOpenQuiz,
                modifier = Modifier.weight(1f)
            )
            ActionTile(
                title = "AI Hikâye",
                subtitle = "Kelimelerinle okuma",
                icon = Icons.Rounded.AutoStories,
                iconBg = colors.violetSoftBg,
                iconTint = colors.violetAccent,
                onClick = onOpenStory,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ActionTile(
                title = "Manuel Ekle",
                subtitle = "Otomatik tamamlamalı",
                icon = Icons.Rounded.Add,
                iconBg = colors.successSoftBg,
                iconTint = colors.successGreen,
                onClick = { onOpenAdd(1) },
                modifier = Modifier.weight(1f)
            )
            ActionTile(
                title = "Defterim",
                subtitle = "${stats.total} kayıtlı kelime",
                icon = Icons.Rounded.Book,
                iconBg = colors.streakSoftBg,
                iconTint = colors.streakOrange,
                onClick = onOpenLibrary,
                modifier = Modifier.weight(1f)
            )
        }

        // Free-mode / Offline dictionary banner (shown only when no Gemini key is set)
        if (!settings.hasApiKey && !settings.freeBannerDismissed) {
            SnapCard(
                containerColor = colors.softAccentBg.copy(alpha = 0.7f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                onClick = onOpenSettings
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Çevrimdışı sözlük + ücretsiz mod aktif",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "API anahtarı gerekmeden anında çeviri çalışıyor. Ayarlar'dan ücretsiz Gemini anahtarı eklersen AI örnek cümleler ve Mini Hikâyeler de açılır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismissBanner, modifier = Modifier.size(24.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Gizle",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    SnapCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = PaddingValues(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(iconBg, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2
        )
    }
}
