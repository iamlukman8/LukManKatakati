package com.lukman.katakati.game.engine

import com.lukman.katakati.game.model.AiDifficulty
import com.lukman.katakati.game.model.Card
import com.lukman.katakati.game.model.Deck
import com.lukman.katakati.game.model.GamePhase
import com.lukman.katakati.game.model.GameState
import com.lukman.katakati.game.model.PlayerState
import com.lukman.katakati.game.model.Rank
import com.lukman.katakati.game.model.Suit
import kotlin.random.Random

/**
 * Everything a computer player is allowed to know: its own hand plus information that every
 * player at a real table can see (face-up center cards, the cards each player has collected,
 * scores, how many cards each player holds, how many are left in the pile, and the card shown
 * when the deck was cut, which waits at the bottom of the pile).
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
    /** The publicly shown cut card, if it is still at the bottom of the draw pile. */
    val cutCard: Card? = null,
) {
    /** Cards nobody has seen yet: they are somewhere in the opponents' hands or the draw pile. */
    val unseen: List<Card> by lazy {
        val seen = (hand + table + collected.flatten() + listOfNotNull(cutCard)).toSet()
        Deck.standard().filter { it !in seen }
    }

    /** True when the next card to be turned over is the known cut card. */
    val nextDrawIsCutCard: Boolean get() = cutCard != null && drawPileSize == 1

    val opponentHandCards: Int get() = handSizes.indices.filter { it != me }.sumOf { handSizes[it] }

    fun unseenOfRank(rank: Rank): Int = unseen.count { it.rank == rank }

    /** Unseen cards that could collect [card] (same rank and colour). */
    fun unseenPartners(card: Card): Int = unseen.count { isPartner(it, card) }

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
            // Only trust the cut card if it really is the last card of the pile.
            cutCard = state.cutCard?.takeIf { state.drawPile.lastOrNull() == it },
        )
    }
}

/** Two cards of the same rank and colour: either one can collect the other. */
fun isPartner(a: Card, b: Card): Boolean = a.rank == b.rank && a.suit.isRed == b.suit.isRed

