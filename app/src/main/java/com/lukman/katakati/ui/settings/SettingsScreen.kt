package com.lukman.katakati.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.lukman.katakati.audio.Haptic
import com.lukman.katakati.audio.Sfx
import com.lukman.katakati.audio.SoundManager
import com.lukman.katakati.data.AppLanguage
import com.lukman.katakati.data.AppSettings
import com.lukman.katakati.data.GameRepository
import com.lukman.katakati.data.SettingsRepository
import com.lukman.katakati.i18n.LocalStrings
import com.lukman.katakati.ui.appViewModel
import com.lukman.katakati.ui.components.ChoicePill
import com.lukman.katakati.ui.components.ConfirmDialog
import com.lukman.katakati.ui.components.Panel
import com.lukman.katakati.ui.components.ScreenFrame
import com.lukman.katakati.ui.components.SwitchRow
import com.lukman.katakati.ui.components.TableButton
import com.lukman.katakati.ui.theme.TableColors
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val repository: GameRepository,
    private val sound: SoundManager,
) : ViewModel() {
    val settings: StateFlow<AppSettings> = settingsRepository.settings

    fun setSound(enabled: Boolean) {
        settingsRepository.update { it.copy(soundEnabled = enabled) }
        if (enabled) sound.play(Sfx.CAPTURE, 0.7f)
    }

    fun setVibration(enabled: Boolean) {
        settingsRepository.update { it.copy(vibrationEnabled = enabled) }
        if (enabled) sound.vibrate(Haptic.CAPTURE)
    }

    fun setLanguage(language: AppLanguage) = settingsRepository.update { it.copy(language = language) }

    fun setHints(enabled: Boolean) = settingsRepository.update { it.copy(showHints = enabled) }

    fun setFastAnimations(enabled: Boolean) = settingsRepository.update { it.copy(fastAnimations = enabled) }

    fun clearHistory() {
        viewModelScope.launch { repository.clearHistoryAndProfiles() }
    }

    fun clearSavedGame() {
        viewModelScope.launch { repository.clearSavedGame() }
    }
}

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val s = LocalStrings.current
    val vm = appViewModel { SettingsViewModel(it.settings, it.gameRepository, it.sound) }
    val settings by vm.settings.collectAsStateWithLifecycle()
    var confirmClearHistory by remember { mutableStateOf(false) }
    var confirmClearSaved by remember { mutableStateOf(false) }

    ScreenFrame(title = s.settings, onBack = onBack) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Panel(Modifier.fillMaxWidth()) {
                Text(s.soundAndFeel, color = TableColors.GoldLight, style = MaterialTheme.typography.titleMedium)
                SwitchRow(s.soundEffects, s.soundEffectsDesc, settings.soundEnabled, vm::setSound, Icons.Filled.VolumeUp)
                HorizontalDivider(color = TableColors.PanelBorder)
                SwitchRow(s.vibration, s.vibrationDesc, settings.vibrationEnabled, vm::setVibration, Icons.Filled.Vibration)
            }
            Spacer(Modifier.height(12.dp))

            Panel(Modifier.fillMaxWidth()) {
                Text(s.gameplay, color = TableColors.GoldLight, style = MaterialTheme.typography.titleMedium)
                SwitchRow(s.matchHints, s.matchHintsDesc, settings.showHints, vm::setHints, Icons.Filled.Lightbulb)
                HorizontalDivider(color = TableColors.PanelBorder)
                SwitchRow(s.fastAnimations, s.fastAnimationsDesc, settings.fastAnimations, vm::setFastAnimations, Icons.Filled.Speed)
            }
            Spacer(Modifier.height(12.dp))

            Panel(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Language, contentDescription = null, tint = TableColors.GoldLight, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(14.dp))
                    Text(s.language, color = TableColors.GoldLight, style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChoicePill("বাংলা", settings.language == AppLanguage.BENGALI, { vm.setLanguage(AppLanguage.BENGALI) })
                    ChoicePill("English", settings.language == AppLanguage.ENGLISH, { vm.setLanguage(AppLanguage.ENGLISH) })
                }
            }
            Spacer(Modifier.height(12.dp))

            Panel(Modifier.fillMaxWidth()) {
                Text(s.data, color = TableColors.GoldLight, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(s.dataDesc, color = TableColors.Cream.copy(alpha = 0.75f), style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(10.dp))
                TableButton(s.deleteSavedGame, { confirmClearSaved = true }, Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                TableButton(s.clearHistory, { confirmClearHistory = true }, Modifier.fillMaxWidth(), icon = Icons.Filled.DeleteForever)
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (confirmClearHistory) {
        ConfirmDialog(
            title = s.clearHistory,
            message = s.clearHistoryConfirm,
            confirmText = s.delete,
            onConfirm = {
                confirmClearHistory = false
                vm.clearHistory()
            },
            onDismiss = { confirmClearHistory = false },
        )
    }
    if (confirmClearSaved) {
        ConfirmDialog(
            title = s.deleteSavedGame,
            message = s.deleteSavedGameConfirm,
            confirmText = s.delete,
            onConfirm = {
                confirmClearSaved = false
                vm.clearSavedGame()
            },
            onDismiss = { confirmClearSaved = false },
        )
    }
}
