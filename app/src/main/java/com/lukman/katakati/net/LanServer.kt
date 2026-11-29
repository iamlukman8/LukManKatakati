package com.lukman.katakati.net

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

sealed interface ServerEvent {
    data class Message(val clientId: Int, val message: NetMessage) : ServerEvent
    data class Left(val clientId: Int) : ServerEvent
}

/**
 * The host phone's game server: accepts other phones over the hotspot / Wi-Fi network and
 * announces the game with a UDP broadcast so other phones can find it automatically.
 */
class LanServer(private val scope: CoroutineScope) : HostTransport {
    private val eventChannel = Channel<ServerEvent>(Channel.UNLIMITED)
    override val events: ReceiveChannel<ServerEvent> get() = eventChannel

    private val connections = ConcurrentHashMap<Int, Connection>()
    private val nextId = AtomicInteger(1)
    private var serverSocket: ServerSocket? = null

    /** Text broadcast to nearby phones; null stops advertising. */
    @Volatile
    var advertisement: String? = null

    override fun advertise(hostName: String, players: Int, open: Boolean) {
        advertisement = if (open) advertisementText(hostName, players) else null
    }

    /** Opens the port. Returns false if it could not be opened (e.g. no network). */
    override suspend fun open(): Boolean = withContext(Dispatchers.IO) {
        try {
            val socket = ServerSocket()
            socket.reuseAddress = true
            socket.bind(InetSocketAddress(NetConfig.GAME_PORT))
            serverSocket = socket
            scope.launch { acceptLoop(socket) }
            scope.launch { advertiseLoop() }
            true
        } catch (e: IOException) {
            false
        }
    }

    private fun acceptLoop(server: ServerSocket) {
        while (!server.isClosed) {
            val socket = try {
                server.accept()
            } catch (e: IOException) {
                break
            }
            val id = nextId.getAndIncrement()
            val connection = Connection(
                socket = socket,
                scope = scope,
                onMessage = { eventChannel.send(ServerEvent.Message(id, it)) },
                onClosed = {
                    connections.remove(id)
                    eventChannel.trySend(ServerEvent.Left(id))
                },
            )
            connections[id] = connection
        }
    }

    private suspend fun advertiseLoop() {
        val socket = try {
            DatagramSocket().apply { broadcast = true }
        } catch (e: IOException) {
            return
        }
        try {
            while (scope.isActive && serverSocket?.isClosed == false) {
                val text = advertisement
                if (text != null) {
                    val data = text.toByteArray(Charsets.UTF_8)
                    for (address in NetworkInfo.broadcastAddresses()) {
                        try {
                            socket.send(DatagramPacket(data, data.size, address, NetConfig.DISCOVERY_PORT))
                        } catch (e: IOException) {
                            // That network does not allow broadcast; others may.
                        }
                    }
                }
                delay(NetConfig.ADVERTISE_INTERVAL_MS)
            }
        } finally {
            socket.close()
        }
    }

    override fun send(clientId: Int, message: NetMessage) {
        connections[clientId]?.send(message)
    }

    override fun disconnect(clientId: Int, last: NetMessage?) {
        connections[clientId]?.closeAfter(last)
    }

    override fun stop(last: NetMessage?) {
        advertisement = null
        connections.values.forEach { it.closeAfter(last) }
        val socket = serverSocket
        scope.launch {
            try {
                socket?.close()
            } catch (e: IOException) {
                // Ignore.
            }
        }
    }

    companion object {
        fun advertisementText(hostName: String, players: Int): String =
            listOf(NetConfig.DISCOVERY_PREFIX, NetConfig.PROTOCOL_VERSION, hostName.replace("|", " "), NetConfig.GAME_PORT, players, NetConfig.MAX_PLAYERS)
                .joinToString("|")
    }
}
