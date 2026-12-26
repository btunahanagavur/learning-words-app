package com.snapword.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.snapword.app.ui.theme.SnapTheme

@Composable
fun PillBadge(
    text: String,
    backgroundColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = contentColor,
        maxLines = 1,
        modifier = modifier
            .background(backgroundColor, RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

@Composable
fun CefrBadge(level: String, modifier: Modifier = Modifier) {
    val clean = level.uppercase().trim()
    if (clean.isEmpty()) return
    val colors = SnapTheme.colors
    val (bg, fg) = when {
        clean.startsWith("A") -> colors.successSoftBg to colors.successGreen
        clean.startsWith("B") -> colors.softAccentBg to MaterialTheme.colorScheme.primary
        else -> colors.violetSoftBg to colors.violetAccent
    }
    PillBadge(text = clean, backgroundColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
fun DueBadge(text: String, isLearned: Boolean, isDue: Boolean, modifier: Modifier = Modifier) {
    val colors = SnapTheme.colors
    val (bg, fg) = when {
        isLearned -> colors.successSoftBg to colors.successGreen
        isDue -> colors.streakSoftBg to colors.streakOrange
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    PillBadge(text = text, backgroundColor = bg, contentColor = fg, modifier = modifier)
}
