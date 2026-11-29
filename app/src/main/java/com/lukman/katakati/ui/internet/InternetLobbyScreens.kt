package com.lukman.katakati.ui.internet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.lukman.katakati.AppContainer
import com.lukman.katakati.i18n.LocalStrings
import com.lukman.katakati.net.ClientSession
import com.lukman.katakati.net.HostSession
import com.lukman.katakati.net.NetConfig
import com.lukman.katakati.net.NetMessage
import com.lukman.katakati.net.RejectReason
import com.lukman.katakati.net.ServerEvent
import com.lukman.katakati.online.Friend
import com.lukman.katakati.online.FirebaseClientTransport
import com.lukman.katakati.online.FirebaseHostTransport
import com.lukman.katakati.online.RoomFailure
import com.lukman.katakati.ui.appViewModel
import com.lukman.katakati.ui.components.Panel
import com.lukman.katakati.ui.components.PlayerAvatar
import com.lukman.katakati.ui.components.ScreenFrame
import com.lukman.katakati.ui.components.TableButton
import com.lukman.katakati.ui.theme.TableColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// =================================================================================================
// Host: create a room and invite friends
// =================================================================================================

data class InternetHostUi(
    val opening: Boolean = true,
    val failed: Boolean = false,
    val players: List<String> = emptyList(),
    val joinedUids: Set<String> = emptySet(),
    val invited: Set<String> = emptySet(),
    val inviteFailed: Boolean = false,
)

class InternetHostViewModel(private val container: AppContainer) : ViewModel() {
    private val online = container.online
    val friends: StateFlow<List<Friend>> = online.friends

    private val _ui = MutableStateFlow(InternetHostUi())
    val ui: StateFlow<InternetHostUi> = _ui.asStateFlow()

    private var session: HostSession? = null
    private var transport: FirebaseHostTransport? = null
    private var roomId: String? = null
    private var sessionJob: Job? = null
    private var started = false

    init {
        open()
    }

    fun open() {
        if (session != null) return
        val me = online.me
        val id = online.newRoomId()
        val factory = if (me != null && id != null) online.hostTransportFactory(id, me.displayName) else null
        if (me == null || id == null || factory == null) {
            _ui.update { it.copy(opening = false, failed = true) }
            return
        }
        roomId = id
        val newSession = HostSession(me.displayName, { scope -> factory(scope).also { transport = it } }, onlineUid = me.uid)
        container.startOnlineSession(newSession)
        session = newSession
        _ui.update { InternetHostUi(opening = true) }
        sessionJob = viewModelScope.launch {
            if (!newSession.open()) {
                closeSession()
                _ui.update { it.copy(opening = false, failed = true) }
                return@launch
            }
            _ui.update { it.copy(opening = false, failed = false) }
            launch {
                newSession.lobby.collect { list ->
                    val joined = list.mapNotNull { transport?.uidOf(it.clientId) }.toSet()
                    _ui.update { it.copy(players = list.map { p -> p.name }, joinedUids = joined) }
                }
            }
            for (event in newSession.events) handle(newSession, event)
        }
    }

    private fun handle(session: HostSession, event: ServerEvent) {
        when (event) {
            is ServerEvent.Message -> when (val message = event.message) {
                is NetMessage.Hello -> session.admit(event.clientId, message)
                is NetMessage.Bye -> {
                    session.removeFromLobby(event.clientId)
                    session.disconnect(event.clientId)
                }
                else -> Unit
            }
            is ServerEvent.Left -> session.removeFromLobby(event.clientId)
        }
    }

    fun invite(friend: Friend) {
        val id = roomId ?: return
        if (friend.uid in _ui.value.invited) return
        _ui.update { it.copy(invited = it.invited + friend.uid, inviteFailed = false) }
        viewModelScope.launch {
            if (online.sendInvite(id, friend.uid) != null) {
                _ui.update { it.copy(invited = it.invited - friend.uid, inviteFailed = true) }
            }
        }
    }

    fun startGame(onStarted: () -> Unit) {
        val current = session ?: return
        if (current.lobby.value.size < 2 || started) return
        sessionJob?.cancel()
        started = true
        withdrawUnusedInvites()
        current.startGame()
        onStarted()
    }

    fun retry() {
        closeSession()
        open()
    }

    fun cancel() = closeSession()

    private fun withdrawUnusedInvites() {
        val id = roomId ?: return
        val state = _ui.value
        online.withdrawInvites(id, state.invited - state.joinedUids)
    }

    private fun closeSession() {
        sessionJob?.cancel()
        withdrawUnusedInvites()
        if (container.onlineSession === session) container.endOnlineSession() else session?.close()
        session = null
        transport = null
    }

    override fun onCleared() {
        if (!started) closeSession()
        super.onCleared()
    }
}

