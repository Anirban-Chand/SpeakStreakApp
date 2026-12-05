/*
 * Feature: SpeakStreak Central MVVM ViewModel (SpeakStreakViewModel)
 *
 * Detailed Overview:
 * Orchestrates unidirectional state flow across HomePathScreen, InteractiveSkillLessonScreen,
 * DrillRecorderScreen, and CoachingResultScreen via one immutable StateFlow<SpeakStreakUiState>.
 * Coordinates:
 * 1. Reactive Duolingo Theme & Course Progression (ProgressStore + StreakStore): Hydrates Dark/Light
 *    theme, active CareerTrack, completed lesson IDs, XP, and daily streak at startup. Toggles
 *    Dark/Light theme purely via StateFlow without ever calling Activity.recreate().
 * 2. Interactive Skill Drills (Lessons 1 & 2): Evaluates Sharp Opener multiple-choice selections
 *    and Cut the Fluff word-chip strikeouts, awarding +15/+20 XP, updating daily streak, and
 *    playing Duolingo ANSWER_CORRECT / ANSWER_WRONG chimes.
 * 3. Zero-Asset Sound Design & Gender-Matched Character Voices (SoundEffectsManager +
 *    CharacterVoicePlayer): Preloads procedural 44.1kHz PCM WAV clips in SoundPool, persists
 *    Sound On/Off preference, speaks gender-matched en-IN character lines, halts TTS + delays mic
 *    capture by MIC_START_SOUND_DELAY_MS after MIC_START so SpeechRecognizer never records app
 *    audio, and releases both audio engines cleanly inside onCleared().
 * 4. API 33+ On-Device Speech & Gemini 4 Coaching (Lessons 3 & 4): Preserves SpeechModelHelper,
 *    SpeechCaptureManager, TelemetryEngine, and GeminiCoachClient ("gemini-4-hydrogen",
 *    ThinkingLevel.LOW), awarding +35/+50 XP, playing LESSON_COMPLETE fanfare, and unlocking the
 *    Unit Crown on Boss Roleplay completion.
 *
 * Primary Use Cases:
 * 1. Top-Bar Domain, Sound & Theme Switching: Instant domain, mute, and palette transitions.
 * 2. Winding 4-Lesson Path Progression: Supports both sequential progression and tap-any-node demos.
 * 3. Zero-Burn Voice & Boss Coaching: Local telemetry + grounded Gemini 4 rewrites + character reactions.
 */
package com.speakstreak.app.ui.viewmodel

import android.app.Application
import android.speech.SpeechRecognizer
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.speakstreak.app.ai.GeminiCoachClient
import com.speakstreak.app.ai.OpsAgentClient
import com.speakstreak.app.audio.SoundEffect
import com.speakstreak.app.audio.SoundEffectsManager
import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.data.LessonCatalog
import com.speakstreak.app.data.ProgressStore
import com.speakstreak.app.data.PromptCatalog
import com.speakstreak.app.data.StreakStore
import com.speakstreak.app.data.ThemePreference
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.model.CareerTrack
import com.speakstreak.app.model.CoachCharacter
import com.speakstreak.app.model.DrillPrompt
import com.speakstreak.app.model.Lesson
import com.speakstreak.app.model.LessonType
import com.speakstreak.app.model.OpsExecutionResult
import com.speakstreak.app.model.OpsProposalResult
import com.speakstreak.app.model.OpsTrack
import com.speakstreak.app.model.OpsUiState
import com.speakstreak.app.model.PaceStatus
import com.speakstreak.app.model.SessionMetricPoint
import com.speakstreak.app.model.SpeakingScreenMode
import com.speakstreak.app.model.SpeechTelemetry
import com.speakstreak.app.speech.PersonaAudioPlayer
import com.speakstreak.app.speech.SpeechCaptureListener
import com.speakstreak.app.speech.SpeechCaptureManager
import com.speakstreak.app.speech.SpeechCaptureState
import com.speakstreak.app.speech.SpeechModelHelper
import com.speakstreak.app.telemetry.TelemetryEngine
import com.speakstreak.app.ui.state.CoachingUiState
import com.speakstreak.app.ui.state.SpeakStreakUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.max

/**
 * Shared MVVM ViewModel exposing one immutable StateFlow<SpeakStreakUiState> across all screens.
 *
 * @property application Application context backing stores, TTS, STT, and Gemini 4 coaching.
 */
class SpeakStreakViewModel(application: Application) : AndroidViewModel(application) {

    private val streakStore = StreakStore(application.applicationContext)
    private val progressStore = ProgressStore(application.applicationContext)
    private val soundEffectsManager = SoundEffectsManager(application.applicationContext)
    private val coachClient = GeminiCoachClient(modelName = AppConfig.DEFAULT_COACH_MODEL)
    private val opsAgentClient = OpsAgentClient()
    private val speechModelHelper = SpeechModelHelper(application.applicationContext)

    private val initialTrack: CareerTrack = progressStore.getActiveDomain()
    private val initialCompletedIds: Set<String> = progressStore.getCompletedLessonIds()
    private val initialActiveLesson: Lesson = resolveDefaultActiveLesson(
        track = initialTrack,
        completedIds = initialCompletedIds,
    )
    private val initialSpeakerId: String = progressStore.getSpeakerId()
    private val initialDefaultOpsTrack: OpsTrack = progressStore.getDefaultOpsTrack()
    private val initialDefaultLandingMode: SpeakingScreenMode = progressStore.getDefaultLandingMode()
    private val initialThemePreference: ThemePreference = progressStore.getThemePreference()
    private val initialSessionHistory: List<SessionMetricPoint> = progressStore.getSessionHistory()

    private val _uiState = MutableStateFlow(
        SpeakStreakUiState(
            isDarkTheme = initialThemePreference == ThemePreference.DARK,
            isSoundEnabled = soundEffectsManager.isSoundEnabled(),
            selectedTrack = initialTrack,
            activeLesson = initialActiveLesson,
            activePrompt = initialActiveLesson.drillPrompt ?: PromptCatalog.getPromptForTrack(initialTrack),
            streakDays = streakStore.getStreakCount(),
            lastCompletedDate = streakStore.getLastCompletedDate(),
            totalXp = progressStore.getTotalXp(),
            completedLessonIds = initialCompletedIds,
            speakingMode = initialDefaultLandingMode,
            opsState = OpsUiState(selectedOpsTrack = initialDefaultOpsTrack),
            speakerId = initialSpeakerId,
            defaultOpsTrack = initialDefaultOpsTrack,
            defaultLandingMode = initialDefaultLandingMode,
            themePreference = initialThemePreference,
            sessionHistory = initialSessionHistory,
        ),
    )

    /** Single immutable UI state stream observed by MainActivity and all SpeakStreak screens. */
    val uiState: StateFlow<SpeakStreakUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var micStartJob: Job? = null
    private var coachingJob: Job? = null
    private var opsProposalJob: Job? = null
    private var opsExecutionJob: Job? = null
    private var opsActionsJob: Job? = null

    private val characterVoicePlayer = PersonaAudioPlayer(
        context = application.applicationContext,
        onSpeakingStateChanged = { speaking ->
            _uiState.update { current ->
                current.copy(isCharacterSpeaking = speaking)
            }
        },
    )

