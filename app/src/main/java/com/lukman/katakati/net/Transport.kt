package com.lukman.katakati.net

import kotlinx.coroutines.channels.ReceiveChannel

/**
 * How the host phone talks to the other phones. Implemented over the local network
 * ([LanServer], hotspot / Wi-Fi) and over the internet ([com.lukman.katakati.online.FirebaseHostTransport]).
 */
interface HostTransport {
    /** Incoming events, processed in order by one consumer at a time (lobby, then the game). */
    val events: ReceiveChannel<ServerEvent>

    /** Starts accepting players. Returns false if that is not possible (e.g. no network). */
    suspend fun open(): Boolean

    /** Tells nearby / invited players about the game; [open] = false once it has started. */
    fun advertise(hostName: String, players: Int, open: Boolean)

    fun send(clientId: Int, message: NetMessage)

    fun disconnect(clientId: Int, last: NetMessage? = null)

    fun stop(last: NetMessage? = null)
}

/** How a joining phone talks to the host phone. */
interface ClientTransport {
    /** Messages from the host, in order. Closed when the connection is lost. */
    val incoming: ReceiveChannel<NetMessage>

    suspend fun connect(): Boolean

    fun send(message: NetMessage)

    fun close(last: NetMessage? = NetMessage.Bye)
}
