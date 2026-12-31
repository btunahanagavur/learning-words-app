package com.snapword.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.snapword.app.design.DesignTokens
import com.snapword.app.ui.theme.SnapTheme

private data class GuideStep(
    val icon: ImageVector,
    val title: String,
    val body: String
)

@Composable
fun OnboardingGuideDialog(
    onDismiss: () -> Unit
) {
    val c = SnapTheme.colors
    val s = SnapTheme.strings
    val steps = remember(s) {
        listOf(
            GuideStep(VbIcons.Bolt, s.guideStep1Title, s.guideStep1Android),
            GuideStep(VbIcons.ContentPaste, s.guideStep2Title, s.guideStep2Body),
            GuideStep(VbIcons.Psychology, s.guideStep3Title, s.guideStep3Body),
            GuideStep(VbIcons.Backup, s.guideStep4Title, s.guideStep4Body)
        )
    }
    var index by remember { mutableIntStateOf(0) }
    val current = steps[index]
    val isLast = index == steps.lastIndex

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(DesignTokens.DIALOG_RADIUS_DP.dp),
            color = c.panel,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = s.guideTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = c.accentText
                )
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(c.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = current.icon,
                        contentDescription = null,
                        tint = c.accent,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Text(
                    text = current.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = c.text,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = current.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.dim,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    steps.indices.forEach { dotIdx ->
                        Box(
                            modifier = Modifier
                                .size(if (dotIdx == index) 10.dp else 7.dp)
                                .clip(CircleShape)
                                .background(if (dotIdx == index) c.accent else c.line)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VbTextButton(text = s.guideSkip, onClick = onDismiss)
                    VbButton(
                        text = if (isLast) s.guideDone else s.guideNext,
                        primary = true,
                        onClick = {
                            if (isLast) onDismiss() else index++
                        }
                    )
                }
            }
        }
    }
}
