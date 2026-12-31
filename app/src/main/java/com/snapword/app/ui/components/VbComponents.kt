package com.snapword.app.ui.components

import com.snapword.app.ui.components.VbIcons
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.snapword.app.design.DesignTokens
import com.snapword.app.domain.WordStatus
import com.snapword.app.ui.theme.SnapTheme

@Immutable
data class VbTabItem(val label: String, val count: Int? = null)

@Composable
fun VbButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    destructive: Boolean = false,
    enabled: Boolean = true
) {
    val c = SnapTheme.colors
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val targetBg = when {
        !enabled -> c.raised.copy(alpha = 0.55f)
        destructive -> c.bad
        primary -> c.accent
        else -> c.panel
    }
    val bg by animateColorAsState(targetBg, tween(DesignTokens.MOTION_FAST_MS), label = "vbBtnBg")
    val fg = when {
        !enabled -> c.dim
        destructive -> Color.White
        primary -> c.onAccent
        else -> c.text
    }
    val shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp)
    val border = when {
        focused && enabled -> BorderStroke(2.dp, if (primary) c.text else c.accent)
        !primary && !destructive -> BorderStroke(1.dp, c.line)
        else -> null
    }

    Surface(
        modifier = modifier
            .height(42.dp)
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            ),
        shape = shape,
        color = bg,
        border = border
    ) {
        Box(modifier = Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (primary) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 14.sp
                ),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun VbTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    destructive: Boolean = false,
    enabled: Boolean = true
) {
    val c = SnapTheme.colors
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val color = when {
        !enabled -> c.dim.copy(alpha = 0.5f)
        destructive -> c.bad
        accent -> c.accentText
        else -> c.dim
    }
    val shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp)
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(shape)
            .then(if (focused && enabled) Modifier.border(2.dp, c.accent, shape) else Modifier)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Medium),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun VbStatus(status: WordStatus, modifier: Modifier = Modifier) {
    val c = SnapTheme.colors
    val dotColor = when (status) {
        WordStatus.QUEUED -> c.accent
        WordStatus.LEARNING -> c.dim
        WordStatus.LEARNED -> c.ok
        WordStatus.PAUSED -> c.dim.copy(alpha = 0.45f)
    }
    val labelColor = when (status) {
        WordStatus.QUEUED -> c.accentText
        WordStatus.LEARNING -> c.dim
        WordStatus.LEARNED -> c.ok
        WordStatus.PAUSED -> c.dim.copy(alpha = 0.65f)
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(dotColor))
        Text(
            text = SnapTheme.strings.label(status),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun VbTabs(
    items: List<VbTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SnapTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            items.forEachIndexed { idx, item ->
                val selected = idx == selectedIndex
                Column(
                    modifier = Modifier
                        .width(IntrinsicSize.Max)
                        .clickable { onSelect(idx) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 13.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (selected) c.text else c.dim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.count != null) {
                            Text(
                                text = item.count.toString(),
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                color = if (selected) c.accentText else c.dim.copy(alpha = 0.8f),
                                maxLines = 1
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(if (selected) c.accent else Color.Transparent)
                    )
                }
            }
        }
        HorizontalDivider(color = c.line, thickness = 1.dp)
    }
}

@Composable
fun VbSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSubmit: (() -> Unit)? = null
) {
    val c = SnapTheme.colors
    var focused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(if (focused) c.accent else c.line, tween(DesignTokens.MOTION_FAST_MS), label = "vbSearchBorder")
    val shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp)

    Row(
        modifier = modifier
            .height(42.dp)
            .clip(shape)
            .background(c.panel)
            .border(1.dp, borderColor, shape)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            VbIcons.Search,
            contentDescription = null,
            tint = if (focused) c.accentText else c.dim,
            modifier = Modifier.size(18.dp)
        )
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = c.dim, maxLines = 1)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text),
                cursorBrush = SolidColor(c.accent),
                keyboardOptions = KeyboardOptions(imeAction = if (onSubmit != null) ImeAction.Search else ImeAction.Default),
                keyboardActions = KeyboardActions(onSearch = { onSubmit?.invoke() }, onDone = { onSubmit?.invoke() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused }
            )
        }
        if (value.isNotEmpty()) {
            IconButton(onClick = { onValueChange("") }, modifier = Modifier.size(28.dp)) {
                Icon(VbIcons.Close, contentDescription = "Temizle", tint = c.dim, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
fun VbChoicePill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SnapTheme.colors
    val shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp)
    val bg by animateColorAsState(if (selected) c.accent else c.panel, tween(DesignTokens.MOTION_FAST_MS), label = "vbPillBg")
    val border = if (selected) null else BorderStroke(1.dp, c.line)
    Surface(
        modifier = modifier
            .height(34.dp)
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = bg,
        border = border
    ) {
        Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 13.sp
                ),
                color = if (selected) c.onAccent else c.text,
                maxLines = 1
            )
        }
    }
}

@Composable
fun VbBanner(
    text: String,
    modifier: Modifier = Modifier,
    dotColor: Color? = null,
    actions: @Composable RowScope.() -> Unit
) {
    val c = SnapTheme.colors
    val shape = RoundedCornerShape(DesignTokens.PANEL_RADIUS_DP.dp)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = c.panel,
        border = BorderStroke(1.dp, c.line)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (dotColor != null) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(dotColor))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = c.text,
                modifier = Modifier.weight(1f)
            )
            actions()
        }
    }
}

@Composable
fun VbDialog(
    title: String,
    onDismiss: () -> Unit,
    confirmText: String? = null,
    onConfirm: (() -> Unit)? = null,
    dismissText: String = SnapTheme.strings.actionCancel,
    destructive: Boolean = false,
    content: @Composable () -> Unit
) {
    val c = SnapTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(DesignTokens.DIALOG_RADIUS_DP.dp),
            color = c.panel,
            border = BorderStroke(1.dp, c.line)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = c.text)
                content()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VbTextButton(text = dismissText, onClick = onDismiss)
                    if (confirmText != null && onConfirm != null) {
                        Spacer(Modifier.width(8.dp))
                        VbButton(
                            text = confirmText,
                            onClick = onConfirm,
                            primary = !destructive,
                            destructive = destructive
                        )
                    }
                }
            }
        }
    }
}
