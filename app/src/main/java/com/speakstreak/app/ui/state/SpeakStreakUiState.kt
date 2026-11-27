/*
 * Feature: Unified Immutable UI State Models (SpeakStreakUiState)
 *
 * Detailed Overview:
 * Centralizes all immutable UI state models exposed by SpeakStreakViewModel through a single
 * StateFlow<SpeakStreakUiState> driving TrackSelectionScreen, DrillRecorderScreen, and
 * CoachingResultScreen. Unifying track selection, 60-second timer progress, API 33+ speech model
 * status, live transcript capture, and the sealed CoachingUiState lifecycle inside one immutable
 * snapshot eliminates multi-stream drift and makes every Compose screen purely declarative.
 *
 * Primary Use Cases:
 * 1. Track Selection & Drill Recorder State: Holds selectedTrack, activePrompt, persisted
 *    streakDays, 60-second timer progress, SpeechCaptureState, SpeechModelState, editable
 *    transcript, sample speech toggle, transcript validation errors, and RMS pause telemetry.
 * 2. Coaching Result Lifecycle: Embeds sealed CoachingUiState (Idle, Loading, Success, Error)
 *    for crisp loading indicators and actionable retry banners on network/API failures.
 */
package com.speakstreak.app.ui.state

import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.data.PromptCatalog
import com.speakstreak.app.model.CareerTrack
import com.speakstreak.app.model.CoachingResult
import com.speakstreak.app.model.DrillPrompt
import com.speakstreak.app.model.SpeechTelemetry
import com.speakstreak.app.speech.SpeechCaptureState
import com.speakstreak.app.speech.SpeechModelState
import com.speakstreak.app.telemetry.TelemetryEngine

/**
 * Single immutable state snapshot driving all three SpeakStreak Compose screens.
 *
 * @property selectedTrack Currently selected workplace CareerTrack.
 * @property activePrompt Curated DrillPrompt matching selectedTrack (bundling sample transcript/duration/pause).
 * @property streakDays Persisted calendar-day speaking streak count from StreakStore.
 * @property lastCompletedDate Last completed ISO-8601 date (YYYY-MM-DD) from StreakStore, if any.
 * @property remainingSeconds Countdown seconds remaining on the 60-second timer ring.
 * @property elapsedSeconds Active seconds spent speaking/recording in the current rep.
 * @property isRecording True while SpeechCaptureManager and the countdown timer are running.
 * @property captureState Current finite SpeechCaptureState displayed in the status pill.
 * @property speechModelState Compact non-blocking status of the Android API 33+ "en-IN" STT pack.
 * @property committedTranscript Finalized or manually edited transcript text.
 * @property partialTranscript In-flight words arriving mid-utterance from SpeechRecognizer.
 * @property isSampleSpeechEnabled True when the "Try Sample Speech" no-mic fallback is active.
 * @property measuredLongestPauseMs Maximum inter-utterance hesitation silence in ms from RMS tracking or sample mode.
 * @property transcriptErrorMessage Optional validation message when user attempts coaching on blank text.
 * @property coachingState Sealed CoachingUiState driving CoachingResultScreen (Idle, Loading, Success, Error).
 */
data class SpeakStreakUiState(
    val selectedTrack: CareerTrack = CareerTrack.SALES,
    val activePrompt: DrillPrompt = PromptCatalog.getPromptForTrack(CareerTrack.SALES),
    val streakDays: Int = 0,
    val lastCompletedDate: String? = null,
    val remainingSeconds: Int = AppConfig.DRILL_DURATION_SECONDS,
    val elapsedSeconds: Int = 0,
    val isRecording: Boolean = false,
    val captureState: SpeechCaptureState = SpeechCaptureState.READY,
    val speechModelState: SpeechModelState = SpeechModelState.Ready,
    val committedTranscript: String = "",
    val partialTranscript: String = "",
    val isSampleSpeechEnabled: Boolean = false,
    val measuredLongestPauseMs: Long? = null,
    val transcriptErrorMessage: String? = null,
    val coachingState: CoachingUiState = CoachingUiState.Idle,
) {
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

    /** Deterministic on-device live filler count rendered beside the word counter. */
    val liveFillerCount: Int
        get() = TelemetryEngine.detectFillers(displayTranscript).size

    /** True once enough non-blank words exist to request grounded Gemini 4 coaching. */
    val canRequestCoaching: Boolean
        get() = displayTranscript.isNotBlank() && wordCount >= AppConfig.MIN_WORDS_FOR_COACHING

    /** Normalized [0f, 1f] remaining time fraction rendered by the circular Canvas timer ring. */
    val timerProgressFraction: Float
        get() = (remainingSeconds.toFloat() / AppConfig.DRILL_DURATION_SECONDS.toFloat())
            .coerceIn(0f, 1f)
}

/**
 * Sealed UI state hierarchy governing CoachingResultScreen rendering.
 */
sealed interface CoachingUiState {

    /** Initial state before any drill has been submitted for coaching. */
    data object Idle : CoachingUiState

    /**
     * Active inference state while GeminiCoachClient evaluates the transcript.
     * Local on-device SpeechTelemetry is already populated for immediate display.
     */
    data class Loading(
        val drillPrompt: DrillPrompt,
        val originalTranscript: String,
        val telemetry: SpeechTelemetry,
    ) : CoachingUiState

    /**
     * Completed coaching state combining deterministic on-device telemetry with Gemini CoachingResult.
     */
    data class Success(
        val drillPrompt: DrillPrompt,
        val originalTranscript: String,
        val telemetry: SpeechTelemetry,
        val result: CoachingResult,
        val streakIncrementedThisDrill: Boolean,
    ) : CoachingUiState

    /**
     * Transparent error state surfaced when Gemini inference fails or times out, with retry support.
     */
    data class Error(
        val drillPrompt: DrillPrompt,
        val originalTranscript: String,
        val telemetry: SpeechTelemetry,
        val message: String,
    ) : CoachingUiState
}
