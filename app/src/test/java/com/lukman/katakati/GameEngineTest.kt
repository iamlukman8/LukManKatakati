package com.lukman.katakati

import com.lukman.katakati.game.engine.ComputerPlayer
import com.lukman.katakati.game.engine.GameEngine
import com.lukman.katakati.game.engine.IllegalMoveException
import com.lukman.katakati.game.engine.MoveError
import com.lukman.katakati.game.engine.Scoring
import com.lukman.katakati.game.model.Card
import com.lukman.katakati.game.model.Deck
import com.lukman.katakati.game.model.GamePhase
import com.lukman.katakati.game.model.GameState
import com.lukman.katakati.game.model.PlayerSetup
import com.lukman.katakati.game.model.Rank
import com.lukman.katakati.game.model.Suit
import com.lukman.katakati.game.stats.GameRecord
import com.lukman.katakati.game.stats.RecordPlayer
import com.lukman.katakati.game.stats.StatsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import kotlin.random.Random

class GameEngineTest {

    private fun setups(n: Int) = List(n) { PlayerSetup("P${it + 1}", isComputer = it > 0) }

    private fun allCards(state: GameState): List<Card> =
        state.players.flatMap { it.hand + it.captured } + state.table + state.drawPile

    @Test
    fun deckHas52UniqueCards() {
        val deck = Deck.standard()
        assertEquals(52, deck.size)
        assertEquals(52, deck.map { it.id }.toSet().size)
    }

    @Test
    fun dealingMatchesRulesForEveryPlayerCount() {
        val expectedHand = mapOf(2 to 12, 3 to 8, 4 to 6)
        for ((n, per) in expectedHand) {
            val state = GameEngine.newGame(setups(n), Random(n))
            state.players.forEach { assertEquals(per, it.hand.size) }
            assertEquals(4, state.table.size)
            assertEquals(52 - per * n - 4, state.drawPile.size)
            assertEquals(52, allCards(state).toSet().size)
            assertEquals(GamePhase.PLAYING, state.phase)
            assertEquals(0, state.currentPlayer)
        }
    }

    @Test
    fun cutCardIsShownAndPutAtTheBottomOfTheDrawPile() {
        for (n in 2..4) {
            repeat(20) { seed ->
                val state = GameEngine.newGame(setups(n), Random(seed * 7 + n))
                val cut = state.cutCard!!
                assertEquals(cut, state.drawPile.last())
                assertTrue(state.players.none { cut in it.hand })
                assertFalse(cut in state.table)
                assertEquals(52, allCards(state).toSet().size)
                assertEquals(GameEngine.drawPileSize(n), state.drawPile.size)
                assertEquals((state.roundStarter - 1 + n) % n, state.dealer)
            }
        }
    }

    @Test
    fun cutCardIsTheLastCardTurnedOverInTheRound() {
        var state = GameEngine.newGame(setups(3), Random(77))
        val cut = state.cutCard!!
        var lastDrawn: Card? = null
        while (state.phase == GamePhase.PLAYING) {
            assertEquals(cut, state.cutCardInPile)
            val p = state.currentPlayer
            val r = GameEngine.play(state, p, ComputerPlayer.chooseCard(state, p, random = Random(state.totalMoveCount)))
            if (r.drawn != null) lastDrawn = r.drawn
            state = r.after
        }
        assertEquals(cut, lastDrawn)
        assertEquals(null, state.cutCardInPile)
    }

    @Test
    fun everyNewRoundHasANewCutCard() {
        var state = GameEngine.newGame(setups(2), Random(3))
        while (state.phase == GamePhase.PLAYING) {
            state = GameEngine.play(state, state.currentPlayer, state.current.hand.first()).after
        }
        if (state.phase == GamePhase.ROUND_OVER) {
            val next = GameEngine.nextRound(state, Random(4))
            assertEquals(next.cutCard, next.drawPile.last())
            assertEquals(0, next.dealer) // round 2 is started by seat 1, so seat 0 deals
        }
    }

