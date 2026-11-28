/*
 * Feature: Gender-Matched Indian English (en-IN) Character Voice Player (CharacterVoicePlayer)
 *
 * Detailed Overview:
 * Wraps Android's on-device android.speech.tts.TextToSpeech engine (paired with the Android 13+
 * <queries><intent><action android:name="android.intent.action.TTS_SERVICE"/></intent></queries>
 * declaration in AndroidManifest.xml so binding succeeds on Samsung Galaxy S24 Ultra and API 33+
 * devices) to voice all 6 corporate personas (Kabir, Naina, Ananya, Rohan, Arjun, Tara) in crisp,
 * gender-matched Indian English with zero cloud TTS cost:
 * 1. Explicit Speech AudioAttributes: Routes playback over USAGE_MEDIA + CONTENT_TYPE_SPEECH so
 *    character dialogue is clearly audible even when phone ringer is set to vibrate.
 * 2. Gender-Matched Voice Discovery: Inspects installed TextToSpeech Voices (Google Speech Services
 *    & Samsung TTS), scoring offline Indian English ("en-IN", with "en" fallback) voices matching
 *    CoachCharacter.gender (MALE vs FEMALE) via voice IDs and feature metadata, and pairing native
 *    voices with calibrated per-persona pitch & speechRate from AppConfig.
 * 3. Cold-Start Queuing & Mic-Safe Isolation: Queues early taps while TextToSpeech finishes binding
 *    so the first tap never drops silently, halts TTS immediately before SpeechCaptureManager starts
 *    listening, and shuts down cleanly inside SpeakStreakViewModel.onCleared().
 *
 * Primary Use Cases:
 * 1. Path Pep Talks & Speech Bubble Speaker Buttons: Plays/stops character lines across all screens.
 * 2. Gender-Distinct Executive Personas: Distinct male baritone vs. female vocal timbre per character.
 * 3. Pre-Mic Silence Guarantee: Zero TTS audio bleed into live SpeechRecognizer sessions.
 */
package com.speakstreak.app.speech

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.model.CharacterGender
import com.speakstreak.app.model.CoachCharacter
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

/**
 * Lightweight, pure-JVM-testable metadata summary of an installed Android TextToSpeech [Voice].
 *
 * @property name Unique voice identifier (e.g., "en-in-x-end-local" or "en-in-x-enc-local").
 * @property language ISO language code (e.g., "en" or "eng").
 * @property country ISO country code (e.g., "IN", "GB", "US").
 * @property quality Voice quality constant (e.g., Voice.QUALITY_HIGH = 400).
 * @property requiresNetwork True if the voice requires cloud synthesis.
 * @property features Set of engine feature strings attached to the voice.
 */
data class VoiceCandidateDescriptor(
    val name: String,
    val language: String,
    val country: String,
    val quality: Int,
    val requiresNetwork: Boolean,
    val features: Set<String> = emptySet(),
)

