/*
 * Feature: Indian English (en-IN) Character Voice Player (CharacterVoicePlayer)
 *
 * Detailed Overview:
 * Wraps Android's on-device android.speech.tts.TextToSpeech engine initialized once at ViewModel
 * startup with Locale(AppConfig.TTS_LANGUAGE, AppConfig.TTS_COUNTRY) ("en-IN") so characters
 * (Vikram, Meera, Kabir, Dr. Ananya) speak prompt callouts and post-drill Clarity Score reactions
 * in crisp Indian English with zero cloud TTS cost:
 * 1. Non-Blocking Startup: Initializes asynchronously and degrades silently on headless emulators
 *    without TTS engines.
 * 2. Character Personality Tuning: Applies each CoachCharacter's calibrated pitch and speechRate
 *    before speaking with TextToSpeech.QUEUE_FLUSH.
 * 3. Mic-Safe Isolation: SpeakStreakViewModel calls stop() immediately before starting
 *    SpeechCaptureManager.startCapture(...) so microphone recording NEVER captures character audio,
 *    and calls shutdown() inside ViewModel.onCleared().
 *
 * Primary Use Cases:
 * 1. Speech Bubble Speaker Button: Plays or stops character dialogue on InteractiveSkillLessonScreen,
 *    DrillRecorderScreen, and CoachingResultScreen.
 * 2. Pre-Mic Silence Guarantee: Ensures zero audio bleed into SpeechRecognizer sessions.
 */
package com.speakstreak.app.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.model.CoachCharacter
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

/**
 * Shared lifecycle-aware wrapper around Android TextToSpeech configured for Indian English ("en-IN").
 *
 * @property context Application context used to initialize TextToSpeech without leaking Activities.
 * @property onSpeakingStateChanged Callback notifying ViewModel whether character TTS is currently speaking.
 */
class CharacterVoicePlayer(
    context: Context,
    private val onSpeakingStateChanged: (Boolean) -> Unit = {},
) {
    private val appContext: Context = context.applicationContext
    private val utteranceCounter = AtomicInteger(0)

    @Volatile
    private var ttsEngine: TextToSpeech? = null

    @Volatile
    private var isReady: Boolean = false

    init {
        initializeEngine()
    }

    /**
     * Initializes the single Android TextToSpeech instance for Locale("en", "IN") with fallback to Locale.ENGLISH.
     */
    private fun initializeEngine() {
        SpeakStreakLogger.logFunctionCall(
            fn = "CharacterVoicePlayer.initializeEngine",
            params = mapOf("locale" to "${AppConfig.TTS_LANGUAGE}-${AppConfig.TTS_COUNTRY}"),
        )
        try {
            ttsEngine = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = ttsEngine ?: return@TextToSpeech
                    val indianLocale = Locale(AppConfig.TTS_LANGUAGE, AppConfig.TTS_COUNTRY)
                    val langResult = engine.setLanguage(indianLocale)
                    if (langResult == TextToSpeech.LANG_MISSING_DATA ||
                        langResult == TextToSpeech.LANG_NOT_SUPPORTED
                    ) {
                        engine.setLanguage(Locale.ENGLISH)
                    }
                    engine.setOnUtteranceProgressListener(
                        object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                onSpeakingStateChanged(true)
                            }

                            override fun onDone(utteranceId: String?) {
                                onSpeakingStateChanged(false)
                            }

                            @Deprecated("Deprecated in UtteranceProgressListener")
                            override fun onError(utteranceId: String?) {
                                onSpeakingStateChanged(false)
                            }

                            override fun onError(utteranceId: String?, errorCode: Int) {
                                onSpeakingStateChanged(false)
                            }
                        },
                    )
                    isReady = true
                    SpeakStreakLogger.logFunctionCall(
                        fn = "CharacterVoicePlayer.onInitSuccess",
                        params = mapOf("langResult" to langResult),
                    )
                } else {
                    isReady = false
                    SpeakStreakLogger.logFunctionCall(
                        fn = "CharacterVoicePlayer.onInitUnavailable",
                        params = mapOf("status" to status),
                    )
                }
            }
        } catch (e: Exception) {
            isReady = false
            SpeakStreakLogger.logError(
                context = "CharacterVoicePlayer.initializeEngine",
                message = "TextToSpeech unavailable on this device/emulator",
                throwable = e,
            )
        }
    }

    /**
     * Speaks a short character dialogue line in Indian English using the persona's pitch and rate.
     * Flushes any previous line immediately.
     *
     * @param text Dialogue string to synthesize.
     * @param character CoachCharacter supplying pitch and speechRate tuning.
     */
    fun speak(text: String, character: CoachCharacter) {
        val cleanText = text.trim()
        SpeakStreakLogger.logFunctionCall(
            fn = "CharacterVoicePlayer.speak",
            params = mapOf(
                "character" to character.name,
                "isReady" to isReady,
                "charLength" to cleanText.length,
            ),
        )
        if (!isReady || cleanText.isBlank()) return

        val engine = ttsEngine ?: return
        try {
            engine.setPitch(character.ttsPitch)
            engine.setSpeechRate(character.ttsSpeechRate)
            val utteranceId = "${AppConfig.TTS_UTTERANCE_PREFIX}${utteranceCounter.incrementAndGet()}"
            onSpeakingStateChanged(true)
            val result = engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            if (result == TextToSpeech.ERROR) {
                onSpeakingStateChanged(false)
            }
        } catch (e: Exception) {
            onSpeakingStateChanged(false)
            SpeakStreakLogger.logError(
                context = "CharacterVoicePlayer.speak",
                message = "Failed to speak character line",
                throwable = e,
            )
        }
    }

    /**
     * Immediately halts any in-progress TextToSpeech playback. Called before mic capture starts
     * and when navigating between screens.
     */
    fun stop() {
        SpeakStreakLogger.logFunctionCall(
            fn = "CharacterVoicePlayer.stop",
            params = mapOf("isReady" to isReady),
        )
        onSpeakingStateChanged(false)
        try {
            ttsEngine?.stop()
        } catch (e: Exception) {
            SpeakStreakLogger.logError(
                context = "CharacterVoicePlayer.stop",
                message = "Error stopping TextToSpeech",
                throwable = e,
            )
        }
    }

    /**
     * Releases native TextToSpeech resources cleanly inside SpeakStreakViewModel.onCleared().
     */
    fun shutdown() {
        SpeakStreakLogger.logFunctionCall(fn = "CharacterVoicePlayer.shutdown")
        onSpeakingStateChanged(false)
        isReady = false
        try {
            ttsEngine?.stop()
            ttsEngine?.shutdown()
        } catch (e: Exception) {
            SpeakStreakLogger.logError(
                context = "CharacterVoicePlayer.shutdown",
                message = "Error shutting down TextToSpeech",
                throwable = e,
            )
        } finally {
            ttsEngine = null
        }
    }
}
