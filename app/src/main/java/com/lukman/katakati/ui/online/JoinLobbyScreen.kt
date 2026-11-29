package com.lukman.katakati.ui.online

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.lukman.katakati.AppContainer
import com.lukman.katakati.i18n.LocalStrings
import com.lukman.katakati.net.ClientSession
import com.lukman.katakati.net.DiscoveredGame
import com.lukman.katakati.net.LanClient
import com.lukman.katakati.net.LanDiscovery
import com.lukman.katakati.net.NetConfig
import com.lukman.katakati.net.NetMessage
import com.lukman.katakati.net.RejectReason
import com.lukman.katakati.ui.appViewModel
import com.lukman.katakati.ui.components.Panel
import com.lukman.katakati.ui.components.PlayerAvatar
import com.lukman.katakati.ui.components.ScreenFrame
import com.lukman.katakati.ui.components.TableButton
import com.lukman.katakati.ui.setup.NameError
import com.lukman.katakati.ui.setup.NameField
import com.lukman.katakati.ui.setup.SetupViewModel
import com.lukman.katakati.ui.theme.TableColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class JoinError { CONNECT_FAILED, GAME_FULL, GAME_STARTED, WRONG_VERSION, HOST_LEFT }

data class JoinLobbyUi(
    val name: String,
    val nameError: NameError? = null,
    val manualAddress: String = "",
    val connecting: Boolean = false,
    val connectedHost: String? = null,
    val players: List<String> = emptyList(),
    val error: JoinError? = null,
    val games: List<DiscoveredGame> = emptyList(),
    val started: Boolean = false,
)

class JoinLobbyViewModel(private val container: AppContainer, defaultName: String) : ViewModel() {
    private val _ui = MutableStateFlow(JoinLobbyUi(name = defaultName))
    val ui: StateFlow<JoinLobbyUi> = _ui.asStateFlow()

    private val discovery = LanDiscovery(container.appContext)
    private var session: ClientSession? = null
    private var listenJob: Job? = null
    private var started = false

    init {
        discovery.start(viewModelScope)
        viewModelScope.launch {
            discovery.games.collect { games -> _ui.update { it.copy(games = games) } }
        }
    }

    fun setName(name: String) = _ui.update { it.copy(name = name.take(SetupViewModel.MAX_NAME_LENGTH + 4), nameError = null) }

    fun setAddress(address: String) = _ui.update { it.copy(manualAddress = address.take(40), error = null) }

    fun joinManual() {
        val address = _ui.value.manualAddress.trim()
        if (address.isEmpty()) return
        val host = address.substringBefore(":")
        val port = address.substringAfter(":", "").toIntOrNull() ?: NetConfig.GAME_PORT
        join(host, port)
    }

    fun join(address: String, port: Int = NetConfig.GAME_PORT) {
        val name = _ui.value.name.trim()
        val nameError = when {
            name.isEmpty() -> NameError.EMPTY
            name.length > SetupViewModel.MAX_NAME_LENGTH -> NameError.TOO_LONG
            else -> null
        }
        if (nameError != null) {
            _ui.update { it.copy(nameError = nameError) }
            return
        }
        val state = _ui.value
        if (state.connecting || state.connectedHost != null) return

        val newSession = ClientSession(name, { scope -> LanClient(scope, address, port) })
        container.startOnlineSession(newSession)
        session = newSession
        _ui.update { it.copy(connecting = true, error = null) }
        listenJob = viewModelScope.launch {
            if (!newSession.connect()) {
                fail(JoinError.CONNECT_FAILED)
                return@launch
            }
            for (message in newSession.incoming) {
                when (message) {
                    is NetMessage.Welcome -> {
                        newSession.hostName = message.hostName
                        _ui.update { it.copy(connecting = false, connectedHost = message.hostName) }
                    }
                    is NetMessage.Lobby -> _ui.update { it.copy(players = message.players) }
                    is NetMessage.Rejected -> {
                        fail(
                            when (message.reason) {
                                RejectReason.GAME_FULL -> JoinError.GAME_FULL
                                RejectReason.GAME_STARTED -> JoinError.GAME_STARTED
                                RejectReason.WRONG_VERSION -> JoinError.WRONG_VERSION
                            },
                        )
                        return@launch
                    }
                    is NetMessage.StateSync -> {
                        // The host dealt the cards: hand everything over to the game screen.
                        newSession.pendingStart = message
                        started = true
                        discovery.stop()
                        _ui.update { it.copy(started = true) }
                        return@launch
                    }
                    is NetMessage.GameEnded -> {
                        fail(JoinError.HOST_LEFT)
                        return@launch
                    }
                    else -> Unit
                }
            }
            fail(if (_ui.value.connectedHost != null) JoinError.HOST_LEFT else JoinError.CONNECT_FAILED)
        }
    }

