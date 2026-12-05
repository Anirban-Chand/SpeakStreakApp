/*
 * Feature: Unified Immutable Duolingo Path, Skill, Speech & Coaching State (SpeakStreakUiState)
 *
 * Detailed Overview:
 * Centralizes all immutable UI state exposed by SpeakStreakViewModel through one reactive
 * StateFlow<SpeakStreakUiState> driving HomePathScreen, InteractiveSkillLessonScreen,
 * DrillRecorderScreen, and CoachingResultScreen:
 * 1. Duolingo Theme & Course Progression: Holds reactive isDarkTheme, selectedTrack, totalXp,
 *    completedLessonIds, streakDays, and activeLesson.
 * 2. Interactive Skill Lesson State: Holds Lesson 1 (SHARP_OPENER) selected option and Lesson 2
 *    (CUT_THE_FLUFF) struck chip indices plus Duolingo's slide-up bottom check banner state.
 * 3. API 33+ Speech, Character TTS & Gemini 4 Coaching State: Holds isCharacterSpeaking, 60s
 *    countdown ring, SpeechCaptureState, SpeechModelState, editable transcript, sample speech
 *    fallback, RMS pause tracking, and sealed CoachingUiState (Idle, Loading, Success, Error).
 *
 * Primary Use Cases:
 * 1. Zero-Recreate Theme Toggling: SpeakStreakTheme observes isDarkTheme directly in MainActivity.
 * 2. Single-Source Declarative Screens: Eliminates multi-stream synchronization bugs across routes.
 */
package com.speakstreak.app.ui.state

import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.data.LessonCatalog
import com.speakstreak.app.data.PromptCatalog
import com.speakstreak.app.data.ThemePreference
import com.speakstreak.app.model.CareerTrack
import com.speakstreak.app.model.CoachingResult
import com.speakstreak.app.model.DrillPrompt
import com.speakstreak.app.model.Lesson
import com.speakstreak.app.model.LessonType
import com.speakstreak.app.model.OpsTrack
import com.speakstreak.app.model.OpsUiState
import com.speakstreak.app.model.SessionMetricPoint
import com.speakstreak.app.model.SpeakingScreenMode
import com.speakstreak.app.model.SpeechTelemetry
import com.speakstreak.app.speech.SpeechCaptureState
import com.speakstreak.app.speech.SpeechModelState
import com.speakstreak.app.telemetry.TelemetryEngine

/**
 * Single immutable state snapshot driving all four SpeakStreak Compose screens.
 *
 * @property isDarkTheme True when Duolingo Dark (#131F24) is active; false for Light (#FFFFFF).
 * @property isSoundEnabled True when procedural Duolingo sound effects are enabled; false when muted.
 * @property selectedTrack Active workplace CareerTrack selected in the top-bar Domain Switcher.
 * @property activeLesson Currently selected Lesson from LessonCatalog (Lessons 1..4).
 * @property activePrompt Curated 60s DrillPrompt backing Lesson 3 (Voice Drill) or Lesson 4 (Boss Roleplay).
 * @property streakDays Persisted calendar-day speaking streak count from StreakStore.
 * @property lastCompletedDate Last completed ISO-8601 date (YYYY-MM-DD) from StreakStore.
 * @property totalXp Cumulative XP earned across all completed lessons.
 * @property completedLessonIds Immutable set of completed lesson IDs across all 6 tracks.
 * @property isCharacterSpeaking True while CharacterVoicePlayer ("en-IN" TTS) is speaking.
 * @property selectedOptionId Selected option ID ("A", "B", or "C") in Lesson 1 (SHARP_OPENER).
 * @property struckChipIndices Indices of tapped/struck word chips in Lesson 2 (CUT_THE_FLUFF).
 * @property skillCheckSubmitted True when Duolingo's slide-up bottom feedback banner is visible.
 * @property skillCheckPassed True when the submitted Lesson 1 or Lesson 2 answer is correct.
 * @property skillFeedbackText Coaching explanation displayed inside the slide-up check banner.
 * @property lastSkillEarnedXp XP awarded when skillCheckPassed transitions to true.
 * @property remainingSeconds Countdown seconds remaining on the 60-second timer ring.
 * @property elapsedSeconds Active seconds spent speaking/recording in the current rep.
 * @property isRecording True while SpeechCaptureManager and the countdown timer are running.
 * @property captureState Current finite SpeechCaptureState displayed in the status pill.
 * @property speechModelState Compact non-blocking status of the Android API 33+ "en-IN" STT pack.
 * @property committedTranscript Finalized or manually edited transcript text.
 * @property partialTranscript In-flight words arriving mid-utterance from SpeechRecognizer.
 * @property isSampleSpeechEnabled True when the "Try Sample Speech" no-mic fallback is active.
 * @property measuredLongestPauseMs Maximum hesitation silence in ms from RMS tracking or sample mode.
 * @property transcriptErrorMessage Optional validation message when user taps coaching on short text.
 * @property coachingState Sealed CoachingUiState driving CoachingResultScreen.
 */