    @Test
    fun scoringTableIsExact() {
        fun pts(r: Rank, s: Suit) = Scoring.pointsFor(Card(r, s))
        assertEquals(10, pts(Rank.ACE, Suit.SPADES))
        assertEquals(1, pts(Rank.ACE, Suit.HEARTS))
        assertEquals(1, pts(Rank.ACE, Suit.DIAMONDS))
        assertEquals(0, pts(Rank.ACE, Suit.CLUBS))
        for (r in listOf(Rank.JACK, Rank.QUEEN, Rank.KING)) {
            assertEquals(10, pts(r, Suit.HEARTS))
            assertEquals(10, pts(r, Suit.DIAMONDS))
            assertEquals(0, pts(r, Suit.SPADES))
            assertEquals(0, pts(r, Suit.CLUBS))
        }
        // Red 2–10 score their number, black 2–10 nothing.
        for (r in Rank.entries.filter { it.order in 2..10 }) {
            assertEquals(r.order, pts(r, Suit.HEARTS))
            assertEquals(r.order, pts(r, Suit.DIAMONDS))
            assertEquals(0, pts(r, Suit.SPADES))
            assertEquals(0, pts(r, Suit.CLUBS))
        }
        assertEquals(Scoring.POINTS_PER_DECK, Scoring.points(Deck.standard()))
        assertEquals(180, Scoring.POINTS_PER_DECK)
    }

    @Test
    fun onlyPointsAboveTheQuotaCount() {
        assertEquals(90, Scoring.roundQuota(2))
        assertEquals(60, Scoring.roundQuota(3))
        assertEquals(45, Scoring.roundQuota(4))
        assertEquals(20, Scoring.roundScore(110, 2))
        assertEquals(0, Scoring.roundScore(80, 2))
        assertEquals(0, Scoring.roundScore(90, 2))
        assertEquals(5, Scoring.roundScore(65, 3))
        assertEquals(15, Scoring.roundScore(60, 4))
    }

    private fun c(rank: Rank, suit: Suit) = Card(rank, suit)

    private fun customState(hand0: List<Card>, hand1: List<Card>, table: List<Card>, pile: List<Card>): GameState {
        val base = GameEngine.newGame(setups(2), Random(1))
        return base.copy(
            players = listOf(
                base.players[0].copy(hand = hand0, captured = emptyList()),
                base.players[1].copy(hand = hand1, captured = emptyList()),
            ),
            table = table,
            drawPile = pile,
            currentPlayer = 0,
            cutCard = null,
        )
    }

    @Test
    fun aCardOnlyCollectsCardsOfItsOwnColour() {
        val state = customState(
            hand0 = listOf(c(Rank.SEVEN, Suit.SPADES), c(Rank.TWO, Suit.CLUBS)),
            hand1 = listOf(c(Rank.THREE, Suit.CLUBS)),
            table = listOf(c(Rank.SEVEN, Suit.HEARTS), c(Rank.KING, Suit.HEARTS), c(Rank.SEVEN, Suit.CLUBS), c(Rank.FOUR, Suit.CLUBS)),
            pile = listOf(c(Rank.NINE, Suit.HEARTS), c(Rank.TEN, Suit.HEARTS)),
        )
        // Black 7♠ takes the black 7♣ but NOT the red 7♥.
        val result = GameEngine.play(state, 0, c(Rank.SEVEN, Suit.SPADES))
        assertEquals(listOf(c(Rank.SEVEN, Suit.CLUBS)), result.captured)
        assertEquals(2, result.after.players[0].captured.size)
        // The drawn 9♥ matches nothing, so it stays face-up in the center (NOT in the hand).
        assertEquals(c(Rank.NINE, Suit.HEARTS), result.drawn)
        assertTrue(result.drawnCaptured.isEmpty())
        assertEquals(
            listOf(c(Rank.SEVEN, Suit.HEARTS), c(Rank.KING, Suit.HEARTS), c(Rank.FOUR, Suit.CLUBS), c(Rank.NINE, Suit.HEARTS)),
            result.after.table,
        )
        assertEquals(listOf(c(Rank.TWO, Suit.CLUBS)), result.after.players[0].hand)
        assertEquals(1, result.after.drawPile.size)
        assertEquals(1, result.after.currentPlayer)
    }

