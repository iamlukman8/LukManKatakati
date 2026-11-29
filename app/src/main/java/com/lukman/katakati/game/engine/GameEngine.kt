package com.lukman.katakati.game.engine

import com.lukman.katakati.game.model.AiDifficulty
import com.lukman.katakati.game.model.Card
import com.lukman.katakati.game.model.Deck
import com.lukman.katakati.game.model.GamePhase
import com.lukman.katakati.game.model.GameState
import com.lukman.katakati.game.model.PlayerSetup
import com.lukman.katakati.game.model.PlayerState
import com.lukman.katakati.game.model.RoundSummary
import kotlin.random.Random

enum class MoveError {
    GAME_NOT_ACTIVE,
    NOT_YOUR_TURN,
    CARD_NOT_IN_HAND,
}

class IllegalMoveException(val error: MoveError) : IllegalStateException("Illegal move: $error")

/** Everything that happened in one move, used by the UI to animate it. */
data class MoveResult(
    val before: GameState,
    val after: GameState,
    val playerIndex: Int,
    val played: Card,
    /** Center cards collected by the played card (the played card itself is not included). */
    val captured: List<Card>,
    /** Card turned over from the draw pile after playing, or null if the pile was empty. */
    val drawn: Card?,
    /** Center cards collected by the drawn card (the drawn card itself is not included). */
    val drawnCaptured: List<Card> = emptyList(),
    val roundEnded: Boolean,
) {
    val isCapture: Boolean get() = captured.isNotEmpty()
    val isDrawCapture: Boolean get() = drawnCaptured.isNotEmpty()

    /** Cards collected by the played card: matching center cards plus the played card. */
    val playCollected: List<Card> get() = if (isCapture) captured + played else emptyList()

    /** Cards collected by the drawn card: matching center cards plus the drawn card. */
    val drawCollected: List<Card> get() = if (isDrawCapture && drawn != null) drawnCaptured + drawn else emptyList()

    /** Everything this move added to the player's collection. */
    val collected: List<Card> get() = playCollected + drawCollected

    val pointsGained: Int get() = Scoring.points(collected)
}

/**
 * Pure, deterministic rules engine for কাটাকাটি. All functions return new immutable states.
 *
 * Rules implemented:
 * - 52-card deck. The dealer cuts the deck; the card on top is shown to everyone and placed at
 *   the very bottom of the draw pile. Then 2 players get 12 cards, 3 get 8, 4 get 6; 4 cards go
 *   face-up in the center; the rest (with the shown card last) form the draw pile.
 * - On a turn a player plays exactly one card. It collects the center cards of the same rank AND
 *   the same colour (a red card takes red, a black card takes black) together with itself. If the
 *   card brings all four cards of its rank together (three of them are in the center), it takes
 *   all four whatever their colour. Otherwise the played card stays face-up in the center.
 * - Then the player must turn over the top card of the draw pile (while it has cards). The drawn
 *   card never goes into the hand: it collects by the same rule, or stays face-up in the center.
 * - The round ends when the draw pile is empty and nobody holds cards. Collected cards are scored
 *   with [Scoring]; cards left in the center score nothing. Only the points above the quota
 *   (90 with 2 players, 60 with 3, 45 with 4) are added to a player's total.
 * - The first player to reach 60 wins. If two or more players tie for the highest total at or
 *   above 60 in the same round, another round is played.
 */
object GameEngine {
    const val CENTER_CARD_COUNT = 4
    const val WINNING_SCORE = 60
    val SUPPORTED_PLAYER_COUNTS = 2..4

    fun cardsPerPlayer(playerCount: Int): Int = when (playerCount) {
        2 -> 12
        3 -> 8
        4 -> 6
        else -> throw IllegalArgumentException("Unsupported player count: $playerCount")
    }

    fun drawPileSize(playerCount: Int): Int =
        Deck.SIZE - cardsPerPlayer(playerCount) * playerCount - CENTER_CARD_COUNT

