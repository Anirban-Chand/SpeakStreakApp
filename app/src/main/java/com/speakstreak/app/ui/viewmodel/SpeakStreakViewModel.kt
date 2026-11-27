/*
 * Feature: SpeakStreak Central MVVM ViewModel (SpeakStreakViewModel)
 *
 * Detailed Overview:
 * Orchestrates unidirectional state flow across TrackSelectionScreen, DrillRecorderScreen, and
 * CoachingResultScreen via a single immutable StateFlow<SpeakStreakUiState>. Coordinates:
 * 1. SharedPreferences StreakStore: Hydrates persisted calendar-day streak on startup and calls
 *    StreakStore.recordCompletion() strictly after GeminiCoachClient.coach(...) succeeds.
 * 2. Android API 33+ On-Device Speech & Model Provisioning: Runs non-blocking SpeechModelHelper
 *    for "en-IN" status reporting and drives SpeechCaptureManager with CareerTrack domain biasing,
 *    segmented continuous sessions, confidence-score selection, and RMS pause tracking.
 * 3. Zero-Burn Coaching Pipeline: Guards against empty/blank transcripts before calling Gemini 4,
 *    computes TelemetryEngine.analyze(...) locally first, dispatches GeminiCoachClient.coach(...),
 *    surfaces crisp loading/error-retry states, and releases all native speech resources in onCleared().
 *
 * Primary Use Cases:
 * 1. Track Selection: Switches CareerTrack and updates today's DrillPrompt preview cleanly.
 * 2. Live 60s Recording & Sample Fallback: Drives the tabular countdown ring, RECORD_AUDIO
 *    permission handling, manual transcript edits, and "Try Sample Speech" duration/pause loading.
 * 3. Post-Drill Coaching & Retry: Evaluates speech with Gemini 4 and supports one-tap retry on
 *    network, timeout, or API failures without losing the user's transcript or local telemetry.
 */
package com.speakstreak.app.ui.viewmodel

import android.app.Application
import android.speech.SpeechRecognizer
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.speakstreak.app.ai.GeminiCoachClient
import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.data.PromptCatalog
import com.speakstreak.app.data.StreakStore
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.model.CareerTrack
import com.speakstreak.app.model.DrillPrompt
import com.speakstreak.app.model.SpeechTelemetry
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
 * Shared MVVM ViewModel exposing a single immutable StateFlow<SpeakStreakUiState> for all screens.
 *
 * @property application Application context backing StreakStore, SpeechModelHelper, and SpeechCaptureManager.
 */
class SpeakStreakViewModel(application: Application) : AndroidViewModel(application) {

    private val streakStore = StreakStore(application.applicationContext)
    private val coachClient = GeminiCoachClient(modelName = AppConfig.DEFAULT_COACH_MODEL)
    private val speechModelHelper = SpeechModelHelper(application.applicationContext)

    private val _uiState = MutableStateFlow(
        SpeakStreakUiState(
            streakDays = streakStore.getStreakCount(),
            lastCompletedDate = streakStore.getLastCompletedDate(),
        ),
    )

