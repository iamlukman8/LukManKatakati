package com.lukman.katakati.game.engine

import com.lukman.katakati.game.model.Card
import com.lukman.katakati.game.model.GameState
import com.lukman.katakati.game.model.Rank
import com.lukman.katakati.game.model.Suit

/**
 * Builds the copy of the game that is sent to one player's phone in a hotspot / Wi-Fi game.
 *
 * Secret information never leaves the host phone: other players' hands and the draw pile are
 * replaced by placeholder cards (only their number is kept). The receiving phone sees itself as
 * the only local player; everybody else is "remote" (or a computer).
 */
object Redaction {
    /** Stand-in for a card the receiver is not allowed to know. It is never shown face-up. */
    val HIDDEN: Card = Card(Rank.TWO, Suit.CLUBS)

    fun forSeat(state: GameState, seat: Int): GameState = state.copy(
        players = state.players.mapIndexed { i, p ->
            if (i == seat) {
                p.copy(isRemote = false, isComputer = false)
            } else {
                p.copy(hand = List(p.hand.size) { HIDDEN }, isRemote = !p.isComputer)
            }
        },
        drawPile = List(state.drawPile.size) { HIDDEN },
    )

    /** The drawn card is turned face-up on the table, so every player may see it. */
    @Suppress("UNUSED_PARAMETER")
    fun drawnFor(drawn: Card?, mover: Int, seat: Int): Card? = drawn
}
