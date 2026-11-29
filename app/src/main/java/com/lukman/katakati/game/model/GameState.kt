package com.lukman.katakati.game.model

import com.lukman.katakati.game.engine.Scoring
import kotlinx.serialization.Serializable

/** What the setup screen hands to the engine for each seat. */
@Serializable
data class PlayerSetup(
    val name: String,
    val isComputer: Boolean = false,
    /** A human playing on another phone (hotspot / Wi-Fi game). */
    val isRemote: Boolean = false,
)

/** Strength of the computer players. */
@Serializable
enum class AiDifficulty { EASY, MEDIUM, HARD }

@Serializable
data class PlayerState(
    val name: String,
    val isComputer: Boolean = false,
    /** A human playing on another phone (hotspot / Wi-Fi game). */
    val isRemote: Boolean = false,
    /** Cards currently held. */
    val hand: List<Card> = emptyList(),
    /** Cards collected in the current round. */
    val captured: List<Card> = emptyList(),
    /** Cumulative score from all completed rounds. */
    val totalScore: Int = 0,
) {
    val capturedPoints: Int get() = Scoring.points(captured)
}

@Serializable
enum class GamePhase {
    /** Players are taking turns. */
    PLAYING,

    /** Round finished, nobody has won yet; waiting for the next round to be dealt. */
    ROUND_OVER,

    /** Someone reached the winning score. */
    GAME_OVER,
}

/** Result of one completed round, kept for the scoreboard and history. */
@Serializable
data class RoundSummary(
    val roundNumber: Int,
    /** Points added to each total this round (only what was above the quota). */
    val points: List<Int>,
    val totalsAfter: List<Int>,
    val capturedCounts: List<Int>,
    /** Cards that were still face-up in the center when the round ended (not scored). */
    val leftoverTableCards: Int,
    /** Points in the cards each player collected this round (before the quota). */
    val collectedPoints: List<Int> = emptyList(),
    /** The quota for this round (fair share of the deck). */
    val quota: Int = 0,
)

@Serializable
data class GameState(
    val gameId: Long,
    val createdAt: Long,
    val players: List<PlayerState>,
    /** Face-up center cards. */
    val table: List<Card>,
    /** Face-down draw pile. The first element is the top card. */
    val drawPile: List<Card>,
    val currentPlayer: Int,
    val roundNumber: Int,
    val roundStarter: Int,
    val phase: GamePhase,
    val rounds: List<RoundSummary> = emptyList(),
    val winnerIndex: Int? = null,
    /** Moves made in the current round (0 right after dealing). */
    val roundMoveCount: Int = 0,
    val totalMoveCount: Int = 0,
    /** True when the last round ended with two or more leaders tied at or above the winning score. */
    val tieBreak: Boolean = false,
    /** Strength of the computer players in this game. */
    val difficulty: AiDifficulty = AiDifficulty.MEDIUM,
    /**
     * The card shown to everyone when the dealer cut the deck. It was put at the very bottom of
     * the draw pile, so it is public knowledge and is the last card to be drawn this round.
     */
    val cutCard: Card? = null,
) {
    val playerCount: Int get() = players.size
    val humanCount: Int get() = players.count { !it.isComputer }

    /** Humans sitting at this phone (pass-and-play needs a hand-off screen when this is more than one). */
    val localHumanCount: Int get() = players.count { !it.isComputer && !it.isRemote }
    val current: PlayerState get() = players[currentPlayer]

    /** The dealer of this round: the seat just before the player who starts. */
    val dealer: Int get() = if (players.isEmpty()) 0 else (roundStarter - 1 + players.size) % players.size

    /** The cut card while it is still waiting at the bottom of the draw pile. */
    val cutCardInPile: Card? get() = cutCard?.takeIf { drawPile.isNotEmpty() }
    val winner: PlayerState? get() = winnerIndex?.let { players.getOrNull(it) }
}