    private fun fail(error: JoinError) {
        closeSession()
        _ui.update { it.copy(connecting = false, connectedHost = null, players = emptyList(), error = error) }
    }

    fun leave() {
        listenJob?.cancel()
        closeSession()
        _ui.update { it.copy(connecting = false, connectedHost = null, players = emptyList()) }
    }

    private fun closeSession() {
        if (container.onlineSession === session) container.endOnlineSession() else session?.close()
        session = null
    }

    override fun onCleared() {
        discovery.stop()
        if (!started) closeSession()
        super.onCleared()
    }
}

@Composable
fun JoinLobbyScreen(onBack: () -> Unit, onStarted: () -> Unit) {
    val s = LocalStrings.current
    val defaultName = s.defaultPlayerName(2)
    val vm = appViewModel { JoinLobbyViewModel(it, defaultName) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val started by rememberUpdatedState(onStarted)

    LaunchedEffect(ui.started) {
        if (ui.started) started()
    }

    ScreenFrame(title = s.joinGame, onBack = onBack) {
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

            val error = ui.error
            if (error != null) {
                Text(
                    when (error) {
                        JoinError.CONNECT_FAILED -> s.joinFailed
                        JoinError.GAME_FULL -> s.joinGameFull
                        JoinError.GAME_STARTED -> s.joinGameStarted
                        JoinError.WRONG_VERSION -> s.joinWrongVersion
                        JoinError.HOST_LEFT -> s.connectionEndedMessage
                    },
                    color = TableColors.Danger,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(10.dp))
            }

            val host = ui.connectedHost
            if (host != null) {
                ConnectedPanel(host, ui.players)
            } else if (ui.connecting) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = TableColors.Gold, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(s.connecting, color = TableColors.Cream, style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                Panel(Modifier.fillMaxWidth()) {
                    Text(s.gamesNearby, color = TableColors.GoldLight, style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    if (ui.games.isEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(color = TableColors.Gold, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(s.searchingGames, color = TableColors.Cream.copy(alpha = 0.75f), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    ui.games.forEach { game ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            PlayerAvatar(game.hostName, game.hostName.length, false, 34.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(s.gameOf(game.hostName), color = TableColors.Cream, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${game.address} · ${s.playersJoined(game.players, game.maxPlayers)}",
                                    color = TableColors.Cream.copy(alpha = 0.7f),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            TableButton(s.join, { vm.join(game.address, game.port) }, enabled = game.players < game.maxPlayers)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Panel(Modifier.fillMaxWidth()) {
                    Text(s.joinByAddress, color = TableColors.GoldLight, style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(4.dp))
                    Text(s.joinByAddressHint, color = TableColors.Cream.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = ui.manualAddress,
                        onValueChange = vm::setAddress,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text(s.hostAddress) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TableColors.Cream,
                            unfocusedTextColor = TableColors.Cream,
                            focusedBorderColor = TableColors.Gold,
                            unfocusedBorderColor = TableColors.PanelBorder,
                            focusedLabelColor = TableColors.GoldLight,
                            unfocusedLabelColor = TableColors.Cream.copy(alpha = 0.7f),
                            cursorColor = TableColors.GoldLight,
                        ),
                    )
                    Spacer(Modifier.height(10.dp))
                    TableButton(
                        s.join,
                        vm::joinManual,
                        Modifier.fillMaxWidth(),
                        icon = Icons.Filled.GroupAdd,
                        primary = true,
                        enabled = ui.manualAddress.isNotBlank(),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        if (ui.connectedHost != null || ui.connecting) {
            TableButton(s.leaveGame, vm::leave, Modifier.fillMaxWidth().padding(16.dp), icon = Icons.Filled.Close)
        }
    }
}

@Composable
private fun ConnectedPanel(host: String, players: List<String>) {
    val s = LocalStrings.current
    Panel(Modifier.fillMaxWidth(), borderColor = TableColors.Gold) {
        Text(s.connectedTo(host), color = TableColors.GoldLight, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        players.forEachIndexed { i, name ->
            Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                PlayerAvatar(name, i, false, 30.dp)
                Spacer(Modifier.width(10.dp))
                Text(name, color = TableColors.Cream, style = MaterialTheme.typography.titleSmall)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(color = TableColors.Gold, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(s.waitingForHostStart, color = TableColors.Cream.copy(alpha = 0.75f), style = MaterialTheme.typography.bodySmall)
        }
    }
}