@Composable
fun InternetHostScreen(onBack: () -> Unit, onStarted: () -> Unit, onFindFriends: () -> Unit) {
    val s = LocalStrings.current
    val vm = appViewModel { InternetHostViewModel(it) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val friends by vm.friends.collectAsStateWithLifecycle()

    ScreenFrame(title = s.createOnlineGame, onBack = onBack) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            when {
                ui.opening -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = TableColors.Gold, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(s.creatingRoom, color = TableColors.Cream, style = MaterialTheme.typography.bodyMedium)
                }
                ui.failed -> {
                    ErrorText(s.createRoomFailed)
                    Spacer(Modifier.height(10.dp))
                    TableButton(s.tryAgain, vm::retry, Modifier.fillMaxWidth(), icon = Icons.Filled.Refresh, primary = true)
                }
                else -> {
                    LobbyPlayers(ui.players, hostView = true)
                    Spacer(Modifier.height(12.dp))
                    Panel(Modifier.fillMaxWidth(), padding = 10.dp) {
                        Text(s.inviteFriendsTitle, color = TableColors.GoldLight, style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(s.inviteFriendsHint, color = TableColors.Cream.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                        if (ui.inviteFailed) {
                            Spacer(Modifier.height(4.dp))
                            ErrorText(s.inviteFailed)
                        }
                        Spacer(Modifier.height(6.dp))
                        if (friends.isEmpty()) {
                            Text(s.noFriendsYet, color = TableColors.Cream.copy(alpha = 0.75f), style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(8.dp))
                            TableButton(s.findFriends, onFindFriends, Modifier.fillMaxWidth())
                        }
                        friends.forEach { friend ->
                            val joined = friend.uid in ui.joinedUids
                            val invited = friend.uid in ui.invited
                            PlayerRow(
                                uid = friend.uid,
                                name = friend.displayName,
                                username = friend.username,
                                status = when {
                                    joined -> s.joinedRoom
                                    invited -> s.inviteSent
                                    else -> s.presenceText(friend.presence)
                                },
                                presence = friend.presence,
                                onClick = null,
                                statusColor = if (joined || friend.presence.online) OnlineGreen else TableColors.Cream.copy(alpha = 0.6f),
                            ) {
                                if (!joined) {
                                    TableButton(
                                        if (invited) s.inviteAgain else s.invite,
                                        { vm.invite(friend) },
                                        primary = !invited && friend.presence.online,
                                        enabled = !invited && ui.players.size < NetConfig.MAX_PLAYERS,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        if (!ui.opening && !ui.failed) {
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
                TableButton(s.cancelHosting, {
                    vm.cancel()
                    onBack()
                }, Modifier.fillMaxWidth(), icon = Icons.Filled.Close)
            }
        }
    }
}

@Composable
private fun LobbyPlayers(players: List<String>, hostView: Boolean) {
    val s = LocalStrings.current
    Panel(Modifier.fillMaxWidth(), borderColor = TableColors.Gold) {
        Text(s.playersJoined(players.size, NetConfig.MAX_PLAYERS), color = TableColors.GoldLight, style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(8.dp))
        players.forEachIndexed { i, name ->
            Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                PlayerAvatar(name, i, false, 30.dp)
                Spacer(Modifier.width(10.dp))
                Text(if (hostView && i == 0) s.youSuffix(name) else name, color = TableColors.Cream, style = MaterialTheme.typography.titleSmall)
            }
        }
        if (players.size < NetConfig.MAX_PLAYERS) {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = TableColors.Gold, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (hostView) s.waitingForFriends else s.waitingForHostStart,
                    color = TableColors.Cream.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

// =================================================================================================
// Join: accept an invite
// =================================================================================================

enum class InternetJoinError { ROOM_GONE, NOT_INVITED, NETWORK, GAME_FULL, GAME_STARTED, WRONG_VERSION, HOST_LEFT, SIGNED_OUT }

data class InternetJoinUi(
    val connecting: Boolean = true,
    val hostName: String? = null,
    val players: List<String> = emptyList(),
    val error: InternetJoinError? = null,
    val started: Boolean = false,
)

class InternetJoinViewModel(private val container: AppContainer, private val roomId: String) : ViewModel() {
    private val online = container.online
    private val _ui = MutableStateFlow(InternetJoinUi())
    val ui: StateFlow<InternetJoinUi> = _ui.asStateFlow()

    private var session: ClientSession? = null
    private var listenJob: Job? = null
    private var started = false

    init {
        join()
    }

    fun join() {
        if (session != null) return
        val me = online.me
        val factory = if (me != null) online.clientTransportFactory(roomId, me.displayName) else null
        if (me == null || factory == null) {
            _ui.update { InternetJoinUi(connecting = false, error = InternetJoinError.SIGNED_OUT) }
            return
        }
        var transport: FirebaseClientTransport? = null
        val newSession = ClientSession(me.displayName, { scope -> factory(scope).also { transport = it } }, onlineUid = me.uid)
        container.startOnlineSession(newSession)
        session = newSession
        _ui.update { InternetJoinUi(connecting = true) }
        listenJob = viewModelScope.launch {
            if (!newSession.connect()) {
                val failure = transport?.failure
                // An invite to a game that is gone is of no use any more.
                if (failure == RoomFailure.ROOM_GONE || failure == RoomFailure.NOT_INVITED) online.dismissInvite(roomId)
                fail(
                    when (failure) {
                        RoomFailure.ROOM_GONE -> InternetJoinError.ROOM_GONE
                        RoomFailure.NOT_INVITED -> InternetJoinError.NOT_INVITED
                        RoomFailure.NETWORK, null -> InternetJoinError.NETWORK
                    },
                )
                return@launch
            }
            val welcomeTimeout = launch {
                delay(WELCOME_TIMEOUT_MS)
                if (_ui.value.hostName == null) {
                    fail(InternetJoinError.ROOM_GONE)
                    listenJob?.cancel()
                }
            }
            for (message in newSession.incoming) {
                when (message) {
                    is NetMessage.Welcome -> {
                        welcomeTimeout.cancel()
                        newSession.hostName = message.hostName
                        _ui.update { it.copy(connecting = false, hostName = message.hostName) }
                    }
                    is NetMessage.Lobby -> _ui.update { it.copy(players = message.players) }
                    is NetMessage.Rejected -> {
                        fail(
                            when (message.reason) {
                                RejectReason.GAME_FULL -> InternetJoinError.GAME_FULL
                                RejectReason.GAME_STARTED -> InternetJoinError.GAME_STARTED
                                RejectReason.WRONG_VERSION -> InternetJoinError.WRONG_VERSION
                            },
                        )
                        return@launch
                    }
                    is NetMessage.StateSync -> {
                        welcomeTimeout.cancel()
                        newSession.pendingStart = message
                        started = true
                        _ui.update { it.copy(started = true) }
                        return@launch
                    }
                    is NetMessage.GameEnded -> {
                        fail(InternetJoinError.HOST_LEFT)
                        return@launch
                    }
                    else -> Unit
                }
            }
            fail(if (_ui.value.hostName != null) InternetJoinError.HOST_LEFT else InternetJoinError.NETWORK)
        }
    }

    private fun fail(error: InternetJoinError) {
        if (_ui.value.error != null) return
        closeSession()
        _ui.update { it.copy(connecting = false, hostName = null, players = emptyList(), error = error) }
    }

    fun retry() {
        listenJob?.cancel()
        closeSession()
        join()
    }

    fun leave() {
        listenJob?.cancel()
        closeSession()
    }

    private fun closeSession() {
        if (container.onlineSession === session) container.endOnlineSession() else session?.close()
        session = null
    }

    override fun onCleared() {
        if (!started) {
            listenJob?.cancel()
            closeSession()
        }
        super.onCleared()
    }

    companion object {
        const val WELCOME_TIMEOUT_MS = 20_000L
    }
}

@Composable
fun InternetJoinScreen(roomId: String, onBack: () -> Unit, onStarted: () -> Unit) {
    val s = LocalStrings.current
    val vm = appViewModel { InternetJoinViewModel(it, roomId) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val started by rememberUpdatedState(onStarted)

    LaunchedEffect(ui.started) {
        if (ui.started) started()
    }

    ScreenFrame(title = s.joinOnlineGame, onBack = onBack) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            val error = ui.error
            val host = ui.hostName
            when {
                error != null -> {
                    ErrorText(
                        when (error) {
                            InternetJoinError.ROOM_GONE -> s.roomGone
                            InternetJoinError.NOT_INVITED -> s.notInvited
                            InternetJoinError.NETWORK -> s.noInternet
                            InternetJoinError.GAME_FULL -> s.joinGameFull
                            InternetJoinError.GAME_STARTED -> s.joinGameStarted
                            InternetJoinError.WRONG_VERSION -> s.joinWrongVersion
                            InternetJoinError.HOST_LEFT -> s.connectionEndedMessage
                            InternetJoinError.SIGNED_OUT -> s.signInFirst
                        },
                    )
                    Spacer(Modifier.height(12.dp))
                    if (error == InternetJoinError.NETWORK) {
                        TableButton(s.tryAgain, vm::retry, Modifier.fillMaxWidth(), icon = Icons.Filled.Refresh, primary = true)
                        Spacer(Modifier.height(10.dp))
                    }
                    TableButton(s.back, onBack, Modifier.fillMaxWidth())
                }
                host != null -> {
                    Text(s.connectedTo(host), color = TableColors.GoldLight, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    LobbyPlayers(ui.players, hostView = false)
                }
                else -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = TableColors.Gold, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(s.connecting, color = TableColors.Cream, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        if (ui.error == null) {
            TableButton(s.leaveGame, {
                vm.leave()
                onBack()
            }, Modifier.fillMaxWidth().padding(16.dp), icon = Icons.Filled.Close)
        }
    }
}