    @Test
    fun redTakesRedAndLeavesTheBlackOne() {
        val state = customState(
            hand0 = listOf(c(Rank.QUEEN, Suit.HEARTS), c(Rank.TWO, Suit.CLUBS)),
            hand1 = listOf(c(Rank.THREE, Suit.CLUBS)),
            table = listOf(c(Rank.QUEEN, Suit.DIAMONDS), c(Rank.QUEEN, Suit.SPADES)),
            pile = listOf(c(Rank.FIVE, Suit.CLUBS)),
        )
        val result = GameEngine.play(state, 0, c(Rank.QUEEN, Suit.HEARTS))
        assertEquals(listOf(c(Rank.QUEEN, Suit.DIAMONDS)), result.captured)
        assertTrue(c(Rank.QUEEN, Suit.SPADES) in result.after.table)
    }

    @Test
    fun aRedCardDoesNotTakeABlackCardAlone() {
        val state = customState(
            hand0 = listOf(c(Rank.KING, Suit.HEARTS), c(Rank.TWO, Suit.CLUBS)),
            hand1 = listOf(c(Rank.THREE, Suit.CLUBS)),
            table = listOf(c(Rank.KING, Suit.CLUBS)),
            pile = listOf(c(Rank.FIVE, Suit.CLUBS)),
        )
        val result = GameEngine.play(state, 0, c(Rank.KING, Suit.HEARTS))
        assertFalse(result.isCapture)
        assertEquals(listOf(c(Rank.KING, Suit.CLUBS), c(Rank.KING, Suit.HEARTS), c(Rank.FIVE, Suit.CLUBS)), result.after.table)
    }

    @Test
    fun completingAllFourTakesAllFourWhateverTheColour() {
        val state = customState(
            hand0 = listOf(c(Rank.JACK, Suit.HEARTS), c(Rank.TWO, Suit.CLUBS)),
            hand1 = listOf(c(Rank.THREE, Suit.CLUBS)),
            table = listOf(c(Rank.JACK, Suit.SPADES), c(Rank.JACK, Suit.CLUBS), c(Rank.JACK, Suit.DIAMONDS), c(Rank.SIX, Suit.CLUBS)),
            pile = listOf(c(Rank.FIVE, Suit.CLUBS)),
        )
        val result = GameEngine.play(state, 0, c(Rank.JACK, Suit.HEARTS))
        assertEquals(3, result.captured.size)
        assertEquals(4, result.playCollected.size)
        assertEquals(20, result.pointsGained) // J♥ + J♦
        assertEquals(listOf(c(Rank.SIX, Suit.CLUBS), c(Rank.FIVE, Suit.CLUBS)), result.after.table)
    }

    @Test
    fun drawnCardFollowsTheSameColourRule() {
        val state = customState(
            hand0 = listOf(c(Rank.TWO, Suit.CLUBS), c(Rank.SIX, Suit.CLUBS)),
            hand1 = listOf(c(Rank.THREE, Suit.CLUBS)),
            table = listOf(c(Rank.KING, Suit.HEARTS), c(Rank.FOUR, Suit.CLUBS), c(Rank.FOUR, Suit.HEARTS)),
            pile = listOf(c(Rank.FOUR, Suit.DIAMONDS), c(Rank.TEN, Suit.HEARTS)),
        )
        val result = GameEngine.play(state, 0, c(Rank.TWO, Suit.CLUBS))
        assertFalse(result.isCapture)
        // Red 4♦ takes the red 4♥ only; the black 4♣ stays.
        assertEquals(listOf(c(Rank.FOUR, Suit.HEARTS)), result.drawnCaptured)
        assertEquals(setOf(c(Rank.FOUR, Suit.HEARTS), c(Rank.FOUR, Suit.DIAMONDS)), result.after.players[0].captured.toSet())
        assertEquals(8, result.pointsGained)
        assertEquals(listOf(c(Rank.KING, Suit.HEARTS), c(Rank.FOUR, Suit.CLUBS), c(Rank.TWO, Suit.CLUBS)), result.after.table)
    }

    @Test
    fun drawnCardCanCollectTheCardJustPlayed() {
        val state = customState(
            hand0 = listOf(c(Rank.KING, Suit.DIAMONDS), c(Rank.SIX, Suit.CLUBS)),
            hand1 = listOf(c(Rank.THREE, Suit.CLUBS)),
            table = listOf(c(Rank.FIVE, Suit.HEARTS)),
            pile = listOf(c(Rank.KING, Suit.HEARTS)),
        )
        val result = GameEngine.play(state, 0, c(Rank.KING, Suit.DIAMONDS))
        assertFalse(result.isCapture)
        assertEquals(listOf(c(Rank.KING, Suit.DIAMONDS)), result.drawnCaptured)
        assertEquals(20, result.pointsGained)
        assertEquals(listOf(c(Rank.FIVE, Suit.HEARTS)), result.after.table)
    }