    fun newGame(
        setups: List<PlayerSetup>,
        random: Random = Random.Default,
        gameId: Long = System.currentTimeMillis(),
        difficulty: AiDifficulty = AiDifficulty.MEDIUM,
    ): GameState {
        require(setups.size in SUPPORTED_PLAYER_COUNTS) { "Unsupported player count: ${setups.size}" }
        require(setups.any { !it.isComputer }) { "At least one human player is required" }
        val players = setups.map { PlayerState(name = it.name.trim(), isComputer = it.isComputer, isRemote = it.isRemote) }
        val empty = GameState(
            gameId = gameId,
            createdAt = gameId,
            players = players,
            table = emptyList(),
            drawPile = emptyList(),
            currentPlayer = 0,
            roundNumber = 0,
            roundStarter = 0,
            phase = GamePhase.PLAYING,
            difficulty = difficulty,
        )
        return dealRound(empty, roundNumber = 1, starter = 0, random = random)
    }

    /** Same players, scores reset, fresh deal. Used for "restart" and "rematch". */
    fun rematch(state: GameState, random: Random = Random.Default, gameId: Long = System.currentTimeMillis()): GameState =
        newGame(state.players.map { PlayerSetup(it.name, it.isComputer, it.isRemote) }, random, gameId, state.difficulty)

    /**
     * Shuffles a fresh deck and deals a round. The dealer cuts the deck: the card that ends up on
     * top is shown to everyone and put at the very bottom of the draw pile. Then cards are dealt
     * one at a time, starting with [starter] and going round the table, and 4 cards are turned
     * face-up in the center. The rest of the deck, with the shown card last, is the draw pile.
     */
    fun dealRound(state: GameState, roundNumber: Int, starter: Int, random: Random): GameState {
        val n = state.players.size
        val perPlayer = cardsPerPlayer(n)
        val shuffled = Deck.standard().shuffled(random)
        // Cutting the deck at a random point and showing the top card.
        val cutAt = random.nextInt(1, shuffled.size)
        val cutDeck = shuffled.drop(cutAt) + shuffled.take(cutAt)
        val cutCard = cutDeck.first()
        val deck = cutDeck.drop(1)

        val hands = List(n) { mutableListOf<Card>() }
        var index = 0
        repeat(perPlayer) {
            for (offset in 0 until n) {
                hands[(starter + offset) % n].add(deck[index])
                index++
            }
        }
        val table = deck.subList(index, index + CENTER_CARD_COUNT).toList()
        index += CENTER_CARD_COUNT
        val pile = deck.subList(index, deck.size).toList() + cutCard
        return state.copy(
            players = state.players.mapIndexed { i, p -> p.copy(hand = hands[i].toList(), captured = emptyList()) },
            table = table,
            drawPile = pile,
            currentPlayer = starter,
            roundNumber = roundNumber,
            roundStarter = starter,
            phase = GamePhase.PLAYING,
            winnerIndex = null,
            roundMoveCount = 0,
            cutCard = cutCard,
        )
    }

    /** Deals the next round. The starting seat moves one place each round. */
    fun nextRound(state: GameState, random: Random = Random.Default): GameState {
        check(state.phase == GamePhase.ROUND_OVER) { "Round is not over" }
        val starter = (state.roundStarter + 1) % state.players.size
        // tieBreak stays set for the whole round so the table can show a tie-break banner.
        return dealRound(state, state.roundNumber + 1, starter, random)
    }

    fun validate(state: GameState, playerIndex: Int, card: Card): MoveError? = when {
        state.phase != GamePhase.PLAYING -> MoveError.GAME_NOT_ACTIVE
        playerIndex != state.currentPlayer -> MoveError.NOT_YOUR_TURN
        card !in state.players[playerIndex].hand -> MoveError.CARD_NOT_IN_HAND
        else -> null
    }

    /**
     * Center cards that [card] collects: those of the same rank and the same colour; but when the
     * card completes all four of its rank (three are in the center), it takes all four.
     */
    fun matchingCards(table: List<Card>, card: Card): List<Card> {
        val sameRank = table.filter { it.rank == card.rank }
        if (sameRank.size >= 3) return sameRank
        return sameRank.filter { it.suit.isRed == card.suit.isRed }
    }

