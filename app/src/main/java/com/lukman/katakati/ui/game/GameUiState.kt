package com.lukman.katakati.ui.game

import com.lukman.katakati.data.AppSettings
import com.lukman.katakati.game.engine.GameEngine
import com.lukman.katakati.game.engine.Scoring
import com.lukman.katakati.game.model.Card
import com.lukman.katakati.game.model.Deck
import com.lukman.katakati.game.model.GamePhase
import com.lukman.katakati.game.model.GameState
import kotlinx.coroutines.flow.StateFlow

/** Stages of the animation shown for one move. */
enum class MoveStage {
    /** The played card travels from the player to the center. */
    PLACING,

    /** The card is on the table; matching cards glow. */
    REVEAL,

    /** Matching cards travel to the player who collected them. */
    COLLECTING,

    /** The mandatory card is drawn from the pile. */
    DRAWING,
}

data class MoveAnimation(
    val id: Long,
    val playerIndex: Int,
    val played: Card,
    val captured: List<Card>,
    val drawn: Card?,
    val tableBefore: List<Card>,
    val stage: MoveStage,
    /** True when the card left from the face-up hand at the bottom of the screen. */
    val fromViewerHand: Boolean,
) {
    val isCapture: Boolean get() = captured.isNotEmpty()
    val collected: List<Card> get() = if (isCapture) captured + played else emptyList()
}

/** Short message shown over the table after a capture. */
data class CaptureEvent(
    val id: Long,
    val playerName: String,
    val cards: Int,
    val points: Int,
)

enum class TableNotice { NOT_YOUR_TURN, PLEASE_WAIT, SELECT_CARD, PLAYER_LEFT, MOVE_REJECTED }

/** Who runs the game on this phone. */
enum class TableRole {
    /** Everything happens on this phone (computer or pass-and-play game). */
    LOCAL,

    /** This phone hosts a hotspot / Wi-Fi game. */
    HOST,

    /** This phone joined a hotspot / Wi-Fi game hosted by another phone. */
    CLIENT,
}

/** What the game screens can ask the game to do. */
interface GameController {
    val ui: StateFlow<GameUiState>
    fun onCardTapped(card: Card)
    fun playSelected()
    fun confirmHandoff()
    fun undo()
    fun startNextRound()
    fun restartGame()

    /** Called when the player leaves the table (ends or leaves a hotspot game). */
    fun leave()
}

data class GameUiState(
    val loading: Boolean = true,
    val missingGame: Boolean = false,
    val game: GameState? = null,
    /** The seat shown at the bottom of the screen (whose hand is visible). */
    val viewerIndex: Int = 0,
    val selectedCardId: String? = null,
    val animation: MoveAnimation? = null,
    val dealing: Boolean = false,
    val dealId: Long = 0L,
    /** Pass-and-play: the phone must be handed to the next human before their cards are shown. */
    val awaitingHandoff: Boolean = false,
    val canUndo: Boolean = false,
    val computerThinking: Boolean = false,
    val captureEvent: CaptureEvent? = null,
    val notice: TableNotice? = null,
    val noticeId: Long = 0L,
    /** Player name used by some notices (e.g. who left the game). */
    val noticeName: String? = null,
    val settings: AppSettings = AppSettings(),
    val role: TableRole = TableRole.LOCAL,
    /** Hotspot game: this phone sent a card and waits for the host to confirm it. */
    val awaitingServer: Boolean = false,
    /** Hotspot game: the connection to the host is gone. */
    val sessionEnded: Boolean = false,
)

/** Animation timings in milliseconds; "fast" setting shortens them. */
data class AnimTimings(
    val place: Int,
    val reveal: Int,
    val collect: Int,
    val draw: Int,
    val dealLead: Int,
    val dealStagger: Int,
    val dealFlight: Int,
    val flipStagger: Int,
    val computerThink: Int,
) {
    fun dealDuration(cardsDealt: Int): Int =
        dealLead + (cardsDealt + GameEngine.CENTER_CARD_COUNT) * dealStagger + dealFlight +
            GameEngine.CENTER_CARD_COUNT * flipStagger + 250

    companion object {
        fun of(fast: Boolean): AnimTimings = if (fast) {
            AnimTimings(place = 240, reveal = 330, collect = 340, draw = 240, dealLead = 250, dealStagger = 40, dealFlight = 200, flipStagger = 70, computerThink = 550)
        } else {
            AnimTimings(place = 380, reveal = 560, collect = 520, draw = 380, dealLead = 450, dealStagger = 55, dealFlight = 300, flipStagger = 120, computerThink = 950)
        }
    }
}

