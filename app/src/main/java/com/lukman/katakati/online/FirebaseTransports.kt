package com.lukman.katakati.online

import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.ServerValue
import com.lukman.katakati.net.ClientTransport
import com.lukman.katakati.net.HostTransport
import com.lukman.katakati.net.NetCodec
import com.lukman.katakati.net.NetMessage
import com.lukman.katakati.net.ServerEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/*
 * Internet games use the same messages as hotspot games (see NetMessage); only the way they
 * travel is different. Each game is a "room" in the Realtime Database:
 *
 *   rooms/{roomId}/info                 host, host name, players, open/ended, host online
 *   rooms/{roomId}/members/{uid}        players who accepted an invite (+ online flag)
 *   rooms/{roomId}/toHost/{pushId}      { from: uid, m: message } — read only by the host
 *   rooms/{roomId}/toClient/{uid}/{id}  message — read only by that player
 *
 * Messages are deleted once read. The host still checks every move, and each phone only ever
 * receives its own cards, exactly like on a hotspot.
 */

internal object RoomTiming {
    /** A player whose connection dropped gets this long to come back before the computer takes over. */
    var memberGraceMs = 25_000L

    /** How long a joined phone waits for a host that lost its connection. */
    var hostGraceMs = 45_000L

    /** Lets the other phones read the last message before a closed room is deleted. */
    var roomCleanupDelayMs = 1_500L

    var connectTimeoutMs = 15_000L
}

/** The host phone's side of an internet room. */
class FirebaseHostTransport(
    private val scope: CoroutineScope,
    private val root: DatabaseReference,
    val roomId: String,
    private val hostUid: String,
    private val hostName: String,
) : HostTransport {
    private val room = root.path(DbPaths.ROOMS, roomId)
    private val eventChannel = Channel<ServerEvent>(Channel.UNLIMITED)
    override val events: ReceiveChannel<ServerEvent> get() = eventChannel

    private val nextId = AtomicInteger(1)
    private val uidToId = ConcurrentHashMap<String, Int>()
    private val idToUid = ConcurrentHashMap<Int, String>()
    private val gone = ConcurrentHashMap.newKeySet<String>()
    private val leaveTimers = ConcurrentHashMap<String, Job>()
    @Volatile private var stopped = false

    /** The online account behind a lobby / table seat (null for the host itself). */
    fun uidOf(clientId: Int): String? = idToUid[clientId]

    override suspend fun open(): Boolean {
        val ok = withTimeoutOrNull(RoomTiming.connectTimeoutMs) {
            runCatching {
                // Only one room per host: clear the room left over from an earlier game.
                val previous = root.path(DbPaths.USERS, hostUid, "room").get().await().value as? String
                if (previous != null && previous != roomId) room.parent?.child(previous)?.removeValue()
                room.child("info").setValue(
                    mapOf(
                        "host" to hostUid,
                        "hostName" to hostName,
                        "players" to 1,
                        "open" to true,
                        "ended" to false,
                        "hostOnline" to true,
                        "createdAt" to ServerValue.TIMESTAMP,
                    ),
                ).await()
                root.path(DbPaths.USERS, hostUid, "room").setValue(roomId)
                true
            }.getOrDefault(false)
        } ?: false
        if (!ok) return false

        scope.launch { keepHostOnline() }
        scope.launch { receive() }
        scope.launch { watchMembers() }
        return true
    }

    private suspend fun keepHostOnline() {
        val flag = room.path("info", "hostOnline")
        root.child(".info/connected").valueFlow().catch { }.collect { snapshot ->
            if (snapshot.value as? Boolean == true && !stopped) {
                runCatching { flag.onDisconnect().setValue(false).await() }
                flag.setValue(true)
            }
        }
    }

    private suspend fun receive() {
        room.child("toHost").orderByKey().childAddedFlow().catch { }.collect { snapshot ->
            snapshot.ref.removeValue()
            val from = snapshot.string("from") ?: return@collect
            val text = snapshot.string("m") ?: return@collect
            if (from == hostUid || from in gone) return@collect
            val message = NetCodec.decode(text) ?: return@collect
            val id = uidToId.getOrPut(from) {
                val newId = nextId.getAndIncrement()
                idToUid[newId] = from
                newId
            }
            eventChannel.trySend(ServerEvent.Message(id, message)) // fails quietly once the room is closed
        }
    }

    /** A player who closes the app or loses the connection is marked offline by the server. */
    private suspend fun watchMembers() {
        room.child("members").valueFlow().catch { }.collect { snapshot ->
            for ((uid, _) in uidToId) {
                if (uid in gone) continue
                val member = snapshot.child(uid)
                when {
                    !member.exists() -> left(uid)
                    member.bool("online") -> leaveTimers.remove(uid)?.cancel()
                    leaveTimers[uid] == null -> leaveTimers[uid] = scope.launch {
                        delay(RoomTiming.memberGraceMs)
                        leaveTimers.remove(uid)
                        left(uid)
                    }
                }
            }
        }
    }

    private fun left(uid: String) {
        if (!gone.add(uid)) return
        leaveTimers.remove(uid)?.cancel()
        // If that phone comes back it sees it is no longer in the room (and is told the game ended for it).
        room.path("members", uid).removeValue()
        val id = uidToId[uid] ?: return
        eventChannel.trySend(ServerEvent.Left(id))
    }

    override fun advertise(hostName: String, players: Int, open: Boolean) {
        if (stopped) return
        room.child("info").updateChildren(mapOf("hostName" to hostName, "players" to players, "open" to open))
    }

    override fun send(clientId: Int, message: NetMessage) {
        val uid = idToUid[clientId] ?: return
        if (uid in gone) return
        room.path("toClient", uid).push().setValue(NetCodec.encode(message))
    }

    override fun disconnect(clientId: Int, last: NetMessage?) {
        val uid = idToUid[clientId] ?: return
        if (last != null) send(clientId, last)
        gone.add(uid)
        leaveTimers.remove(uid)?.cancel()
        room.path("members", uid).removeValue()
    }

    override fun stop(last: NetMessage?) {
        if (stopped) return
        if (last != null) idToUid.keys.forEach { send(it, last) }
        stopped = true
        room.child("info").updateChildren(mapOf("open" to false, "ended" to true, "hostOnline" to false))
        room.path("info", "hostOnline").onDisconnect().cancel()
        root.path(DbPaths.USERS, hostUid, "room").removeValue()
        eventChannel.close()
        // Give the other phones a moment to read the last message, then delete the room.
        scope.launch {
            delay(RoomTiming.roomCleanupDelayMs)
            room.removeValue()
        }
    }
}

