package com.lukman.katakati.game.engine

import com.lukman.katakati.game.model.AiDifficulty
import com.lukman.katakati.game.model.Card
import com.lukman.katakati.game.model.Deck
import com.lukman.katakati.game.model.GameState
import com.lukman.katakati.game.model.Rank
import kotlin.random.Random

/**
 * Everything a computer player is allowed to know: its own hand plus information that every
 * player at a real table can see (face-up center cards, the cards each player has collected,
 * scores, how many cards each player holds and how many are left in the pile).
 *
 * Other players' hands and the order of the draw pile are NOT part of this view, so the AI can
 * never use (or reveal) secret information.
 */
data class AiView(
    val me: Int,
    val hand: List<Card>,
    val table: List<Card>,
    val collected: List<List<Card>>,
    val totals: List<Int>,
    val handSizes: List<Int>,
    val drawPileSize: Int,
    val target: Int,
) {
    /** Cards nobody has seen yet: they are somewhere in the opponents' hands or the draw pile. */
    val unseen: List<Card> by lazy {
        val seen = (hand + table + collected.flatten()).toSet()
        Deck.standard().filter { it !in seen }
    }

    val opponentHandCards: Int get() = handSizes.indices.filter { it != me }.sumOf { handSizes[it] }

    fun unseenOfRank(rank: Rank): Int = unseen.count { it.rank == rank }

    /** Current score of every player including the points they have collected this round. */
    val liveScores: List<Int> get() = totals.indices.map { totals[it] + Scoring.points(collected[it]) }

    companion object {
        fun of(state: GameState, me: Int) = AiView(
            me = me,
            hand = state.players[me].hand,
            table = state.table,
            collected = state.players.map { it.captured },
            totals = state.players.map { it.totalScore },
            handSizes = state.players.map { it.hand.size },
            drawPileSize = state.drawPile.size,
            target = GameEngine.WINNING_SCORE,
        )
    }
}

/**
 * Offline computer opponent with three strengths.
 *
 * - EASY: takes a capture when it sees one (not always the best) and otherwise drops a card that
 *   is worth nothing.
 * - MEDIUM: always takes the most valuable capture and keeps valuable cards back.
 * - HARD: also counts the cards that have been seen, estimates the chance that an opponent can
 *   collect a card it drops, throws away "dead" cards first, and plays more carefully when an
 *   opponent is close to 60 points.
 *
 * Every strategy only chooses a card from its own hand, so it always follows the rules.
 */
object ComputerPlayer {

    fun chooseCard(
        state: GameState,
        playerIndex: Int,
        difficulty: AiDifficulty = state.difficulty,
        random: Random = Random.Default,
    ): Card = chooseCard(AiView.of(state, playerIndex), difficulty, random)

    fun chooseCard(view: AiView, difficulty: AiDifficulty, random: Random = Random.Default): Card {
        require(view.hand.isNotEmpty()) { "Computer player has no cards" }
        val scored = view.hand.map { card ->
            card to when (difficulty) {
                AiDifficulty.EASY -> easyScore(view, card, random)
                AiDifficulty.MEDIUM -> mediumScore(view, card)
                AiDifficulty.HARD -> hardScore(view, card)
            }
        }
        val best = scored.maxOf { it.second }
        val candidates = scored.filter { it.second >= best - 1e-9 }.map { it.first }
        return candidates[random.nextInt(candidates.size)]
    }

    /** Thinking pause in milliseconds, so the computer feels like a real player. */
    fun thinkingTimeMs(difficulty: AiDifficulty, random: Random = Random.Default): Long = when (difficulty) {
        AiDifficulty.EASY -> 650L + random.nextInt(350)
        AiDifficulty.MEDIUM -> 850L + random.nextInt(450)
        AiDifficulty.HARD -> 1050L + random.nextInt(550)
    }

    // ---------------------------------------------------------------------------------------
    // EASY: simple moves
    // ---------------------------------------------------------------------------------------

    private fun easyScore(view: AiView, card: Card, random: Random): Double {
        val matches = GameEngine.matchingCards(view.table, card)
        return if (matches.isNotEmpty()) {
            // Any capture is fine; a little randomness so it does not always pick the best one.
            1000.0 + random.nextDouble() * 10.0
        } else {
            // Do not throw away a point card if a worthless card can be played instead.
            -Scoring.pointsFor(card) * 10.0 + random.nextDouble()
        }
    }

