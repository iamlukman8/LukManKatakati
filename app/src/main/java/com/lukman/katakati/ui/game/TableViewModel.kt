package com.lukman.katakati.ui.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lukman.katakati.audio.Haptic
import com.lukman.katakati.audio.Sfx
import com.lukman.katakati.audio.SoundManager
import com.lukman.katakati.data.SettingsRepository
import com.lukman.katakati.game.engine.GameEngine
import com.lukman.katakati.game.engine.Scoring
import com.lukman.katakati.game.model.Card
import com.lukman.katakati.game.model.GamePhase
import com.lukman.katakati.game.model.GameState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Shared behaviour of every game table: card selection, the dealing animation and the
 * stage-by-stage move animation with sounds. Subclasses decide where moves come from.
 */
abstract class TableViewModel(
    protected val sound: SoundManager,
    settingsRepository: SettingsRepository,
    role: TableRole,
) : ViewModel(), GameController {

    protected val _ui = MutableStateFlow(GameUiState(settings = settingsRepository.current, role = role))
    override val ui: StateFlow<GameUiState> = _ui.asStateFlow()

    private var animationCounter = 0L
    private var eventCounter = 0L

    protected val timings: AnimTimings get() = AnimTimings.of(_ui.value.settings.fastAnimations)

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { s -> _ui.update { it.copy(settings = s) } }
        }
    }

    /** Sends the chosen card of the local player to the game. */
    protected abstract fun submitMove(seat: Int, card: Card)

    override fun onCardTapped(card: Card) {
        val s = _ui.value
        val game = s.game ?: return
        if (!s.isHumanInputAllowed()) {
            if (s.animation != null || s.dealing || s.awaitingServer) {
                showNotice(TableNotice.PLEASE_WAIT)
            } else {
                showNotice(TableNotice.NOT_YOUR_TURN)
                sound.play(Sfx.INVALID)
                sound.vibrate(Haptic.INVALID)
            }
            return
        }
        if (card !in game.players[s.viewerIndex].hand) return
        if (s.selectedCardId == card.id) {
            playSelected()
        } else {
            _ui.update { it.copy(selectedCardId = card.id) }
            sound.play(Sfx.TAP, 0.5f)
            sound.vibrate(Haptic.TICK)
        }
    }

    override fun playSelected() {
        val s = _ui.value
        val game = s.game ?: return
        if (!s.isHumanInputAllowed()) return
        val id = s.selectedCardId
        if (id == null) {
            showNotice(TableNotice.SELECT_CARD)
            return
        }
        val card = game.players[s.viewerIndex].hand.firstOrNull { it.id == id } ?: return
        submitMove(s.viewerIndex, card)
    }

    protected fun newMoveAnimation(
        seat: Int,
        played: Card,
        captured: List<Card>,
        drawn: Card?,
        drawnCaptured: List<Card>,
        tableBefore: List<Card>,
        fromViewerHand: Boolean,
    ) = MoveAnimation(
        id = ++animationCounter,
        playerIndex = seat,
        played = played,
        captured = captured,
        drawn = drawn,
        tableBefore = tableBefore,
        stage = MoveStage.PLACING,
        fromViewerHand = fromViewerHand,
        drawnCaptured = drawnCaptured,
    )

    /** Whether the card leaves from the face-up hand at the bottom of this screen. */
    protected fun playedFromViewerHand(seat: Int): Boolean {
        val s = _ui.value
        return seat == s.viewerIndex && buildTableView(s)?.handFaceUp == true
    }

    /** Plays the dealing animation (the state must already be in [_ui]). */
    protected suspend fun runDealAnimation(game: GameState) {
        val t = timings
        val dealt = GameEngine.cardsPerPlayer(game.playerCount) * game.playerCount
        val showCut = game.cutCard != null
        _ui.update { it.copy(dealing = true, showingCut = showCut, dealId = it.dealId + 1) }
        sound.play(Sfx.SHUFFLE)
        if (showCut) {
            // The dealer cuts the deck and shows everyone the top card, which then goes to the
            // bottom of the draw pile.
            delay(300)
            sound.play(Sfx.DRAW)
            delay((t.cutReveal - 300).toLong())
            _ui.update { it.copy(showingCut = false) }
            sound.play(Sfx.PLAY, 0.7f)
        }
        delay(t.dealLead.toLong())
        repeat(dealt + GameEngine.CENTER_CARD_COUNT) { i ->
            if (i % 2 == 0) sound.play(Sfx.DEAL, 0.55f)
            delay(t.dealStagger.toLong())
        }
        delay((t.dealDuration(dealt) - t.dealLead - (dealt + GameEngine.CENTER_CARD_COUNT) * t.dealStagger).toLong())
        _ui.update { it.copy(dealing = false) }
    }

    /**
     * Runs the stages of a move animation. The new game state and [anim] (stage PLACING) must
     * already be in [_ui]. Ends with no animation running.
     */
    protected suspend fun runMoveAnimation(anim: MoveAnimation, moverName: String) {
        val t = timings
        // 1) The played card goes to the center and may collect matching cards.
        sound.play(Sfx.PLAY)
        delay(t.place.toLong())
        setStage(MoveStage.REVEAL)
        if (anim.isCapture) announceCapture(moverName, anim.collected, fromDraw = false)
        delay(t.reveal.toLong())
        if (anim.isCapture) {
            setStage(MoveStage.COLLECTING)
            delay(t.collect.toLong())
        }
        // 2) The top card of the draw pile is turned over onto the center and may collect too.
        if (anim.drawn != null) {
            setStage(MoveStage.DRAWING)
            sound.play(Sfx.DRAW, 0.8f)
            delay(t.draw.toLong())
            setStage(MoveStage.DRAW_REVEAL)
            if (anim.isDrawCapture) {
                announceCapture(moverName, anim.drawCollected, fromDraw = true)
                delay(t.reveal.toLong())
                setStage(MoveStage.DRAW_COLLECTING)
                delay(t.collect.toLong())
            } else {
                delay((t.reveal / 2).toLong())
            }
        }
        _ui.update { it.copy(animation = null) }
    }

    private fun announceCapture(moverName: String, cards: List<Card>, fromDraw: Boolean) {
        sound.play(Sfx.CAPTURE)
        sound.vibrate(Haptic.CAPTURE)
        _ui.update {
            it.copy(captureEvent = CaptureEvent(++eventCounter, moverName, cards.size, Scoring.points(cards), fromDraw))
        }
    }

    private fun setStage(stage: MoveStage) {
        _ui.update { s -> s.copy(animation = s.animation?.copy(stage = stage)) }
    }

    /** Sounds for the end of a round or of the game. */
    protected fun playPhaseSounds(phase: GamePhase) {
        when (phase) {
            GamePhase.ROUND_OVER -> sound.play(Sfx.ROUND_END)
            GamePhase.GAME_OVER -> {
                sound.play(Sfx.WIN)
                sound.vibrate(Haptic.WIN)
            }
            GamePhase.PLAYING -> Unit
        }
    }

    protected fun showNotice(notice: TableNotice, name: String? = null) {
        _ui.update { it.copy(notice = notice, noticeName = name, noticeId = it.noticeId + 1) }
    }
}
