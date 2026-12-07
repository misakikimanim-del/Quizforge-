package com.example.ui.util

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.annotation.RawRes
import com.example.R
import com.example.data.local.AppSettings

enum class CorrectSoundPreset(
    val id: String,
    val label: String,
    val description: String,
    @RawRes val rawResId: Int
) {
    CLASSIC(
        id = "classic",
        label = "Classic Chime",
        description = "Crisp classic QuizForge bell",
        rawResId = R.raw.correct_chime
    ),
    LUMINOUS_BELL(
        id = "luminous_bell",
        label = "Luminous Bell",
        description = "Bright stereo studio bell shimmer",
        rawResId = R.raw.luminous_bell
    ),
    KALIMBA_TRIAD(
        id = "kalimba_triad",
        label = "Kalimba Triad",
        description = "Warm D-major acoustic kalimba chime",
        rawResId = R.raw.kalimba_triad
    ),
    RADIANT_CHIME(
        id = "radiant_chime",
        label = "Radiant Chime",
        description = "Crisp Bb-major celebratory chime",
        rawResId = R.raw.radiant_chime
    );

    companion object {
        fun fromId(id: String?): CorrectSoundPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: CLASSIC
    }
}

/**
 * Audio playback and haptic feedback helper for QuizForge.
 * Supports switching between bundled musical chimes in res/raw/.
 * Uses Android's low-latency SoundPool with MediaPlayer fallback.
 */
object SoundEffects {

    private var soundPool: SoundPool? = null
    private val chimeSoundIds = mutableMapOf<CorrectSoundPreset, Int>()
    private val loadedSampleIds = mutableSetOf<Int>()
    private var appContext: Context? = null
    private var volume: Float = 1.0f
    private var activePreset: CorrectSoundPreset = CorrectSoundPreset.CLASSIC

    fun setVolume(vol: Float) {
        volume = vol.coerceIn(0f, 1f)
    }

    fun getVolume(): Float = volume

    fun setPreset(preset: CorrectSoundPreset) {
        activePreset = preset
    }

    fun getPreset(): CorrectSoundPreset = activePreset

    /**
     * Initializes the SoundPool and pre-loads bundled correct-answer audio assets.
     * Configured for USAGE_GAME so audio volume scales with device media volume (STREAM_MUSIC).
     */
    fun init(context: Context) {
        val appCtx = context.applicationContext
        appContext = appCtx

        try {
            val settings = AppSettings.getInstance(appCtx)
            volume = settings.chimeVolume.value
            activePreset = settings.correctSoundPreset.value
        } catch (_: Exception) {}

        if (soundPool == null) {
            try {
                val attributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()

                soundPool = SoundPool.Builder()
                    .setMaxStreams(4)
                    .setAudioAttributes(attributes)
                    .build().apply {
                        setOnLoadCompleteListener { _, sampleId, status ->
                            if (status == 0) {
                                loadedSampleIds.add(sampleId)
                            }
                        }
                    }

                CorrectSoundPreset.entries.forEach { preset ->
                    val loadedId = soundPool?.load(appCtx, preset.rawResId, 1) ?: 0
                    if (loadedId != 0) {
                        chimeSoundIds[preset] = loadedId
                    }
                }
            } catch (_: Exception) {
                // Ignore initialization errors; MediaPlayer fallback will be used
            }
        }
    }

    /**
     * Plays the currently selected right-answer chime sound.
     */
    fun playCorrectChime(context: Context? = null) {
        val targetContext = context?.applicationContext ?: appContext
        if (targetContext != null) {
            try {
                activePreset = AppSettings.getInstance(targetContext).correctSoundPreset.value
            } catch (_: Exception) {}
        }
        playPresetInternal(targetContext, activePreset)
    }

    /**
     * Previews a specific preset right-answer chime (used by Settings UI).
     */
    fun previewPreset(context: Context, preset: CorrectSoundPreset) {
        activePreset = preset
        playPresetInternal(context.applicationContext, preset)
    }

    private fun playPresetInternal(targetContext: Context?, preset: CorrectSoundPreset) {
        if (targetContext != null && soundPool == null) {
            init(targetContext)
        }

        val effVolume = volume.coerceIn(0f, 1f)
        val soundId = chimeSoundIds[preset] ?: 0

        if (soundId != 0 && loadedSampleIds.contains(soundId) && soundPool != null) {
            val streamId = soundPool?.play(soundId, effVolume, effVolume, 1, 0, 1.0f) ?: 0
            if (streamId != 0) return
        }

        if (targetContext != null) {
            try {
                val mediaPlayer = MediaPlayer.create(targetContext, preset.rawResId)
                if (mediaPlayer != null) {
                    mediaPlayer.setVolume(effVolume, effVolume)
                    mediaPlayer.setOnCompletionListener { mp ->
                        try {
                            mp.release()
                        } catch (_: Exception) {}
                    }
                    mediaPlayer.start()
                }
            } catch (_: Exception) {
                // Graceful failure
            }
        }
    }

    /**
     * Triggers a crisp tactile pop / click haptic on the device.
     */
    fun triggerHapticPop(context: Context) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                val vibrator = vibratorManager?.defaultVibrator
                vibrator?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                vibrator?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                vibrator?.vibrate(VibrationEffect.createOneShot(30L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                @Suppress("DEPRECATION")
                vibrator?.vibrate(30L)
            }
        } catch (_: Exception) {
            // Fallback gracefully
        }
    }
}