data class SpeakStreakUiState(
    val isDarkTheme: Boolean = false,
    val isSoundEnabled: Boolean = true,
    val selectedTrack: CareerTrack = CareerTrack.SALES,
    val activeLesson: Lesson = LessonCatalog.getLessonsForTrack(CareerTrack.SALES).first(),
    val activePrompt: DrillPrompt = PromptCatalog.getPromptForTrack(CareerTrack.SALES),
    val streakDays: Int = 0,
    val lastCompletedDate: String? = null,
    val totalXp: Int = 0,
    val xpByPath: Map<CareerTrack, Int> = emptyMap(),
    val enrolledPaths: Set<CareerTrack> = setOf(selectedTrack),
    val completedLessonIds: Set<String> = emptySet(),
    val completedLessonsByPath: Map<CareerTrack, Set<Int>> = emptyMap(),
    val isCharacterSpeaking: Boolean = false,
    val selectedOptionId: String? = null,
    val struckChipIndices: Set<Int> = emptySet(),
    val skillCheckSubmitted: Boolean = false,
    val skillCheckPassed: Boolean = false,
    val skillFeedbackText: String = "",
    val lastSkillEarnedXp: Int = 0,
    val remainingSeconds: Int = AppConfig.DRILL_DURATION_SECONDS,
    val elapsedSeconds: Int = 0,
    val isRecording: Boolean = false,
    val captureState: SpeechCaptureState = SpeechCaptureState.READY,
    val speechModelState: SpeechModelState = SpeechModelState.Ready,
    val committedTranscript: String = "",
    val partialTranscript: String = "",
    val recoveredDisfluencies: Map<String, Int> = emptyMap(),
    val isSampleSpeechEnabled: Boolean = false,
    val usedSampleSpeech: Boolean = false,
    val measuredLongestPauseMs: Long? = null,
    val transcriptErrorMessage: String? = null,
    val coachingState: CoachingUiState = CoachingUiState.Idle,
    val speakingMode: SpeakingScreenMode = SpeakingScreenMode.PRACTICE,
    val opsState: OpsUiState = OpsUiState(),
    val speakerId: String = AppConfig.DEFAULT_SPEAKER_ID,
    val defaultOpsTrack: OpsTrack = OpsTrack.LOGISTICS,
    val defaultLandingMode: SpeakingScreenMode = SpeakingScreenMode.PRACTICE,
    val themePreference: ThemePreference = ThemePreference.LIGHT,
    val sessionHistory: List<SessionMetricPoint> = emptyList(),
) {
    /** Active learning path XP displayed in Top App Bar and Profile summary. */
    val activePathXp: Int
        get() = xpByPath[selectedTrack] ?: totalXp

    /** Full transcript displayed in the editor, joining committed text with active partial speech. */
    val displayTranscript: String
        get() = when {
            committedTranscript.isBlank() -> partialTranscript
            partialTranscript.isBlank() -> committedTranscript
            else -> "$committedTranscript $partialTranscript"
        }

    /** Deterministic on-device word count rendered in the Live Transcript header. */
    val wordCount: Int
        get() = TelemetryEngine.countWords(displayTranscript)

    /** Deterministic on-device live filler count (transcript matches + STT-recovered vocal disfluencies). */
    val liveFillerCount: Int
        get() = TelemetryEngine.countLiveFillers(displayTranscript, recoveredDisfluencies)

    /** True once enough non-blank words exist to request grounded Gemini 4 coaching. */
    val canRequestCoaching: Boolean
        get() = displayTranscript.isNotBlank() && wordCount >= AppConfig.MIN_WORDS_FOR_COACHING

    /** Normalized [0f, 1f] remaining time fraction rendered by the circular Canvas timer ring. */
    val timerProgressFraction: Float
        get() = (remainingSeconds.toFloat() / AppConfig.DRILL_DURATION_SECONDS.toFloat())
            .coerceIn(0f, 1f)

    /** True when the user has made a selection in Lesson 1 or Lesson 2 to enable "CHECK". */
    val canSubmitSkillCheck: Boolean
        get() = when (activeLesson.type) {
            LessonType.SHARP_OPENER -> !selectedOptionId.isNullOrBlank()
            LessonType.CUT_THE_FLUFF -> struckChipIndices.isNotEmpty()
            else -> false
        }
}

/**
 * Sealed UI state hierarchy governing CoachingResultScreen rendering.
 */
sealed interface CoachingUiState {

    /** Initial state before any voice or boss drill has been submitted for coaching. */
    data object Idle : CoachingUiState

    /**
     * Active inference state while GeminiCoachClient evaluates the transcript.
     * Local on-device SpeechTelemetry is already populated for immediate display.
     */
    data class Loading(
        val lesson: Lesson,
        val drillPrompt: DrillPrompt,
        val originalTranscript: String,
        val telemetry: SpeechTelemetry,
        val isSamplePreview: Boolean = false,
    ) : CoachingUiState

    /**
     * Completed coaching state combining local SpeechTelemetry, CoachingResult, XP reward,
     * character reaction context, and Unit Crown celebration status.
     */
    data class Success(
        val lesson: Lesson,
        val drillPrompt: DrillPrompt,
        val originalTranscript: String,
        val telemetry: SpeechTelemetry,
        val result: CoachingResult,
        val xpEarned: Int,
        val unlockedCrownNow: Boolean,
        val streakIncrementedThisDrill: Boolean,
        val isSamplePreview: Boolean = false,
    ) : CoachingUiState

    /**
     * Transparent error state surfaced when coaching fails or times out, with retry support.
     */
    data class Error(
        val lesson: Lesson,
        val drillPrompt: DrillPrompt,
        val originalTranscript: String,
        val telemetry: SpeechTelemetry,
        val message: String,
        val isSamplePreview: Boolean = false,
    ) : CoachingUiState
}