    // ---------------------------------------------------------------------------------------
    // MEDIUM: greedy, keeps valuable cards
    // ---------------------------------------------------------------------------------------

    private fun mediumScore(view: AiView, card: Card): Double {
        val matches = GameEngine.matchingCards(view.table, card)
        return if (matches.isNotEmpty()) {
            10_000.0 + Scoring.points(matches + card) * 100.0 + matches.size * 10.0
        } else {
            val partnersInHand = view.hand.count { it != card && it.rank == card.rank }
            -Scoring.pointsFor(card) * 100.0 + partnersInHand * 20.0
        }
    }

    // ---------------------------------------------------------------------------------------
    // HARD: card counting + opponent awareness
    // ---------------------------------------------------------------------------------------

    /** Probability that at least one opponent holds a card of this rank right now. */
    internal fun probabilityOpponentHolds(view: AiView, rank: Rank): Double {
        val copies = view.unseenOfRank(rank)
        val unseen = view.unseen.size
        val inHands = view.opponentHandCards.coerceAtMost(unseen)
        if (copies == 0 || inHands == 0 || unseen == 0) return 0.0
        // Hypergeometric: chance that none of the unseen copies is among the opponents' cards.
        var none = 1.0
        for (i in 0 until inHands) {
            val remaining = unseen - i
            val safe = unseen - copies - i
            if (safe <= 0) return 1.0
            none *= safe.toDouble() / remaining
        }
        return 1.0 - none
    }

    /** How dangerous the strongest opponent is: 1.0 normally, up to 2.0 when they are close to winning. */
    private fun threatFactor(view: AiView): Double {
        val scores = view.liveScores
        val best = scores.indices.filter { it != view.me }.maxOfOrNull { scores[it] } ?: return 1.0
        val ratio = best.toDouble() / view.target
        return when {
            ratio >= 0.85 -> 2.0
            ratio >= 0.65 -> 1.5
            else -> 1.0
        }
    }

    private fun hardScore(view: AiView, card: Card): Double {
        val matches = GameEngine.matchingCards(view.table, card)
        val threat = threatFactor(view)
        if (matches.isNotEmpty()) {
            val gain = Scoring.points(matches + card)
            // Capturing points is worth more when an opponent is close to 60 (it denies them).
            return 10_000.0 + gain * 100.0 * (0.5 + threat / 2.0) + matches.size * 10.0
        }

        val points = Scoring.pointsFor(card)
        val copiesUnseen = view.unseenOfRank(card.rank)
        val partnersInHand = view.hand.count { it != card && it.rank == card.rank }

        // A "dead" card: every other card of its rank is already seen and none is in my hand,
        // so nobody can ever collect it. Holding it is useless, so drop it first.
        if (copiesUnseen == 0 && partnersInHand == 0) return 500.0 - points

        val p = probabilityOpponentHolds(view, card.rank)
        // Chance that one particular unseen card is in an opponent's hand (not in the pile).
        val perCard = if (view.unseen.isEmpty()) 0.0 else view.opponentHandCards.toDouble() / view.unseen.size
        // Dropping this card lets an opponent collect it AND safely bank their own valuable card
        // of the same rank (e.g. dropping K♠ helps whoever holds K♥).
        val bankedByOpponents = view.unseen.filter { it.rank == card.rank }.sumOf { Scoring.pointsFor(it) } * perCard
        val expectedLoss = (p * points + bankedByOpponents) * threat
        // If I hold another card of this rank I may collect this one back on my next turn,
        // banking my own valuable card too.
        val bestPartner = view.hand.filter { it != card && it.rank == card.rank }.maxOfOrNull { Scoring.pointsFor(it) } ?: 0
        val comeBack = if (partnersInHand > 0) (1.0 - p) * (points + bestPartner + 1) * 0.8 else 0.0
        // A card left in hand still has a chance to capture later; valuable ones are worth keeping.
        val keepValue = points * 0.3
        return -expectedLoss * 100.0 + comeBack * 60.0 - keepValue * 20.0 - p * 5.0
    }
}