    @Test
    fun bothThePlayAndTheDrawCanCollectInOneTurn() {
        val state = customState(
            hand0 = listOf(c(Rank.QUEEN, Suit.HEARTS), c(Rank.SIX, Suit.CLUBS)),
            hand1 = listOf(c(Rank.THREE, Suit.CLUBS)),
            table = listOf(c(Rank.QUEEN, Suit.DIAMONDS), c(Rank.ACE, Suit.CLUBS)),
            pile = listOf(c(Rank.ACE, Suit.SPADES)),
        )
        val result = GameEngine.play(state, 0, c(Rank.QUEEN, Suit.HEARTS))
        assertEquals(listOf(c(Rank.QUEEN, Suit.DIAMONDS)), result.captured)
        assertEquals(listOf(c(Rank.ACE, Suit.CLUBS)), result.drawnCaptured)
        assertEquals(4, result.collected.size)
        assertEquals(30, result.pointsGained) // Q♥ 10 + Q♦ 10 + A♠ 10
        assertTrue(result.after.table.isEmpty())
    }

    @Test
    fun noMatchLeavesCardInCenterAndStillDraws() {
        val state = customState(
            hand0 = listOf(c(Rank.QUEEN, Suit.HEARTS)),
            hand1 = listOf(c(Rank.THREE, Suit.CLUBS)),
            table = listOf(c(Rank.SEVEN, Suit.HEARTS)),
            pile = listOf(c(Rank.NINE, Suit.HEARTS)),
        )
        val result = GameEngine.play(state, 0, c(Rank.QUEEN, Suit.HEARTS))
        assertFalse(result.isCapture)
        assertEquals(listOf(c(Rank.SEVEN, Suit.HEARTS), c(Rank.QUEEN, Suit.HEARTS), c(Rank.NINE, Suit.HEARTS)), result.after.table)
        assertTrue(result.after.players[0].hand.isEmpty())
        assertTrue(result.after.drawPile.isEmpty())
    }

    @Test
    fun illegalMovesAreRejected() {
        val state = GameEngine.newGame(setups(3), Random(5))
        val notMine = state.players[1].hand.first()
        try {
            GameEngine.play(state, 0, notMine)
            fail("Expected exception")
        } catch (e: IllegalMoveException) {
            assertEquals(MoveError.CARD_NOT_IN_HAND, e.error)
        }
        try {
            GameEngine.play(state, 1, notMine)
            fail("Expected exception")
        } catch (e: IllegalMoveException) {
            assertEquals(MoveError.NOT_YOUR_TURN, e.error)
        }
    }

    @Test
    fun fullRoundConservesCardsAndPoints() {
        for (n in 2..4) {
            repeat(30) { seed ->
                var state = GameEngine.newGame(setups(n), Random(seed * 31 + n))
                var moves = 0
                while (state.phase == GamePhase.PLAYING) {
                    val p = state.currentPlayer
                    val card = ComputerPlayer.chooseCard(state, p, random = Random(moves))
                    val sizeBefore = state.players[p].hand.size
                    val pileBefore = state.drawPile.size
                    val r = GameEngine.play(state, p, card)
                    // The hand always shrinks by one: the drawn card goes to the center or the collection.
                    assertEquals(sizeBefore - 1, r.after.players[p].hand.size)
                    if (pileBefore > 0) {
                        assertEquals(pileBefore - 1, r.after.drawPile.size)
                        val drawn = r.drawn!!
                        assertFalse(drawn in r.after.players[p].hand)
                        assertTrue(drawn in r.after.table || drawn in r.after.players[p].captured)
                    } else {
                        assertNull(r.drawn)
                    }
                    // Everything a card collected is gone from the table.
                    assertTrue(r.collected.none { it in r.after.table })
                    assertEquals(52, allCards(r.after).toSet().size)
                    assertEquals(52, allCards(r.after).size)
                    // No two center cards of the same rank can appear because of a play.
                    state = r.after
                    moves++
                }
                // Every player plays all dealt cards; the 24 draw-pile cards are turned over on the way.
                assertEquals(GameEngine.cardsPerPlayer(n) * n, moves)
                assertTrue(state.drawPile.isEmpty())
                val summary = state.rounds.last()
                val leftoverPoints = Scoring.points(state.table)
                assertEquals(180, summary.collectedPoints.sum() + leftoverPoints)
                assertEquals(summary.leftoverTableCards, state.table.size)
                assertEquals(Scoring.roundQuota(n), summary.quota)
                // Only what is above the quota is added to the totals.
                assertEquals(summary.collectedPoints.map { Scoring.roundScore(it, n) }, summary.points)
            }
        }
    }

