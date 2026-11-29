package com.lukman.katakati.ui.stats

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.lukman.katakati.data.GameRepository
import com.lukman.katakati.game.stats.OverallStats
import com.lukman.katakati.game.stats.PlayerStats
import com.lukman.katakati.game.stats.StatsCalculator
import com.lukman.katakati.i18n.LocalStrings
import com.lukman.katakati.ui.appViewModel
import com.lukman.katakati.ui.components.EmptyState
import com.lukman.katakati.ui.components.Panel
import com.lukman.katakati.ui.components.PlayerAvatar
import com.lukman.katakati.ui.components.ScreenFrame
import com.lukman.katakati.ui.components.StatPill
import com.lukman.katakati.ui.theme.TableColors
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class ScoreboardUiState(
    val loading: Boolean = true,
    val stats: List<PlayerStats> = emptyList(),
    val overall: OverallStats? = null,
    val avatarColors: Map<String, Int> = emptyMap(),
)

class ScoreboardViewModel(repository: GameRepository) : ViewModel() {
    val ui: StateFlow<ScoreboardUiState> = combine(repository.records, repository.profiles) { records, profiles ->
        ScoreboardUiState(
            loading = false,
            stats = StatsCalculator.playerStats(records),
            overall = StatsCalculator.overall(records),
            avatarColors = profiles.associate { it.name to it.avatarColor },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ScoreboardUiState())
}

@Composable
fun ScoreboardScreen(onBack: () -> Unit, onOpenProfile: (String) -> Unit) {
    val s = LocalStrings.current
    val vm = appViewModel { ScoreboardViewModel(it.gameRepository) }
    val ui by vm.ui.collectAsStateWithLifecycle()

    ScreenFrame(title = s.scoreboard, onBack = onBack) {
        if (ui.loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = TableColors.Gold)
            }
        } else if (ui.stats.isEmpty()) {
            EmptyState(s.noStats)
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val overall = ui.overall
                if (overall != null) {
                    item { OverallPanel(overall) }
                }
                item {
                    Text(s.leaderboard, color = TableColors.GoldLight, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp))
                }
                itemsIndexed(ui.stats, key = { _, st -> st.name }) { rank, st ->
                    LeaderRow(rank, st, ui.avatarColors[st.name] ?: rank) { onOpenProfile(st.name) }
                }
            }
        }
    }
}

@Composable
private fun OverallPanel(overall: OverallStats) {
    val s = LocalStrings.current
    Panel(Modifier.fillMaxWidth()) {
        Text(s.overallStats, color = TableColors.GoldLight, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            BigStat(s.num(overall.gamesPlayed), s.gamesPlayed)
            BigStat(s.num(overall.roundsPlayed), s.roundsPlayed)
            BigStat(s.num(overall.bestRoundScore), s.bestRound)
        }
        val bestPlayer = overall.bestRoundPlayer
        if (bestPlayer != null && overall.bestRoundScore > 0) {
            Spacer(Modifier.height(6.dp))
            Text(
                s.bestRoundBy(bestPlayer, overall.bestRoundScore),
                color = TableColors.Cream.copy(alpha = 0.75f),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun BigStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = TableColors.GoldLight, style = MaterialTheme.typography.headlineSmall)
        Text(label, color = TableColors.Cream.copy(alpha = 0.75f), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
    }
}

@Composable
private fun LeaderRow(rank: Int, stats: PlayerStats, colorIndex: Int, onClick: () -> Unit) {
    val s = LocalStrings.current
    Panel(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        padding = 10.dp,
        borderColor = if (rank == 0) TableColors.Gold else TableColors.PanelBorder,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                s.num(rank + 1),
                Modifier.width(28.dp),
                color = if (rank < 3) TableColors.GoldLight else TableColors.Cream,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
            )
            PlayerAvatar(stats.name, colorIndex, stats.isComputer, 36.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(stats.name, color = TableColors.Cream, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    StatPill(s.winsShort(stats.wins))
                    StatPill(s.lossesShort(stats.losses))
                    StatPill(s.gamesShort(stats.gamesPlayed))
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(s.percent(stats.winRate), color = TableColors.GoldLight, style = MaterialTheme.typography.titleLarge)
                Text(s.winRate, color = TableColors.Cream.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