/** A joined phone's side of an internet room. */
class FirebaseClientTransport(
    private val scope: CoroutineScope,
    private val root: DatabaseReference,
    private val roomId: String,
    private val myUid: String,
    private val myName: String,
) : ClientTransport {
    private val room = root.path(DbPaths.ROOMS, roomId)
    private val me = room.path("members", myUid)
    private val channel = Channel<NetMessage>(Channel.UNLIMITED)
    override val incoming: ReceiveChannel<NetMessage> get() = channel

    @Volatile private var closed = false
    private var hostAwayJob: Job? = null

    /** Why [connect] failed, for the join screen. */
    @Volatile var failure: RoomFailure? = null
        private set

    override suspend fun connect(): Boolean {
        val ok = withTimeoutOrNull(RoomTiming.connectTimeoutMs) {
            try {
                val info = room.child("info").get().await()
                when {
                    !info.exists() || info.bool("ended") || !info.bool("hostOnline") -> {
                        failure = RoomFailure.ROOM_GONE
                        false
                    }
                    else -> {
                        me.setValue(mapOf("name" to myName, "online" to true, "joinedAt" to ServerValue.TIMESTAMP)).await()
                        root.path(DbPaths.INVITES, myUid, roomId).removeValue()
                        true
                    }
                }
            } catch (e: Exception) {
                failure = if (e.message.orEmpty().contains("permission", ignoreCase = true)) RoomFailure.NOT_INVITED else RoomFailure.NETWORK
                false
            }
        }
        if (ok != true) {
            if (failure == null) failure = RoomFailure.NETWORK
            channel.close()
            return false
        }
        scope.launch { stayOnline() }
        scope.launch { receive() }
        scope.launch { watchRoom() }
        scope.launch { watchMembership() }
        return true
    }

    /** The host removes a player whose connection was gone too long (the computer took the seat). */
    private suspend fun watchMembership() {
        var seen = false
        me.valueFlow().catch { }.collect { snapshot ->
            if (snapshot.exists()) seen = true else if (seen && !closed) finish()
        }
    }

    private suspend fun stayOnline() {
        val flag = me.child("online")
        root.child(".info/connected").valueFlow().catch { }.collect { snapshot ->
            if (snapshot.value as? Boolean == true && !closed) {
                runCatching { flag.onDisconnect().setValue(false).await() }
                flag.setValue(true)
            }
        }
    }

    private suspend fun receive() {
        room.path("toClient", myUid).orderByKey().childAddedFlow().catch { finish() }.collect { snapshot ->
            snapshot.ref.removeValue()
            val message = (snapshot.value as? String)?.let { NetCodec.decode(it) } ?: return@collect
            channel.trySend(message) // fails quietly once this phone has left
        }
    }

    private suspend fun watchRoom() {
        room.child("info").valueFlow().catch { finish() }.collect { info ->
            when {
                // The host closed the room. Its last message (if any) arrived before this.
                !info.exists() || info.bool("ended") -> scope.launch {
                    delay(2_000)
                    finish()
                }
                info.bool("hostOnline") -> {
                    hostAwayJob?.cancel()
                    hostAwayJob = null
                }
                hostAwayJob == null -> hostAwayJob = scope.launch {
                    delay(RoomTiming.hostGraceMs)
                    finish()
                }
            }
        }
    }

    private fun finish() {
        channel.close()
    }

    override fun send(message: NetMessage) {
        if (closed) return
        room.child("toHost").push().setValue(mapOf("from" to myUid, "m" to NetCodec.encode(message)))
    }

    override fun close(last: NetMessage?) {
        if (closed) return
        if (last != null) send(last)
        closed = true
        me.child("online").onDisconnect().cancel()
        me.removeValue()
        channel.close()
    }
}

enum class RoomFailure { ROOM_GONE, NOT_INVITED, NETWORK }
