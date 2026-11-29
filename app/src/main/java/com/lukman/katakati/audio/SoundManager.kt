package com.lukman.katakati.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.annotation.RawRes
import com.lukman.katakati.R
import com.lukman.katakati.data.SettingsRepository

enum class Sfx(@RawRes val resId: Int) {
    DEAL(R.raw.card_deal),
    SHUFFLE(R.raw.card_shuffle),
    PLAY(R.raw.card_play),
    DRAW(R.raw.card_draw),
    CAPTURE(R.raw.capture),
    INVALID(R.raw.invalid),
    ROUND_END(R.raw.round_end),
    WIN(R.raw.win),
    TAP(R.raw.tap),
}

enum class Haptic(val pattern: LongArray) {
    TICK(longArrayOf(0, 18)),
    CAPTURE(longArrayOf(0, 40)),
    INVALID(longArrayOf(0, 35, 60, 35)),
    WIN(longArrayOf(0, 80, 80, 80, 80, 200)),
}

/** Plays short sound effects and vibrations, honouring the user's mute / vibration settings. */
class SoundManager(context: Context, private val settings: SettingsRepository) {
    private val appContext = context.applicationContext

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private val loaded = mutableSetOf<Int>()
    private val soundIds: Map<Sfx, Int>

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) synchronized(loaded) { loaded.add(sampleId) }
        }
        soundIds = Sfx.entries.associateWith { soundPool.load(appContext, it.resId, 1) }
    }

    fun play(sfx: Sfx, volume: Float = 1f) {
        if (!settings.current.soundEnabled) return
        val id = soundIds[sfx] ?: return
        val ready = synchronized(loaded) { id in loaded }
        if (ready) soundPool.play(id, volume, volume, 1, 0, 1f)
    }

    fun vibrate(haptic: Haptic) {
        if (!settings.current.vibrationEnabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            v.vibrate(VibrationEffect.createWaveform(haptic.pattern, -1))
        } catch (e: SecurityException) {
            // Vibration permission missing on some custom ROMs; ignore.
        }
    }
}