    /** Single immutable UI state stream observed by TrackSelectionScreen, DrillRecorderScreen, and CoachingResultScreen. */
    val uiState: StateFlow<SpeakStreakUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var coachingJob: Job? = null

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
     * Selects a workplace CareerTrack and refreshes today's DrillPrompt preview.
     *
     * @param track Newly selected CareerTrack.
     */
    fun selectTrack(track: CareerTrack) {
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeakStreakViewModel.selectTrack",
            params = mapOf("track" to track.name),
        )
        val prompt = PromptCatalog.getPromptForTrack(track)
        _uiState.update { current ->
            if (current.isSampleSpeechEnabled) {
                current.copy(
                    selectedTrack = track,
                    activePrompt = prompt,
                    committedTranscript = prompt.sampleTranscript,
                    partialTranscript = "",
                    elapsedSeconds = prompt.sampleDurationSeconds,
                    remainingSeconds = (AppConfig.DRILL_DURATION_SECONDS - prompt.sampleDurationSeconds).coerceAtLeast(0),
                    measuredLongestPauseMs = prompt.sampleLongestPauseMs,
                    transcriptErrorMessage = null,
                )
            } else {
                current.copy(
                    selectedTrack = track,
                    activePrompt = prompt,
                    transcriptErrorMessage = null,
                )
            }
        }
    }

    /**
     * Resets the 60-second timer, transcript, and speech capture state for a fresh speaking rep.
     */
    fun prepareFreshDrill() {
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeakStreakViewModel.prepareFreshDrill",
            params = mapOf("track" to _uiState.value.selectedTrack.name),
        )
        stopCaptureSession(targetState = SpeechCaptureState.READY)
        _uiState.update { current ->
            current.copy(
                remainingSeconds = AppConfig.DRILL_DURATION_SECONDS,
                elapsedSeconds = 0,
                isRecording = false,
                captureState = SpeechCaptureState.READY,
                committedTranscript = "",
                partialTranscript = "",
                isSampleSpeechEnabled = false,
                measuredLongestPauseMs = null,
                transcriptErrorMessage = null,
            )
        }
    }

    /**
     * Starts live API 33+ on-device SpeechRecognizer capture (with domain biasing for the selected
     * CareerTrack) and the 60-second countdown timer after verifying RECORD_AUDIO permission.
     */
    fun startRecording() {
        val activeTrack = _uiState.value.selectedTrack
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeakStreakViewModel.startRecording",
            params = mapOf(
                "track" to activeTrack.name,
                "remainingSeconds" to _uiState.value.remainingSeconds,
            ),
        )
        if (!speechCaptureManager.hasRecordAudioPermission()) {
            _uiState.update { current ->
                current.copy(
                    isRecording = false,
                    captureState = SpeechCaptureState.PERMISSION_DENIED,
                )
            }
            return
        }

        if (!speechCaptureManager.isRecognitionAvailable()) {
            _uiState.update { current ->
                current.copy(
                    isRecording = false,
                    captureState = SpeechCaptureState.RECOGNIZER_UNAVAILABLE,
                )
            }
            return
        }

        _uiState.update { current ->
            val restartingCompletedDrill = current.remainingSeconds <= 0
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

            current.copy(
                remainingSeconds = resetRemaining,
                elapsedSeconds = resetElapsed,
                committedTranscript = clearedText,
                partialTranscript = "",
                isSampleSpeechEnabled = false,
                measuredLongestPauseMs = resetPause,
                transcriptErrorMessage = null,
                isRecording = true,
                captureState = SpeechCaptureState.LISTENING,
            )
        }

        startCountdownTimer()
        speechCaptureManager.startCapture(track = activeTrack)
    }

    /**
     * Stops or pauses active speech capture while preserving any captured transcript and RMS pause.
     */
    fun stopRecording() {
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeakStreakViewModel.stopRecording",
            params = mapOf("remainingSeconds" to _uiState.value.remainingSeconds),
        )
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
        _uiState.update { current ->
            current.copy(
                committedTranscript = updatedText,
                partialTranscript = "",
                transcriptErrorMessage = null,
            )
        }
    }

    /**
     * Toggles the "Try Sample Speech" fallback mode for emulator or no-mic verification,
     * loading the active DrillPrompt's sampleTranscript, sampleDurationSeconds, and sampleLongestPauseMs.
     *
     * @param enabled True to populate the track's bundled sample metadata; false to clear and reset.
     */
    fun toggleSampleSpeech(enabled: Boolean) {
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeakStreakViewModel.toggleSampleSpeech",
            params = mapOf(
                "enabled" to enabled,
                "track" to _uiState.value.selectedTrack.name,
            ),
        )
        stopCaptureSession(
            targetState = if (enabled) SpeechCaptureState.PAUSED else SpeechCaptureState.READY,
        )
        _uiState.update { current ->
            if (enabled) {
                val sampleDuration = current.activePrompt.sampleDurationSeconds
                val sampleRemaining = (AppConfig.DRILL_DURATION_SECONDS - sampleDuration).coerceAtLeast(0)
                current.copy(
                    isSampleSpeechEnabled = true,
                    committedTranscript = current.activePrompt.sampleTranscript,
                    partialTranscript = "",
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
     * via TelemetryEngine.analyze(...), and dispatches GeminiCoachClient.coach(...).
     *
     * @return True when coaching evaluation launched cleanly; false if guarded due to blank/short text.
     */
    fun requestGeminiCoaching(): Boolean {
        if (_uiState.value.isRecording) {
            stopCaptureSession(targetState = SpeechCaptureState.PAUSED)
        }

        val snapshot = _uiState.value
        val finalTranscript = snapshot.displayTranscript.trim()
        val wordCount = TelemetryEngine.countWords(finalTranscript)

        SpeakStreakLogger.logFunctionCall(
            fn = "SpeakStreakViewModel.requestGeminiCoaching",
            params = mapOf(
                "track" to snapshot.selectedTrack.name,
                "charLength" to finalTranscript.length,
                "wordCount" to wordCount,
                "elapsedSeconds" to snapshot.elapsedSeconds,
                "isSampleSpeech" to snapshot.isSampleSpeechEnabled,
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
        )

        launchCoachingEvaluation(
            drillPrompt = snapshot.activePrompt,
            transcript = finalTranscript,
            telemetry = telemetry,
        )
        return true
    }

    /**
     * Retries a failed Gemini coaching request using the preserved transcript and local telemetry.
     */
    fun retryLastCoachingRequest() {
        SpeakStreakLogger.logFunctionCall(fn = "SpeakStreakViewModel.retryLastCoachingRequest")
        val errorState = _uiState.value.coachingState as? CoachingUiState.Error ?: return
        launchCoachingEvaluation(
            drillPrompt = errorState.drillPrompt,
            transcript = errorState.originalTranscript,
            telemetry = errorState.telemetry,
        )
    }

    /**
     * Launches the asynchronous Firebase AI Logic call with timeout, cancellation preservation,
     * calendar-day StreakStore.recordCompletion() on success, and transparent error propagation.
     *
     * @param drillPrompt Active DrillPrompt specifying scenario and framework.
     * @param transcript User's verbatim spoken or edited transcript.
     * @param telemetry Verified local SpeechTelemetry snapshot.
     */
    private fun launchCoachingEvaluation(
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
                val streakUpdate = streakStore.recordCompletion()
                _uiState.update { current ->
                    current.copy(
                        streakDays = streakUpdate.streakDays,
                        lastCompletedDate = streakUpdate.lastCompletedDate,
                        coachingState = CoachingUiState.Success(
                            drillPrompt = drillPrompt,
                            originalTranscript = transcript,
                            telemetry = telemetry,
                            result = coachingResult,
                            streakIncrementedThisDrill = streakUpdate.incrementedToday,
                        ),
                    )
                }
            } catch (e: TimeoutCancellationException) {
                SpeakStreakLogger.logError("SpeakStreakViewModel.launchCoachingEvaluation", "Coaching timed out", e)
                _uiState.update { current ->
                    current.copy(
                        coachingState = CoachingUiState.Error(
                            drillPrompt = drillPrompt,
                            originalTranscript = transcript,
                            telemetry = telemetry,
                            message = "Gemini coaching timed out after 60 seconds. Check your network and tap Retry Coaching.",
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                SpeakStreakLogger.logError("SpeakStreakViewModel.launchCoachingEvaluation", "Coaching failed", e)
                _uiState.update { current ->
                    current.copy(
                        coachingState = CoachingUiState.Error(
                            drillPrompt = drillPrompt,
                            originalTranscript = transcript,
                            telemetry = telemetry,
                            message = e.localizedMessage?.takeIf { it.isNotBlank() }
                                ?: "Unable to reach Gemini coaching right now. Please tap Retry Coaching.",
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
                    stopCaptureSession(targetState = SpeechCaptureState.COMPLETED)
                    break
                }
            }
        }
    }

    /**
     * Halts the timer and SpeechCaptureManager while committing any in-flight partial speech and RMS pause.
     *
     * @param targetState Next finite SpeechCaptureState to surface in the UI.
     */
    private fun stopCaptureSession(targetState: SpeechCaptureState) {
        stopTimerOnly()
        val trackerPauseMs = speechCaptureManager.getLongestMeasuredPauseMs().takeIf { it > 0L }
        speechCaptureManager.stopCapture()
        _uiState.update { current ->
            val mergedPause = when {
                current.measuredLongestPauseMs != null && trackerPauseMs != null ->
                    max(current.measuredLongestPauseMs, trackerPauseMs)
                current.measuredLongestPauseMs != null -> current.measuredLongestPauseMs
                else -> trackerPauseMs
            }
            current.copy(
                committedTranscript = current.displayTranscript.trim(),
                partialTranscript = "",
                measuredLongestPauseMs = mergedPause,
                isRecording = false,
                captureState = targetState,
            )
        }
    }

    /**
     * Cancels only the active countdown timer coroutine.
     */
    private fun stopTimerOnly() {
        timerJob?.cancel()
        timerJob = null
    }

    /**
     * Releases all coroutines and destroys SpeechCaptureManager and SpeechModelHelper cleanly.
     */
    override fun onCleared() {
        SpeakStreakLogger.logFunctionCall(fn = "SpeakStreakViewModel.onCleared")
        stopTimerOnly()
        coachingJob?.cancel()
        speechCaptureManager.destroy()
        speechModelHelper.destroy()
        super.onCleared()
    }
}
