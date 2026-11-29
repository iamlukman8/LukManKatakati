package com.lukman.katakati.net

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket

/** A phone that joins a game hosted by another phone on the same hotspot / Wi-Fi network. */
class LanClient(
    private val scope: CoroutineScope,
    private val host: String,
    private val port: Int = NetConfig.GAME_PORT,
) : ClientTransport {
    private val channel = Channel<NetMessage>(Channel.UNLIMITED)
    override val incoming: ReceiveChannel<NetMessage> get() = channel

    private var connection: Connection? = null

    override suspend fun connect(): Boolean = withContext(Dispatchers.IO) {
        try {
            val socket = Socket()
            socket.connect(InetSocketAddress(host.trim(), port), NetConfig.CONNECT_TIMEOUT_MS)
            connection = Connection(
                socket = socket,
                scope = scope,
                onMessage = { channel.send(it) },
                onClosed = { channel.close() },
            )
            true
        } catch (e: IOException) {
            false
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    override fun send(message: NetMessage) {
        connection?.send(message)
    }

    override fun close(last: NetMessage?) {
        val c = connection
        if (c == null) channel.close() else c.closeAfter(last)
    }
}