    @Test
    fun cumulativeScoresUntilSixtyAndWinnerDetected() {
        var state = GameEngine.newGame(setups(2), Random(99))
        var rounds = 0
        while (state.phase != GamePhase.GAME_OVER && rounds < 200) {
            while (state.phase == GamePhase.PLAYING) {
                val card = ComputerPlayer.chooseCard(state, state.currentPlayer, random = Random(state.totalMoveCount))
                state = GameEngine.play(state, state.currentPlayer, card).after
            }
            rounds++
            val totals = state.players.map { it.totalScore }
            assertEquals(state.rounds.map { it.points }.fold(List(2) { 0 }) { acc, pts -> acc.zip(pts) { a, b -> a + b } }, totals)
            if (state.phase == GamePhase.ROUND_OVER) {
                state = GameEngine.nextRound(state, Random(rounds))
                assertEquals((state.rounds.size) % 2, state.roundStarter)
                assertEquals(state.roundStarter, state.currentPlayer)
                assertTrue(state.players.all { it.captured.isEmpty() })
            }
        }
        assertEquals(GamePhase.GAME_OVER, state.phase)
        val winner = state.winnerIndex!!
        assertTrue(state.players[winner].totalScore >= 60)
        assertTrue(state.players.indices.filter { it != winner }.all { state.players[it].totalScore < state.players[winner].totalScore })
    }

    @Test
    fun tiesAtTheTopForceAnotherRound() {
        assertNull(GameEngine.determineWinner(listOf(60, 60)))
        assertEquals(1, GameEngine.determineWinner(listOf(61, 64, 12)))
        assertNull(GameEngine.determineWinner(listOf(59, 40)))
        assertEquals(0, GameEngine.determineWinner(listOf(60, 59)))
    }

    @Test
    fun computerPrefersValuableCapture() {
        val state = customState(
            hand0 = listOf(c(Rank.TWO, Suit.CLUBS), c(Rank.KING, Suit.SPADES), c(Rank.KING, Suit.HEARTS)),
            hand1 = listOf(c(Rank.THREE, Suit.CLUBS)),
            table = listOf(c(Rank.TWO, Suit.HEARTS), c(Rank.KING, Suit.DIAMONDS)),
            pile = emptyList(),
        )
        assertEquals(c(Rank.KING, Suit.HEARTS), ComputerPlayer.chooseCard(state, 0, random = Random(1)))
    }

    @Test
    fun statsAreComputedFromHistory() {
        val a = RecordPlayer("রহিম", false, 62, listOf(30, 32))
        val b = RecordPlayer("করিম", false, 40, listOf(20, 20))
        val records = listOf(
            GameRecord(1, 1, 10, listOf(a, b), winnerIndex = 0),
            GameRecord(2, 11, 20, listOf(a.copy(finalScore = 10, roundScores = listOf(10)), b.copy(finalScore = 61, roundScores = listOf(61))), winnerIndex = 1),
            GameRecord(3, 21, 30, listOf(a, b), winnerIndex = 0),
        )
        val stats = StatsCalculator.playerStats(records)
        val rahim = stats.first { it.name == "রহিম" }
        assertEquals("রহিম", stats.first().name)
        assertEquals(3, rahim.gamesPlayed)
        assertEquals(2, rahim.wins)
        assertEquals(1, rahim.losses)
        assertEquals(67, rahim.winRate)
        assertEquals(1, rahim.currentStreak)
        assertEquals(32, rahim.bestRoundScore)
        val overall = StatsCalculator.overall(records)
        assertEquals(61, overall.bestRoundScore)
        assertEquals("করিম", overall.bestRoundPlayer)
    }
}
