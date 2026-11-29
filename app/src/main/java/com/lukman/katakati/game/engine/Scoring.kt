package com.lukman.katakati.game.engine

import com.lukman.katakati.game.model.Card
import com.lukman.katakati.game.model.Rank
import com.lukman.katakati.game.model.Suit

/**
 * The exact scoring table of কাটাকাটি:
 *
 * A♠ = 10, A♥ = 1, A♦ = 1, A♣ = 0
 * J♥ J♦ Q♥ Q♦ K♥ K♦ = 10 each
 * Black J/Q/K = 0, cards 2–10 = 0
 *
 * No other card earns points.
 */
object Scoring {
    /** Sum of every card's points in one deck (10 + 1 + 1 + 6 × 10). */
    const val POINTS_PER_DECK = 72

    fun pointsFor(card: Card): Int = when (card.rank) {
        Rank.ACE -> when (card.suit) {
            Suit.SPADES -> 10
            Suit.HEARTS -> 1
            Suit.DIAMONDS -> 1
            Suit.CLUBS -> 0
        }
        Rank.JACK, Rank.QUEEN, Rank.KING -> if (card.suit.isRed) 10 else 0
        else -> 0
    }

    fun points(cards: Collection<Card>): Int = cards.sumOf { pointsFor(it) }

    fun isPointCard(card: Card): Boolean = pointsFor(card) > 0
}
