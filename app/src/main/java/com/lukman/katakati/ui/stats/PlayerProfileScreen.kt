package com.lukman.katakati.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.lukman.katakati.data.GameRepository
import com.lukman.katakati.data.db.PlayerProfileEntity
import com.lukman.katakati.game.stats.GameRecord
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

data class ProfileUiState(
    val loading: Boolean = true,
    val stats: PlayerStats? = null,
    val profile: PlayerProfileEntity? = null,
    val recent: List<GameRecord> = emptyList(),
)

class ProfileViewModel(repository: GameRepository, private val name: String) : ViewModel() {
    val ui: StateFlow<ProfileUiState> = combine(repository.records, repository.profile(name)) { records, profile ->
        val mine = records.filter { record -> record.players.any { it.name == name } }
        ProfileUiState(
            loading = false,
            stats = StatsCalculator.playerStats(mine).firstOrNull { it.name == name },
            profile = profile,
            recent = mine.sortedByDescending { it.finishedAt }.take(15),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())
}

@Composable
fun PlayerProfileScreen(name: String, onBack: () -> Unit) {
    val s = LocalStrings.current
    val vm = appViewModel { ProfileViewModel(it.gameRepository, name) }
    val ui by vm.ui.collectAsStateWithLifecycle()

    ScreenFrame(title = s.playerProfile, onBack = onBack) {
        if (ui.loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = TableColors.Gold)
            }
        } else {
            ProfileContent(name, ui)
        }
    }
}

@Composable
private fun ProfileContent(name: String, ui: ProfileUiState) {
    val s = LocalStrings.current
    val stats = ui.stats
    val profile = ui.profile
    Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PlayerAvatar(name, profile?.avatarColor ?: 0, stats?.isComputer ?: profile?.isComputer ?: false, 84.dp)
            Spacer(Modifier.height(10.dp))
            Text(name, color = TableColors.GoldLight, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            if (profile != null) {
                Text(s.playingSince(s.formatDate(profile.createdAt)), color = TableColors.Cream.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(16.dp))

            if (stats == null) {
                EmptyState(s.noGamesForPlayer)
            } else {
                PlayerStatsBlock(name, stats, ui.recent)
            }
            Spacer(Modifier.height(16.dp))
        }
}

@Composable
private fun PlayerStatsBlock(name: String, stats: PlayerStats, recent: List<GameRecord>) {
    val s = LocalStrings.current
    Column {
            Panel(Modifier.fillMaxWidth()) {
                Text(s.statistics, color = TableColors.GoldLight, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                StatGridRow(
                    s.num(stats.gamesPlayed) to s.gamesPlayed,
                    s.num(stats.wins) to s.wins,
                    s.num(stats.losses) to s.losses,
                )
                Spacer(Modifier.height(12.dp))
                StatGridRow(
                    s.percent(stats.winRate) to s.winRate,
                    s.num(stats.totalPoints) to s.totalPoints,
                    s.num(stats.averagePointsPerRound) to s.avgPerRound,
                )
                Spacer(Modifier.height(12.dp))
                StatGridRow(
                    s.num(stats.bestRoundScore) to s.bestRound,
                    s.num(stats.bestFinalScore) to s.bestFinal,
                    s.num(stats.bestStreak) to s.bestStreak,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    s.currentStreak(stats.currentStreak),
                    color = TableColors.Cream.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(14.dp))
            Text(s.recentGames, color = TableColors.GoldLight, style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
        recent.forEach { record ->
            val index = record.players.indexOfFirst { it.name == name }
            val me = record.players.getOrNull(index)
            if (me != null) {
                RecentGameRow(record, name, me.finalScore, won = record.winnerIndex == index)
            }
        }
    }
}

@Composable
private fun RecentGameRow(record: GameRecord, name: String, finalScore: Int, won: Boolean) {
    val s = LocalStrings.current
    Panel(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        padding = 10.dp,
        borderColor = if (won) TableColors.Gold else TableColors.PanelBorder,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(s.formatDateTime(record.finishedAt), color = TableColors.Cream.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                Text(
                    s.versus(record.players.filter { it.name != name }.joinToString(", ") { it.name }),
                    color = TableColors.Cream,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                StatPill(if (won) s.win else s.loss, color = if (won) TableColors.GoldDark else TableColors.Panel)
                Text(s.pointsShort(finalScore), color = TableColors.Cream, style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

@Composable
private fun StatGridRow(vararg items: Pair<String, String>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        items.forEach { (value, label) -> BigStat(value, label, Modifier.weight(1f)) }
    }
}
