package com.lukman.katakati.net

import com.lukman.katakati.game.engine.GameEngine
import com.lukman.katakati.game.engine.MoveResult
import com.lukman.katakati.game.engine.Redaction
import com.lukman.katakati.game.model.GameState
import com.lukman.katakati.game.model.PlayerSetup
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

/** A hotspot / Wi-Fi game this phone is hosting or has joined. Lives in the AppContainer. */
sealed interface OnlineSession {
    fun close()
}

data class LobbyPlayer(val clientId: Int, val name: String)

/**
 * The host phone. It owns the real game: it deals, checks every move with the GameEngine and
 * sends each phone only what that player may see.
 */
class HostSession(hostName: String) : OnlineSession {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val server = LanServer(scope)

    private val _lobby = MutableStateFlow(listOf(LobbyPlayer(HOST_ID, hostName.trim())))
    val lobby: StateFlow<List<LobbyPlayer>> = _lobby.asStateFlow()

    val hostName: String get() = _lobby.value.first().name

    private val seatToClient = linkedMapOf<Int, Int>()
    var initialState: GameState? = null
        private set
    var started = false
        private set
    private var closed = false

    suspend fun open(): Boolean {
        val ok = server.start()
        updateAdvertisement()
        return ok
    }

    fun renameHost(name: String) {
        if (started || name.isBlank()) return
        _lobby.value = listOf(LobbyPlayer(HOST_ID, name.trim())) + _lobby.value.drop(1)
        broadcastLobby()
        updateAdvertisement()
    }

    /** Adds a joining phone. Returns false (and tells the phone why) if it cannot join. */
    fun admit(clientId: Int, hello: NetMessage.Hello): Boolean {
        val reason = when {
            hello.version != NetConfig.PROTOCOL_VERSION -> RejectReason.WRONG_VERSION
            started -> RejectReason.GAME_STARTED
            _lobby.value.size >= NetConfig.MAX_PLAYERS -> RejectReason.GAME_FULL
            else -> null
        }
        if (reason != null) {
            server.disconnect(clientId, NetMessage.Rejected(reason))
            return false
        }
        val name = uniqueName(hello.name.trim().ifEmpty { "Player" }.take(16))
        _lobby.value = _lobby.value + LobbyPlayer(clientId, name)
        server.send(clientId, NetMessage.Welcome(hostName))
        broadcastLobby()
        updateAdvertisement()
        return true
    }

    fun removeFromLobby(clientId: Int) {
        if (started) return
        _lobby.value = _lobby.value.filter { it.clientId != clientId }
        broadcastLobby()
        updateAdvertisement()
    }

    private fun uniqueName(base: String): String {
        val taken = _lobby.value.map { it.name.lowercase() }.toSet()
        if (base.lowercase() !in taken) return base
        var n = 2
        while ("$base $n".lowercase() in taken) n++
        return "$base $n"
    }

    private fun broadcastLobby() {
        val names = _lobby.value.map { it.name }
        _lobby.value.filter { it.clientId != HOST_ID }.forEach { server.send(it.clientId, NetMessage.Lobby(names)) }
    }

    private fun updateAdvertisement() {
        server.advertisement = if (started || closed) null else LanServer.advertisementText(hostName, _lobby.value.size)
    }

    /** Seats: host first, then phones in the order they joined. */
    fun startGame(random: Random = Random.Default): GameState {
        started = true
        updateAdvertisement()
        val players = _lobby.value
        seatToClient.clear()
        players.forEachIndexed { seat, p -> if (p.clientId != HOST_ID) seatToClient[seat] = p.clientId }
        val setups = players.map { PlayerSetup(it.name, isComputer = false, isRemote = it.clientId != HOST_ID) }
        val state = GameEngine.newGame(setups, random)
        initialState = state
        return state
    }

    fun seatOf(clientId: Int): Int? = seatToClient.entries.firstOrNull { it.value == clientId }?.key

    /** Forget a phone that left; its seat is now played by the computer. */
    fun releaseSeat(seat: Int) {
        seatToClient.remove(seat)
    }

    fun sendState(state: GameState, deal: Boolean) {
        for ((seat, clientId) in seatToClient) {
            server.send(clientId, NetMessage.StateSync(Redaction.forSeat(state, seat), seat, deal))
        }
    }

    fun sendMove(result: MoveResult) {
        for ((seat, clientId) in seatToClient) {
            server.send(
                clientId,
                NetMessage.MoveMade(
                    seat = result.playerIndex,
                    played = result.played,
                    captured = result.captured,
                    drawn = Redaction.drawnFor(result.drawn, result.playerIndex, seat),
                    tableBefore = result.before.table,
                    state = Redaction.forSeat(result.after, seat),
                    drawnCaptured = result.drawnCaptured,
                ),
            )
        }
    }

    fun sendToAll(message: NetMessage) {
        for (clientId in seatToClient.values) server.send(clientId, message)
    }

    fun sendTo(clientId: Int, message: NetMessage) = server.send(clientId, message)

    override fun close() {
        if (closed) return
        closed = true
        server.stop(NetMessage.GameEnded)
        scope.launch {
            delay(1_000) // let the "game ended" message reach the other phones
            scope.cancel()
        }
    }

    companion object {
        const val HOST_ID = 0
    }
}

/** A phone that joined someone else's game. */
class ClientSession(val myName: String) : OnlineSession {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client = LanClient(scope)
    var hostName: String = ""

    /** The first game state, received while still in the lobby. */
    var pendingStart: NetMessage.StateSync? = null
    private var closed = false

    val incoming get() = client.incoming

    suspend fun connect(address: String, port: Int = NetConfig.GAME_PORT): Boolean {
        val ok = client.connect(address, port)
        if (ok) client.send(NetMessage.Hello(myName.trim(), NetConfig.PROTOCOL_VERSION))
        return ok
    }

    fun send(message: NetMessage) = client.send(message)

    override fun close() {
        if (closed) return
        closed = true
        client.close(NetMessage.Bye)
        scope.launch {
            delay(800)
            scope.cancel()
        }
    }
}
