package com.lukman.katakati.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukman.katakati.i18n.LocalStrings
import com.lukman.katakati.ui.theme.TableColors

/** The green felt table surface used behind every screen. */
@Composable
fun FeltBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier
            .fillMaxSize()
            .background(TableColors.FeltDark)
            .background(
                Brush.radialGradient(
                    colors = listOf(TableColors.FeltLight, TableColors.Felt, TableColors.FeltDark),
                    radius = 1600f,
                ),
            ),
        content = content,
    )
}

/** Standard screen frame: felt background, safe-area padding, title bar with back arrow. */
@Composable
fun ScreenFrame(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val s = LocalStrings.current
    FeltBackground(modifier) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.back, tint = TableColors.Cream)
                    }
                } else {
                    Spacer(Modifier.width(12.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = TableColors.GoldLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                actions()
            }
            content()
        }
    }
}

/** A translucent dark panel with a thin border. */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    borderColor: Color = TableColors.PanelBorder,
    padding: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .clip(shape)
            .background(TableColors.Panel)
            .border(1.dp, borderColor, shape)
            .padding(padding),
        content = content,
    )
}

/** Big gold-trimmed button used on the main menu and result screens. */
@Composable
fun TableButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primary: Boolean = false,
    enabled: Boolean = true,
    subtitle: String? = null,
) {
    val shape = RoundedCornerShape(14.dp)
    val background = when {
        !enabled -> Brush.horizontalGradient(listOf(Color(0xFF3A3A3A), Color(0xFF2A2A2A)))
        primary -> Brush.verticalGradient(listOf(TableColors.GoldLight, TableColors.Gold, TableColors.GoldDark))
        else -> Brush.verticalGradient(listOf(Color(0xFF2B6B43), Color(0xFF184D2E)))
    }
    val contentColor = when {
        !enabled -> Color(0xFF9E9E9E)
        primary -> Color(0xFF2B1D00)
        else -> TableColors.Cream
    }
    Row(
        modifier
            .clip(shape)
            .background(background)
            .border(1.5.dp, if (primary) TableColors.GoldDark else TableColors.Gold.copy(alpha = 0.7f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
        }
        Column(horizontalAlignment = if (icon != null) Alignment.Start else Alignment.CenterHorizontally) {
            Text(text, color = contentColor, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            if (subtitle != null) {
                Text(subtitle, color = contentColor.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** Round avatar with the player's first letter (or a robot for computer players). */
@Composable
fun PlayerAvatar(name: String, colorIndex: Int, isComputer: Boolean, size: Dp, modifier: Modifier = Modifier) {
    val color = TableColors.Avatars[Math.floorMod(colorIndex, TableColors.Avatars.size)]
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(color, color.copy(alpha = 0.7f))))
            .border(1.5.dp, TableColors.Cream.copy(alpha = 0.8f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (isComputer) {
            Icon(Icons.Filled.SmartToy, contentDescription = null, tint = Color.White, modifier = Modifier.size(size * 0.6f))
        } else {
            Text(
                text = initialOf(name),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.45f).sp,
                maxLines = 1,
            )
        }
    }
}

/** First visible character of a name; handles Bengali combining marks by taking the first code point cluster. */
fun initialOf(name: String): String {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return "?"
    val first = trimmed.codePointAt(0)
    return String(Character.toChars(first)).uppercase()
}

/** A settings-style row with a label and a switch. */
@Composable
fun SwitchRow(label: String, description: String?, checked: Boolean, onCheckedChange: (Boolean) -> Unit, icon: ImageVector? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = TableColors.GoldLight, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(label, color = TableColors.Cream, style = MaterialTheme.typography.titleSmall)
            if (description != null) {
                Text(description, color = TableColors.Cream.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TableColors.GoldLight,
                checkedTrackColor = TableColors.GoldDark,
            ),
        )
    }
}

/** Small pill showing a label and value, e.g. "স্কোর ২০". */
@Composable
fun StatPill(text: String, modifier: Modifier = Modifier, color: Color = Color(0x33000000), textColor: Color = TableColors.Cream) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(color)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(text, color = textColor, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

/** A selectable pill used instead of experimental chip APIs. */
@Composable
fun ChoicePill(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .clip(shape)
            .background(if (selected) TableColors.Gold else Color(0x33000000))
            .border(1.dp, if (selected) TableColors.GoldDark else TableColors.PanelBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (selected) Color(0xFF2B1D00) else TableColors.Cream,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
        )
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissText: String = LocalStrings.current.cancel,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmText, color = TableColors.GoldLight) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(dismissText, color = TableColors.Cream) } },
        containerColor = Color(0xFF123F27),
        titleContentColor = TableColors.GoldLight,
        textContentColor = TableColors.Cream,
    )
}

@Composable
fun EmptyState(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(text, color = TableColors.Cream.copy(alpha = 0.75f), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
    }
}
