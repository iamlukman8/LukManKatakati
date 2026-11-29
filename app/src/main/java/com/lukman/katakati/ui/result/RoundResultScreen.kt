package com.lukman.katakati.ui.result

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lukman.katakati.game.engine.GameEngine
import com.lukman.katakati.game.engine.Scoring
import com.lukman.katakati.game.model.Deck
import com.lukman.katakati.game.model.GameState
import com.lukman.katakati.game.model.PlayerState
import com.lukman.katakati.i18n.LocalStrings
import com.lukman.katakati.ui.components.FeltBackground
import com.lukman.katakati.ui.components.GameCard
import com.lukman.katakati.ui.components.Panel
import com.lukman.katakati.ui.components.PlayerAvatar
import com.lukman.katakati.ui.components.TableButton
import com.lukman.katakati.ui.theme.TableColors

@Composable
fun RoundResultScreen(
    game: GameState,
    canContinue: Boolean,
    onNextRound: () -> Unit,
    onShowScores: () -> Unit,
    onExit: () -> Unit,
) {
    val s = LocalStrings.current
    val summary = game.rounds.lastOrNull()
    val quota = summary?.quota?.takeIf { it > 0 } ?: Scoring.roundQuota(game.playerCount)
    val collected = game.players.mapIndexed { i, p -> summary?.collectedPoints?.getOrNull(i) ?: p.capturedPoints }
    val roundPoints = game.players.mapIndexed { i, _ -> summary?.points?.getOrNull(i) ?: Scoring.roundScore(collected[i], game.playerCount) }
    val best = roundPoints.maxOrNull() ?: 0

    FeltBackground {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(s.roundOverTitle(game.roundNumber), style = MaterialTheme.typography.headlineMedium, color = TableColors.GoldLight)
            Spacer(Modifier.height(4.dp))
            Text(
                s.roundOverSubtitle(quota, GameEngine.WINNING_SCORE),
                style = MaterialTheme.typography.bodyMedium,
                color = TableColors.Cream.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(14.dp))

            game.players.forEachIndexed { i, p ->
                PlayerRoundCard(
                    player = p,
                    index = i,
                    roundPoints = roundPoints[i],
                    collectedPoints = collected[i],
                    quota = quota,
                    best = best > 0 && roundPoints[i] == best,
                )
            }

            if (summary != null && summary.leftoverTableCards > 0) {
                Spacer(Modifier.height(6.dp))
                Text(
                    s.leftoverCards(summary.leftoverTableCards),
                    color = TableColors.Cream.copy(alpha = 0.75f),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                )
            }

            if (game.tieBreak) {
                Spacer(Modifier.height(10.dp))
                Panel(Modifier.fillMaxWidth(), borderColor = TableColors.Danger) {
                    Text(s.tieBreakExplain, color = TableColors.Cream, style = MaterialTheme.typography.bodyMedium)
                }
            }

            Spacer(Modifier.height(18.dp))
            if (canContinue) {
                TableButton(s.nextRound, onNextRound, Modifier.fillMaxWidth(), icon = Icons.Filled.PlayArrow, primary = true)
            } else {
                Text(s.waitingForHost, color = TableColors.GoldLight, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TableButton(s.scoreboard, onShowScores, Modifier.weight(1f), icon = Icons.Filled.Leaderboard)
                TableButton(s.mainMenu, onExit, Modifier.weight(1f), icon = Icons.Filled.Home)
            }
            Spacer(Modifier.height(12.dp))
            if (game.players.none { it.isRemote } && canContinue) {
                Text(s.progressSaved, color = TableColors.Cream.copy(alpha = 0.6f), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun PlayerRoundCard(player: PlayerState, index: Int, roundPoints: Int, collectedPoints: Int, quota: Int, best: Boolean) {
    val s = LocalStrings.current
    val pointCards = player.captured.filter { Scoring.isPointCard(it) }.sortedWith(Deck.handComparator)
    Panel(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        borderColor = if (best) TableColors.Gold else TableColors.PanelBorder,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlayerAvatar(player.name, index, player.isComputer, 40.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(player.name, color = TableColors.Cream, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(s.collectedCount(player.captured.size), color = TableColors.Cream.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                Text(
                    s.collectedVsQuota(collectedPoints, quota),
                    color = if (collectedPoints > quota) TableColors.GoldLight else TableColors.Cream.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("+${s.num(roundPoints)}", color = TableColors.GoldLight, style = MaterialTheme.typography.headlineSmall)
                Text(s.totalOf(player.totalScore), color = TableColors.Cream, style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(Modifier.height(8.dp))
        ScoreProgressBar(player.totalScore)
        Spacer(Modifier.height(8.dp))
        if (pointCards.isEmpty()) {
            Text(s.noPointCards, color = TableColors.Cream.copy(alpha = 0.6f), style = MaterialTheme.typography.bodySmall)
        } else {
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                pointCards.forEach { GameCard(it, 36.dp, elevation = 2.dp) }
            }
        }
    }
}

/** Progress towards the 60-point goal. */
@Composable
fun ScoreProgressBar(total: Int, modifier: Modifier = Modifier) {
    val fraction = (total.toFloat() / GameEngine.WINNING_SCORE).coerceIn(0f, 1f)
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .fillMaxWidth()
            .height(7.dp)
            .clip(shape)
            .background(Color(0x33000000)),
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction)
                .height(7.dp)
                .clip(shape)
                .background(if (fraction >= 1f) TableColors.GoldLight else TableColors.Gold),
        )
    }
}
