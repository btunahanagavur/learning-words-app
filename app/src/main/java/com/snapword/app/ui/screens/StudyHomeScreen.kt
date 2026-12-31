package com.snapword.app.ui.screens

import com.snapword.app.ui.components.VbIcons
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snapword.app.data.local.AppSettings
import com.snapword.app.domain.DashboardStats
import com.snapword.app.domain.WordStatusCounts
import com.snapword.app.domain.study.SessionCounts
import com.snapword.app.ui.components.VbBanner
import com.snapword.app.ui.components.VbButton
import com.snapword.app.ui.components.VbTextButton
import com.snapword.app.ui.theme.SnapTheme

@Composable
fun StudyHomeScreen(
    stats: DashboardStats,
    statusCounts: WordStatusCounts,
    sessionCounts: SessionCounts,
    settings: AppSettings,
    pausedUnseenCount: Int,
    hasClipboardReady: Boolean = false,
    onUseClipboard: () -> Unit = {},
    onDismissClipboard: () -> Unit = {},
    onStartSession: () -> Unit,
    onPickWords: () -> Unit,
    onRequeuePausedUnseen: () -> Unit,
    onDismissPausedPrompt: () -> Unit,
    onOpenFlashcards: () -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenStory: () -> Unit,
    onOpenAudio: () -> Unit = {},
    onOpenDuel: () -> Unit = {},
    onOpenAdd: (initialTab: Int) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissBanner: () -> Unit
) {
    val c = SnapTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(top = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Minimal brand header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = VbIcons.Bolt,
                contentDescription = null,
                tint = c.accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Boltfolio",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = c.text,
                modifier = Modifier.weight(1f)
            )
            VbTextButton("+ Ekle", onClick = { onOpenAdd(0) }, accent = true)
        }

        if (hasClipboardReady) {
            VbBanner("Panodaki metni çevirmek için dokun", dotColor = c.accent) {
                VbTextButton("Çevir", onClick = onUseClipboard, accent = true)
                IconButton(onClick = onDismissClipboard, modifier = Modifier.size(28.dp)) {
                    Icon(VbIcons.Close, contentDescription = "Gizle", tint = c.dim, modifier = Modifier.size(16.dp))
                }
            }
        }

        if (!settings.pausedPromptHandled && pausedUnseenCount > 0) {
            VbBanner(
                text = "$pausedUnseenCount kelime tekrarda sorulmuyor. Hepsi sıraya alınsın mı?",
                dotColor = c.accent
            ) {
                VbTextButton("Hayır", onClick = onDismissPausedPrompt)
                VbTextButton("Sıraya al", onClick = onRequeuePausedUnseen, accent = true)
            }
        }

        Spacer(Modifier.height(4.dp))

        // Hero queued count + compact Mastery Ring
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "${sessionCounts.totalQueued}",
                    style = MaterialTheme.typography.displayLarge,
                    color = c.text
                )
                Text(
                    text = "kelime sırada",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                    color = c.dim
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = when {
                        sessionCounts.totalQueued == 0 && statusCounts.total == 0 ->
                            "Henüz kelime yok. Metin seçip çevirdikçe burada birikir."
                        sessionCounts.totalQueued == 0 ->
                            "Sırada kelime yok. Tüm tekrarlar tamamlandı."
                        sessionCounts.total < sessionCounts.totalQueued ->
                            "İlk tur ${sessionCounts.total} kelime · yaklaşık ${sessionCounts.minutes} dakika"
                        else ->
                            "Yaklaşık ${sessionCounts.minutes} dakika sürer"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.dim
                )
            }
            if (statusCounts.total > 0) {
                val totalF = statusCounts.total.toFloat().coerceAtLeast(1f)
                val learnedSweep = (statusCounts.learned / totalF) * 360f
                val learningSweep = (statusCounts.learning / totalF) * 360f
                val queuedSweep = (statusCounts.queued / totalF) * 360f
                val pct = ((statusCounts.learned * 100) / statusCounts.total).coerceIn(0, 100)
                Box(modifier = Modifier.size(84.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(84.dp)) {
                        val strokeW = 8.dp.toPx()
                        val arcSize = Size(size.width - strokeW, size.height - strokeW)
                        val topLeft = Offset(strokeW / 2f, strokeW / 2f)
                        val style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                        drawArc(color = c.line.copy(alpha = 0.45f), startAngle = 0f, sweepAngle = 360f, useCenter = false, topLeft = topLeft, size = arcSize, style = style)
                        var start = -90f
                        if (learnedSweep > 0f) {
                            drawArc(color = c.ok, startAngle = start, sweepAngle = learnedSweep, useCenter = false, topLeft = topLeft, size = arcSize, style = style)
                            start += learnedSweep
                        }
                        if (learningSweep > 0f) {
                            drawArc(color = c.accent, startAngle = start, sweepAngle = learningSweep, useCenter = false, topLeft = topLeft, size = arcSize, style = style)
                            start += learningSweep
                        }
                        if (queuedSweep > 0f) {
                            drawArc(color = c.dim.copy(alpha = 0.55f), startAngle = start, sweepAngle = queuedSweep, useCenter = false, topLeft = topLeft, size = arcSize, style = style)
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("%$pct", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.text)
                        Text("hakim", style = MaterialTheme.typography.labelSmall, color = c.dim)
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (sessionCounts.totalQueued > 0) {
                VbButton("Çalışmaya başla", onClick = onStartSession, modifier = Modifier.fillMaxWidth())
                VbTextButton("Kelime seçerek çalış", onClick = onPickWords, modifier = Modifier.align(Alignment.CenterHorizontally))
            } else if (statusCounts.total > 0) {
                VbButton("Kelime seçerek çalış", onClick = onPickWords, modifier = Modifier.fillMaxWidth())
            } else {
                VbButton("İlk kelimeni ekle", onClick = { onOpenAdd(0) }, modifier = Modifier.fillMaxWidth())
            }
        }

        // 3-column hairline summary
        HorizontalDivider(color = c.line, thickness = 1.dp)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            HomeMetric("${statusCounts.total}", "kelime", Modifier.weight(1f))
            HomeMetric("${statusCounts.learned}", "öğrenildi", Modifier.weight(1f))
            HomeMetric("${stats.streak}", "gün seri", Modifier.weight(1f))
        }
        HorizontalDivider(color = c.line, thickness = 1.dp)

        // Simple hairline-separated rows for secondary practice modes
        Column(modifier = Modifier.fillMaxWidth()) {
            HomeLinkRow("Kartlar", if (statusCounts.queued > 0) "${statusCounts.queued} sırada" else "Serbest pratik", onOpenFlashcards)
            HorizontalDivider(color = c.line.copy(alpha = 0.6f), thickness = 1.dp)
            HomeLinkRow("Quiz", "Seçmeli ve yazma", onOpenQuiz)
            HorizontalDivider(color = c.line.copy(alpha = 0.6f), thickness = 1.dp)
            HomeLinkRow("Okuma hikâyesi", "Kelimelerinle kısa metin", onOpenStory)
            HorizontalDivider(color = c.line.copy(alpha = 0.6f), thickness = 1.dp)
            HomeLinkRow("Kulaklıkla 5 dakika", "İngilizce oku, bekle, anlamı söyle", onOpenAudio)
            HorizontalDivider(color = c.line.copy(alpha = 0.6f), thickness = 1.dp)
            HomeLinkRow("Kelime düellosu", "10 soruluk QR meydan okuma", onOpenDuel)
            HorizontalDivider(color = c.line.copy(alpha = 0.6f), thickness = 1.dp)
            HomeLinkRow("Manuel ekle", "Otomatik tamamlamalı", { onOpenAdd(1) })
            HorizontalDivider(color = c.line.copy(alpha = 0.6f), thickness = 1.dp)
            HomeLinkRow("Defter", "${statusCounts.total} kayıtlı kelime", onOpenLibrary)
        }

        if (!settings.hasApiKey && !settings.freeBannerDismissed) {
            VbBanner("Çevrimdışı sözlük aktif. Gemini anahtarı isteğe bağlıdır.") {
                VbTextButton("Ayarlar", onClick = onOpenSettings, accent = true)
                IconButton(onClick = onDismissBanner, modifier = Modifier.size(28.dp)) {
                    Icon(VbIcons.Close, contentDescription = "Gizle", tint = c.dim, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun HomeMetric(value: String, label: String, modifier: Modifier = Modifier) {
    val c = SnapTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = c.text)
        Text(label, style = MaterialTheme.typography.bodySmall, color = c.dim)
    }
}

@Composable
private fun HomeLinkRow(title: String, subtitle: String, onClick: () -> Unit) {
    val c = SnapTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium, fontSize = 15.sp),
            color = c.text,
            modifier = Modifier.weight(1f)
        )
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.dim)
    }
}
