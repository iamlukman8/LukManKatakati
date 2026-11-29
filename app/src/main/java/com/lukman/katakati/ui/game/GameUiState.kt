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

    /** The mandatory card is turned over from the pile and travels to the center. */
    DRAWING,

    /** The drawn card is on the table; if it matches, the matching cards glow. */
    DRAW_REVEAL,

    /** Cards matched by the drawn card travel to the player. */
    DRAW_COLLECTING,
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
    /** Center cards matched by the drawn card. */
    val drawnCaptured: List<Card> = emptyList(),
) {
    val isCapture: Boolean get() = captured.isNotEmpty()
    val isDrawCapture: Boolean get() = drawnCaptured.isNotEmpty()

    /** Cards collected by the played card. */
    val collected: List<Card> get() = if (isCapture) captured + played else emptyList()

    /** Cards collected by the drawn card. */
    val drawCollected: List<Card> get() = if (isDrawCapture && drawn != null) drawnCaptured + drawn else emptyList()

    /** The center right after the played card was resolved (before the draw). */
    val tableAfterPlay: List<Card> get() = if (isCapture) tableBefore.filterNot { it.rank == played.rank } else tableBefore + played
}

/** Short message shown over the table after a capture. */
data class CaptureEvent(
    val id: Long,
    val playerName: String,
    val cards: Int,
    val points: Int,
    /** True when the cards were collected by the card turned over from the draw pile. */
    val fromDraw: Boolean = false,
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
    /** The dealer is showing the cut card before it goes to the bottom of the draw pile. */
    val showingCut: Boolean = false,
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
    /** How long the cut card is shown before dealing. */
    val cutReveal: Int,
) {
    fun dealDuration(cardsDealt: Int): Int =
        dealLead + (cardsDealt + GameEngine.CENTER_CARD_COUNT) * dealStagger + dealFlight +
            GameEngine.CENTER_CARD_COUNT * flipStagger + 250

    companion object {
        fun of(fast: Boolean): AnimTimings = if (fast) {
            AnimTimings(place = 240, reveal = 330, collect = 340, draw = 240, dealLead = 250, dealStagger = 40, dealFlight = 200, flipStagger = 70, computerThink = 550, cutReveal = 1400)
        } else {
            AnimTimings(place = 380, reveal = 560, collect = 520, draw = 380, dealLead = 450, dealStagger = 55, dealFlight = 300, flipStagger = 120, computerThink = 950, cutReveal = 2200)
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
    val viewerHand = game.players[ui.viewerIndex].hand
    val hiddenHand = mutableSetOf<String>()

    if (anim != null) {
        val p = anim.playerIndex
        val stage = anim.stage
        val beforeDraw = stage == MoveStage.PLACING || stage == MoveStage.REVEAL || stage == MoveStage.COLLECTING
        // The drawn card is still on the pile until the draw animation starts.
        if (anim.drawn != null && beforeDraw) pileCount += 1
        // Collected cards reach the player's pile only when their flight lands.
        val notYetCollected = when (stage) {
            MoveStage.PLACING, MoveStage.REVEAL, MoveStage.COLLECTING -> anim.collected + anim.drawCollected
            MoveStage.DRAWING, MoveStage.DRAW_REVEAL, MoveStage.DRAW_COLLECTING -> anim.drawCollected
        }
        capturedCounts[p] = (capturedCounts[p] - notYetCollected.size).coerceAtLeast(0)
        capturedPoints[p] = (capturedPoints[p] - Scoring.points(notYetCollected)).coerceAtLeast(0)
        when (stage) {
            MoveStage.PLACING -> {
                table = anim.tableBefore + anim.played
                hiddenTable += anim.played.id
            }
            MoveStage.REVEAL -> {
                table = anim.tableBefore + anim.played
                anim.collected.forEach { highlighted += it.id }
            }
            MoveStage.COLLECTING -> table = anim.tableAfterPlay
            MoveStage.DRAWING -> {
                table = anim.tableAfterPlay + listOfNotNull(anim.drawn)
                anim.drawn?.let { hiddenTable += it.id }
            }
            MoveStage.DRAW_REVEAL -> {
                table = anim.tableAfterPlay + listOfNotNull(anim.drawn)
                anim.drawCollected.forEach { highlighted += it.id }
            }
            MoveStage.DRAW_COLLECTING -> Unit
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