    /** Cards in a hand that would collect something right now. */
    fun capturingCards(state: GameState, playerIndex: Int): Set<Card> =
        state.players[playerIndex].hand.filter { card -> matchingCards(state.table, card).isNotEmpty() }.toSet()

    fun play(state: GameState, playerIndex: Int, card: Card): MoveResult {
        validate(state, playerIndex, card)?.let { throw IllegalMoveException(it) }

        val player = state.players[playerIndex]
        val handAfterPlay = player.hand - card

        // 1) The played card.
        val matches = matchingCards(state.table, card)
        var table: List<Card>
        var collected = player.captured
        if (matches.isEmpty()) {
            table = state.table + card
        } else {
            table = state.table.filterNot { it in matches }
            collected = collected + matches + card
        }

        // 2) The mandatory draw: the top card is turned face-up and checked against the center.
        val drawn = state.drawPile.firstOrNull()
        val newPile = if (drawn != null) state.drawPile.drop(1) else state.drawPile
        var drawnMatches = emptyList<Card>()
        if (drawn != null) {
            drawnMatches = matchingCards(table, drawn)
            if (drawnMatches.isEmpty()) {
                table = table + drawn
            } else {
                table = table.filterNot { it in drawnMatches }
                collected = collected + drawnMatches + drawn
            }
        }

        val players = state.players.toMutableList()
        players[playerIndex] = player.copy(hand = handAfterPlay, captured = collected)

        var next = state.copy(
            players = players,
            table = table,
            drawPile = newPile,
            roundMoveCount = state.roundMoveCount + 1,
            totalMoveCount = state.totalMoveCount + 1,
        )

        // With 2/3/4 players the hands and the draw pile run out together; nobody can move once
        // every hand is empty, so that ends the round.
        val roundOver = next.players.all { it.hand.isEmpty() }
        next = if (roundOver) {
            finishRound(next)
        } else {
            next.copy(currentPlayer = nextPlayerWithCards(next, playerIndex))
        }

        return MoveResult(
            before = state,
            after = next,
            playerIndex = playerIndex,
            played = card,
            captured = matches,
            drawn = drawn,
            drawnCaptured = drawnMatches,
            roundEnded = roundOver,
        )
    }

    private fun nextPlayerWithCards(state: GameState, from: Int): Int {
        val n = state.players.size
        for (step in 1..n) {
            val idx = (from + step) % n
            if (state.players[idx].hand.isNotEmpty()) return idx
        }
        return from
    }

    /** Scores the round, adds it to the totals and checks for a winner. */
    fun finishRound(state: GameState): GameState {
        val collectedPoints = state.players.map { Scoring.points(it.captured) }
        val roundPoints = collectedPoints.map { Scoring.roundScore(it, state.players.size) }
        val totals = state.players.mapIndexed { i, p -> p.totalScore + roundPoints[i] }
        val summary = RoundSummary(
            roundNumber = state.roundNumber,
            points = roundPoints,
            totalsAfter = totals,
            capturedCounts = state.players.map { it.captured.size },
            leftoverTableCards = state.table.size,
            collectedPoints = collectedPoints,
            quota = Scoring.roundQuota(state.players.size),
        )
        val winner = determineWinner(totals)
        val best = totals.maxOrNull() ?: 0
        return state.copy(
            players = state.players.mapIndexed { i, p -> p.copy(totalScore = totals[i]) },
            rounds = state.rounds + summary,
            phase = if (winner != null) GamePhase.GAME_OVER else GamePhase.ROUND_OVER,
            winnerIndex = winner,
            tieBreak = winner == null && best >= WINNING_SCORE,
        )
    }

    /** The single player with the highest total at or above [WINNING_SCORE], or null. */
    fun determineWinner(totals: List<Int>): Int? {
        val best = totals.maxOrNull() ?: return null
        if (best < WINNING_SCORE) return null
        return totals.indices.filter { totals[it] == best }.singleOrNull()
    }

    /** Order in which cards are dealt, matching [dealRound]: list of seat indices. */
    fun dealOrder(playerCount: Int, starter: Int): List<Int> {
        val perPlayer = cardsPerPlayer(playerCount)
        return List(perPlayer * playerCount) { k -> (starter + k % playerCount) % playerCount }
    }
}
