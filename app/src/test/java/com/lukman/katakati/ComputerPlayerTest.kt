package com.lukman.katakati

import com.lukman.katakati.game.engine.AiView
import com.lukman.katakati.game.engine.ComputerPlayer
import com.lukman.katakati.game.engine.GameEngine
import com.lukman.katakati.game.engine.Scoring
import com.lukman.katakati.game.model.AiDifficulty
import com.lukman.katakati.game.model.Card
import com.lukman.katakati.game.model.GamePhase
import com.lukman.katakati.game.model.GameState
import com.lukman.katakati.game.model.PlayerSetup
import com.lukman.katakati.game.model.Rank
import com.lukman.katakati.game.model.Suit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ComputerPlayerTest {

    private fun c(rank: Rank, suit: Suit) = Card(rank, suit)

    private fun state(hand: List<Card>, table: List<Card>, opponentHand: List<Card>, pile: List<Card>): GameState {
        val base = GameEngine.newGame(listOf(PlayerSetup("You"), PlayerSetup("Computer 1", isComputer = true)), Random(1))
        return base.copy(
            players = listOf(
                base.players[0].copy(hand = opponentHand, captured = emptyList()),
                base.players[1].copy(hand = hand, captured = emptyList()),
            ),
            table = table,
            drawPile = pile,
            currentPlayer = 1,
            cutCard = null,
        )
    }

    @Test
    fun everyLevelPlaysFullLegalGames() {
        for (level in AiDifficulty.entries) {
            for (n in 2..4) {
                val setups = listOf(PlayerSetup("You")) + (1 until n).map { PlayerSetup("Computer $it", isComputer = true) }
                var s = GameEngine.newGame(setups, Random(n), difficulty = level)
                var rounds = 0
                while (s.phase != GamePhase.GAME_OVER && rounds < 60) {
                    while (s.phase == GamePhase.PLAYING) {
                        val p = s.currentPlayer
                        val card = ComputerPlayer.chooseCard(s, p, random = Random(s.totalMoveCount))
                        assertTrue(card in s.players[p].hand)
                        s = GameEngine.play(s, p, card).after
                    }
                    if (s.phase == GamePhase.ROUND_OVER) {
                        s = GameEngine.nextRound(s, Random(rounds))
                        rounds++
                    }
                }
                assertEquals(GamePhase.GAME_OVER, s.phase)
                assertEquals(level, s.difficulty)
            }
        }
    }

    @Test
    fun aiNeverUsesHiddenInformation() {
        // Same public situation, different secret cards (opponent hand + draw pile swapped around).
        val hand = listOf(c(Rank.KING, Suit.HEARTS), c(Rank.FOUR, Suit.CLUBS), c(Rank.NINE, Suit.SPADES))
        val table = listOf(c(Rank.SEVEN, Suit.HEARTS), c(Rank.TWO, Suit.DIAMONDS))
        val used = (hand + table).toSet()
        val rest = com.lukman.katakati.game.model.Deck.standard().filter { it !in used }
        for (level in AiDifficulty.entries) {
            val choices = (0 until 20).map { seed ->
                val shuffled = rest.shuffled(Random(seed))
                val s = state(hand, table, opponentHand = shuffled.take(3), pile = shuffled.drop(3))
                ComputerPlayer.chooseCard(s, 1, level, Random(42))
            }.toSet()
            assertEquals("$level must decide the same way whatever the hidden cards are", 1, choices.size)
        }
    }

    @Test
    fun allLevelsTakeAValuableCapture() {
        val s = state(
            hand = listOf(c(Rank.TWO, Suit.CLUBS), c(Rank.KING, Suit.SPADES), c(Rank.KING, Suit.HEARTS)),
            table = listOf(c(Rank.FIVE, Suit.HEARTS), c(Rank.KING, Suit.DIAMONDS)),
            opponentHand = listOf(c(Rank.THREE, Suit.CLUBS)),
            pile = emptyList(),
        )
        for (level in listOf(AiDifficulty.MEDIUM, AiDifficulty.HARD)) {
            assertEquals(c(Rank.KING, Suit.HEARTS), ComputerPlayer.chooseCard(s, 1, level, Random(1)))
        }
        val easy = ComputerPlayer.chooseCard(s, 1, AiDifficulty.EASY, Random(1))
        assertEquals(Rank.KING, easy.rank)
    }

    @Test
    fun noLevelWastesAGoodCardWhenAWorthlessOneCanBePlayed() {
        val s = state(
            hand = listOf(c(Rank.QUEEN, Suit.DIAMONDS), c(Rank.ACE, Suit.SPADES), c(Rank.SIX, Suit.CLUBS)),
            table = listOf(c(Rank.TWO, Suit.HEARTS), c(Rank.NINE, Suit.DIAMONDS)),
            opponentHand = listOf(c(Rank.THREE, Suit.CLUBS), c(Rank.QUEEN, Suit.HEARTS)),
            pile = listOf(c(Rank.FIVE, Suit.CLUBS)),
        )
        for (level in AiDifficulty.entries) {
            repeat(10) { seed ->
                val card = ComputerPlayer.chooseCard(s, 1, level, Random(seed))
                assertEquals("$level", 0, Scoring.pointsFor(card))
            }
        }
    }

    @Test
    fun hardThrowsAwayDeadCardsFirst() {
        // All other eights are already collected, so 8♥ can never be collected by anyone.
        val base = state(
            hand = listOf(c(Rank.EIGHT, Suit.HEARTS), c(Rank.THREE, Suit.SPADES)),
            table = listOf(c(Rank.TEN, Suit.CLUBS)),
            opponentHand = listOf(c(Rank.FOUR, Suit.CLUBS), c(Rank.FIVE, Suit.CLUBS)),
            pile = listOf(c(Rank.THREE, Suit.HEARTS), c(Rank.SIX, Suit.CLUBS)),
        )
        val players = base.players.toMutableList()
        players[0] = players[0].copy(captured = listOf(c(Rank.EIGHT, Suit.SPADES), c(Rank.EIGHT, Suit.CLUBS), c(Rank.EIGHT, Suit.DIAMONDS)))
        val s = base.copy(players = players)
        assertEquals(c(Rank.EIGHT, Suit.HEARTS), ComputerPlayer.chooseCard(s, 1, AiDifficulty.HARD, Random(3)))
    }

    @Test
    fun hardAvoidsHelpingOpponentsBankValuableCards() {
        // Dropping K♠ would let anyone holding K♥/K♦ bank 10 points; dropping 7♣ is safer
        // because both red sevens are worth nothing.
        val s = state(
            hand = listOf(c(Rank.KING, Suit.SPADES), c(Rank.SEVEN, Suit.CLUBS)),
            table = listOf(c(Rank.TWO, Suit.CLUBS)),
            opponentHand = List(6) { c(Rank.THREE, Suit.entries[it % 4]) },
            pile = emptyList(),
        )
        assertEquals(c(Rank.SEVEN, Suit.CLUBS), ComputerPlayer.chooseCard(s, 1, AiDifficulty.HARD, Random(9)))
    }

    @Test
    fun cutCardIsPublicKnowledgeForTheAi() {
        val cut = c(Rank.KING, Suit.HEARTS)
        val s = state(
            hand = listOf(c(Rank.KING, Suit.SPADES), c(Rank.FOUR, Suit.CLUBS)),
            table = listOf(c(Rank.TWO, Suit.CLUBS)),
            opponentHand = listOf(c(Rank.THREE, Suit.CLUBS), c(Rank.FIVE, Suit.CLUBS)),
            pile = listOf(cut),
        ).copy(cutCard = cut)
        val view = AiView.of(s, 1)
        assertEquals(cut, view.cutCard)
        assertTrue(view.nextDrawIsCutCard)
        assertTrue(cut !in view.unseen)
        // Dropping K♠ means the known K♥ will be turned over onto it: 10 points for sure.
        assertEquals(10.0, ComputerPlayer.expectedFlipPoints(view, listOf(c(Rank.TWO, Suit.CLUBS), c(Rank.KING, Suit.SPADES))), 1e-9)
        assertEquals(0.0, ComputerPlayer.expectedFlipPoints(view, listOf(c(Rank.TWO, Suit.CLUBS), c(Rank.FOUR, Suit.CLUBS))), 1e-9)
        // So Hard drops K♠ to collect K♥ with its own draw.
        assertEquals(c(Rank.KING, Suit.SPADES), ComputerPlayer.chooseCard(s, 1, AiDifficulty.HARD, Random(5)))
    }

    @Test
    fun aStaleCutCardIsIgnored() {
        val s = state(
            hand = listOf(c(Rank.KING, Suit.SPADES)),
            table = emptyList(),
            opponentHand = listOf(c(Rank.THREE, Suit.CLUBS)),
            pile = listOf(c(Rank.FIVE, Suit.CLUBS)),
        ).copy(cutCard = c(Rank.KING, Suit.HEARTS))
        assertEquals(null, AiView.of(s, 1).cutCard)
    }

    @Test
    fun probabilityEstimateIsSane() {
        val s = state(
            hand = listOf(c(Rank.KING, Suit.SPADES)),
            table = emptyList(),
            opponentHand = List(12) { Card(Rank.entries[it % 13], Suit.CLUBS) },
            pile = emptyList(),
        )
        val view = AiView.of(s, 1)
        val p = ComputerPlayer.probabilityOpponentHolds(view, Rank.KING)
        assertTrue(p in 0.0..1.0)
    }
}
