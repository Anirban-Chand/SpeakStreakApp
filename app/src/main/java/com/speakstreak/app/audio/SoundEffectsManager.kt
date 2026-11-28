/*
 * Feature: Low-Latency SoundPool Audio Engine & Mute Preference Manager (SoundEffectsManager)
 *
 * Detailed Overview:
 * Manages SpeakStreak's Duolingo-style interactive sound effects using Android's low-latency
 * SoundPool configured with AudioAttributes(USAGE_GAME, CONTENT_TYPE_SONIFICATION) and
 * maxStreams = AppConfig.SFX_MAX_STREAMS (4):
 * 1. Background Preloading: Synthesizes and caches all 7 WAV clips once via PcmSoundSynthesizer on
 *    Dispatchers.IO, registering SoundPool sample IDs asynchronously without blocking app startup.
 * 2. Persisted Sound On/Off Toggle: Reads and persists AppConfig.PREF_KEY_IS_SOUND_ENABLED (default
 *    true = Sound ON) in SharedPreferences so users can mute/unmute from DomainTopBar anytime.
 * 3. Lifecycle Hygiene & Compose Ergonomics: Exposes LocalSoundEffectsPlayer for crisp tactile tap
 *    feedback across buttons, chips, and sheets, and releases native SoundPool memory in
 *    SpeakStreakViewModel.onCleared().
 *
 * Primary Use Cases:
 * 1. Instant Tactile & Gamification Feedback: Zero-lag playback for taps, mic blips, and fanfares.
 * 2. Top-Bar Speaker Mute/Unmute: Instant reactive mute state persisted across app sessions.
 */
package com.speakstreak.app.audio

import android.content.Context
import android.content.SharedPreferences
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.logging.SpeakStreakLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * CompositionLocal providing a lightweight callback to trigger SoundEffects from reusable UI controls
 * (such as Duo3DButton, CircularBackButton, DomainTopBar, and word chips) without prop drilling.
 */
val LocalSoundEffectsPlayer: ProvidableCompositionLocal<(SoundEffect) -> Unit> =
    staticCompositionLocalOf { {} }

/**
 * Low-latency Android SoundPool manager preloading procedural WAV clips and persisting Sound On/Off state.
 *
 * @param context Application context used for cache directory access and SharedPreferences.
 */
class SoundEffectsManager(context: Context) {

