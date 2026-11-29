package com.lukman.katakati.ui.game

import androidx.lifecycle.viewModelScope
import com.lukman.katakati.audio.SoundManager
import com.lukman.katakati.data.GameRepository
import com.lukman.katakati.data.SettingsRepository
import com.lukman.katakati.game.model.Card
import com.lukman.katakati.game.model.GamePhase
import com.lukman.katakati.game.model.GameState
import com.lukman.katakati.net.ClientSession
import com.lukman.katakati.net.NetMessage
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The table on a phone that joined a hotspot / Wi-Fi game. The host phone runs the rules; this
 * phone shows what it receives (only this player's own cards) and sends the card the player picks.
 * Messages are handled one after another, so every move is animated in order.
 */
class OnlineClientViewModel(
    private val session: ClientSession,
    private val repository: GameRepository,
    settingsRepository: SettingsRepository,
    sound: SoundManager,
    private val closeSession: () -> Unit,
    /** Called once when a game ends: (final state, this phone's seat). */
    private val onGameFinished: (GameState, Int) -> Unit = { _, _ -> },
) : TableViewModel(sound, settingsRepository, TableRole.CLIENT) {

    private var recordedGameId: Long? = null

    init {
        viewModelScope.launch {
            session.pendingStart?.let { handle(it) }
            session.pendingStart = null
            for (message in session.incoming) handle(message)
            // The channel closes when the connection to the host is lost.
            _ui.update { it.copy(sessionEnded = true, awaitingServer = false) }
        }
    }

    private suspend fun handle(message: NetMessage) {
        when (message) {
            is NetMessage.StateSync -> {
                _ui.update {
                    it.copy(
                        loading = false,
                        missingGame = false,
                        game = message.state,
                        viewerIndex = message.seat,
                        animation = null,
                        awaitingServer = false,
                        computerThinking = false,
                        selectedCardId = if (message.deal) null else it.selectedCardId,
                        captureEvent = if (message.deal) null else it.captureEvent,
                    )
                }
                if (message.deal) runDealAnimation(message.state)
                if (message.state.phase == GamePhase.GAME_OVER) recordIfNeeded(message.state)
            }
            is NetMessage.MoveMade -> {
                val previous = _ui.value.game
                val moverName = previous?.players?.getOrNull(message.seat)?.name
                    ?: message.state.players.getOrNull(message.seat)?.name.orEmpty()
                val anim = newMoveAnimation(
                    seat = message.seat,
                    played = message.played,
                    captured = message.captured,
                    drawn = message.drawn,
                    drawnCaptured = message.drawnCaptured,
                    tableBefore = message.tableBefore,
                    fromViewerHand = playedFromViewerHand(message.seat),
                )
                _ui.update {
                    it.copy(
                        game = message.state,
                        animation = anim,
                        selectedCardId = null,
                        awaitingServer = false,
                        computerThinking = false,
                    )
                }
                runMoveAnimation(anim, moverName)
                playPhaseSounds(message.state.phase)
                if (message.state.phase == GamePhase.GAME_OVER) recordIfNeeded(message.state)
            }
            is NetMessage.Thinking -> _ui.update { it.copy(computerThinking = true) }
            is NetMessage.PlayRejected -> {
                _ui.update { it.copy(awaitingServer = false) }
                showNotice(TableNotice.MOVE_REJECTED)
            }
            is NetMessage.PlayerLeft -> showNotice(TableNotice.PLAYER_LEFT, message.name)
            is NetMessage.GameEnded -> _ui.update { it.copy(sessionEnded = true, awaitingServer = false) }
            else -> Unit
        }
    }

    override fun submitMove(seat: Int, card: Card) {
        _ui.update { it.copy(awaitingServer = true, selectedCardId = card.id) }
        session.send(NetMessage.PlayCard(card.id))
    }

    // Only the host decides about rounds, restarts and undo.
    override fun confirmHandoff() = Unit
    override fun undo() = Unit
    override fun startNextRound() = Unit
    override fun restartGame() = Unit

    override fun leave() = closeSession()

    override fun onCleared() {
        closeSession()
        super.onCleared()
    }

    private fun recordIfNeeded(game: GameState) {
        if (recordedGameId == game.gameId) return
        recordedGameId = game.gameId
        viewModelScope.launch { repository.recordFinishedGame(game, clearSaved = false) }
        onGameFinished(game, _ui.value.viewerIndex)
    }
}