/**
 * Shared lifecycle-aware wrapper around Android TextToSpeech configured for gender-matched Indian English ("en-IN").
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

    @Volatile
    private var isInitializing: Boolean = false

    @Volatile
    private var pendingUtterance: Pair<String, CoachCharacter>? = null

    init {
        initializeEngine()
    }

    /**
     * Initializes the single Android TextToSpeech instance with speech AudioAttributes and Locale("en", "IN").
     */
    private fun initializeEngine() {
        if (isInitializing) return
        isInitializing = true
        SpeakStreakLogger.logFunctionCall(
            fn = "CharacterVoicePlayer.initializeEngine",
            params = mapOf("locale" to "${AppConfig.TTS_LANGUAGE}-${AppConfig.TTS_COUNTRY}"),
        )
        try {
            ttsEngine = TextToSpeech(appContext) { status ->
                isInitializing = false
                if (status == TextToSpeech.SUCCESS) {
                    val engine = ttsEngine ?: return@TextToSpeech
                    val speechAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                    engine.setAudioAttributes(speechAttributes)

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

                            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                                onSpeakingStateChanged(false)
                            }
                        },
                    )
                    isReady = true
                    SpeakStreakLogger.logFunctionCall(
                        fn = "CharacterVoicePlayer.onInitSuccess",
                        params = mapOf(
                            "langResult" to langResult,
                            "installedVoiceCount" to (runCatching { engine.voices?.size ?: 0 }.getOrDefault(0)),
                        ),
                    )

                    // Play any tap that arrived while TTS service was binding
                    val queued = pendingUtterance
                    pendingUtterance = null
                    if (queued != null) {
                        speak(text = queued.first, character = queued.second)
                    }
                } else {
                    isReady = false
                    pendingUtterance = null
                    SpeakStreakLogger.logFunctionCall(
                        fn = "CharacterVoicePlayer.onInitUnavailable",
                        params = mapOf("status" to status),
                    )
                }
            }
        } catch (e: Exception) {
            isInitializing = false
            isReady = false
            pendingUtterance = null
            SpeakStreakLogger.logError(
                context = "CharacterVoicePlayer.initializeEngine",
                message = "TextToSpeech unavailable on this device/emulator",
                throwable = e,
            )
        }
    }

    /**
     * Speaks a character dialogue line in Indian English using a gender-matched Voice (when
     * available on device) plus calibrated character pitch and speechRate. Queues automatically if
     * TextToSpeech is still completing its initial service bind.
     *
     * @param text Dialogue string to synthesize.
     * @param character CoachCharacter supplying gender, pitch, and speechRate tuning.
     */
    fun speak(text: String, character: CoachCharacter) {
        val cleanText = text.trim()
        SpeakStreakLogger.logFunctionCall(
            fn = "CharacterVoicePlayer.speak",
            params = mapOf(
                "character" to character.name,
                "gender" to character.gender.name,
                "isReady" to isReady,
                "charLength" to cleanText.length,
            ),
        )
        if (cleanText.isBlank()) return

        if (!isReady) {
            pendingUtterance = cleanText to character
            if (ttsEngine == null && !isInitializing) {
                initializeEngine()
            }
            return
        }

        val engine = ttsEngine ?: return
        try {
            val matchedGenderVoice = applyBestVoiceForCharacter(engine = engine, character = character)
            val effectivePitch = resolveEffectivePitch(
                character = character,
                matchedNativeGenderVoice = matchedGenderVoice,
            )
            engine.setPitch(effectivePitch)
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
     * Selects and binds the best installed English/Indian-English [Voice] matching [character]'s gender.
     *
     * @return True if an explicitly gender-tagged native Voice was matched and applied.
     */
    private fun applyBestVoiceForCharacter(engine: TextToSpeech, character: CoachCharacter): Boolean {
        val voices: Set<Voice> = runCatching { engine.voices }.getOrNull().orEmpty()
        if (voices.isEmpty()) return false

        val descriptorsByName = voices.associateBy(
            keySelector = { it.name },
            valueTransform = { voice ->
                VoiceCandidateDescriptor(
                    name = voice.name,
                    language = voice.locale?.language.orEmpty(),
                    country = voice.locale?.country.orEmpty(),
                    quality = voice.quality,
                    requiresNetwork = voice.isNetworkConnectionRequired,
                    features = voice.features.orEmpty(),
                )
            },
        )

        val bestDescriptor = selectBestVoiceDescriptor(
            candidates = descriptorsByName.values,
            targetGender = character.gender,
            personaSeed = character.ordinal,
        ) ?: return false

        val chosenVoice = voices.firstOrNull { it.name == bestDescriptor.name } ?: return false
        val setResult = runCatching { engine.setVoice(chosenVoice) }.getOrDefault(TextToSpeech.ERROR)
        val detectedGender = inferVoiceGender(bestDescriptor)
        SpeakStreakLogger.logFunctionCall(
            fn = "CharacterVoicePlayer.applyBestVoiceForCharacter",
            params = mapOf(
                "character" to character.name,
                "voiceName" to chosenVoice.name,
                "detectedGender" to (detectedGender?.name ?: "UNSPECIFIED"),
                "setResult" to setResult,
            ),
        )
        return setResult == TextToSpeech.SUCCESS && detectedGender == character.gender
    }

    /**
     * Immediately halts any in-progress or queued TextToSpeech playback. Called before mic capture
     * starts and when navigating between screens.
     */
    fun stop() {
        SpeakStreakLogger.logFunctionCall(
            fn = "CharacterVoicePlayer.stop",
            params = mapOf("isReady" to isReady),
        )
        pendingUtterance = null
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
        pendingUtterance = null
        onSpeakingStateChanged(false)
        isReady = false
        isInitializing = false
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

    companion object {
        // Known male & female voice token hints across Google TTS (com.google.android.tts) & Samsung SMT
        private val MALE_VOICE_TOKENS = listOf(
            "#male",
            "gender=male",
            "_male",
            "-male",
            "en-in-x-end",
            "en-in-x-ene",
            "en-gb-x-rjs",
            "en-gb-x-fis",
            "en-us-x-iom",
            "en-us-x-tpd",
            "ravi",
            "prabhat",
            "m00",
            "m01",
        )

        private val FEMALE_VOICE_TOKENS = listOf(
            "#female",
            "gender=female",
            "_female",
            "-female",
            "en-in-x-ena",
            "en-in-x-enc",
            "en-in-x-ahp",
            "en-gb-x-gba",
            "en-gb-x-gbg",
            "en-us-x-sfg",
            "en-us-x-tpf",
            "veena",
            "heera",
            "neerja",
            "priya",
            "f00",
            "f01",
        )

        /**
         * Infers [CharacterGender] from a [VoiceCandidateDescriptor]'s name and feature set when
         * known Google TTS or Samsung TTS gender markers are present.
         *
         * @param candidate VoiceCandidateDescriptor to inspect.
         * @return Detected CharacterGender, or null if the voice ID carries no gender metadata.
         */
        fun inferVoiceGender(candidate: VoiceCandidateDescriptor): CharacterGender? {
            val combined = buildString {
                append(candidate.name.lowercase(Locale.ROOT))
                append(' ')
                for (feat in candidate.features) {
                    append(feat.lowercase(Locale.ROOT))
                    append(' ')
                }
            }
            // Check FEMALE first because "female" contains substring "male"
            if (FEMALE_VOICE_TOKENS.any { token -> combined.contains(token) } ||
                Regex("""\bfemale\b""").containsMatchIn(combined)
            ) {
                return CharacterGender.FEMALE
            }
            if (MALE_VOICE_TOKENS.any { token -> combined.contains(token) } ||
                Regex("""\bmale\b""").containsMatchIn(combined)
            ) {
                return CharacterGender.MALE
            }
            return null
        }

        /**
         * Selects the best English [VoiceCandidateDescriptor] for [targetGender], strongly
         * prioritizing Indian English ("en-IN"), gender match, local/offline availability, and voice quality.
         *
         * @param candidates Available voice descriptors on the device.
         * @param targetGender Desired CharacterGender (MALE or FEMALE).
         * @param personaSeed Deterministic character index selecting consistently among tied voices.
         * @return Highest-scoring English VoiceCandidateDescriptor, or null if no English voice exists.
         */
        fun selectBestVoiceDescriptor(
            candidates: Collection<VoiceCandidateDescriptor>,
            targetGender: CharacterGender,
            personaSeed: Int = 0,
        ): VoiceCandidateDescriptor? {
            val englishVoices = candidates.filter {
                it.language.startsWith("en", ignoreCase = true)
            }
            if (englishVoices.isEmpty()) return null

            val ranked = englishVoices.sortedWith(
                compareByDescending<VoiceCandidateDescriptor> { candidate ->
                    var score = 0
                    val detected = inferVoiceGender(candidate)
                    when {
                        detected == targetGender -> score += 500
                        detected == null -> score += 120
                        else -> score -= 350 // Avoid opposite-gender voice whenever another English voice exists
                    }
                    if (candidate.country.equals("IN", ignoreCase = true) ||
                        candidate.country.equals("IND", ignoreCase = true) ||
                        candidate.name.contains("en-in", ignoreCase = true)
                    ) {
                        score += 300
                    } else if (candidate.country.equals("GB", ignoreCase = true)) {
                        score += 80
                    }
                    if (!candidate.requiresNetwork) {
                        score += 140
                    }
                    score += candidate.quality.coerceIn(0, 500) / 5
                    score
                }.thenBy { it.name },
            )

            // If multiple top-tier voices share the exact same top gender + locale profile, pick deterministically by personaSeed
            val top = ranked.first()
            val topGender = inferVoiceGender(top)
            val topIsIn = top.country.equals("IN", ignoreCase = true) || top.name.contains("en-in", ignoreCase = true)
            val peerPool = ranked.filter {
                inferVoiceGender(it) == topGender &&
                    (it.country.equals("IN", ignoreCase = true) || it.name.contains("en-in", ignoreCase = true)) == topIsIn &&
                    it.requiresNetwork == top.requiresNetwork
            }
            return peerPool[personaSeed.mod(peerPool.size)]
        }

        /**
         * Computes the optimal TTS pitch multiplier: subtle natural variation when a native
         * gender-matched voice is already selected, or full baritone/feminine pitch separation
         * from AppConfig when sharing an untagged base voice.
         *
         * @param character CoachCharacter speaking.
         * @param matchedNativeGenderVoice True when engine.setVoice bound a voice matching character.gender.
         * @return Clamped pitch multiplier in [0.75f..1.25f].
         */
        fun resolveEffectivePitch(
            character: CoachCharacter,
            matchedNativeGenderVoice: Boolean,
        ): Float {
            if (!matchedNativeGenderVoice) {
                return character.ttsPitch.coerceIn(0.75f, 1.25f)
            }
            // Native voice already carries natural male/female vocal formants; blend 45% toward 1.0f for crisp realism
            val blended = 1.0f + ((character.ttsPitch - 1.0f) * 0.45f)
            return blended.coerceIn(0.88f, 1.12f)
        }
    }
}
