package com.lukman.katakati.ui.setup

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.lukman.katakati.data.GameRepository
import com.lukman.katakati.game.engine.GameEngine
import com.lukman.katakati.game.model.AiDifficulty
import com.lukman.katakati.game.model.PlayerSetup
import com.lukman.katakati.i18n.LocalStrings
import com.lukman.katakati.ui.appViewModel
import com.lukman.katakati.ui.components.ChoicePill
import com.lukman.katakati.ui.components.ConfirmDialog
import com.lukman.katakati.ui.components.Panel
import com.lukman.katakati.ui.components.PlayerAvatar
import com.lukman.katakati.ui.components.ScreenFrame
import com.lukman.katakati.ui.components.StatPill
import com.lukman.katakati.ui.components.TableButton
import com.lukman.katakati.ui.mode.GameMode
import com.lukman.katakati.ui.theme.TableColors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class NameError { EMPTY, TOO_LONG, DUPLICATE }

data class SeatInput(val name: String, val isComputer: Boolean)

data class SetupUiState(
    val seats: List<SeatInput>,
    val difficulty: AiDifficulty = AiDifficulty.MEDIUM,
    val errors: Map<Int, NameError> = emptyMap(),
    val suggestions: List<String> = emptyList(),
    val hasSavedGame: Boolean = false,
    val starting: Boolean = false,
)

/** Names the computer players exactly "Computer 1", "Computer 2", "Computer 3". */
fun computerName(n: Int): String = "Computer $n"

/**
 * Setup for a game on this phone.
 * - COMPUTER mode: one human (seat 1) + 1–3 computer players with a chosen difficulty.
 * - FRIENDS mode: 2–4 humans taking turns on the same phone.
 */
class SetupViewModel(
    private val repository: GameRepository,
    val mode: GameMode,
    val playerCount: Int,
    private val humanDefaults: List<String>,
) : ViewModel() {

    private val _ui = MutableStateFlow(
        SetupUiState(
            seats = List(playerCount) { i ->
                if (mode == GameMode.COMPUTER && i > 0) SeatInput(computerName(i), isComputer = true) else SeatInput(humanDefaults[i], isComputer = false)
            },
        ),
    )
    val ui: StateFlow<SetupUiState> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = repository.hasSavedGame()
            _ui.update { it.copy(hasSavedGame = saved) }
        }
        viewModelScope.launch {
            repository.profiles.collect { profiles ->
                _ui.update { state -> state.copy(suggestions = profiles.filter { !it.isComputer }.map { it.name }.take(12)) }
            }
        }
    }

    fun onNameChange(index: Int, name: String) {
        if (_ui.value.seats[index].isComputer) return
        _ui.update { state ->
            val seats = state.seats.toMutableList()
            seats[index] = seats[index].copy(name = name.take(MAX_NAME_LENGTH + 4))
            state.copy(seats = seats, errors = state.errors - index)
        }
    }

    fun setDifficulty(difficulty: AiDifficulty) {
        _ui.update { it.copy(difficulty = difficulty) }
    }

    /** Puts a remembered name into the first human seat that still has its default name. */
    fun applySuggestion(name: String) {
        _ui.update { state ->
            if (state.seats.any { it.name.trim().equals(name, ignoreCase = true) }) return@update state
            val target = state.seats.indices.firstOrNull { i ->
                val seat = state.seats[i]
                !seat.isComputer && (seat.name.isBlank() || seat.name == humanDefaults[i])
            } ?: return@update state
            val seats = state.seats.toMutableList()
            seats[target] = seats[target].copy(name = name)
            state.copy(seats = seats, errors = state.errors - target)
        }
    }

    /** Validates names; returns true when the game can start. */
    fun validate(): Boolean {
        val state = _ui.value
        val errors = mutableMapOf<Int, NameError>()
        val seen = mutableSetOf<String>()
        state.seats.forEachIndexed { i, seat ->
            val name = seat.name.trim()
            when {
                name.isEmpty() -> errors[i] = NameError.EMPTY
                name.length > MAX_NAME_LENGTH -> errors[i] = NameError.TOO_LONG
                !seen.add(name.lowercase()) -> errors[i] = NameError.DUPLICATE
            }
        }
        _ui.update { it.copy(errors = errors) }
        return errors.isEmpty()
    }

    fun startGame(onStarted: () -> Unit) {
        if (_ui.value.starting || !validate()) return
        _ui.update { it.copy(starting = true) }
        val state = _ui.value
        val setups = state.seats.map { PlayerSetup(it.name.trim(), it.isComputer) }
        viewModelScope.launch {
            repository.registerPlayers(setups)
            val game = GameEngine.newGame(setups, difficulty = state.difficulty)
            repository.saveGame(game)
            onStarted()
        }
    }

    companion object {
        const val MAX_NAME_LENGTH = 16
    }
}

