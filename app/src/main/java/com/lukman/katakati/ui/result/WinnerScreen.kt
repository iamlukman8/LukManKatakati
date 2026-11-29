package com.lukman.katakati.ui.result

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lukman.katakati.game.model.GameState
import com.lukman.katakati.i18n.LocalStrings
import com.lukman.katakati.ui.components.Confetti
import com.lukman.katakati.ui.components.FeltBackground
import com.lukman.katakati.ui.components.Panel
import com.lukman.katakati.ui.components.PlayerAvatar
import com.lukman.katakati.ui.components.TableButton
import com.lukman.katakati.ui.theme.TableColors

@Composable
fun WinnerScreen(
    game: GameState,
    canRematch: Boolean,
    hostGone: Boolean,
    onRematch: () -> Unit,
    onNewGame: () -> Unit,
    onMenu: () -> Unit,
    onShowScores: () -> Unit,
) {
    val s = LocalStrings.current
    val winnerIndex = game.winnerIndex ?: 0
    val winner = game.players[winnerIndex]
    val transition = rememberInfiniteTransition(label = "trophy")
    val pulse by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "trophyScale",
    )
    val standings = game.players.withIndex().sortedByDescending { it.value.totalScore }

    FeltBackground {
        Confetti(Modifier.fillMaxSize())
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(8.dp))
            Icon(
                Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = TableColors.Gold,
                modifier = Modifier
                    .size(110.dp)
                    .graphicsLayer {
                        scaleX = pulse
                        scaleY = pulse
                    },
            )
            Text(s.congratulations, style = MaterialTheme.typography.displaySmall, color = TableColors.GoldLight, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            PlayerAvatar(winner.name, winnerIndex, winner.isComputer, 76.dp)
            Spacer(Modifier.height(10.dp))
            Text(
                s.winnerIs(winner.name),
                style = MaterialTheme.typography.headlineSmall,
                color = TableColors.Cream,
                textAlign = TextAlign.Center,
            )
            Text(
                s.winnerDetail(winner.totalScore, game.rounds.size),
                style = MaterialTheme.typography.bodyMedium,
                color = TableColors.Cream.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))

            Panel(Modifier.fillMaxWidth()) {
                Text(s.finalStandings, color = TableColors.GoldLight, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                standings.forEachIndexed { place, entry ->
                    val p = entry.value
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            medal(place),
                            modifier = Modifier.width(34.dp),
                            color = TableColors.GoldLight,
                            fontWeight = FontWeight.Bold,
                        )
                        PlayerAvatar(p.name, entry.index, p.isComputer, 30.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            p.name,
                            Modifier.weight(1f),
                            color = TableColors.Cream,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            s.pointsShort(p.totalScore),
                            color = if (entry.index == winnerIndex) TableColors.GoldLight else TableColors.Cream,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    if (place < standings.lastIndex) {
                        Spacer(Modifier.height(1.dp).fillMaxWidth())
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            if (canRematch) {
                TableButton(s.rematch, onRematch, Modifier.fillMaxWidth(), icon = Icons.Filled.Refresh, primary = true)
            } else {
                Text(if (hostGone) s.connectionEndedMessage else s.waitingForHostRematch, color = TableColors.GoldLight, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(10.dp))
            TableButton(s.newGame, onNewGame, Modifier.fillMaxWidth(), icon = Icons.Filled.PlayArrow)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TableButton(s.scoreboard, onShowScores, Modifier.weight(1f), icon = Icons.Filled.Leaderboard)
                TableButton(s.mainMenu, onMenu, Modifier.weight(1f), icon = Icons.Filled.Home)
            }
            Spacer(Modifier.height(8.dp))
            Text(s.savedToHistory, color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.bodySmall)
        }
    }
}

private fun medal(place: Int): String = when (place) {
    0 -> "🥇"
    1 -> "🥈"
    2 -> "🥉"
    else -> "${place + 1}"
}
