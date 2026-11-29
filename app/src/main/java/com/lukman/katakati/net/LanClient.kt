package com.lukman.katakati.net

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket

/** A phone that joins a game hosted by another phone on the same hotspot / Wi-Fi network. */
class LanClient(private val scope: CoroutineScope) {
    /** Messages from the host, in order. Closed when the connection is lost. */
    val incoming = Channel<NetMessage>(Channel.UNLIMITED)

    private var connection: Connection? = null

    suspend fun connect(host: String, port: Int = NetConfig.GAME_PORT): Boolean = withContext(Dispatchers.IO) {
        try {
            val socket = Socket()
            socket.connect(InetSocketAddress(host.trim(), port), NetConfig.CONNECT_TIMEOUT_MS)
            connection = Connection(
                socket = socket,
                scope = scope,
                onMessage = { incoming.send(it) },
                onClosed = { incoming.close() },
            )
            true
        } catch (e: IOException) {
            false
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    fun send(message: NetMessage) {
        connection?.send(message)
    }

    fun close(last: NetMessage? = NetMessage.Bye) {
        val c = connection
        if (c == null) incoming.close() else c.closeAfter(last)
    }
}
