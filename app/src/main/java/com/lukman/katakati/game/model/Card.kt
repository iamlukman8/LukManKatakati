package com.lukman.katakati.game.model

import kotlinx.serialization.Serializable

/** The four French suits of a standard 52-card deck. */
@Serializable
enum class Suit(val symbol: String, val isRed: Boolean) {
    SPADES("♠", false),
    HEARTS("♥", true),
    DIAMONDS("♦", true),
    CLUBS("♣", false);

    val isBlack: Boolean get() = !isRed
}

/** Card ranks. [order] is used for sorting a hand (A low). */
@Serializable
enum class Rank(val label: String, val order: Int) {
    ACE("A", 1),
    TWO("2", 2),
    THREE("3", 3),
    FOUR("4", 4),
    FIVE("5", 5),
    SIX("6", 6),
    SEVEN("7", 7),
    EIGHT("8", 8),
    NINE("9", 9),
    TEN("10", 10),
    JACK("J", 11),
    QUEEN("Q", 12),
    KING("K", 13);

    val isFace: Boolean get() = this == JACK || this == QUEEN || this == KING
}

/** A single playing card. Every card in a standard deck is unique. */
@Serializable
data class Card(val rank: Rank, val suit: Suit) {
    /** Stable unique id such as "AS", "10H", "QD". */
    val id: String get() = rank.label + suit.name.first()
    val isRed: Boolean get() = suit.isRed
    val displayName: String get() = rank.label + suit.symbol

    override fun toString(): String = displayName
}

object Deck {
    const val SIZE = 52

    /** A brand-new, ordered 52-card deck. */
    fun standard(): List<Card> = Suit.entries.flatMap { suit -> Rank.entries.map { rank -> Card(rank, suit) } }

    /** Sort order used to show a hand: by rank, then by suit. */
    val handComparator: Comparator<Card> = compareBy<Card>({ it.rank.order }, { it.suit.ordinal })
}