/** What the table should draw right now, taking a running move animation into account. */
data class TableView(
    val tableCards: List<Card>,
    val hiddenTableIds: Set<String>,
    val highlightedTableIds: Set<String>,
    val handCards: List<Card>,
    val hiddenHandIds: Set<String>,
    val handFaceUp: Boolean,
    val hintIds: Set<String>,
    val drawPileCount: Int,
    val handCounts: List<Int>,
    val capturedCounts: List<Int>,
    /** Points in the cards each player has collected this round. */
    val capturedPoints: List<Int>,
    val inputEnabled: Boolean,
)

fun GameUiState.isHumanInputAllowed(): Boolean {
    val g = game ?: return false
    return g.phase == GamePhase.PLAYING &&
        animation == null &&
        !dealing &&
        !awaitingHandoff &&
        !awaitingServer &&
        !sessionEnded &&
        g.currentPlayer == viewerIndex &&
        !g.players[viewerIndex].isComputer &&
        !g.players[viewerIndex].isRemote
}

fun buildTableView(ui: GameUiState): TableView? {
    val game = ui.game ?: return null
    val anim = ui.animation
    val handCounts = game.players.map { it.hand.size }.toMutableList()
    val capturedCounts = game.players.map { it.captured.size }.toMutableList()
    val capturedPoints = game.players.map { it.capturedPoints }.toMutableList()
    var pileCount = game.drawPile.size
    var table = game.table
    val hiddenTable = mutableSetOf<String>()
    val highlighted = mutableSetOf<String>()
    var viewerHand = game.players[ui.viewerIndex].hand
    val hiddenHand = mutableSetOf<String>()

    if (anim != null) {
        val p = anim.playerIndex
        if (anim.drawn != null) {
            // The drawn card reaches the hand only when the draw animation lands.
            handCounts[p] = (handCounts[p] - 1).coerceAtLeast(0)
            if (anim.stage != MoveStage.DRAWING) pileCount += 1
            if (p == ui.viewerIndex) {
                if (anim.stage == MoveStage.DRAWING) {
                    hiddenHand += anim.drawn.id
                } else {
                    viewerHand = viewerHand.filter { it != anim.drawn }
                }
            }
        }
        if (anim.isCapture && anim.stage != MoveStage.DRAWING) {
            capturedCounts[p] = (capturedCounts[p] - anim.collected.size).coerceAtLeast(0)
            capturedPoints[p] = (capturedPoints[p] - Scoring.points(anim.collected)).coerceAtLeast(0)
        }
        when (anim.stage) {
            MoveStage.PLACING -> {
                table = anim.tableBefore + anim.played
                hiddenTable += anim.played.id
            }
            MoveStage.REVEAL -> {
                table = anim.tableBefore + anim.played
                anim.collected.forEach { highlighted += it.id }
            }
            MoveStage.COLLECTING, MoveStage.DRAWING -> Unit
        }
    }

    if (ui.dealing) {
        for (i in handCounts.indices) handCounts[i] = 0
    }

    val singleHuman = game.localHumanCount <= 1
    val handFaceUp = when {
        ui.dealing -> false
        singleHuman -> true
        ui.awaitingHandoff -> false
        anim != null -> anim.playerIndex == ui.viewerIndex
        else -> game.phase == GamePhase.PLAYING && game.currentPlayer == ui.viewerIndex
    }

    val inputEnabled = ui.isHumanInputAllowed()
    val hints = if (ui.settings.showHints && inputEnabled) {
        GameEngine.capturingCards(game, ui.viewerIndex).map { it.id }.toSet()
    } else {
        emptySet()
    }

    return TableView(
        tableCards = table,
        hiddenTableIds = hiddenTable,
        highlightedTableIds = highlighted,
        handCards = viewerHand.sortedWith(Deck.handComparator),
        hiddenHandIds = hiddenHand,
        handFaceUp = handFaceUp,
        hintIds = hints,
        drawPileCount = pileCount,
        handCounts = handCounts,
        capturedCounts = capturedCounts,
        capturedPoints = capturedPoints,
        inputEnabled = inputEnabled,
    )
}
