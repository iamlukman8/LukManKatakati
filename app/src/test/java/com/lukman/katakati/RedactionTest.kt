package com.lukman.katakati

import com.lukman.katakati.game.engine.ComputerPlayer
import com.lukman.katakati.game.engine.GameEngine
import com.lukman.katakati.game.engine.Redaction
import com.lukman.katakati.game.model.GamePhase
import com.lukman.katakati.game.model.PlayerSetup
import com.lukman.katakati.ui.game.GameUiState
import com.lukman.katakati.ui.game.buildTableView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** The copy of the game sent to another phone must never contain secret cards. */
class RedactionTest {

    @Test
    fun otherHandsAndDrawPileAreNeverSent() {
        val setups = listOf(PlayerSetup("Host"), PlayerSetup("Rina", isRemote = true), PlayerSetup("Computer 1", isComputer = true))
        var state = GameEngine.newGame(setups, Random(8))
        while (state.phase == GamePhase.PLAYING) {
            for (seat in state.players.indices) {
                val sent = Redaction.forSeat(state, seat)
                // own hand is real, everything secret is a placeholder of the right size
                assertEquals(state.players[seat].hand, sent.players[seat].hand)
                for (other in state.players.indices.filter { it != seat }) {
                    assertEquals(state.players[other].hand.size, sent.players[other].hand.size)
                    assertTrue(sent.players[other].hand.all { it == Redaction.HIDDEN })
                }
                assertEquals(state.drawPile.size, sent.drawPile.size)
                assertTrue(sent.drawPile.all { it == Redaction.HIDDEN })
                // public information is kept
                assertEquals(state.table, sent.table)
                assertEquals(state.players.map { it.captured }, sent.players.map { it.captured })
                // the receiving phone is the only local player there
                assertEquals(1, sent.localHumanCount)
                assertFalse(sent.players[seat].isRemote)
                // and its table view adds up
                val view = buildTableView(GameUiState(loading = false, game = sent, viewerIndex = seat))!!
                assertEquals(52, view.tableCards.size + view.drawPileCount + view.handCounts.sum() + view.capturedCounts.sum())
            }
            val p = state.currentPlayer
            val r = GameEngine.play(state, p, ComputerPlayer.chooseCard(state, p, random = Random(state.totalMoveCount)))
            for (seat in state.players.indices) {
                val drawn = Redaction.drawnFor(r.drawn, p, seat)
                // The drawn card is turned face-up on the table, so everyone may see it.
                assertEquals(r.drawn, drawn)
            }
            state = r.after
        }
    }
}
