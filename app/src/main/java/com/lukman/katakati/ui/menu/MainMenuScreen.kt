package com.lukman.katakati.ui.menu

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.lukman.katakati.data.GameRepository
import com.lukman.katakati.data.SavedGameInfo
import com.lukman.katakati.game.engine.GameEngine
import com.lukman.katakati.i18n.LocalStrings
import com.lukman.katakati.ui.appContainer
import com.lukman.katakati.ui.appViewModel
import com.lukman.katakati.ui.components.FeltBackground
import com.lukman.katakati.ui.components.TableButton
import com.lukman.katakati.ui.splash.CardFan
import com.lukman.katakati.ui.theme.TableColors
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class MenuViewModel(repository: GameRepository) : ViewModel() {
    val savedGame: StateFlow<SavedGameInfo?> =
        repository.savedGameInfo.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
fun MainMenuScreen(
    onResume: () -> Unit,
    onNewGame: () -> Unit,
    onQuickStart: (Int) -> Unit,
    onOnline: () -> Unit,
    onHistory: () -> Unit,
    onScoreboard: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
) {
    val s = LocalStrings.current
    val vm = appViewModel { MenuViewModel(it.gameRepository) }
    val saved by vm.savedGame.collectAsStateWithLifecycle()
    val online = appContainer().online
    val invites by online.invites.collectAsStateWithLifecycle()
    val requests by online.incomingRequests.collectAsStateWithLifecycle()
    val friends by online.friends.collectAsStateWithLifecycle()

    FeltBackground {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CardFan(spread = 1f, cardWidth = 54.dp)
            Text("ফুটাফুটি তাশ", color = TableColors.GoldLight, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
            Text("by LukMan", color = TableColors.Cream.copy(alpha = 0.6f), fontSize = 13.sp, letterSpacing = 2.sp)
            Text(s.menuSubtitle, color = TableColors.Cream.copy(alpha = 0.75f), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(18.dp))

            val savedGame = saved
            if (savedGame != null) {
                TableButton(
                    text = s.continueGame,
                    onClick = onResume,
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Filled.PlayArrow,
                    primary = true,
                    subtitle = s.savedGameLine(savedGame.roundNumber, savedGame.playerNames),
                )
                Spacer(Modifier.height(10.dp))
            }

            TableButton(
                text = s.newGame,
                onClick = onNewGame,
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Filled.Style,
                primary = savedGame == null,
            )
            Spacer(Modifier.height(10.dp))
            TableButton(
                text = s.onlineFriendsMenu,
                onClick = onOnline,
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Filled.Public,
                subtitle = s.onlineMenuStatus(invites.size, requests.size, friends.count { it.presence.online }),
            )
            Spacer(Modifier.height(10.dp))
            TableButton(
                s.twoPlayerGame, { onQuickStart(2) }, Modifier.fillMaxWidth(),
                icon = Icons.Filled.Person, subtitle = s.cardsEachLine(GameEngine.cardsPerPlayer(2)),
            )
            Spacer(Modifier.height(10.dp))
            TableButton(
                s.threePlayerGame, { onQuickStart(3) }, Modifier.fillMaxWidth(),
                icon = Icons.Filled.People, subtitle = s.cardsEachLine(GameEngine.cardsPerPlayer(3)),
            )
            Spacer(Modifier.height(10.dp))
            TableButton(
                s.fourPlayerGame, { onQuickStart(4) }, Modifier.fillMaxWidth(),
                icon = Icons.Filled.Group, subtitle = s.cardsEachLine(GameEngine.cardsPerPlayer(4)),
            )
            Spacer(Modifier.height(16.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TableButton(s.gameHistory, onHistory, Modifier.weight(1f), icon = Icons.Filled.History)
                TableButton(s.scoreboard, onScoreboard, Modifier.weight(1f), icon = Icons.Filled.EmojiEvents)
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TableButton(s.settings, onSettings, Modifier.weight(1f), icon = Icons.Filled.Settings)
                TableButton(s.about, onAbout, Modifier.weight(1f), icon = Icons.Filled.Info)
            }
            Spacer(Modifier.height(18.dp))
            Text(s.copyright, color = TableColors.Cream.copy(alpha = 0.5f), style = MaterialTheme.typography.bodySmall)
        }
    }
}
