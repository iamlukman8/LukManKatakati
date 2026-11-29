package com.lukman.katakati

import com.lukman.katakati.game.engine.ComputerPlayer
import com.lukman.katakati.game.engine.GameEngine
import com.lukman.katakati.game.model.GamePhase
import com.lukman.katakati.game.model.PlayerSetup
import com.lukman.katakati.ui.game.GameUiState
import com.lukman.katakati.ui.game.MoveAnimation
import com.lukman.katakati.ui.game.MoveStage
import com.lukman.katakati.ui.game.buildTableView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Checks that what the table shows during each animation stage always adds up to 52 cards. */
class TableViewTest {

    @Test
    fun everyAnimationStageShowsConsistentCards() {
        for (n in 2..4) {
            val setups = List(n) { PlayerSetup("P$it", isComputer = it > 0) }
            var game = GameEngine.newGame(setups, Random(n * 7))
            var id = 0L
            while (game.phase == GamePhase.PLAYING) {
                val p = game.currentPlayer
                val card = ComputerPlayer.chooseCard(game, p, random = Random(id))
                val r = GameEngine.play(game, p, card)
                for (stage in MoveStage.entries) {
                    if (stage == MoveStage.COLLECTING && !r.isCapture) continue
                    if ((stage == MoveStage.DRAWING || stage == MoveStage.DRAW_REVEAL) && r.drawn == null) continue
                    if (stage == MoveStage.DRAW_COLLECTING && !r.isDrawCapture) continue
                    val anim = MoveAnimation(++id, p, card, r.captured, r.drawn, game.table, stage, fromViewerHand = p == 0, drawnCaptured = r.drawnCaptured)
                    val view = buildTableView(GameUiState(loading = false, game = r.after, viewerIndex = 0, animation = anim))!!

                    assertTrue(view.handCounts.all { it >= 0 })
                    assertTrue(view.capturedCounts.all { it >= 0 })
                    val shown = view.tableCards.size + view.drawPileCount + view.handCounts.sum() + view.capturedCounts.sum()
                    val inFlight = when (stage) {
                        MoveStage.COLLECTING -> anim.collected.size
                        MoveStage.DRAW_COLLECTING -> anim.drawCollected.size
                        else -> 0
                    }
                    assertEquals("n=$n stage=$stage", 52 - inFlight, shown)

                    when (stage) {
                        MoveStage.PLACING -> {
                            assertTrue(card in view.tableCards)
                            assertTrue(card.id in view.hiddenTableIds)
                        }
                        MoveStage.REVEAL -> {
                            assertTrue(card in view.tableCards)
                            assertEquals(anim.collected.map { it.id }.toSet(), view.highlightedTableIds)
                        }
                        MoveStage.COLLECTING -> assertFalse(card in view.tableCards)
                        MoveStage.DRAWING -> {
                            assertTrue(r.drawn!! in view.tableCards)
                            assertTrue(r.drawn!!.id in view.hiddenTableIds)
                        }
                        MoveStage.DRAW_REVEAL -> {
                            assertTrue(r.drawn!! in view.tableCards)
                            assertEquals(anim.drawCollected.map { it.id }.toSet(), view.highlightedTableIds)
                        }
                        MoveStage.DRAW_COLLECTING -> assertFalse(r.drawn!! in view.tableCards)
                    }
                    // The drawn card never appears in anyone's hand, and the viewer only sees their own cards.
                    assertFalse(r.drawn != null && r.drawn in view.handCards)
                    assertEquals(r.after.players[0].hand.sortedBy { it.id }, view.handCards.sortedBy { it.id })
                }
                game = r.after
            }
        }
    }

    @Test
    fun hintsOnlyWhenItIsTheViewersTurn() {
        val game = GameEngine.newGame(listOf(PlayerSetup("A"), PlayerSetup("B", true)), Random(11))
        val myTurn = buildTableView(GameUiState(loading = false, game = game, viewerIndex = 0))!!
        assertTrue(myTurn.inputEnabled)
        assertEquals(GameEngine.capturingCards(game, 0).map { it.id }.toSet(), myTurn.hintIds)
        val theirTurn = buildTableView(GameUiState(loading = false, game = game.copy(currentPlayer = 1), viewerIndex = 0))!!
        assertFalse(theirTurn.inputEnabled)
        assertTrue(theirTurn.hintIds.isEmpty())
    }

    @Test
    fun passAndPlayHidesHandsUntilHandoff() {
        val game = GameEngine.newGame(listOf(PlayerSetup("A"), PlayerSetup("B")), Random(5))
        val waiting = buildTableView(GameUiState(loading = false, game = game, viewerIndex = 0, awaitingHandoff = true))!!
        assertFalse(waiting.handFaceUp)
        val ready = buildTableView(GameUiState(loading = false, game = game, viewerIndex = 0))!!
        assertTrue(ready.handFaceUp)
        val otherTurn = buildTableView(GameUiState(loading = false, game = game.copy(currentPlayer = 1), viewerIndex = 0))!!
        assertFalse(otherTurn.handFaceUp)
    }
}