@Composable
fun PlayerSetupScreen(mode: GameMode, playerCount: Int, onBack: () -> Unit, onStarted: () -> Unit) {
    val s = LocalStrings.current
    val humanDefaults = List(playerCount) { s.defaultPlayerName(it + 1) }
    val vm = appViewModel { SetupViewModel(it.gameRepository, mode, playerCount, humanDefaults) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    var confirmOverwrite by remember { mutableStateOf(false) }
    val vsComputer = mode == GameMode.COMPUTER

    ScreenFrame(
        title = if (vsComputer) s.youVsComputers(playerCount - 1) else s.playerSetupTitle(playerCount),
        onBack = onBack,
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            Text(
                if (vsComputer) s.computerSetupHint else s.friendsSetupHint,
                color = TableColors.Cream.copy(alpha = 0.8f),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(12.dp))

            if (ui.suggestions.isNotEmpty()) {
                Text(s.previousPlayers, color = TableColors.GoldLight, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ui.suggestions.forEach { name ->
                        ChoicePill(name, selected = ui.seats.any { it.name.trim() == name }, onClick = { vm.applySuggestion(name) })
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            ui.seats.forEachIndexed { index, seat ->
                if (seat.isComputer) {
                    ComputerSeatRow(index, seat.name)
                } else {
                    SeatEditor(
                        index = index,
                        label = if (vsComputer) s.yourName else s.seatLabel(index + 1),
                        seat = seat,
                        error = ui.errors[index],
                        onNameChange = { vm.onNameChange(index, it) },
                    )
                }
                Spacer(Modifier.height(10.dp))
            }

            if (vsComputer) {
                DifficultyPicker(ui.difficulty, vm::setDifficulty)
                Spacer(Modifier.height(10.dp))
            }

            Panel(Modifier.fillMaxWidth()) {
                Text(s.quickRulesTitle, color = TableColors.GoldLight, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Text(
                    s.quickRules(GameEngine.cardsPerPlayer(playerCount), GameEngine.WINNING_SCORE),
                    color = TableColors.Cream.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Spacer(Modifier.height(16.dp))
        }

        TableButton(
            text = s.startGame,
            onClick = {
                if (vm.validate()) {
                    if (ui.hasSavedGame) confirmOverwrite = true else vm.startGame(onStarted)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            icon = Icons.Filled.PlayArrow,
            primary = true,
            enabled = !ui.starting,
        )
    }

    if (confirmOverwrite) {
        ConfirmDialog(
            title = s.unfinishedGameTitle,
            message = s.unfinishedGameMessage,
            confirmText = s.startNew,
            onConfirm = {
                confirmOverwrite = false
                vm.startGame(onStarted)
            },
            onDismiss = { confirmOverwrite = false },
        )
    }
}

@Composable
private fun ComputerSeatRow(index: Int, name: String) {
    val s = LocalStrings.current
    Panel(Modifier.fillMaxWidth(), padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlayerAvatar(name, index, isComputer = true, size = 40.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(name, color = TableColors.Cream, style = MaterialTheme.typography.titleSmall)
                Text(s.computerSeatNote, color = TableColors.Cream.copy(alpha = 0.65f), style = MaterialTheme.typography.bodySmall)
            }
            StatPill("AI", color = TableColors.GoldDark)
        }
    }
}

@Composable
private fun DifficultyPicker(selected: AiDifficulty, onSelect: (AiDifficulty) -> Unit) {
    val s = LocalStrings.current
    Panel(Modifier.fillMaxWidth()) {
        Text(s.difficulty, color = TableColors.GoldLight, style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AiDifficulty.entries.forEach { level ->
                ChoicePill(s.difficultyName(level), selected = selected == level, onClick = { onSelect(level) })
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(s.difficultyDesc(selected), color = TableColors.Cream.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun SeatEditor(
    index: Int,
    label: String,
    seat: SeatInput,
    error: NameError?,
    onNameChange: (String) -> Unit,
) {
    val s = LocalStrings.current
    Panel(Modifier.fillMaxWidth(), padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlayerAvatar(seat.name, index, false, 40.dp)
            Spacer(Modifier.width(10.dp))
            Text(label, color = TableColors.GoldLight, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        NameField(seat.name, onNameChange, error, s.playerName)
    }
}

/** Outlined name field with the app's colours and validation message. */
@Composable
fun NameField(value: String, onValueChange: (String) -> Unit, error: NameError?, label: String, modifier: Modifier = Modifier) {
    val s = LocalStrings.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        label = { Text(label) },
        isError = error != null,
        supportingText = if (error != null) {
            {
                Text(
                    when (error) {
                        NameError.EMPTY -> s.nameEmpty
                        NameError.TOO_LONG -> s.nameTooLong(SetupViewModel.MAX_NAME_LENGTH)
                        NameError.DUPLICATE -> s.nameDuplicate
                    },
                )
            }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = TableColors.Cream,
            unfocusedTextColor = TableColors.Cream,
            focusedBorderColor = TableColors.Gold,
            unfocusedBorderColor = TableColors.PanelBorder,
            focusedLabelColor = TableColors.GoldLight,
            unfocusedLabelColor = TableColors.Cream.copy(alpha = 0.7f),
            cursorColor = TableColors.GoldLight,
        ),
    )
}
