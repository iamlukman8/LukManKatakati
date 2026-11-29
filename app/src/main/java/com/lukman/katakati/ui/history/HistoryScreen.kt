package com.lukman.katakati.ui.history

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.lukman.katakati.game.stats.GameRecord
import com.lukman.katakati.i18n.LocalStrings
import com.lukman.katakati.ui.appViewModel
import com.lukman.katakati.ui.components.ConfirmDialog
import com.lukman.katakati.ui.components.EmptyState
import com.lukman.katakati.ui.components.Panel
import com.lukman.katakati.ui.components.PlayerAvatar
import com.lukman.katakati.ui.components.ScreenFrame
import com.lukman.katakati.ui.theme.TableColors
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(private val repository: GameRepository) : ViewModel() {
    val records: StateFlow<List<GameRecord>?> =
        repository.records.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun delete(gameId: Long) {
        viewModelScope.launch { repository.deleteRecord(gameId) }
    }
}

@Composable
fun HistoryScreen(onBack: () -> Unit, onOpenProfile: (String) -> Unit) {
    val s = LocalStrings.current
    val vm = appViewModel { HistoryViewModel(it.gameRepository) }
    val records by vm.records.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<GameRecord?>(null) }

    ScreenFrame(title = s.gameHistory, onBack = onBack) {
        val list = records
        if (list == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = TableColors.Gold)
            }
        } else if (list.isEmpty()) {
            EmptyState(s.noHistory)
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Text(s.historyCount(list.size), color = TableColors.Cream.copy(alpha = 0.75f), style = MaterialTheme.typography.bodyMedium)
                }
                items(list, key = { it.gameId }) { record ->
                    HistoryCard(record, onDelete = { pendingDelete = record }, onOpenProfile = onOpenProfile)
                }
            }
        }
    }

    val toDelete = pendingDelete
    if (toDelete != null) {
        ConfirmDialog(
            title = s.deleteGameTitle,
            message = s.deleteGameMessage,
            confirmText = s.delete,
            onConfirm = {
                vm.delete(toDelete.gameId)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun HistoryCard(record: GameRecord, onDelete: () -> Unit, onOpenProfile: (String) -> Unit) {
    val s = LocalStrings.current
    var expanded by rememberSaveable(record.gameId) { mutableStateOf(false) }
    val winner = record.winner
    Panel(Modifier.fillMaxWidth(), padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(s.formatDateTime(record.finishedAt), color = TableColors.Cream.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = TableColors.Gold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        s.wonBy(winner?.name ?: "?"),
                        color = TableColors.GoldLight,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    s.historyMeta(record.players.size, record.roundsPlayed),
                    color = TableColors.Cream.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            IconButton(onClick = { expanded = !expanded }) {
                Icon(if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = s.details, tint = TableColors.Cream)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = s.delete, tint = TableColors.Cream.copy(alpha = 0.7f))
            }
        }
        Spacer(Modifier.height(6.dp))
        record.players.sortedByDescending { it.finalScore }.forEach { p ->
            val index = record.players.indexOf(p)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onOpenProfile(p.name) }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlayerAvatar(p.name, index, p.isComputer, 26.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    p.name,
                    Modifier.weight(1f),
                    color = TableColors.Cream,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (index == record.winnerIndex) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    s.pointsShort(p.finalScore),
                    color = if (index == record.winnerIndex) TableColors.GoldLight else TableColors.Cream,
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
        AnimatedVisibility(visible = expanded) {
            Column(Modifier.padding(top = 8.dp)) {
                HorizontalDivider(color = TableColors.PanelBorder)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth()) {
                    Text(s.roundShort, Modifier.width(40.dp), color = TableColors.GoldLight, style = MaterialTheme.typography.labelMedium)
                    record.players.forEach { p ->
                        Text(
                            p.name,
                            Modifier.weight(1f),
                            color = TableColors.GoldLight,
                            style = MaterialTheme.typography.labelMedium,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                for (r in 0 until record.roundsPlayed) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        Text(s.num(r + 1), Modifier.width(40.dp), color = TableColors.Cream, style = MaterialTheme.typography.bodySmall)
                        record.players.forEach { p ->
                            Text(
                                "+${s.num(p.roundScores.getOrElse(r) { 0 })}",
                                Modifier.weight(1f),
                                color = TableColors.Cream,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}
