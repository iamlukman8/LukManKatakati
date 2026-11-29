package com.lukman.katakati.ui.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukman.katakati.game.engine.GameEngine
import com.lukman.katakati.i18n.LocalStrings
import com.lukman.katakati.ui.components.GameCard
import com.lukman.katakati.ui.components.Panel
import com.lukman.katakati.ui.components.ScreenFrame
import com.lukman.katakati.ui.mode.GameMode
import com.lukman.katakati.ui.theme.TableColors

@Composable
fun PlayerSelectionScreen(mode: GameMode, onBack: () -> Unit, onSelect: (Int) -> Unit) {
    val s = LocalStrings.current
    ScreenFrame(title = if (mode == GameMode.COMPUTER) s.modeComputer else s.selectPlayers, onBack = onBack) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text(if (mode == GameMode.COMPUTER) s.selectComputersHint else s.selectPlayersHint, color = TableColors.Cream.copy(alpha = 0.8f), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(14.dp))
            for (n in GameEngine.SUPPORTED_PLAYER_COUNTS) {
                PlayerCountOption(n, mode) { onSelect(n) }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun PlayerCountOption(count: Int, mode: GameMode, onClick: () -> Unit) {
    val s = LocalStrings.current
    val perPlayer = GameEngine.cardsPerPlayer(count)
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
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(TableColors.Gold),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    s.num(if (mode == GameMode.COMPUTER) count - 1 else count),
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TableColors.WoodDark,
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (mode == GameMode.COMPUTER) s.youVsComputers(count - 1) else s.nPlayerGame(count),
                    color = TableColors.GoldLight,
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(s.cardsEachLine(perPlayer), color = TableColors.Cream, style = MaterialTheme.typography.bodyMedium)
                Text(
                    s.centerAndPileLine(GameEngine.CENTER_CARD_COUNT, GameEngine.drawPileSize(count)),
                    color = TableColors.Cream.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Box(Modifier.width(54.dp).height(50.dp)) {
                for (i in 0 until count) {
                    GameCard(card = null, width = 26.dp, modifier = Modifier.offset(x = (i * 9).dp, y = (if (i % 2 == 0) 4 else 0).dp), elevation = 2.dp)
                }
            }
        }
    }
}