/**
 * Offline computer opponent with three strengths.
 *
 * - EASY: takes a capture when it sees one (not always the best) and otherwise drops a card that
 *   is worth nothing.
 * - MEDIUM: always takes the most valuable capture and keeps valuable cards back.
 * - HARD: thinks ahead. It imagines many possible ways the unseen cards could be spread over the
 *   opponents' hands and the draw pile (it never looks at the real ones), plays the rest of the
 *   round out in each imagined game, and picks the card that scores best against the opponents,
 *   weighting opponents more when one of them is close to 60 points.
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

    fun chooseCard(
        view: AiView,
        difficulty: AiDifficulty,
        random: Random = Random.Default,
        searchBudget: Int = DEFAULT_SEARCH_BUDGET,
    ): Card {
        require(view.hand.isNotEmpty()) { "Computer player has no cards" }
        if (difficulty == AiDifficulty.HARD) return hardChoice(view, random, searchBudget)
        val scored = view.hand.map { card ->
            card to when (difficulty) {
                AiDifficulty.EASY -> easyScore(view, card, random)
                else -> mediumScore(view, card)
            }
        }
        val best = scored.maxOf { it.second }
        val candidates = scored.filter { it.second >= best - 1e-9 }.map { it.first }
        return candidates[random.nextInt(candidates.size)]
    }

    /** Roughly how many simulated moves HARD may look at for one decision (keeps it fast on phones). */
    const val DEFAULT_SEARCH_BUDGET = 16_000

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
            // Like a beginner it sometimes overlooks a capture, and never looks for the best one.
            if (random.nextDouble() < EASY_MISS_CHANCE) -1.0 + random.nextDouble() else 1000.0 + random.nextDouble() * 10.0
        } else {
            // Still never throws away a point card when a worthless card can be played instead.
            -Scoring.pointsFor(card) * 10.0 + random.nextDouble()
        }
    }

    private const val EASY_MISS_CHANCE = 0.35

    // ---------------------------------------------------------------------------------------
    // MEDIUM: greedy, keeps valuable cards
    // ---------------------------------------------------------------------------------------

    private fun mediumScore(view: AiView, card: Card): Double {
        val matches = GameEngine.matchingCards(view.table, card)
        return if (matches.isNotEmpty()) {
            10_000.0 + Scoring.points(matches + card) * 100.0 + matches.size * 10.0
        } else {
            // A dropped card can only be taken with its same-colour partner. If I hold the partner
            // it is safe (I can take it back); if the partner is already gone it is safe too.
            val partnersInHand = view.hand.count { it != card && isPartner(it, card) }
            val exposed = when {
                partnersInHand > 0 -> 0.0
                view.unseenPartners(card) > 0 -> 1.0
                else -> 0.1
            }
            -Scoring.pointsFor(card) * exposed * 100.0 - Scoring.pointsFor(card) * 5.0 + partnersInHand * 20.0
        }
    }

    // ---------------------------------------------------------------------------------------
    // HARD: card counting + opponent awareness
    // ---------------------------------------------------------------------------------------

    /** Probability that at least one opponent holds a card that can collect [card] right now. */
    internal fun probabilityOpponentHolds(view: AiView, card: Card): Double {
        val copies = view.unseenPartners(card)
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

    /** The center after playing [card] (before the draw). */
    private fun tableAfterPlaying(table: List<Card>, card: Card): List<Card> =
        GameEngine.matchingCards(table, card).let { matches -> if (matches.isEmpty()) table + card else table - matches.toSet() }

    /**
     * Expected points collected by the card turned over from the draw pile after this move.
     * The top card is unknown, so every unseen card is treated as equally likely.
     */
    internal fun expectedFlipPoints(view: AiView, tableAfter: List<Card>): Double {
        if (view.drawPileSize == 0) return 0.0
        val cut = view.cutCard
        if (cut != null && view.nextDrawIsCutCard) {
            // The last card of the pile is the card everyone saw at the cut.
            val group = GameEngine.matchingCards(tableAfter, cut)
            return if (group.isEmpty()) 0.0 else (Scoring.points(group) + Scoring.pointsFor(cut)).toDouble()
        }
        if (view.unseen.isEmpty()) return 0.0
        var total = 0.0
        for (u in view.unseen) {
            val group = GameEngine.matchingCards(tableAfter, u)
            if (group.isNotEmpty()) total += Scoring.points(group) + Scoring.pointsFor(u)
        }
        return total / view.unseen.size
    }

    private fun hardScore(view: AiView, card: Card): Double {
        val matches = GameEngine.matchingCards(view.table, card)
        val threat = threatFactor(view)
        val flip = expectedFlipPoints(view, tableAfterPlaying(view.table, card))
        if (matches.isNotEmpty()) {
            val gain = Scoring.points(matches + card)
            // Capturing points is worth more when an opponent is close to 60 (it denies them).
            return 10_000.0 + gain * 100.0 * (0.5 + threat / 2.0) + matches.size * 10.0 + flip * 60.0
        }

        val points = Scoring.pointsFor(card)
        val copiesUnseen = view.unseenPartners(card)
        val partnersInHand = view.hand.count { it != card && isPartner(it, card) }

        // A "dead" card: every other card of its rank is already seen and none is in my hand,
        // so nobody can ever collect it. Holding it is useless, so drop it first.
        if (copiesUnseen == 0 && partnersInHand == 0) return 500.0 - points + flip * 60.0

        // My own draw may collect the dropped card straight away.
        val cut = view.cutCard
        val selfFlip = when {
            view.drawPileSize == 0 -> 0.0
            cut != null && view.nextDrawIsCutCard -> if (isPartner(cut, card)) 1.0 else 0.0
            view.unseen.isEmpty() -> 0.0
            else -> copiesUnseen.toDouble() / view.unseen.size
        }
        val p = probabilityOpponentHolds(view, card) * (1.0 - selfFlip)
        // Chance that one particular unseen card is in an opponent's hand (not in the pile).
        val perCard = if (view.unseen.isEmpty()) 0.0 else view.opponentHandCards.toDouble() / view.unseen.size
        // Dropping this card lets an opponent collect it AND safely bank their own valuable card
        // of the same rank (e.g. dropping K♠ helps whoever holds K♥).
        val bankedByOpponents = view.unseen.filter { isPartner(it, card) }.sumOf { Scoring.pointsFor(it) } * perCard * (1.0 - selfFlip)
        val expectedLoss = (p * points + bankedByOpponents) * threat
        // If I hold another card of this rank I may collect this one back on my next turn,
        // banking my own valuable card too.
        val bestPartner = view.hand.filter { it != card && isPartner(it, card) }.maxOfOrNull { Scoring.pointsFor(it) } ?: 0
        val comeBack = if (partnersInHand > 0) (1.0 - p) * (points + bestPartner + 1) * 0.8 else 0.0
        // A card left in hand still has a chance to capture later; valuable ones are worth keeping.
        val keepValue = points * 0.3
        return -expectedLoss * 100.0 + comeBack * 60.0 - keepValue * 20.0 - p * 5.0 + flip * 60.0
    }

    // ---------------------------------------------------------------------------------------
    // HARD: look-ahead over imagined deals of the unseen cards
    // ---------------------------------------------------------------------------------------

    /**
     * Cards HARD may consider. It never throws away a point card while it could capture or drop
     * a worthless card instead ("dead" cards, which nobody can ever collect, count as worthless).
     */
    private fun hardCandidates(view: AiView): List<Card> {
        val hand = view.hand.distinct()
        val captures = hand.filter { card -> GameEngine.matchingCards(view.table, card).isNotEmpty() }
        val harmlessDrops = hand.filter { card ->
            card !in captures && (
                Scoring.pointsFor(card) == 0 ||
                    (view.unseenPartners(card) == 0 && hand.none { it != card && isPartner(it, card) })
                )
        }
        val preferred = captures + harmlessDrops
        return if (preferred.isNotEmpty()) preferred else hand
    }

    private fun hardChoice(view: AiView, random: Random, budget: Int): Card {
        val hand = hardCandidates(view)
        if (hand.size == 1) return hand[0]
        // Start from the solid MEDIUM move; switch only if looking ahead finds a clearly better one.
        val baseline = hand.maxByOrNull { mediumScore(view, it) } ?: hand[0]
        val movesLeft = view.handSizes.sum().coerceAtLeast(1)
        val samples = (budget / (hand.size * movesLeft)).coerceIn(MIN_SAMPLES, MAX_SAMPLES)
        val threat = threatFactor(view)
        // The same imagined deals are used for every candidate card, so they are compared fairly.
        val worlds = List(samples) { imagineDeal(view, random) }
        val values = hand.associateWith { card ->
            var total = 0.0
            for (world in worlds) total += playOut(world, view, card, threat)
            total / samples
        }
        val best = values.maxByOrNull { it.value }?.key ?: baseline
        val gain = (values[best] ?: 0.0) - (values[baseline] ?: 0.0)
        return if (gain > SWITCH_MARGIN) best else baseline
    }

    /** Points the look-ahead must gain over the MEDIUM move before HARD trusts it. */
    private const val SWITCH_MARGIN = 0.75

    /** A possible game consistent with everything this player can see. */
    private fun imagineDeal(view: AiView, random: Random): GameState {
        val unseen = view.unseen.shuffled(random)
        var next = 0
        val players = view.handSizes.indices.map { i ->
            val hand = if (i == view.me) {
                view.hand
            } else {
                val h = unseen.subList(next, (next + view.handSizes[i]).coerceAtMost(unseen.size)).toList()
                next += h.size
                h
            }
            PlayerState(name = "", hand = hand, captured = view.collected[i], totalScore = view.totals[i])
        }
        // The pile's last card is the known cut card; the rest of the pile is unknown.
        val cut = view.cutCard
        val unknownInPile = if (cut != null) view.drawPileSize - 1 else view.drawPileSize
        val pile = unseen.subList(next.coerceAtMost(unseen.size), unseen.size).take(unknownInPile.coerceAtLeast(0)) +
            listOfNotNull(cut)
        return GameState(
            gameId = 0,
            createdAt = 0,
            players = players,
            table = view.table,
            drawPile = pile,
            currentPlayer = view.me,
            roundNumber = 1,
            roundStarter = view.me,
            phase = GamePhase.PLAYING,
        )
    }

    /** Plays [first] and then the rest of the round with a quick greedy policy for everybody. */
    private fun playOut(world: GameState, view: AiView, first: Card, threat: Double): Double {
        var s = GameEngine.play(world, view.me, first).after
        var guard = 0
        while (s.phase == GamePhase.PLAYING && guard < 200) {
            val p = s.currentPlayer
            s = GameEngine.play(s, p, greedyCard(s, p)).after
            guard++
        }
        val gains = s.players.indices.map { i -> Scoring.points(s.players[i].captured) - Scoring.points(view.collected[i]) }
        val mine = gains[view.me]
        val others = gains.indices.filter { it != view.me }.map { gains[it] }
        if (others.isEmpty()) return mine.toDouble()
        val strongest = others.max()
        val average = others.average()
        return mine - threat * (0.5 * strongest + 0.5 * average)
    }

    /** The same-colour card of the same rank (♥↔♦, ♠↔♣). */
    private fun partnerOf(card: Card): Card = Card(
        card.rank,
        when (card.suit) {
            Suit.HEARTS -> Suit.DIAMONDS
            Suit.DIAMONDS -> Suit.HEARTS
            Suit.SPADES -> Suit.CLUBS
            Suit.CLUBS -> Suit.SPADES
        },
    )

    /** Fast MEDIUM-like choice used inside the look-ahead (it plays an imagined game). */
    private fun greedyCard(state: GameState, player: Int): Card {
        val hand = state.players[player].hand
        val table = state.table
        var best = hand[0]
        var bestScore = Int.MIN_VALUE
        for (card in hand) {
            var capture = 0
            var count = 0
            val sameRank = table.count { it.rank == card.rank }
            for (t in table) if (t.rank == card.rank && (sameRank >= 3 || t.suit.isRed == card.suit.isRed)) {
                capture += Scoring.pointsFor(t)
                count++
            }
            val score = if (count > 0) {
                100_000 + (capture + Scoring.pointsFor(card)) * 100 + count
            } else {
                val points = Scoring.pointsFor(card)
                val partner = partnerOf(card)
                val exposed = when {
                    partner in hand -> 0
                    state.players.any { partner in it.captured } -> 1
                    else -> 10
                }
                -points * exposed * 10 - points * 5 + (if (partner in hand) 20 else 0)
            }
            if (score > bestScore) {
                bestScore = score
                best = card
            }
        }
        return best
    }

    private const val MIN_SAMPLES = 12
    private const val MAX_SAMPLES = 160
}
