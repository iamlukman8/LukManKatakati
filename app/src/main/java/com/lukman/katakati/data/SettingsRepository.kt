package com.lukman.katakati.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppLanguage { BENGALI, ENGLISH }

data class AppSettings(
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val language: AppLanguage = AppLanguage.BENGALI,
    /** Highlight cards in hand that would collect something. */
    val showHints: Boolean = true,
    val fastAnimations: Boolean = false,
)

/** Persists user settings in SharedPreferences and exposes them as a StateFlow. */
class SettingsRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("katakati_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    val current: AppSettings get() = _settings.value

    fun update(transform: (AppSettings) -> AppSettings) {
        val updated = transform(_settings.value)
        prefs.edit()
            .putBoolean(KEY_SOUND, updated.soundEnabled)
            .putBoolean(KEY_VIBRATION, updated.vibrationEnabled)
            .putString(KEY_LANGUAGE, updated.language.name)
            .putBoolean(KEY_HINTS, updated.showHints)
            .putBoolean(KEY_FAST, updated.fastAnimations)
            .apply()
        _settings.value = updated
    }

    private fun load(): AppSettings {
        val defaults = AppSettings()
        val language = prefs.getString(KEY_LANGUAGE, defaults.language.name)
            ?.let { saved -> AppLanguage.entries.firstOrNull { it.name == saved } }
            ?: defaults.language
        return AppSettings(
            soundEnabled = prefs.getBoolean(KEY_SOUND, defaults.soundEnabled),
            vibrationEnabled = prefs.getBoolean(KEY_VIBRATION, defaults.vibrationEnabled),
            language = language,
            showHints = prefs.getBoolean(KEY_HINTS, defaults.showHints),
            fastAnimations = prefs.getBoolean(KEY_FAST, defaults.fastAnimations),
        )
    }

    private companion object {
        const val KEY_SOUND = "sound"
        const val KEY_VIBRATION = "vibration"
        const val KEY_LANGUAGE = "language"
        const val KEY_HINTS = "hints"
        const val KEY_FAST = "fast_animations"
    }
}
