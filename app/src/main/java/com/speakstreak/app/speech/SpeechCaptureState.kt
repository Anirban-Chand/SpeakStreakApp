/*
 * Feature: On-Device Speech Capture State & Callback Contracts (SpeechCaptureState)
 *
 * Detailed Overview:
 * Defines the explicit finite state enum and callback listener contract shared between
 * SpeechCaptureManager (Android SpeechRecognizer wrapper) and SpeakStreakViewModel. Reports
 * live RMS-derived silence pauses in milliseconds (Long) so TelemetryEngine computes exact
 * hesitation telemetry without lossy floating-point intermediate state.
 *
 * Primary Use Cases:
 * 1. Live Status Pill Rendering: Drives status dot color and localized status copy on DrillRecorderScreen.
 * 2. ViewModel Event Bridge: Delivers partial transcripts, finalized utterances, RMS-tracked
 *    millisecond silence pauses, and recoverable vs. fatal recognizer errors cleanly across layers.
 */
package com.speakstreak.app.speech

/**
 * Finite status states describing the on-device SpeechRecognizer session lifecycle.
 */
enum class SpeechCaptureState {
    /** Idle state prior to recording or after resetting a fresh 60s drill. */
    READY,

    /** Actively listening on-device via Android SpeechRecognizer with zero cloud audio egress. */
    LISTENING,

    /** Session paused by the user or while reviewing/editing sample speech. */
    PAUSED,

    /** 60-second countdown completed cleanly. */
    COMPLETED,

    /** Runtime RECORD_AUDIO permission is missing or was denied by the user. */
    PERMISSION_DENIED,

    /** Device or emulator lacks an available SpeechRecognizer RecognitionService. */
    RECOGNIZER_UNAVAILABLE,

    /** SpeechRecognizer reported silence or no speech match after stopping capture. */
    NO_SPEECH_DETECTED,
}

/**
 * Callback interface notifying the ViewModel layer of real-time speech capture and RMS pause events.
 */
interface SpeechCaptureListener {

    /**
     * Invoked as partial words arrive mid-utterance from on-device SpeechRecognizer.
     *
     * @param partialText Latest partial hypothesis string.
     */
    fun onPartialTranscript(partialText: String)

    /**
     * Invoked when an utterance finalizes and should be appended to the committed transcript.
     *
     * @param finalText Finalized utterance text.
     */
    fun onFinalUtterance(finalText: String)

    /**
     * Invoked when RMS voice-activity tracking closes a silence gap exceeding MIN_TRACKED_PAUSE_MS.
     *
     * @param pauseMs Measured hesitation silence duration in milliseconds.
     */
    fun onPauseMeasured(pauseMs: Long)

    /**
     * Invoked when SpeechRecognizer or permission pre-checks report an error code.
     *
     * @param errorCode Android SpeechRecognizer.ERROR_* integer code.
     * @param isRecoverableSilence True for ERROR_NO_MATCH or ERROR_SPEECH_TIMEOUT while session is active.
     */
    fun onCaptureError(errorCode: Int, isRecoverableSilence: Boolean)

    /**
     * Invoked whenever per-segment partial-vs-final disfluency delta tracking updates the
     * session's recovered vocal disfluencies ("um", "uh", "hmm", etc. stripped by STT finalization).
     *
     * @param recoveredDisfluencies Immutable map of vocal disfluency token to recovered count.
     */
    fun onRecoveredDisfluenciesChanged(recoveredDisfluencies: Map<String, Int>) {}

    /**
     * Invoked when SpeechRecognizer confirms active listening readiness.
     */
    fun onCaptureStarted()

    /**
     * Invoked when SpeechRecognizer stops listening cleanly.
     */
    fun onCaptureStopped()
}