    private val speechCaptureManager = SpeechCaptureManager(
        context = application.applicationContext,
        listener = object : SpeechCaptureListener {
            override fun onPartialTranscript(partialText: String) {
                SpeakStreakLogger.logFunctionCall(
                    fn = "SpeakStreakViewModel.onPartialTranscript",
                    params = mapOf("charLength" to partialText.length),
                )
                _uiState.update { current ->
                    current.copy(
                        partialTranscript = partialText,
                        transcriptErrorMessage = null,
                        captureState = if (current.isRecording) SpeechCaptureState.LISTENING else current.captureState,
                    )
                }
            }

            override fun onFinalUtterance(finalText: String) {
                SpeakStreakLogger.logFunctionCall(
                    fn = "SpeakStreakViewModel.onFinalUtterance",
                    params = mapOf("charLength" to finalText.length),
                )
                _uiState.update { current ->
                    val merged = if (current.committedTranscript.isBlank()) {
                        finalText
                    } else {
                        "${current.committedTranscript.trim()} $finalText"
                    }
                    current.copy(
                        committedTranscript = merged,
                        partialTranscript = "",
                        isSampleSpeechEnabled = false,
                        transcriptErrorMessage = null,
                    )
                }
            }

            override fun onPauseMeasured(pauseMs: Long) {
                SpeakStreakLogger.logFunctionCall(
                    fn = "SpeakStreakViewModel.onPauseMeasured",
                    params = mapOf("pauseMs" to pauseMs),
                )
                _uiState.update { current ->
                    val previousMax = current.measuredLongestPauseMs ?: 0L
                    current.copy(measuredLongestPauseMs = max(previousMax, pauseMs))
                }
            }

            override fun onRecoveredDisfluenciesChanged(recoveredDisfluencies: Map<String, Int>) {
                _uiState.update { current ->
                    if (current.isSampleSpeechEnabled) {
                        current
                    } else {
                        current.copy(recoveredDisfluencies = recoveredDisfluencies)
                    }
                }
            }

            override fun onCaptureError(errorCode: Int, isRecoverableSilence: Boolean) {
                SpeakStreakLogger.logFunctionCall(
                    fn = "SpeakStreakViewModel.onCaptureError",
                    params = mapOf(
                        "errorCode" to errorCode,
                        "isRecoverableSilence" to isRecoverableSilence,
                    ),
                )
                if (isRecoverableSilence) {
                    _uiState.update { current ->
                        current.copy(
                            partialTranscript = "",
                            captureState = if (current.isRecording) {
                                SpeechCaptureState.LISTENING
                            } else {
                                SpeechCaptureState.NO_SPEECH_DETECTED
                            },
                        )
                    }
                } else {
                    stopTimerOnly()
                    val mappedState = when (errorCode) {
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> SpeechCaptureState.PERMISSION_DENIED
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                        -> SpeechCaptureState.NO_SPEECH_DETECTED
                        else -> SpeechCaptureState.RECOGNIZER_UNAVAILABLE
                    }
                    _uiState.update { current ->
                        current.copy(
                            isRecording = false,
                            captureState = mappedState,
                        )
                    }
                }
            }

            override fun onCaptureStarted() {
                SpeakStreakLogger.logFunctionCall(fn = "SpeakStreakViewModel.onCaptureStarted")
                _uiState.update { current ->
                    if (current.isRecording) {
                        current.copy(captureState = SpeechCaptureState.LISTENING)
                    } else {
                        current
                    }
                }
            }

            override fun onCaptureStopped() {
                SpeakStreakLogger.logFunctionCall(fn = "SpeakStreakViewModel.onCaptureStopped")
                _uiState.update { current ->
                    if (current.isRecording) {
                        current.copy(
                            isRecording = false,
                            captureState = if (current.remainingSeconds == 0) {
                                SpeechCaptureState.COMPLETED
                            } else {
                                SpeechCaptureState.PAUSED
                            },
                        )
                    } else {
                        current
                    }
                }
            }
        },
    )

    init {
        checkOnDeviceSpeechModel()
    }

