package com.lukman.katakati.ui.game

import androidx.lifecycle.viewModelScope
import com.lukman.katakati.audio.Haptic
import com.lukman.katakati.audio.Sfx
import com.lukman.katakati.audio.SoundManager
import com.lukman.katakati.data.GameRepository
import com.lukman.katakati.data.SettingsRepository
import com.lukman.katakati.game.engine.ComputerPlayer
import com.lukman.katakati.game.engine.GameEngine
import com.lukman.katakati.game.engine.MoveResult
import com.lukman.katakati.game.model.Card
import com.lukman.katakati.game.model.GamePhase
import com.lukman.katakati.game.model.GameState
import com.lukman.katakati.net.HostSession
import com.lukman.katakati.net.NetMessage
import com.lukman.katakati.net.ServerEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

/**
 * Runs a game on this phone: computer games, pass-and-play games and — when [hostSession] is
 * given — the host side of a hotspot / Wi-Fi game. All rules live in [GameEngine]; this class
 * sequences turns, animations, the computer players, undo and saving.
 */
class GameViewModel(
    private val repository: GameRepository,
    settingsRepository: SettingsRepository,
    sound: SoundManager,
    private val hostSession: HostSession?,
    private val closeSession: () -> Unit,
    /** Called once when a game ends: (final state, this phone's seat). */
    private val onGameFinished: (GameState, Int) -> Unit = { _, _ -> },
) : TableViewModel(sound, settingsRepository, if (hostSession != null) TableRole.HOST else TableRole.LOCAL) {

    /** State before the last human move; undo is allowed until the next player acts. */
    private data class UndoSnapshot(val state: GameState, val playerIndex: Int)

    private val isLocal = hostSession == null
    private var undoSnapshot: UndoSnapshot? = null
    private var moveJob: Job? = null
    private var computerJob: Job? = null
    private var recordedGameId: Long? = null
    private val random: Random = Random.Default

    /** A card sent by another phone while this phone was still animating. */
    private var pendingRemote: Pair<Int, Card>? = null

    init {
        if (hostSession == null) {
            viewModelScope.launch {
                val game = repository.loadSavedGame()
                if (game == null) {
                    _ui.update { it.copy(loading = false, missingGame = true) }
                } else {
                    enterGame(game)
                }
            }
        } else {
            val start = hostSession.initialState
            if (start == null) {
                _ui.update { it.copy(loading = false, missingGame = true) }
            } else {
                enterGame(start)
                viewModelScope.launch {
                    for (event in hostSession.events) handleHostEvent(event)
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------
    // Public actions
    // ------------------------------------------------------------------------------------

    override fun submitMove(seat: Int, card: Card) = performMove(seat, card)

    override fun confirmHandoff() {
        val game = _ui.value.game ?: return
        // Once the next player holds the phone, undoing would reveal the previous player's hand,
        // so the undo chance ends here (it is offered on the hand-off screen before this).
        if (undoSnapshot?.playerIndex != game.currentPlayer) undoSnapshot = null
        _ui.update {
            it.copy(
                awaitingHandoff = false,
                viewerIndex = game.currentPlayer,
                selectedCardId = null,
                canUndo = undoSnapshot != null,
            )
        }
        sound.play(Sfx.DRAW, 0.6f)
    }

    override fun undo() {
        val snapshot = undoSnapshot ?: return
        val s = _ui.value
        val game = s.game ?: return
        if (s.animation != null || s.dealing || game.phase != GamePhase.PLAYING) return
        computerJob?.cancel()
        undoSnapshot = null
        _ui.update {
            it.copy(
                game = snapshot.state,
                viewerIndex = snapshot.playerIndex,
                awaitingHandoff = false,
                canUndo = false,
                computerThinking = false,
                selectedCardId = null,
                captureEvent = null,
            )
        }
        sound.play(Sfx.DRAW)
        save(snapshot.state)
    }

    override fun startNextRound() {
        val game = _ui.value.game ?: return
        if (game.phase != GamePhase.ROUND_OVER) return
        val next = GameEngine.nextRound(game, random)
        save(next)
        enterGame(next)
    }

    /** Restart with the same players and zero scores (also used for "rematch"). */
    override fun restartGame() {
        val game = _ui.value.game ?: return
        val fresh = GameEngine.rematch(game, random)
        recordedGameId = null
        save(fresh)
        enterGame(fresh)
    }

    override fun leave() {
        if (hostSession != null) closeSession()
    }

    override fun onCleared() {
        if (hostSession != null) closeSession()
        super.onCleared()
    }

    // ------------------------------------------------------------------------------------
    // Flow of the game
    // ------------------------------------------------------------------------------------

    private fun save(state: GameState) {
        if (isLocal) viewModelScope.launch { repository.saveGame(state) }
    }

    private fun enterGame(game: GameState) {
        moveJob?.cancel()
        computerJob?.cancel()
        undoSnapshot = null
        pendingRemote = null
        _ui.update {
            it.copy(
                loading = false,
                missingGame = false,
                game = game,
                viewerIndex = initialViewer(game),
                selectedCardId = null,
                animation = null,
                dealing = false,
                awaitingHandoff = false,
                canUndo = false,
                computerThinking = false,
                captureEvent = null,
            )
        }
        val deal = game.phase == GamePhase.PLAYING && game.roundMoveCount == 0
        hostSession?.sendState(game, deal)
        when (game.phase) {
            GamePhase.PLAYING -> if (deal) {
                moveJob = viewModelScope.launch {
                    runDealAnimation(game)
                    afterTurnChange(handoffAlways = true)
                }
            } else {
                afterTurnChange(handoffAlways = true)
            }
            GamePhase.ROUND_OVER -> Unit
            GamePhase.GAME_OVER -> recordIfNeeded(game)
        }
    }

    private fun initialViewer(game: GameState): Int {
        val current = game.players[game.currentPlayer]
        return if (!current.isComputer && !current.isRemote) {
            game.currentPlayer
        } else {
            game.players.indexOfFirst { !it.isComputer && !it.isRemote }.coerceAtLeast(0)
        }
    }

    /**
     * Called whenever it becomes someone's turn: starts the computer, waits for another phone,
     * or (with several people on this phone) asks for the phone to be passed on.
     */
    private fun afterTurnChange(handoffAlways: Boolean = false) {
        val s = _ui.value
        val game = s.game ?: return
        if (game.phase != GamePhase.PLAYING) return
        val current = game.currentPlayer
        val player = game.players[current]
        when {
            player.isComputer -> scheduleComputerMove()
            player.isRemote -> {
                val pending = pendingRemote
                if (pending != null && pending.first == current) {
                    pendingRemote = null
                    performMove(pending.first, pending.second)
                }
            }
            game.localHumanCount > 1 && (handoffAlways || current != s.viewerIndex) ->
                _ui.update { it.copy(awaitingHandoff = true) }
            else -> _ui.update { it.copy(viewerIndex = current) }
        }
    }

    private fun scheduleComputerMove() {
        computerJob?.cancel()
        computerJob = viewModelScope.launch {
            val before = _ui.value.game ?: return@launch
            _ui.update { it.copy(computerThinking = true) }
            hostSession?.sendToAll(NetMessage.Thinking(before.currentPlayer))
            val think = ComputerPlayer.thinkingTimeMs(before.difficulty, random)
            val pause = if (_ui.value.settings.fastAnimations) think * 6 / 10 else think
            val started = System.currentTimeMillis()
            // Hard looks ahead, so think in the background to keep the animations smooth.
            val choice = withContext(Dispatchers.Default) {
                ComputerPlayer.chooseCard(before, before.currentPlayer, before.difficulty, random)
            }
            delay((pause - (System.currentTimeMillis() - started)).coerceAtLeast(0L))
            val game = _ui.value.game ?: return@launch
            if (game.phase != GamePhase.PLAYING || !game.current.isComputer || game != before) return@launch
            val card = choice
            _ui.update { it.copy(computerThinking = false) }
            performMove(game.currentPlayer, card)
        }
    }

    private fun performMove(playerIndex: Int, card: Card) {
        val s = _ui.value
        val game = s.game ?: return
        if (GameEngine.validate(game, playerIndex, card) != null) {
            sound.play(Sfx.INVALID)
            sound.vibrate(Haptic.INVALID)
            return
        }
        val result = GameEngine.play(game, playerIndex, card)
        val mover = game.players[playerIndex]

        // Undo: only on this phone, only for a human's move, and only until the next player acts.
        val localHuman = !mover.isComputer && !mover.isRemote
        undoSnapshot = if (isLocal && localHuman && !result.roundEnded) UndoSnapshot(game, playerIndex) else null

        // Save / record immediately so nothing is lost if the app is closed during the animation.
        if (result.after.phase == GamePhase.GAME_OVER) recordIfNeeded(result.after) else save(result.after)
        hostSession?.sendMove(result)

        val anim = newMoveAnimation(
            seat = playerIndex,
            played = card,
            captured = result.captured,
            drawn = result.drawn,
            drawnCaptured = result.drawnCaptured,
            tableBefore = game.table,
            fromViewerHand = playedFromViewerHand(playerIndex),
        )
        _ui.update {
            it.copy(
                game = result.after,
                animation = anim,
                selectedCardId = null,
                canUndo = false,
                computerThinking = false,
            )
        }

        moveJob?.cancel()
        moveJob = viewModelScope.launch {
            runMoveAnimation(anim, mover.name)
            onMoveFinished(result)
        }
    }

    private fun onMoveFinished(result: MoveResult) {
        val phase = result.after.phase
        if (phase == GamePhase.PLAYING) {
            _ui.update { it.copy(canUndo = undoSnapshot != null) }
            afterTurnChange()
        } else {
            playPhaseSounds(phase)
        }
    }

    private fun recordIfNeeded(game: GameState) {
        if (game.phase != GamePhase.GAME_OVER || recordedGameId == game.gameId) return
        recordedGameId = game.gameId
        viewModelScope.launch { repository.recordFinishedGame(game, clearSaved = isLocal) }
        if (!isLocal) onGameFinished(game, 0)
    }

    // ------------------------------------------------------------------------------------
    // Hotspot / Wi-Fi host
    // ------------------------------------------------------------------------------------

    private fun handleHostEvent(event: ServerEvent) {
        val session = hostSession ?: return
        when (event) {
            is ServerEvent.Message -> when (val message = event.message) {
                is NetMessage.PlayCard -> onRemotePlay(session, event.clientId, message.cardId)
                is NetMessage.Hello -> session.admit(event.clientId, message) // rejected: game started
                is NetMessage.Bye -> onRemoteLeft(session, event.clientId)
                else -> Unit
            }
            is ServerEvent.Left -> onRemoteLeft(session, event.clientId)
        }
    }

    private fun onRemotePlay(session: HostSession, clientId: Int, cardId: String) {
        val seat = session.seatOf(clientId) ?: return
        val s = _ui.value
        val game = s.game
        val card = game?.players?.getOrNull(seat)?.hand?.firstOrNull { it.id == cardId }
        if (game == null || card == null || game.phase != GamePhase.PLAYING || game.currentPlayer != seat) {
            session.sendTo(clientId, NetMessage.PlayRejected)
            return
        }
        if (s.animation != null || s.dealing) {
            pendingRemote = seat to card // played as soon as this phone finishes animating
        } else {
            performMove(seat, card)
        }
    }

    /** A phone left: the computer takes over that seat so the game can go on. */
    private fun onRemoteLeft(session: HostSession, clientId: Int) {
        val seat = session.seatOf(clientId) ?: return
        session.releaseSeat(seat)
        val game = _ui.value.game ?: return
        val name = game.players[seat].name
        val updated = game.copy(
            players = game.players.mapIndexed { i, p -> if (i == seat) p.copy(isRemote = false, isComputer = true) else p },
        )
        if (pendingRemote?.first == seat) pendingRemote = null
        _ui.update { it.copy(game = updated) }
        showNotice(TableNotice.PLAYER_LEFT, name)
        session.sendToAll(NetMessage.PlayerLeft(name))
        session.sendState(updated, deal = false)
        val s = _ui.value
        if (updated.phase == GamePhase.PLAYING && updated.currentPlayer == seat && s.animation == null && !s.dealing) {
            scheduleComputerMove()
        }
    }
}
