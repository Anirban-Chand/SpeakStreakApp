package com.speakstreak.app.speech

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.data.LessonCatalog
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.model.CareerTrack
import com.speakstreak.app.model.CoachCharacter
import java.util.Locale

/**
 * Plays pre-synthesized Chirp 3 HD `res/raw/voice_*.mp3` persona clips via [MediaPlayer] when
 * bundled, automatically falling back to on-device [CharacterVoicePlayer] (`TextToSpeech`) for
 * dynamic/unmapped lines or missing raw assets.
 */
class PersonaAudioPlayer(
    context: Context,
    private val onSpeakingStateChanged: (Boolean) -> Unit = {},
) {
    private val appContext: Context = context.applicationContext
    private val lock = Any()
    private var mediaPlayer: MediaPlayer? = null

    private val ttsFallback = CharacterVoicePlayer(
        context = appContext,
        onSpeakingStateChanged = onSpeakingStateChanged,
    )

    private val speechAudioAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    /**
     * Plays the matching bundled Chirp 3 HD MP3 clip if available; otherwise falls back to Android TTS.
     */
    @SuppressLint("DiscouragedApi")
    fun speak(text: String, character: CoachCharacter) {
        val cleanText = text.trim()
        if (cleanText.isBlank()) return

        val resourceName = resolveRawResourceName(character = character, text = cleanText)
        val rawResId = if (resourceName != null) {
            appContext.resources.getIdentifier(resourceName, "raw", appContext.packageName)
        } else {
            0
        }

        SpeakStreakLogger.logFunctionCall(
            fn = "PersonaAudioPlayer.speak",
            params = mapOf(
                "character" to character.name,
                "resourceName" to (resourceName ?: "UNMAPPED"),
                "hasBundledMp3" to (rawResId != 0),
                "charLength" to cleanText.length,
            ),
        )

        if (rawResId == 0) {
            releaseMediaPlayer()
            ttsFallback.speak(text = cleanText, character = character)
            return
        }

        ttsFallback.stop()
        if (!playBundledRawClip(rawResId = rawResId, fallbackText = cleanText, character = character)) {
            ttsFallback.speak(text = cleanText, character = character)
        }
    }

    /**
     * Immediately halts any active MediaPlayer clip or fallback TextToSpeech utterance.
     */
    fun stop() {
        SpeakStreakLogger.logFunctionCall(fn = "PersonaAudioPlayer.stop")
        releaseMediaPlayer()
        ttsFallback.stop()
        onSpeakingStateChanged(false)
    }

    /**
     * Releases MediaPlayer and TextToSpeech resources cleanly inside ViewModel.onCleared().
     */
    fun shutdown() {
        SpeakStreakLogger.logFunctionCall(fn = "PersonaAudioPlayer.shutdown")
        releaseMediaPlayer()
        ttsFallback.shutdown()
        onSpeakingStateChanged(false)
    }

    private fun playBundledRawClip(
        rawResId: Int,
        fallbackText: String,
        character: CoachCharacter,
    ): Boolean {
        synchronized(lock) {
            releaseMediaPlayerLocked()
            val player = MediaPlayer()
            return try {
                player.setAudioAttributes(speechAudioAttributes)
                appContext.resources.openRawResourceFd(rawResId)?.use { afd ->
                    player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                } ?: run {
                    runCatching { player.release() }
                    return false
                }
                player.setOnCompletionListener { completedPlayer ->
                    synchronized(lock) {
                        if (mediaPlayer === completedPlayer) {
                            releaseMediaPlayerLocked()
                        } else {
                            runCatching { completedPlayer.release() }
                        }
                    }
                    onSpeakingStateChanged(false)
                }
                player.setOnErrorListener { erroredPlayer, what, extra ->
                    SpeakStreakLogger.logError(
                        context = "PersonaAudioPlayer.onError",
                        message = "MediaPlayer error what=$what extra=$extra; falling back to TTS",
                    )
                    synchronized(lock) {
                        if (mediaPlayer === erroredPlayer) {
                            releaseMediaPlayerLocked()
                        } else {
                            runCatching { erroredPlayer.release() }
                        }
                    }
                    onSpeakingStateChanged(false)
                    ttsFallback.speak(text = fallbackText, character = character)
                    true
                }
                player.prepare()
                mediaPlayer = player
                onSpeakingStateChanged(true)
                player.start()
                true
            } catch (e: Exception) {
                SpeakStreakLogger.logError(
                    context = "PersonaAudioPlayer.playBundledRawClip",
                    message = "Failed to play bundled persona MP3; falling back to TTS",
                    throwable = e,
                )
                runCatching { player.release() }
                mediaPlayer = null
                onSpeakingStateChanged(false)
                false
            }
        }
    }

    private fun releaseMediaPlayer() {
        synchronized(lock) {
            releaseMediaPlayerLocked()
        }
    }

    private fun releaseMediaPlayerLocked() {
        val active = mediaPlayer ?: return
        mediaPlayer = null
        runCatching {
            if (active.isPlaying) {
                active.stop()
            }
        }
        runCatching { active.reset() }
        runCatching { active.release() }
    }

    companion object {
        private val whitespaceRegex = Regex("\\s+")

        private fun normalizeText(text: String): String =
            text.trim().replace(whitespaceRegex, " ")

        private val clipResourceMap: Map<Pair<CoachCharacter, String>, String> by lazy {
            buildMap {
                for (character in CoachCharacter.entries) {
                    val personaSlug = character.name.lowercase(Locale.ROOT)
                    put(character to normalizeText(character.pathPepTalk), "voice_${personaSlug}_pep")

                    val cheeringLine = character.reactionForScore(AppConfig.CLARITY_TIER_CHEERING_MIN).spokenLine
                    put(character to normalizeText(cheeringLine), "voice_${personaSlug}_reaction_cheering")

                    val happyLine = character.reactionForScore(AppConfig.CLARITY_TIER_ENCOURAGING_MIN).spokenLine
                    put(character to normalizeText(happyLine), "voice_${personaSlug}_reaction_happy")

                    val skepticalLine = character.reactionForScore(0).spokenLine
                    put(character to normalizeText(skepticalLine), "voice_${personaSlug}_reaction_skeptical")
                }

                for (track in CareerTrack.entries) {
                    for (lesson in LessonCatalog.getLessonsForTrack(track)) {
                        val personaSlug = lesson.character.name.lowercase(Locale.ROOT)
                        val resName = "voice_${personaSlug}_${lesson.id}"
                        put(lesson.character to normalizeText(lesson.characterPromptLine), resName)
                        lesson.drillPrompt?.let { prompt ->
                            put(lesson.character to normalizeText(prompt.scenarioText), resName)
                        }
                    }
                }
            }
        }

        /**
         * Resolves the Android `res/raw` resource name (`voice_<persona_id>_<clip>`) for a
         * known character line, or null for dynamic/unmapped strings.
         */
        fun resolveRawResourceName(character: CoachCharacter, text: String): String? =
            clipResourceMap[character to normalizeText(text)]
    }
}
