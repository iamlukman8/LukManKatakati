package com.lukman.katakati.net

import android.content.Context
import android.net.wifi.WifiManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetSocketAddress
import java.net.SocketTimeoutException

data class DiscoveredGame(
    val hostName: String,
    val address: String,
    val port: Int,
    val players: Int,
    val maxPlayers: Int,
    val lastSeen: Long,
)

/** Listens for games announced by host phones on the same hotspot / Wi-Fi network. */
class LanDiscovery(context: Context) {
    private val appContext = context.applicationContext
    private val _games = MutableStateFlow<List<DiscoveredGame>>(emptyList())
    val games: StateFlow<List<DiscoveredGame>> = _games.asStateFlow()

    private var job: Job? = null
    private var lock: WifiManager.MulticastLock? = null

    fun start(scope: CoroutineScope) {
        if (job != null) return
        acquireLock()
        job = scope.launch(Dispatchers.IO) {
            val socket = try {
                DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    soTimeout = 1_000
                    bind(InetSocketAddress(NetConfig.DISCOVERY_PORT))
                }
            } catch (e: IOException) {
                return@launch
            }
            val buffer = ByteArray(512)
            try {
                while (isActive) {
                    val packet = DatagramPacket(buffer, buffer.size)
                    try {
                        socket.receive(packet)
                        val text = String(packet.data, 0, packet.length, Charsets.UTF_8)
                        val address = packet.address?.hostAddress
                        if (address != null) parse(text, address)?.let { add(it) }
                    } catch (e: SocketTimeoutException) {
                        // No announcement this second.
                    }
                    expireOld()
                }
            } catch (e: IOException) {
                // Network gone.
            } finally {
                socket.close()
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        try {
            lock?.release()
        } catch (e: RuntimeException) {
            // Already released.
        }
        lock = null
    }

    private fun acquireLock() {
        try {
            val wifi = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager ?: return
            lock = wifi.createMulticastLock("katakati-discovery").apply {
                setReferenceCounted(false)
                acquire()
            }
        } catch (e: RuntimeException) {
            // Discovery may still work without the lock on many phones.
        }
    }

    private fun parse(text: String, address: String): DiscoveredGame? {
        val parts = text.split("|")
        if (parts.size < 6 || parts[0] != NetConfig.DISCOVERY_PREFIX) return null
        if (parts[1].toIntOrNull() != NetConfig.PROTOCOL_VERSION) return null
        return DiscoveredGame(
            hostName = parts[2],
            address = address,
            port = parts[3].toIntOrNull() ?: NetConfig.GAME_PORT,
            players = parts[4].toIntOrNull() ?: 1,
            maxPlayers = parts[5].toIntOrNull() ?: NetConfig.MAX_PLAYERS,
            lastSeen = System.currentTimeMillis(),
        )
    }

    private fun add(game: DiscoveredGame) {
        _games.value = (_games.value.filter { it.address != game.address } + game).sortedBy { it.hostName }
    }

    private fun expireOld() {
        val now = System.currentTimeMillis()
        val fresh = _games.value.filter { now - it.lastSeen < 6_000 }
        if (fresh.size != _games.value.size) _games.value = fresh
    }
}
