package com.lukman.katakati.ui.online

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.CircularProgressIndicator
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
import com.lukman.katakati.AppContainer
import com.lukman.katakati.net.HostSession
import com.lukman.katakati.net.NetConfig
import com.lukman.katakati.net.NetMessage
import com.lukman.katakati.net.NetworkInfo
import com.lukman.katakati.net.ServerEvent
import com.lukman.katakati.i18n.LocalStrings
import com.lukman.katakati.ui.appViewModel
import com.lukman.katakati.ui.components.Panel
import com.lukman.katakati.ui.components.PlayerAvatar
import com.lukman.katakati.ui.components.ScreenFrame
import com.lukman.katakati.ui.components.TableButton
import com.lukman.katakati.ui.setup.NameError
import com.lukman.katakati.ui.setup.NameField
import com.lukman.katakati.ui.setup.SetupViewModel
import com.lukman.katakati.ui.theme.TableColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class HostLobbyUi(
    val name: String,
    val nameError: NameError? = null,
    val opening: Boolean = false,
    val hosting: Boolean = false,
    val networkError: Boolean = false,
    val players: List<String> = emptyList(),
    val addresses: List<String> = emptyList(),
)

class HostLobbyViewModel(private val container: AppContainer, defaultName: String) : ViewModel() {
    private val _ui = MutableStateFlow(HostLobbyUi(name = defaultName))
    val ui: StateFlow<HostLobbyUi> = _ui.asStateFlow()

    private var session: HostSession? = null
    private var sessionJob: Job? = null
    private var eventsJob: Job? = null
    private var started = false

    fun setName(name: String) {
        _ui.update { it.copy(name = name.take(SetupViewModel.MAX_NAME_LENGTH + 4), nameError = null) }
        val trimmed = name.trim()
        if (trimmed.isNotEmpty() && trimmed.length <= SetupViewModel.MAX_NAME_LENGTH) session?.renameHost(trimmed)
    }

    fun openGame() {
        val name = _ui.value.name.trim()
        val error = when {
            name.isEmpty() -> NameError.EMPTY
            name.length > SetupViewModel.MAX_NAME_LENGTH -> NameError.TOO_LONG
            else -> null
        }
        if (error != null) {
            _ui.update { it.copy(nameError = error) }
            return
        }
        if (session != null || _ui.value.opening) return
        val newSession = HostSession(name)
        container.startOnlineSession(newSession)
        session = newSession
        _ui.update { it.copy(opening = true, networkError = false) }
        sessionJob = viewModelScope.launch {
            if (!newSession.open()) {
                closeSession()
                _ui.update { it.copy(opening = false, networkError = true) }
                return@launch
            }
            _ui.update { it.copy(opening = false, hosting = true, addresses = readAddresses()) }
            launch { newSession.lobby.collect { list -> _ui.update { it.copy(players = list.map { p -> p.name }) } } }
            launch {
                // Hotspot may be switched on after opening the game: keep the address list fresh.
                while (isActive) {
                    delay(3_000)
                    val addresses = readAddresses()
                    _ui.update { it.copy(addresses = addresses) }
                }
            }
            eventsJob = launch {
                for (event in newSession.server.events) handle(newSession, event)
            }
        }
    }

    private suspend fun readAddresses(): List<String> = withContext(Dispatchers.IO) { NetworkInfo.localAddresses() }

    private fun handle(session: HostSession, event: ServerEvent) {
        when (event) {
            is ServerEvent.Message -> when (val message = event.message) {
                is NetMessage.Hello -> session.admit(event.clientId, message)
                is NetMessage.Bye -> {
                    session.removeFromLobby(event.clientId)
                    session.server.disconnect(event.clientId)
                }
                else -> Unit
            }
            is ServerEvent.Left -> session.removeFromLobby(event.clientId)
        }
    }

    /** Deals the cards and hands the connections over to the game screen. */
    fun startGame(onStarted: () -> Unit) {
        val current = session ?: return
        if (current.lobby.value.size < 2 || started) return
        eventsJob?.cancel()
        sessionJob?.cancel()
        started = true
        current.startGame()
        onStarted()
    }

    fun cancel() {
        closeSession()
        _ui.update { it.copy(hosting = false, opening = false, players = emptyList()) }
    }

    private fun closeSession() {
        sessionJob?.cancel()
        if (container.onlineSession === session) container.endOnlineSession() else session?.close()
        session = null
    }

    override fun onCleared() {
        if (!started) closeSession()
        super.onCleared()
    }
}

@Composable
fun HostLobbyScreen(onBack: () -> Unit, onStarted: () -> Unit) {
    val s = LocalStrings.current
    val defaultName = s.defaultPlayerName(1)
    val vm = appViewModel { HostLobbyViewModel(it, defaultName) }
    val ui by vm.ui.collectAsStateWithLifecycle()

    ScreenFrame(title = s.hostGame, onBack = onBack) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Panel(Modifier.fillMaxWidth(), padding = 12.dp) {
                NameField(ui.name, vm::setName, ui.nameError, s.yourName)
            }
            Spacer(Modifier.height(12.dp))

            if (!ui.hosting) {
                Text(s.hostIntro, color = TableColors.Cream.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium)
                if (ui.networkError) {
                    Spacer(Modifier.height(8.dp))
                    Text(s.hostNetworkError, color = TableColors.Danger, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(16.dp))
                if (ui.opening) {
                    CircularProgressIndicator(color = TableColors.Gold, modifier = Modifier.align(Alignment.CenterHorizontally))
                } else {
                    TableButton(s.openGame, vm::openGame, Modifier.fillMaxWidth(), icon = Icons.Filled.WifiTethering, primary = true)
                }
            } else {
                Panel(Modifier.fillMaxWidth(), borderColor = TableColors.Gold) {
                    Text(s.shareAddressTitle, color = TableColors.GoldLight, style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    if (ui.addresses.isEmpty()) {
                        Text(s.noNetworkYet, color = TableColors.Danger, style = MaterialTheme.typography.bodyMedium)
                    } else {
                        ui.addresses.forEach { address ->
                            Text(address, color = TableColors.Cream, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(s.autoFindHint, color = TableColors.Cream.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(12.dp))
                Panel(Modifier.fillMaxWidth()) {
                    Text(
                        s.playersJoined(ui.players.size, NetConfig.MAX_PLAYERS),
                        color = TableColors.GoldLight,
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Spacer(Modifier.height(8.dp))
                    ui.players.forEachIndexed { i, name ->
                        Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            PlayerAvatar(name, i, false, 30.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                if (i == 0) s.youSuffix(name) else name,
                                color = TableColors.Cream,
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                    }
                    if (ui.players.size < NetConfig.MAX_PLAYERS) {
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(color = TableColors.Gold, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(s.waitingForPlayers, color = TableColors.Cream.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        if (ui.hosting) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TableButton(
                    text = s.startGame,
                    onClick = { vm.startGame(onStarted) },
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Filled.PlayArrow,
                    primary = true,
                    enabled = ui.players.size >= 2,
                    subtitle = if (ui.players.size < 2) s.needTwoPlayers else s.nPlayerGame(ui.players.size),
                )
                TableButton(s.cancelHosting, vm::cancel, Modifier.fillMaxWidth(), icon = Icons.Filled.Close)
            }
        }
    }
}
