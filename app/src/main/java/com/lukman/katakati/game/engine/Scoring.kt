package com.lukman.katakati.game.engine

import com.lukman.katakati.game.model.Card
import com.lukman.katakati.game.model.Rank
import com.lukman.katakati.game.model.Suit

/**
 * The scoring table of ফুটাফুটি তাশ:
 *
 * - Red 2–10: as many points as the number on the card (2♥ = 2 … 10♦ = 10)
 * - Red J, Q, K: 10 each
 * - A♥ = 1, A♦ = 1, A♠ = 10
 * - Every other black card (A♣, black 2–10, black J/Q/K): 0
 *
 * One deck is worth 180 points. At the end of a round a player only scores the points above
 * the fair share of the deck: 90 with 2 players, 60 with 3, 45 with 4 (fewer counts as 0).
 */
object Scoring {
    /** Sum of every card's points in one deck: 2 × (2+…+10) + 6 × 10 + 1 + 1 + 10. */
    const val POINTS_PER_DECK = 180

    fun pointsFor(card: Card): Int = when (card.rank) {
        Rank.ACE -> when (card.suit) {
            Suit.SPADES -> 10
            Suit.HEARTS -> 1
            Suit.DIAMONDS -> 1
            Suit.CLUBS -> 0
        }
        Rank.JACK, Rank.QUEEN, Rank.KING -> if (card.suit.isRed) 10 else 0
        else -> if (card.suit.isRed) card.rank.order else 0
    }

    fun points(cards: Collection<Card>): Int = cards.sumOf { pointsFor(it) }

    fun isPointCard(card: Card): Boolean = pointsFor(card) > 0

    /**
     * Points a player must collect in a round before anything counts: the fair share of the deck
     * (2 players: 90, 3 players: 60, 4 players: 45).
     */
    fun roundQuota(playerCount: Int): Int = POINTS_PER_DECK / playerCount

    /** Points added to the total for a round: only what is above the quota (never negative). */
    fun roundScore(collectedPoints: Int, playerCount: Int): Int =
        (collectedPoints - roundQuota(playerCount)).coerceAtLeast(0)
}
