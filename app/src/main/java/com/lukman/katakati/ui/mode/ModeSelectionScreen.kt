package com.lukman.katakati.ui.mode

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.lukman.katakati.game.engine.GameEngine
import com.lukman.katakati.i18n.LocalStrings
import com.lukman.katakati.ui.components.Panel
import com.lukman.katakati.ui.components.ScreenFrame
import com.lukman.katakati.ui.theme.TableColors

/** The three ways to play. All use the same cards, scoring and 60-point goal. */
enum class GameMode { COMPUTER, FRIENDS, ONLINE }

@Composable
fun ModeSelectionScreen(
    presetCount: Int?,
    onBack: () -> Unit,
    onSelect: (GameMode) -> Unit,
) {
    val s = LocalStrings.current
    val title = if (presetCount != null) s.nPlayerGame(presetCount) else s.chooseMode
    ScreenFrame(title = title, onBack = onBack) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text(s.chooseModeHint, color = TableColors.Cream.copy(alpha = 0.8f), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(14.dp))
            ModeCard(
                icon = Icons.Filled.SmartToy,
                title = s.modeComputer,
                description = if (presetCount != null) s.modeComputerDescCount(presetCount - 1) else s.modeComputerDesc,
                onClick = { onSelect(GameMode.COMPUTER) },
            )
            Spacer(Modifier.height(12.dp))
            ModeCard(
                icon = Icons.Filled.Group,
                title = s.modeFriends,
                description = s.modeFriendsDesc,
                onClick = { onSelect(GameMode.FRIENDS) },
            )
            Spacer(Modifier.height(12.dp))
            ModeCard(
                icon = Icons.Filled.Wifi,
                title = s.modeOnline,
                description = s.modeOnlineDesc,
                onClick = { onSelect(GameMode.ONLINE) },
            )
            Spacer(Modifier.height(16.dp))
            Text(
                s.sameRulesAllModes(GameEngine.WINNING_SCORE),
                color = TableColors.Cream.copy(alpha = 0.65f),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun ModeCard(icon: ImageVector, title: String, description: String, onClick: () -> Unit) {
    Panel(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        borderColor = TableColors.Gold.copy(alpha = 0.6f),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(TableColors.Gold),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = TableColors.WoodDark, modifier = Modifier.size(32.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = TableColors.GoldLight, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(2.dp))
                Text(description, color = TableColors.Cream.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
