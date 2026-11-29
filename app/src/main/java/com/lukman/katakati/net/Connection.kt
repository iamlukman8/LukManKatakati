package com.lukman.katakati.net

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean

/**
 * One TCP connection carrying [NetMessage]s, one JSON object per line.
 * Reading and writing run on background coroutines; [send] never blocks, so it is safe to call
 * from the main thread. A ping every few seconds keeps the link alive and detects lost phones.
 */
class Connection(
    private val socket: Socket,
    scope: CoroutineScope,
    private val onMessage: suspend (NetMessage) -> Unit,
    private val onClosed: () -> Unit,
) {
    private val outbox = Channel<String>(Channel.UNLIMITED)
    private val closed = AtomicBoolean(false)

    val remoteAddress: String = socket.inetAddress?.hostAddress ?: "?"

    init {
        socket.tcpNoDelay = true
        socket.keepAlive = true
        socket.soTimeout = NetConfig.READ_TIMEOUT_MS

        scope.launch {
            try {
                val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))
                for (line in outbox) {
                    writer.write(line)
                    writer.write("\n")
                    writer.flush()
                }
            } catch (e: IOException) {
                // Connection lost.
            } finally {
                close()
            }
        }

        scope.launch {
            try {
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                while (isActive) {
                    val line = reader.readLine() ?: break
                    val message = NetCodec.decode(line) ?: continue
                    if (message is NetMessage.Ping) continue
                    onMessage(message)
                }
            } catch (e: IOException) {
                // Timeout or connection lost.
            } finally {
                close()
            }
        }

        scope.launch {
            while (isActive && !closed.get()) {
                delay(NetConfig.PING_INTERVAL_MS)
                send(NetMessage.Ping)
            }
        }
    }

    val isOpen: Boolean get() = !closed.get()

    fun send(message: NetMessage) {
        if (!closed.get()) outbox.trySend(NetCodec.encode(message))
    }

    /** Sends [last] (if any) and then closes the connection. */
    fun closeAfter(last: NetMessage?) {
        if (last != null) send(last)
        outbox.close() // the writer finishes the queued lines, then closes the socket
    }

    fun close() {
        if (closed.compareAndSet(false, true)) {
            outbox.close()
            try {
                socket.close()
            } catch (e: IOException) {
                // Already closed.
            }
            onClosed()
        }
    }
}