    /**
     * Toggles between Duolingo Dark (#131F24) and Light (#FFFFFF) themes purely via reactive
     * StateFlow state and persists the choice in ProgressStore without recreating the Activity.
     */
    fun toggleTheme() {
        val nextDark = !_uiState.value.isDarkTheme
        val nextPref = if (nextDark) ThemePreference.DARK else ThemePreference.LIGHT
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeakStreakViewModel.toggleTheme",
            params = mapOf("isDarkTheme" to nextDark),
        )
        progressStore.setThemePreference(nextPref)
        _uiState.update { current ->
            current.copy(
                isDarkTheme = nextDark,
                themePreference = nextPref,
            )
        }
    }

    /**
     * Persists buffered operator profile & app preferences from ProfilePreferencesScreen.
     */
    fun saveProfileSettings(
        speakerId: String,
        defaultOpsTrack: OpsTrack,
        defaultLandingMode: SpeakingScreenMode,
        themePreference: ThemePreference,
        isSoundEnabled: Boolean = _uiState.value.isSoundEnabled,
    ) {
        val cleanedSpeakerId = speakerId.trim().ifEmpty { AppConfig.DEFAULT_SPEAKER_ID }
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeakStreakViewModel.saveProfileSettings",
            params = mapOf(
                "speakerId" to cleanedSpeakerId,
                "defaultOpsTrack" to defaultOpsTrack.name,
                "defaultLandingMode" to defaultLandingMode.name,
                "themePreference" to themePreference.name,
                "isSoundEnabled" to isSoundEnabled,
            ),
        )
        progressStore.setSpeakerId(cleanedSpeakerId)
        progressStore.setDefaultOpsTrack(defaultOpsTrack)
        progressStore.setDefaultLandingMode(defaultLandingMode)
        progressStore.setThemePreference(themePreference)
        if (!isSoundEnabled) {
            characterVoicePlayer.stop()
        }
        soundEffectsManager.setSoundEnabled(isSoundEnabled)

        _uiState.update { current ->
            current.copy(
                speakerId = cleanedSpeakerId,
                defaultOpsTrack = defaultOpsTrack,
                defaultLandingMode = defaultLandingMode,
                themePreference = themePreference,
                isDarkTheme = themePreference == ThemePreference.DARK,
                isSoundEnabled = isSoundEnabled,
                opsState = current.opsState.copy(selectedOpsTrack = defaultOpsTrack),
            )
        }
    }

    /**
     * Toggles Duolingo UI sound effects On/Off from the top-bar speaker button and persists the
     * preference in SharedPreferences. Also stops any active character TTS when muting.
     */
    fun toggleSoundEnabled() {
        val nextEnabled = !_uiState.value.isSoundEnabled
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeakStreakViewModel.toggleSoundEnabled",
            params = mapOf("isSoundEnabled" to nextEnabled),
        )
        if (!nextEnabled) {
            characterVoicePlayer.stop()
        }
        soundEffectsManager.setSoundEnabled(nextEnabled)
        _uiState.update { current ->
            current.copy(isSoundEnabled = nextEnabled)
        }
    }

    /**
     * Plays a procedural Duolingo [SoundEffect] through SoundEffectsManager when sound is enabled.
     *
     * @param effect SoundEffect to trigger.
     */
    fun playSound(effect: SoundEffect) {
        soundEffectsManager.play(effect)
    }

    /**
     * Runs a non-blocking API 33+ check for the "en-IN" on-device speech recognition model and
     * updates SpeakStreakUiState.speechModelState for compact UI status display.
     */
    fun checkOnDeviceSpeechModel() {
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeakStreakViewModel.checkOnDeviceSpeechModel",
            params = mapOf("locale" to AppConfig.STT_DEFAULT_LOCALE),
        )
        speechModelHelper.checkAndEnsureModel(
            localeTag = AppConfig.STT_DEFAULT_LOCALE,
            onStateChanged = { modelState ->
                _uiState.update { current ->
                    current.copy(speechModelState = modelState)
                }
            },
        )
    }

    /**
     * Switches the active CareerTrack from the top-bar Domain Switcher, persists the selection,
     * and points activeLesson at the track's next uncompleted lesson node.
     *
     * @param track Newly selected CareerTrack.
     */
    fun selectTrack(track: CareerTrack) {
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeakStreakViewModel.selectTrack",
            params = mapOf("track" to track.name),
        )
        characterVoicePlayer.stop()
        stopCaptureSession(targetState = SpeechCaptureState.READY)
        speechCaptureManager.resetSessionTelemetry()
        progressStore.setActiveDomain(track)

        _uiState.update { current ->
            val nextLesson = resolveDefaultActiveLesson(track, current.completedLessonIds)
            val prompt = nextLesson.drillPrompt ?: PromptCatalog.getPromptForTrack(track)
            current.copy(
                selectedTrack = track,
                activeLesson = nextLesson,
                activePrompt = prompt,
                selectedOptionId = null,
                struckChipIndices = emptySet(),
                skillCheckSubmitted = false,
                skillCheckPassed = false,
                skillFeedbackText = "",
                lastSkillEarnedXp = 0,
                isSampleSpeechEnabled = false,
                committedTranscript = "",
                partialTranscript = "",
                recoveredDisfluencies = emptyMap(),
                elapsedSeconds = 0,
                remainingSeconds = AppConfig.DRILL_DURATION_SECONDS,
                measuredLongestPauseMs = null,
                transcriptErrorMessage = null,
            )
        }
    }

    /**
     * Opens any of the 4 lesson nodes on HomePathScreen (supporting both sequential play and
     * tap-any-node demo flexibility), plays the upbeat LESSON_START arpeggio, and resets state cleanly.
     *
     * @param lesson Lesson node tapped by the user.
     */
    fun openLesson(lesson: Lesson) {
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeakStreakViewModel.openLesson",
            params = mapOf(
                "lessonId" to lesson.id,
                "type" to lesson.type.name,
                "stepNumber" to lesson.stepNumber,
            ),
        )
        characterVoicePlayer.stop()
        stopCaptureSession(targetState = SpeechCaptureState.READY)
        speechCaptureManager.resetSessionTelemetry()
        soundEffectsManager.play(SoundEffect.LESSON_START)
        val resolvedPrompt = lesson.drillPrompt ?: PromptCatalog.getPromptForTrack(lesson.track)

        _uiState.update { current ->
            current.copy(
                speakingMode = SpeakingScreenMode.PRACTICE,
                selectedTrack = lesson.track,
                activeLesson = lesson,
                activePrompt = resolvedPrompt,
                selectedOptionId = null,
                struckChipIndices = emptySet(),
                skillCheckSubmitted = false,
                skillCheckPassed = false,
                skillFeedbackText = "",
                lastSkillEarnedXp = 0,
                remainingSeconds = AppConfig.DRILL_DURATION_SECONDS,
                elapsedSeconds = 0,
                isRecording = false,
                captureState = SpeechCaptureState.READY,
                committedTranscript = "",
                partialTranscript = "",
                recoveredDisfluencies = emptyMap(),
                isSampleSpeechEnabled = false,
                measuredLongestPauseMs = null,
                transcriptErrorMessage = null,
            )
        }
    }

    /**
     * Toggles Indian English ("en-IN") character voice playback for a speech bubble.
     * Automatically pauses active mic capture if needed so audio streams never collide.
     *
     * @param text Spoken line to play.
     * @param character CoachCharacter persona voicing the line.
     */
    fun toggleCharacterVoice(text: String, character: CoachCharacter) {
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeakStreakViewModel.toggleCharacterVoice",
            params = mapOf(
                "character" to character.name,
                "wasSpeaking" to _uiState.value.isCharacterSpeaking,
            ),
        )
        if (_uiState.value.isCharacterSpeaking) {
            characterVoicePlayer.stop()
            return
        }
        if (_uiState.value.isRecording) {
            stopCaptureSession(targetState = SpeechCaptureState.PAUSED)
        }
        characterVoicePlayer.speak(text = text, character = character)
    }

    /**
     * Stops any active character TTS playback (used when navigating away from a lesson screen).
     */
    fun stopCharacterVoice() {
        SpeakStreakLogger.logFunctionCall(fn = "SpeakStreakViewModel.stopCharacterVoice")
        characterVoicePlayer.stop()
    }

    /**
     * Selects a candidate answer option ("A", "B", or "C") inside Lesson 1 (SHARP_OPENER).
     *
     * @param optionId Selected MultipleChoiceOption ID.
     */
    fun selectMultipleChoiceOption(optionId: String) {
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeakStreakViewModel.selectMultipleChoiceOption",
            params = mapOf("optionId" to optionId),
        )
        if (_uiState.value.skillCheckSubmitted) return
        _uiState.update { current ->
            current.copy(selectedOptionId = optionId)
        }
    }

    /**
     * Toggles strikeout state on a word chip inside Lesson 2 (CUT_THE_FLUFF).
     *
     * @param chipIndex Index of the tapped WordChipItem.
     */
    fun toggleWordChip(chipIndex: Int) {
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeakStreakViewModel.toggleWordChip",
            params = mapOf("chipIndex" to chipIndex),
        )
        if (_uiState.value.skillCheckSubmitted) return
        _uiState.update { current ->
            val nextSet = if (chipIndex in current.struckChipIndices) {
                current.struckChipIndices - chipIndex
            } else {
                current.struckChipIndices + chipIndex
            }
            current.copy(struckChipIndices = nextSet)
        }
    }

    /**
     * Evaluates the user's answer in Lesson 1 (SHARP_OPENER) or Lesson 2 (CUT_THE_FLUFF),
     * playing ANSWER_CORRECT or ANSWER_WRONG, revealing Duolingo's slide-up green ("Nice!") or
     * coral red ("Almost!") check banner, and persisting XP + calendar streak on success.
     */
    fun submitSkillCheck() {
        val snapshot = _uiState.value
        val lesson = snapshot.activeLesson
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeakStreakViewModel.submitSkillCheck",
            params = mapOf(
                "lessonId" to lesson.id,
                "lessonType" to lesson.type.name,
            ),
        )

        when (lesson.type) {
            LessonType.SHARP_OPENER -> {
                val chosen = lesson.multipleChoiceOptions.firstOrNull {
                    it.id == snapshot.selectedOptionId
                } ?: return

                if (chosen.isCorrect) {
                    soundEffectsManager.play(SoundEffect.ANSWER_CORRECT)
                    val progressUpdate = progressStore.recordLessonCompleted(lesson)
                    val streakUpdate = streakStore.recordCompletion()
                    _uiState.update { current ->
                        current.copy(
                            completedLessonIds = progressUpdate.completedLessonIds,
                            totalXp = progressUpdate.totalXp,
                            streakDays = streakUpdate.streakDays,
                            lastCompletedDate = streakUpdate.lastCompletedDate,
                            skillCheckSubmitted = true,
                            skillCheckPassed = true,
                            skillFeedbackText = chosen.feedback,
                            lastSkillEarnedXp = progressUpdate.xpEarnedThisRep,
                        )
                    }
                } else {
                    soundEffectsManager.play(SoundEffect.ANSWER_WRONG)
                    _uiState.update { current ->
                        current.copy(
                            skillCheckSubmitted = true,
                            skillCheckPassed = false,
                            skillFeedbackText = chosen.feedback,
                            lastSkillEarnedXp = 0,
                        )
                    }
                }
            }

            LessonType.CUT_THE_FLUFF -> {
                val expectedFluffIndices = lesson.wordChips
                    .filter { it.isFluff }
                    .map { it.index }
                    .toSet()
                val isExactMatch = snapshot.struckChipIndices == expectedFluffIndices

                if (isExactMatch) {
                    soundEffectsManager.play(SoundEffect.ANSWER_CORRECT)
                    val progressUpdate = progressStore.recordLessonCompleted(lesson)
                    val streakUpdate = streakStore.recordCompletion()
                    _uiState.update { current ->
                        current.copy(
                            completedLessonIds = progressUpdate.completedLessonIds,
                            totalXp = progressUpdate.totalXp,
                            streakDays = streakUpdate.streakDays,
                            lastCompletedDate = streakUpdate.lastCompletedDate,
                            skillCheckSubmitted = true,
                            skillCheckPassed = true,
                            skillFeedbackText = "Pure signal: \"${lesson.cleanTargetSentence}\"",
                            lastSkillEarnedXp = progressUpdate.xpEarnedThisRep,
                        )
                    }
                } else {
                    soundEffectsManager.play(SoundEffect.ANSWER_WRONG)
                    _uiState.update { current ->
                        current.copy(
                            skillCheckSubmitted = true,
                            skillCheckPassed = false,
                            skillFeedbackText = "Strike out every filler chip (um, uh, basically, actually, like, you know) while keeping all core facts untouched.",
                            lastSkillEarnedXp = 0,
                        )
                    }
                }
            }

            else -> Unit
        }
    }

    /**
     * Dismisses a failed skill check banner so the learner can revise their selection immediately.
     */
    fun retrySkillCheck() {
        SpeakStreakLogger.logFunctionCall(fn = "SpeakStreakViewModel.retrySkillCheck")
        _uiState.update { current ->
            current.copy(
                skillCheckSubmitted = false,
                skillCheckPassed = false,
                skillFeedbackText = "",
            )
        }
    }

    /**
     * Resets the 60-second timer, transcript, and speech capture state for a fresh speaking rep.
     */
    fun prepareFreshDrill() {
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeakStreakViewModel.prepareFreshDrill",
            params = mapOf(
                "track" to _uiState.value.selectedTrack.name,
                "lessonId" to _uiState.value.activeLesson.id,
            ),
        )
        characterVoicePlayer.stop()
        stopCaptureSession(targetState = SpeechCaptureState.READY)
        speechCaptureManager.resetSessionTelemetry()
        _uiState.update { current ->
            current.copy(
                remainingSeconds = AppConfig.DRILL_DURATION_SECONDS,
                elapsedSeconds = 0,
                isRecording = false,
                captureState = SpeechCaptureState.READY,
                committedTranscript = "",
                partialTranscript = "",
                recoveredDisfluencies = emptyMap(),
                isSampleSpeechEnabled = false,
                measuredLongestPauseMs = null,
                transcriptErrorMessage = null,
            )
        }
    }

    /**
     * Halts any active character TTS playback first, verifies RECORD_AUDIO permission, plays the
     * rising MIC_START blip, and starts live API 33+ on-device SpeechRecognizer capture after
     * MIC_START_SOUND_DELAY_MS so SpeechRecognizer never self-captures the UI blip.
     */
    fun startRecording() {
        val snapshot = _uiState.value
        val activeTrack = if (snapshot.speakingMode == SpeakingScreenMode.ACTION_OPS) {
            snapshot.opsState.selectedOpsTrack.careerTrack
        } else {
            snapshot.selectedTrack
        }
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeakStreakViewModel.startRecording",
            params = mapOf(
                "track" to activeTrack.name,
                "mode" to snapshot.speakingMode.name,
                "remainingSeconds" to snapshot.remainingSeconds,
            ),
        )

        // CRITICAL: Stop character TTS immediately so microphone capture never records TTS audio.
        characterVoicePlayer.stop()
        micStartJob?.cancel()
        micStartJob = null

        if (!speechCaptureManager.hasRecordAudioPermission()) {
            soundEffectsManager.play(SoundEffect.ANSWER_WRONG)
            _uiState.update { current ->
                current.copy(
                    isRecording = false,
                    captureState = SpeechCaptureState.PERMISSION_DENIED,
                )
            }
            return
        }

        if (!speechCaptureManager.isRecognitionAvailable()) {
            soundEffectsManager.play(SoundEffect.ANSWER_WRONG)
            _uiState.update { current ->
                current.copy(
                    isRecording = false,
                    captureState = SpeechCaptureState.RECOGNIZER_UNAVAILABLE,
                )
            }
            return
        }

        var shouldResetSession = false
        _uiState.update { current ->
            val restartingCompletedDrill = current.remainingSeconds <= 0
            shouldResetSession = restartingCompletedDrill ||
                current.isSampleSpeechEnabled ||
                (current.committedTranscript.isBlank() && current.elapsedSeconds == 0)

            val resetRemaining = if (restartingCompletedDrill) {
                AppConfig.DRILL_DURATION_SECONDS
            } else {
                current.remainingSeconds
            }
            val resetElapsed = if (restartingCompletedDrill || current.isSampleSpeechEnabled) {
                0
            } else {
                current.elapsedSeconds
            }
            val clearedText = if (current.isSampleSpeechEnabled) "" else current.committedTranscript
            val resetPause = if (restartingCompletedDrill || current.isSampleSpeechEnabled) {
                null
            } else {
                current.measuredLongestPauseMs
            }
            val resetRecovered = if (shouldResetSession) emptyMap() else current.recoveredDisfluencies

            current.copy(
                remainingSeconds = resetRemaining,
                elapsedSeconds = resetElapsed,
                committedTranscript = clearedText,
                partialTranscript = "",
                recoveredDisfluencies = resetRecovered,
                isSampleSpeechEnabled = false,
                measuredLongestPauseMs = resetPause,
                transcriptErrorMessage = null,
                isRecording = true,
                captureState = SpeechCaptureState.LISTENING,
            )
        }

        val shouldDelayForBlip = _uiState.value.isSoundEnabled
        soundEffectsManager.play(SoundEffect.MIC_START)
        startCountdownTimer()
        micStartJob = viewModelScope.launch {
            if (shouldDelayForBlip) {
                delay(AppConfig.MIC_START_SOUND_DELAY_MS)
            }
            if (_uiState.value.isRecording) {
                speechCaptureManager.startCapture(
                    track = activeTrack,
                    resetAccumulatedSession = shouldResetSession,
                )
            }
        }
    }

    /**
     * Stops or pauses active speech capture while playing the soft falling MIC_STOP blip and
     * preserving any captured transcript and RMS pause.
     */
    fun stopRecording() {
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeakStreakViewModel.stopRecording",
            params = mapOf("remainingSeconds" to _uiState.value.remainingSeconds),
        )
        if (_uiState.value.isRecording) {
            soundEffectsManager.play(SoundEffect.MIC_STOP)
        }
        val nextState = if (_uiState.value.remainingSeconds == 0) {
            SpeechCaptureState.COMPLETED
        } else {
            SpeechCaptureState.PAUSED
        }
        stopCaptureSession(targetState = nextState)
    }

    /**
     * Surfaces RECORD_AUDIO permission denial gracefully while keeping sample/manual mode usable.
     */
    fun onRecordAudioPermissionDenied() {
        SpeakStreakLogger.logFunctionCall(fn = "SpeakStreakViewModel.onRecordAudioPermissionDenied")
        soundEffectsManager.play(SoundEffect.ANSWER_WRONG)
        stopCaptureSession(targetState = SpeechCaptureState.PERMISSION_DENIED)
    }

    /**
     * Updates the transcript when the user manually types or edits text in the transcript box.
     *
     * @param updatedText Revised transcript text entered by the user.
     */
    fun onTranscriptEdited(updatedText: String) {
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeakStreakViewModel.onTranscriptEdited",
            params = mapOf("charLength" to updatedText.length),
        )
        if (updatedText.isBlank()) {
            speechCaptureManager.resetSessionTelemetry()
        }
        _uiState.update { current ->
            current.copy(
                committedTranscript = updatedText,
                partialTranscript = "",
                recoveredDisfluencies = if (updatedText.isBlank()) emptyMap() else current.recoveredDisfluencies,
                transcriptErrorMessage = null,
            )
        }
    }

    /**
     * Toggles the "Try Sample Speech" fallback mode for emulator or no-mic verification,
     * loading the active DrillPrompt's sampleTranscript, sampleDurationSeconds, and sampleLongestPauseMs.
     *
     * @param enabled True to populate the lesson's bundled sample metadata; false to clear and reset.
     */
    fun toggleSampleSpeech(enabled: Boolean) {
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeakStreakViewModel.toggleSampleSpeech",
            params = mapOf(
                "enabled" to enabled,
                "track" to _uiState.value.selectedTrack.name,
                "lessonId" to _uiState.value.activeLesson.id,
            ),
        )
        stopCaptureSession(
            targetState = if (enabled) SpeechCaptureState.PAUSED else SpeechCaptureState.READY,
        )
        speechCaptureManager.resetSessionTelemetry()
        _uiState.update { current ->
            if (enabled) {
                val sampleDuration = current.activePrompt.sampleDurationSeconds
                val sampleRemaining = (AppConfig.DRILL_DURATION_SECONDS - sampleDuration).coerceAtLeast(0)
                current.copy(
                    isSampleSpeechEnabled = true,
                    committedTranscript = current.activePrompt.sampleTranscript,
                    partialTranscript = "",
                    recoveredDisfluencies = emptyMap(),
                    elapsedSeconds = sampleDuration,
                    remainingSeconds = sampleRemaining,
                    measuredLongestPauseMs = current.activePrompt.sampleLongestPauseMs,
                    transcriptErrorMessage = null,
                    captureState = SpeechCaptureState.PAUSED,
                )
            } else {
                current.copy(
                    isSampleSpeechEnabled = false,
                    committedTranscript = "",
                    partialTranscript = "",
                    recoveredDisfluencies = emptyMap(),
                    elapsedSeconds = 0,
                    remainingSeconds = AppConfig.DRILL_DURATION_SECONDS,
                    measuredLongestPauseMs = null,
                    transcriptErrorMessage = null,
                    captureState = SpeechCaptureState.READY,
                )
            }
        }
    }

    /**
     * Guards against blank/insufficient transcripts, computes deterministic local SpeechTelemetry
     * (merging STT-recovered vocal disfluencies for both Lesson 3 Voice Drill and Lesson 4 Boss Roleplay)
     * via TelemetryEngine.analyze(...), and dispatches GeminiCoachClient.coach(...).
     *
     * @return True when coaching evaluation launched cleanly; false if guarded due to blank/short text.
     */
    fun requestGeminiCoaching(): Boolean {
        characterVoicePlayer.stop()
        if (_uiState.value.isRecording) {
            stopCaptureSession(targetState = SpeechCaptureState.PAUSED)
        }

        val snapshot = _uiState.value
        val finalTranscript = snapshot.displayTranscript.trim()
        val wordCount = TelemetryEngine.countWords(finalTranscript)
        val managerRecovered = speechCaptureManager.getRecoveredDisfluencies()
        val effectiveRecoveredFillers = if (snapshot.isSampleSpeechEnabled) {
            emptyMap()
        } else {
            mergeMaxCounts(snapshot.recoveredDisfluencies, managerRecovered)
        }

        SpeakStreakLogger.logFunctionCall(
            fn = "SpeakStreakViewModel.requestGeminiCoaching",
            params = mapOf(
                "track" to snapshot.selectedTrack.name,
                "lessonId" to snapshot.activeLesson.id,
                "lessonType" to snapshot.activeLesson.type.name,
                "charLength" to finalTranscript.length,
                "wordCount" to wordCount,
                "elapsedSeconds" to snapshot.elapsedSeconds,
                "isSampleSpeech" to snapshot.isSampleSpeechEnabled,
                "recoveredDisfluencies" to effectiveRecoveredFillers.values.sum(),
            ),
        )

        if (finalTranscript.isBlank() || wordCount < AppConfig.MIN_WORDS_FOR_COACHING) {
            _uiState.update { current ->
                current.copy(
                    transcriptErrorMessage = "Speak or enter at least ${AppConfig.MIN_WORDS_FOR_COACHING} words before requesting coaching.",
                )
            }
            return false
        }

        val livePauseMs = speechCaptureManager.getLongestMeasuredPauseMs().takeIf { it > 0L }
        val effectivePauseMs = snapshot.measuredLongestPauseMs ?: livePauseMs

        val telemetry = TelemetryEngine.analyze(
            transcript = finalTranscript,
            elapsedSeconds = snapshot.elapsedSeconds,
            measuredLongestPauseMs = effectivePauseMs,
            isSampleSpeech = snapshot.isSampleSpeechEnabled,
            sampleDurationSeconds = snapshot.activePrompt.sampleDurationSeconds,
            sampleLongestPauseMs = snapshot.activePrompt.sampleLongestPauseMs,
            extraDetectedFillers = effectiveRecoveredFillers,
        )

        launchCoachingEvaluation(
            lesson = snapshot.activeLesson,
            drillPrompt = snapshot.activePrompt,
            transcript = finalTranscript,
            telemetry = telemetry,
        )
        return true
    }

    // -------------------------------------------------------------------------
    // Action Ops Mode (Cloud Run ADK Governance Flow)
    // -------------------------------------------------------------------------

    /**
     * Switches between Practice coaching and Action Ops mode on the main speaking screen.
     */
    fun selectSpeakingMode(mode: SpeakingScreenMode) {
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeakStreakViewModel.selectSpeakingMode",
            params = mapOf("mode" to mode.name),
        )
        if (_uiState.value.speakingMode == mode) return
        characterVoicePlayer.stop()
        opsProposalJob?.cancel()
        opsExecutionJob?.cancel()
        stopCaptureSession(targetState = SpeechCaptureState.READY)
        speechCaptureManager.resetSessionTelemetry()
        _uiState.update { current ->
            current.copy(
                speakingMode = mode,
                remainingSeconds = AppConfig.DRILL_DURATION_SECONDS,
                elapsedSeconds = 0,
                isRecording = false,
                captureState = SpeechCaptureState.READY,
                committedTranscript = "",
                partialTranscript = "",
                recoveredDisfluencies = emptyMap(),
                isSampleSpeechEnabled = false,
                measuredLongestPauseMs = null,
                transcriptErrorMessage = null,
                opsState = current.opsState.copy(
                    proposalResult = null,
                    executionResult = null,
                    isProposing = false,
                    isExecuting = false,
                    opsErrorMessage = null,
                ),
            )
        }
        if (mode == SpeakingScreenMode.ACTION_OPS && _uiState.value.opsState.recentActions.isEmpty()) {
            refreshRecentOpsActions()
        }
    }

    /**
     * Enters the main speaking screen directly in Action Ops mode from the home path.
     */
    fun openActionOpsMode() {
        SpeakStreakLogger.logFunctionCall(fn = "SpeakStreakViewModel.openActionOpsMode")
        characterVoicePlayer.stop()
        stopCaptureSession(targetState = SpeechCaptureState.READY)
        speechCaptureManager.resetSessionTelemetry()
        soundEffectsManager.play(SoundEffect.LESSON_START)
        _uiState.update { current ->
            current.copy(
                speakingMode = SpeakingScreenMode.ACTION_OPS,
                remainingSeconds = AppConfig.DRILL_DURATION_SECONDS,
                elapsedSeconds = 0,
                isRecording = false,
                captureState = SpeechCaptureState.READY,
                committedTranscript = "",
                partialTranscript = "",
                recoveredDisfluencies = emptyMap(),
                isSampleSpeechEnabled = false,
                measuredLongestPauseMs = null,
                transcriptErrorMessage = null,
                opsState = current.opsState.copy(
                    proposalResult = null,
                    executionResult = null,
                    opsErrorMessage = null,
                ),
            )
        }
        refreshRecentOpsActions()
    }

    /**
     * Selects the frontline OpsTrack (`LOGISTICS`, `SALES`, or `SRE_OPS`).
     */
    fun selectOpsTrack(track: OpsTrack) {
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeakStreakViewModel.selectOpsTrack",
            params = mapOf("opsTrack" to track.name),
        )
        _uiState.update { current ->
            val reloadSample = current.isSampleSpeechEnabled &&
                current.speakingMode == SpeakingScreenMode.ACTION_OPS
            current.copy(
                committedTranscript = if (reloadSample) track.sampleDispatchTranscript else current.committedTranscript,
                partialTranscript = if (reloadSample) "" else current.partialTranscript,
                elapsedSeconds = if (reloadSample) track.sampleDurationSeconds else current.elapsedSeconds,
                remainingSeconds = if (reloadSample) {
                    (AppConfig.DRILL_DURATION_SECONDS - track.sampleDurationSeconds).coerceAtLeast(0)
                } else {
                    current.remainingSeconds
                },
                measuredLongestPauseMs = if (reloadSample) track.sampleLongestPauseMs else current.measuredLongestPauseMs,
                opsState = current.opsState.copy(
                    selectedOpsTrack = track,
                    proposalResult = null,
                    executionResult = null,
                    opsErrorMessage = null,
                ),
            )
        }
    }

    /**
     * Loads a realistic spoken dispatch transcript for the currently selected OpsTrack.
     */
    fun loadSampleDispatch() {
        val track = _uiState.value.opsState.selectedOpsTrack
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeakStreakViewModel.loadSampleDispatch",
            params = mapOf("opsTrack" to track.name),
        )
        characterVoicePlayer.stop()
        stopCaptureSession(targetState = SpeechCaptureState.PAUSED)
        speechCaptureManager.resetSessionTelemetry()
        _uiState.update { current ->
            val sampleDuration = track.sampleDurationSeconds
            val sampleRemaining = (AppConfig.DRILL_DURATION_SECONDS - sampleDuration).coerceAtLeast(0)
            current.copy(
                isSampleSpeechEnabled = true,
                committedTranscript = track.sampleDispatchTranscript,
                partialTranscript = "",
                recoveredDisfluencies = emptyMap(),
                elapsedSeconds = sampleDuration,
                remainingSeconds = sampleRemaining,
                measuredLongestPauseMs = track.sampleLongestPauseMs,
                transcriptErrorMessage = null,
                captureState = SpeechCaptureState.PAUSED,
                opsState = current.opsState.copy(
                    proposalResult = null,
                    executionResult = null,
                    opsErrorMessage = null,
                ),
            )
        }
    }

    /**
     * Runs on-device TelemetryEngine and dispatches text + telemetry to `POST /ops/propose`.
     */
    fun proposeOpsAction() {
        characterVoicePlayer.stop()
        if (_uiState.value.isRecording) {
            stopCaptureSession(targetState = SpeechCaptureState.PAUSED)
        }

        val snapshot = _uiState.value
        val finalTranscript = snapshot.displayTranscript.trim()
        val wordCount = TelemetryEngine.countWords(finalTranscript)
        if (finalTranscript.isBlank() || wordCount < AppConfig.MIN_WORDS_FOR_COACHING) {
            _uiState.update { current ->
                current.copy(
                    transcriptErrorMessage = "Speak or enter at least ${AppConfig.MIN_WORDS_FOR_COACHING} words before proposing an action.",
                )
            }
            return
        }

        val managerRecovered = speechCaptureManager.getRecoveredDisfluencies()
        val effectiveRecoveredFillers = if (snapshot.isSampleSpeechEnabled) {
            emptyMap()
        } else {
            mergeMaxCounts(snapshot.recoveredDisfluencies, managerRecovered)
        }
        val livePauseMs = speechCaptureManager.getLongestMeasuredPauseMs().takeIf { it > 0L }
        val effectivePauseMs = snapshot.measuredLongestPauseMs ?: livePauseMs
        val opsTrack = snapshot.opsState.selectedOpsTrack

        val telemetry = TelemetryEngine.analyze(
            transcript = finalTranscript,
            elapsedSeconds = snapshot.elapsedSeconds,
            measuredLongestPauseMs = effectivePauseMs,
            isSampleSpeech = snapshot.isSampleSpeechEnabled,
            sampleDurationSeconds = opsTrack.sampleDurationSeconds,
            sampleLongestPauseMs = opsTrack.sampleLongestPauseMs,
            extraDetectedFillers = effectiveRecoveredFillers,
        )

        val clarityLabel = when {
            telemetry.fillerCount == 0 && telemetry.paceStatus == PaceStatus.ON_TARGET -> "Crisp"
            telemetry.fillerCount <= 2 -> "Clear"
            else -> "Needs Polish"
        }
        val telemetryMap = mapOf<String, Any>(
            "wpm" to telemetry.wordsPerMinute,
            "fillers" to telemetry.fillerCount,
            "clarity" to clarityLabel,
            "word_count" to telemetry.wordCount,
            "longest_pause_ms" to telemetry.longestPauseMs,
            "pace_status" to telemetry.paceStatus.name,
            "filler_breakdown" to telemetry.fillerCountsByWord,
        )

        opsProposalJob?.cancel()
        opsProposalJob = viewModelScope.launch {
            _uiState.update { current ->
                current.copy(
                    transcriptErrorMessage = null,
                    opsState = current.opsState.copy(
                        isProposing = true,
                        proposalResult = null,
                        executionResult = null,
                        opsErrorMessage = null,
                    ),
                )
            }
            try {
                val result = opsAgentClient.proposeAction(
                    transcript = finalTranscript,
                    track = opsTrack.apiValue,
                    speakerId = snapshot.speakerId.trim().ifEmpty { AppConfig.DEFAULT_SPEAKER_ID },
                    telemetry = telemetryMap,
                )
                soundEffectsManager.play(SoundEffect.ANSWER_CORRECT)
                _uiState.update { current ->
                    current.copy(
                        opsState = current.opsState.copy(
                            isProposing = false,
                            proposalResult = result,
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                SpeakStreakLogger.logError(
                    context = "SpeakStreakViewModel.proposeOpsAction",
                    message = "Ops propose failed",
                    throwable = e,
                )
                soundEffectsManager.play(SoundEffect.ANSWER_WRONG)
                _uiState.update { current ->
                    current.copy(
                        opsState = current.opsState.copy(
                            isProposing = false,
                            opsErrorMessage = e.localizedMessage?.takeIf { it.isNotBlank() }
                                ?: "Unable to reach Action Ops backend. Please retry.",
                        ),
                    )
                }
            }
        }
    }

    /**
     * Submits the operator's Approve or Reject decision (with typed field overrides) to `POST /ops/execute`.
     */
    fun executeOpsAction(
        approved: Boolean,
        editedArgs: Map<String, String>,
    ) {
        val proposal = _uiState.value.opsState.proposalResult as? OpsProposalResult.AwaitingConfirmation
            ?: return

        val overrides: Map<String, Any>? = if (approved) {
            buildTypedOverrides(
                originalArgs = proposal.proposedArgs,
                editedArgs = editedArgs,
            ).takeIf { it.isNotEmpty() }
        } else {
            null
        }

        opsExecutionJob?.cancel()
        opsExecutionJob = viewModelScope.launch {
            _uiState.update { current ->
                current.copy(
                    opsState = current.opsState.copy(
                        isExecuting = true,
                        opsErrorMessage = null,
                    ),
                )
            }
            try {
                val result = opsAgentClient.executeAction(
                    sessionId = proposal.sessionId,
                    approved = approved,
                    overrides = overrides,
                )
                when (result) {
                    is OpsExecutionResult.Executed -> soundEffectsManager.play(SoundEffect.LESSON_COMPLETE)
                    is OpsExecutionResult.Rejected -> soundEffectsManager.play(SoundEffect.MIC_STOP)
                }
                _uiState.update { current ->
                    current.copy(
                        opsState = current.opsState.copy(
                            isExecuting = false,
                            proposalResult = null,
                            executionResult = result,
                        ),
                    )
                }
                if (result is OpsExecutionResult.Executed) {
                    refreshRecentOpsActions()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                SpeakStreakLogger.logError(
                    context = "SpeakStreakViewModel.executeOpsAction",
                    message = "Ops execute failed",
                    throwable = e,
                )
                soundEffectsManager.play(SoundEffect.ANSWER_WRONG)
                _uiState.update { current ->
                    current.copy(
                        opsState = current.opsState.copy(
                            isExecuting = false,
                            opsErrorMessage = e.localizedMessage?.takeIf { it.isNotBlank() }
                                ?: "Execution failed. Please retry.",
                        ),
                    )
                }
            }
        }
    }

    /**
     * Clears the current Ops dispatch proposal/receipt so the operator can record a fresh dispatch.
     */
    fun resetOpsDispatch() {
        SpeakStreakLogger.logFunctionCall(fn = "SpeakStreakViewModel.resetOpsDispatch")
        prepareFreshDrill()
        _uiState.update { current ->
            current.copy(
                opsState = current.opsState.copy(
                    proposalResult = null,
                    executionResult = null,
                    opsErrorMessage = null,
                ),
            )
        }
    }

    /**
     * Toggles the collapsible Recent Ops Audit Log card and loads records on first expand.
     */
    fun toggleAuditLogExpanded() {
        val nextExpanded = !_uiState.value.opsState.isAuditLogExpanded
        _uiState.update { current ->
            current.copy(
                opsState = current.opsState.copy(isAuditLogExpanded = nextExpanded),
            )
        }
        if (nextExpanded) {
            refreshRecentOpsActions()
        }
    }

    /**
     * Fetches the latest persisted Firestore audit entries from `GET /ops/actions`.
     */
    fun refreshRecentOpsActions(limit: Int = 10) {
        opsActionsJob?.cancel()
        opsActionsJob = viewModelScope.launch {
            _uiState.update { current ->
                current.copy(
                    opsState = current.opsState.copy(
                        isLoadingActions = true,
                        actionsErrorMessage = null,
                    ),
                )
            }
            try {
                val actions = opsAgentClient.fetchRecentActions(limit = limit)
                _uiState.update { current ->
                    current.copy(
                        opsState = current.opsState.copy(
                            isLoadingActions = false,
                            recentActions = actions,
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                SpeakStreakLogger.logError(
                    context = "SpeakStreakViewModel.refreshRecentOpsActions",
                    message = "Failed to fetch ops actions",
                    throwable = e,
                )
                _uiState.update { current ->
                    current.copy(
                        opsState = current.opsState.copy(
                            isLoadingActions = false,
                            actionsErrorMessage = e.localizedMessage?.takeIf { it.isNotBlank() }
                                ?: "Failed to load audit log.",
                        ),
                    )
                }
            }
        }
    }

    private fun buildTypedOverrides(
        originalArgs: Map<String, Any>,
        editedArgs: Map<String, String>,
    ): Map<String, Any> {
        val overrides = LinkedHashMap<String, Any>()
        for ((key, editedText) in editedArgs) {
            val originalValue = originalArgs[key]
            val trimmed = editedText.trim()
            if (trimmed.isEmpty()) continue
            val coerced: Any = when {
                originalValue is Int || originalValue is Long || key == "delay_hours" ->
                    trimmed.toIntOrNull() ?: originalValue ?: trimmed
                originalValue is Double || originalValue is Float ->
                    trimmed.toDoubleOrNull() ?: originalValue ?: trimmed
                originalValue is Boolean ->
                    trimmed.toBooleanStrictOrNull() ?: originalValue
                else -> editedText
            }
            if (coerced != originalValue) {
                overrides[key] = coerced
            }
        }
        return overrides
    }

    /**
     * Retries a failed Gemini coaching request using the preserved lesson, transcript, and telemetry.
     */
    fun retryLastCoachingRequest() {
        SpeakStreakLogger.logFunctionCall(fn = "SpeakStreakViewModel.retryLastCoachingRequest")
        val errorState = _uiState.value.coachingState as? CoachingUiState.Error ?: return
        launchCoachingEvaluation(
            lesson = errorState.lesson,
            drillPrompt = errorState.drillPrompt,
            transcript = errorState.originalTranscript,
            telemetry = errorState.telemetry,
        )
    }

    /**
     * Launches the asynchronous Firebase AI Logic call with timeout, cancellation preservation,
     * XP + Unit Crown persistence in ProgressStore, and calendar-day StreakStore.recordCompletion().
     *
     * @param lesson Active Lesson (Voice Drill or Boss Roleplay).
     * @param drillPrompt Active DrillPrompt specifying scenario and framework.
     * @param transcript User's verbatim spoken or edited transcript.
     * @param telemetry Verified local SpeechTelemetry snapshot.
     */
    private fun launchCoachingEvaluation(
        lesson: Lesson,
        drillPrompt: DrillPrompt,
        transcript: String,
        telemetry: SpeechTelemetry,
    ) {
        coachingJob?.cancel()
        coachingJob = viewModelScope.launch {
            _uiState.update { current ->
                current.copy(
                    transcriptErrorMessage = null,
                    coachingState = CoachingUiState.Loading(
                        lesson = lesson,
                        drillPrompt = drillPrompt,
                        originalTranscript = transcript,
                        telemetry = telemetry,
                    ),
                )
            }
            try {
                val coachingResult = coachClient.coach(
                    drillPrompt = drillPrompt,
                    transcript = transcript,
                    telemetry = telemetry,
                )
                val progressUpdate = progressStore.recordLessonCompleted(lesson)
                val streakUpdate = streakStore.recordCompletion()
                val updatedHistory = progressStore.recordSessionMetric(
                    SessionMetricPoint(
                        timestampMs = System.currentTimeMillis(),
                        track = drillPrompt.track.name,
                        wpm = telemetry.wordsPerMinute,
                        fillerCount = telemetry.fillerCount,
                        longestPauseSeconds = telemetry.longestPauseSeconds,
                        clarityScore = coachingResult.clarityScore,
                    ),
                )
                soundEffectsManager.play(SoundEffect.LESSON_COMPLETE)
                _uiState.update { current ->
                    current.copy(
                        completedLessonIds = progressUpdate.completedLessonIds,
                        totalXp = progressUpdate.totalXp,
                        streakDays = streakUpdate.streakDays,
                        lastCompletedDate = streakUpdate.lastCompletedDate,
                        sessionHistory = updatedHistory,
                        coachingState = CoachingUiState.Success(
                            lesson = lesson,
                            drillPrompt = drillPrompt,
                            originalTranscript = transcript,
                            telemetry = telemetry,
                            result = coachingResult,
                            xpEarned = progressUpdate.xpEarnedThisRep,
                            unlockedCrownNow = progressUpdate.unlockedCrownNow,
                            streakIncrementedThisDrill = streakUpdate.incrementedToday,
                        ),
                    )
                }
            } catch (e: TimeoutCancellationException) {
                SpeakStreakLogger.logError(
                    context = "SpeakStreakViewModel.launchCoachingEvaluation",
                    message = "Coaching timed out",
                    throwable = e,
                )
                soundEffectsManager.play(SoundEffect.ANSWER_WRONG)
                _uiState.update { current ->
                    current.copy(
                        coachingState = CoachingUiState.Error(
                            lesson = lesson,
                            drillPrompt = drillPrompt,
                            originalTranscript = transcript,
                            telemetry = telemetry,
                            message = "Gemini coaching timed out after 60 seconds. Check your network and tap RETRY COACHING.",
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                SpeakStreakLogger.logError(
                    context = "SpeakStreakViewModel.launchCoachingEvaluation",
                    message = "Coaching failed",
                    throwable = e,
                )
                soundEffectsManager.play(SoundEffect.ANSWER_WRONG)
                _uiState.update { current ->
                    current.copy(
                        coachingState = CoachingUiState.Error(
                            lesson = lesson,
                            drillPrompt = drillPrompt,
                            originalTranscript = transcript,
                            telemetry = telemetry,
                            message = e.localizedMessage?.takeIf { it.isNotBlank() }
                                ?: "Unable to reach Gemini coaching right now. Please tap RETRY COACHING.",
                        ),
                    )
                }
            }
        }
    }

    /**
     * Runs a 1-second coroutine ticker counting down from remainingSeconds to 0.
     */
    private fun startCountdownTimer() {
        stopTimerOnly()
        timerJob = viewModelScope.launch {
            while (_uiState.value.isRecording && _uiState.value.remainingSeconds > 0) {
                delay(1_000L)
                val willFinish = _uiState.value.remainingSeconds <= 1
                _uiState.update { current ->
                    current.copy(
                        remainingSeconds = (current.remainingSeconds - 1).coerceAtLeast(0),
                        elapsedSeconds = (current.elapsedSeconds + 1).coerceAtMost(AppConfig.DRILL_DURATION_SECONDS),
                    )
                }
                if (willFinish) {
                    soundEffectsManager.play(SoundEffect.MIC_STOP)
                    stopCaptureSession(targetState = SpeechCaptureState.COMPLETED)
                    break
                }
            }
        }
    }

    /**
     * Halts the timer, pending mic-start job, and SpeechCaptureManager while committing any in-flight partial speech and RMS pause.
     *
     * @param targetState Next finite SpeechCaptureState to surface in the UI.
     */
    private fun stopCaptureSession(targetState: SpeechCaptureState) {
        stopTimerOnly()
        micStartJob?.cancel()
        micStartJob = null
        val trackerPauseMs = speechCaptureManager.getLongestMeasuredPauseMs().takeIf { it > 0L }
        speechCaptureManager.stopCapture()
        val trackerRecovered = speechCaptureManager.getRecoveredDisfluencies()
        _uiState.update { current ->
            val mergedPause = when {
                current.measuredLongestPauseMs != null && trackerPauseMs != null ->
                    max(current.measuredLongestPauseMs, trackerPauseMs)
                current.measuredLongestPauseMs != null -> current.measuredLongestPauseMs
                else -> trackerPauseMs
            }
            val mergedRecovered = if (current.isSampleSpeechEnabled) {
                emptyMap()
            } else {
                mergeMaxCounts(current.recoveredDisfluencies, trackerRecovered)
            }
            current.copy(
                committedTranscript = current.displayTranscript.trim(),
                partialTranscript = "",
                recoveredDisfluencies = mergedRecovered,
                measuredLongestPauseMs = mergedPause,
                isRecording = false,
                captureState = targetState,
            )
        }
    }

    /**
     * Merges two disfluency count maps taking the per-word maximum so synchronous/asynchronous
     * Main-thread callbacks never drop or double-count recovered disfluencies.
     *
     * @param first Map from SpeakStreakUiState.
     * @param second Map from SpeechCaptureManager.
     * @return Combined immutable map.
     */
    private fun mergeMaxCounts(
        first: Map<String, Int>,
        second: Map<String, Int>,
    ): Map<String, Int> {
        if (first.isEmpty()) return second
        if (second.isEmpty()) return first
        val merged = LinkedHashMap<String, Int>(first)
        for ((word, count) in second) {
            merged[word] = max(merged[word] ?: 0, count)
        }
        return merged
    }

    /**
     * Cancels only the active countdown timer coroutine.
     */
    private fun stopTimerOnly() {
        timerJob?.cancel()
        timerJob = null
    }

    /**
     * Picks the first uncompleted lesson in a CareerTrack (or Lesson 1 when all 4 are completed).
     *
     * @param track Target CareerTrack.
     * @param completedIds Persisted completed lesson IDs.
     * @return Next active Lesson node.
     */
    private fun resolveDefaultActiveLesson(track: CareerTrack, completedIds: Set<String>): Lesson {
        val lessons = LessonCatalog.getLessonsForTrack(track)
        return lessons.firstOrNull { it.id !in completedIds } ?: lessons.first()
    }

    /**
     * Releases all coroutines and destroys SoundEffectsManager, CharacterVoicePlayer, SpeechCaptureManager, and SpeechModelHelper.
     */
    override fun onCleared() {
        SpeakStreakLogger.logFunctionCall(fn = "SpeakStreakViewModel.onCleared")
        stopTimerOnly()
        micStartJob?.cancel()
        coachingJob?.cancel()
        opsProposalJob?.cancel()
        opsExecutionJob?.cancel()
        opsActionsJob?.cancel()
        soundEffectsManager.release()
        characterVoicePlayer.shutdown()
        speechCaptureManager.destroy()
        speechModelHelper.destroy()
        super.onCleared()
    }
}