    private val appContext: Context = context.applicationContext
    private val prefs: SharedPreferences = appContext.getSharedPreferences(
        AppConfig.PROGRESS_PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val soundIdByEffect = ConcurrentHashMap<SoundEffect, Int>()
    private val readySampleIds = ConcurrentHashMap.newKeySet<Int>()
    private val pendingEffectOnLoad = ConcurrentHashMap<Int, SoundEffect>()

    @Volatile
    private var soundEnabled: Boolean = prefs.getBoolean(AppConfig.PREF_KEY_IS_SOUND_ENABLED, true)

    @Volatile
    private var isReleased: Boolean = false

    private var soundPool: SoundPool? = null

    init {
        initializeAndPreload()
    }

    /**
     * Builds the SoundPool instance and preloads all 7 procedural WAV clips on Dispatchers.IO.
     */
    private fun initializeAndPreload() {
        SpeakStreakLogger.logFunctionCall(
            fn = "SoundEffectsManager.initializeAndPreload",
            params = mapOf(
                "soundEnabled" to soundEnabled,
                "maxStreams" to AppConfig.SFX_MAX_STREAMS,
            ),
        )
        try {
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val pool = SoundPool.Builder()
                .setMaxStreams(AppConfig.SFX_MAX_STREAMS)
                .setAudioAttributes(attributes)
                .build()

            pool.setOnLoadCompleteListener { loadedPool, sampleId, status ->
                if (status == 0 && !isReleased) {
                    readySampleIds.add(sampleId)
                    val queued = pendingEffectOnLoad.remove(sampleId)
                    if (queued != null && soundEnabled) {
                        loadedPool.play(
                            sampleId,
                            queued.defaultGain,
                            queued.defaultGain,
                            1,
                            0,
                            1.0f,
                        )
                    }
                }
            }
            soundPool = pool

            ioScope.launch {
                try {
                    val wavFiles = PcmSoundSynthesizer.ensureCachedWavFiles(appContext.cacheDir)
                    if (isReleased) return@launch
                    val activePool = soundPool ?: return@launch
                    for ((effect, wavFile) in wavFiles) {
                        val sampleId = activePool.load(wavFile.absolutePath, 1)
                        if (sampleId > 0) {
                            soundIdByEffect[effect] = sampleId
                        }
                    }
                    SpeakStreakLogger.logFunctionCall(
                        fn = "SoundEffectsManager.preloadComplete",
                        params = mapOf("loadedClipCount" to soundIdByEffect.size),
                    )
                } catch (e: Exception) {
                    SpeakStreakLogger.logError(
                        context = "SoundEffectsManager.preloadCoroutine",
                        message = "Failed to synthesize/preload WAV sound effects",
                        throwable = e,
                    )
                }
            }
        } catch (e: Exception) {
            SpeakStreakLogger.logError(
                context = "SoundEffectsManager.initializeAndPreload",
                message = "SoundPool unavailable on this environment",
                throwable = e,
            )
        }
    }

    /**
     * Returns whether Duolingo UI sound effects are currently enabled (defaults to true).
     *
     * @return True when sound effects are unmuted; false when muted.
     */
    fun isSoundEnabled(): Boolean = soundEnabled

    /**
     * Updates and persists the user's Sound On/Off preference in SharedPreferences.
     * Plays a crisp confirmation pop when unmuting so the user gets immediate auditory confirmation.
     *
     * @param enabled True to enable sound effects; false to mute.
     */
    fun setSoundEnabled(enabled: Boolean) {
        SpeakStreakLogger.logFunctionCall(
            fn = "SoundEffectsManager.setSoundEnabled",
            params = mapOf("enabled" to enabled),
        )
        soundEnabled = enabled
        prefs.edit()
            .putBoolean(AppConfig.PREF_KEY_IS_SOUND_ENABLED, enabled)
            .apply()
        if (enabled) {
            play(SoundEffect.BUTTON_TAP)
        }
    }

    /**
     * Plays [effect] with zero blocking latency when sound is enabled. If tapped during the first
     * few milliseconds of app launch while SoundPool is still decoding, queues playback cleanly.
     *
     * @param effect SoundEffect to play.
     */
    fun play(effect: SoundEffect) {
        SpeakStreakLogger.logFunctionCall(
            fn = "SoundEffectsManager.play",
            params = mapOf(
                "effect" to effect.name,
                "soundEnabled" to soundEnabled,
            ),
        )
        if (!soundEnabled || isReleased) return

        val pool = soundPool ?: return
        val sampleId = soundIdByEffect[effect] ?: return
        try {
            if (sampleId in readySampleIds) {
                pool.play(
                    sampleId,
                    effect.defaultGain,
                    effect.defaultGain,
                    1,
                    0,
                    1.0f,
                )
            } else {
                pendingEffectOnLoad[sampleId] = effect
            }
        } catch (e: Exception) {
            SpeakStreakLogger.logError(
                context = "SoundEffectsManager.play",
                message = "Failed playing ${effect.name}",
                throwable = e,
            )
        }
    }

    /**
     * Cancels background preload work and releases native SoundPool resources inside ViewModel.onCleared().
     */
    fun release() {
        SpeakStreakLogger.logFunctionCall(fn = "SoundEffectsManager.release")
        isReleased = true
        ioScope.cancel()
        pendingEffectOnLoad.clear()
        readySampleIds.clear()
        soundIdByEffect.clear()
        try {
            soundPool?.release()
        } catch (e: Exception) {
            SpeakStreakLogger.logError(
                context = "SoundEffectsManager.release",
                message = "Error releasing SoundPool",
                throwable = e,
            )
        } finally {
            soundPool = null
        }
    }
}
