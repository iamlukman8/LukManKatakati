package com.lukman.katakati.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lukman.katakati.game.engine.GameEngine
import com.lukman.katakati.game.model.Card
import com.lukman.katakati.game.model.GamePhase
import com.lukman.katakati.game.model.GameState
import com.lukman.katakati.game.model.Rank
import com.lukman.katakati.game.model.Suit
import com.lukman.katakati.i18n.LocalStrings
import com.lukman.katakati.ui.components.GameCard
import com.lukman.katakati.ui.theme.TableColors

private val DialogColor = Color(0xFF123F27)

@Composable
fun PauseMenuDialog(
    showRestart: Boolean,
    exitLabel: String,
    onResume: () -> Unit,
    onScores: () -> Unit,
    onRules: () -> Unit,
    onRestart: () -> Unit,
    onExit: () -> Unit,
) {
    val s = LocalStrings.current
    AlertDialog(
        onDismissRequest = onResume,
        title = { Text(s.paused) },
        text = {
            Column {
                MenuRow(Icons.Filled.PlayArrow, s.resume, onResume)
                MenuRow(Icons.Filled.Leaderboard, s.scoreboard, onScores)
                MenuRow(Icons.Filled.MenuBook, s.rules, onRules)
                if (showRestart) MenuRow(Icons.Filled.Refresh, s.restartGame, onRestart)
                MenuRow(Icons.Filled.Home, exitLabel, onExit)
            }
        },
        confirmButton = { TextButton(onClick = onResume) { Text(s.close, color = TableColors.GoldLight) } },
        containerColor = DialogColor,
        titleContentColor = TableColors.GoldLight,
        textContentColor = TableColors.Cream,
    )
}

@Composable
private fun MenuRow(icon: ImageVector, text: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Icon(icon, contentDescription = null, tint = TableColors.GoldLight, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Text(text, color = TableColors.Cream, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
    }
}

@Composable
fun ScoreSheetDialog(game: GameState, onDismiss: () -> Unit) {
    val s = LocalStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.scoreSheet) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                ScoreSheet(game)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(s.close, color = TableColors.GoldLight) } },
        containerColor = DialogColor,
        titleContentColor = TableColors.GoldLight,
        textContentColor = TableColors.Cream,
    )
}

/** Round-by-round score table for the current game. */
@Composable
fun ScoreSheet(game: GameState) {
    val s = LocalStrings.current
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            Text(s.roundShort, Modifier.width(44.dp), color = TableColors.GoldLight, fontWeight = FontWeight.Bold)
            game.players.forEach { p ->
                Text(
                    p.name,
                    Modifier.weight(1f),
                    color = TableColors.GoldLight,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        HorizontalDivider(color = TableColors.PanelBorder)
        if (game.rounds.isEmpty()) {
            Text(s.noRoundsYet, Modifier.padding(vertical = 10.dp), color = TableColors.Cream.copy(alpha = 0.7f))
        }
        game.rounds.forEach { round ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Text(s.num(round.roundNumber), Modifier.width(44.dp), color = TableColors.Cream)
                round.points.forEach { pts ->
                    Text(
                        "+${s.num(pts)}",
                        Modifier.weight(1f),
                        color = if (pts > 0) TableColors.Cream else TableColors.Cream.copy(alpha = 0.5f),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        if (game.phase == GamePhase.PLAYING) {
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Text(s.nowShort, Modifier.width(44.dp), color = TableColors.Cream.copy(alpha = 0.7f))
                game.players.forEach { p ->
                    Text(
                        "(${s.num(p.capturedPoints)})",
                        Modifier.weight(1f),
                        color = TableColors.Cream.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        HorizontalDivider(color = TableColors.Gold.copy(alpha = 0.6f))
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            Text(s.total, Modifier.width(44.dp), color = TableColors.GoldLight, fontWeight = FontWeight.Bold)
            game.players.forEach { p ->
                Text(
                    s.num(p.totalScore),
                    Modifier.weight(1f),
                    color = if (p.totalScore >= GameEngine.WINNING_SCORE) TableColors.GoldLight else TableColors.Cream,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Composable
fun RulesDialog(onDismiss: () -> Unit) {
    val s = LocalStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.rules) },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                RulesContent()
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(s.close, color = TableColors.GoldLight) } },
        containerColor = DialogColor,
        titleContentColor = TableColors.GoldLight,
        textContentColor = TableColors.Cream,
    )
}

/** The rules and the scoring table, shared by the in-game dialog and the About screen. */
@Composable
fun RulesContent() {
    val s = LocalStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        s.rulesList.forEachIndexed { i, rule ->
            Row {
                Text("${s.num(i + 1)}.", Modifier.width(26.dp), color = TableColors.GoldLight, fontWeight = FontWeight.Bold)
                Text(rule, color = TableColors.Cream, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(s.scoringTitle, color = TableColors.GoldLight, style = MaterialTheme.typography.titleSmall)
        val rows = listOf(
            listOf(Card(Rank.TWO, Suit.HEARTS), Card(Rank.SEVEN, Suit.DIAMONDS), Card(Rank.TEN, Suit.HEARTS)) to -1,
            listOf(Card(Rank.ACE, Suit.SPADES)) to 10,
            listOf(Card(Rank.ACE, Suit.HEARTS), Card(Rank.ACE, Suit.DIAMONDS)) to 1,
            listOf(Card(Rank.ACE, Suit.CLUBS)) to 0,
            listOf(Card(Rank.JACK, Suit.HEARTS), Card(Rank.JACK, Suit.DIAMONDS)) to 10,
            listOf(Card(Rank.QUEEN, Suit.HEARTS), Card(Rank.QUEEN, Suit.DIAMONDS)) to 10,
            listOf(Card(Rank.KING, Suit.HEARTS), Card(Rank.KING, Suit.DIAMONDS)) to 10,
            listOf(Card(Rank.JACK, Suit.SPADES), Card(Rank.QUEEN, Suit.CLUBS), Card(Rank.KING, Suit.SPADES)) to 0,
        )
        rows.forEach { (cards, points) ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.width(120.dp)) {
                    cards.forEach { GameCard(it, 30.dp, elevation = 1.dp) }
                }
                Text(
                    when {
                        points < 0 -> s.redNumberPoints
                        cards.size > 1 && points > 0 -> s.pointsEach(points)
                        else -> s.points(points)
                    },
                    color = if (points != 0) TableColors.GoldLight else TableColors.Cream.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
        Text(s.blackFacesNote, color = TableColors.Cream.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
        Text(s.numberCardsNote, color = TableColors.Cream.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
        Text(s.leftoverNote, color = TableColors.Cream.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(6.dp))
        Text(s.quotaTitle, color = TableColors.GoldLight, style = MaterialTheme.typography.titleSmall)
        Text(s.quotaNote, color = TableColors.Cream, style = MaterialTheme.typography.bodySmall)
    }
}
