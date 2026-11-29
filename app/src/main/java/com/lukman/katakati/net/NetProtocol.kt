package com.lukman.katakati.net

import com.lukman.katakati.game.model.Card
import com.lukman.katakati.game.model.GameState
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Network constants for hotspot / Wi-Fi play. No internet is used. */
object NetConfig {
    const val PROTOCOL_VERSION = 2
    const val GAME_PORT = 47820
    const val DISCOVERY_PORT = 47821
    const val DISCOVERY_PREFIX = "LUKMAN_KATAKATI"
    const val MAX_PLAYERS = 4
    const val CONNECT_TIMEOUT_MS = 6_000
    const val PING_INTERVAL_MS = 4_000L
    const val READ_TIMEOUT_MS = 15_000
    const val ADVERTISE_INTERVAL_MS = 1_500L
}

enum class RejectReason { GAME_FULL, GAME_STARTED, WRONG_VERSION }

/** Every message exchanged between the host phone and the other phones (one JSON object per line). */
@Serializable
sealed class NetMessage {
    // ----- Phone → host -----
    @Serializable @SerialName("hello")
    data class Hello(val name: String, val version: Int) : NetMessage()

    @Serializable @SerialName("play")
    data class PlayCard(val cardId: String) : NetMessage()

    @Serializable @SerialName("bye")
    data object Bye : NetMessage()

    @Serializable @SerialName("ping")
    data object Ping : NetMessage()

    // ----- Host → phone -----
    @Serializable @SerialName("welcome")
    data class Welcome(val hostName: String) : NetMessage()

    @Serializable @SerialName("rejected")
    data class Rejected(val reason: RejectReason) : NetMessage()

    @Serializable @SerialName("lobby")
    data class Lobby(val players: List<String>) : NetMessage()

    /** Full (redacted) game state. [deal] = play the dealing animation (new round / new game). */
    @Serializable @SerialName("state")
    data class StateSync(val state: GameState, val seat: Int, val deal: Boolean) : NetMessage()

    /** One move, for animation, followed by the (redacted) state after it. */
    @Serializable @SerialName("move")
    data class MoveMade(
        val seat: Int,
        val played: Card,
        val captured: List<Card>,
        val drawn: Card?,
        val tableBefore: List<Card>,
        val state: GameState,
        val drawnCaptured: List<Card> = emptyList(),
    ) : NetMessage()

    @Serializable @SerialName("thinking")
    data class Thinking(val seat: Int) : NetMessage()

    @Serializable @SerialName("play_rejected")
    data object PlayRejected : NetMessage()

    @Serializable @SerialName("player_left")
    data class PlayerLeft(val name: String) : NetMessage()

    @Serializable @SerialName("ended")
    data object GameEnded : NetMessage()
}

object NetCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        classDiscriminator = "type"
    }

    fun encode(message: NetMessage): String = json.encodeToString(NetMessage.serializer(), message)

    fun decode(line: String): NetMessage? = try {
        json.decodeFromString(NetMessage.serializer(), line)
    } catch (e: Exception) {
        null
    }
}
