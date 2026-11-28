/*
 * Feature: Android API 33+ Segmented On-Device SpeechRecognizer, Verbatim Disfluency Recovery & RMS Pause Tracker (SpeechCaptureManager)
 *
 * Detailed Overview:
 * Manages Android's native android.speech.SpeechRecognizer strictly on the Main thread for maximum
 * Indian English ("en-IN") workplace accuracy and accurate live filler capture at ₹0 cloud audio cost:
 * 1. On-Device Preferred Recognizer: Prefers SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
 *    when SpeechRecognizer.isOnDeviceRecognitionAvailable(context) is true, falling back cleanly
 *    to SpeechRecognizer.createSpeechRecognizer(context) otherwise and logging the active mode.
 * 2. Verbatim Speech Intent (No Aggressive Disfluency Stripping): Gates EXTRA_ENABLE_FORMATTING
 *    behind AppConfig.STT_ENABLE_FORMATTING (default false) so Android's recognizer does not
 *    auto-strip vocal fillers ("um", "uh", "hmm", "like") during quality formatting. Still attaches
 *    EXTRA_LANGUAGE / EXTRA_LANGUAGE_PREFERENCE ("en-IN"), EXTRA_MAX_RESULTS = 3, per-track
 *    EXTRA_BIASING_STRINGS, and EXTRA_SEGMENTED_SESSION (60,000ms).
 * 3. Per-Segment Transient Vocal Disfluency Recovery (SegmentDisfluencyTracker): Because Google's
 *    speech recognizer frequently emits "um", "uh", "er", or "hmm" in onPartialResults and strips
 *    them when finalizing onSegmentResults / onResults, SegmentDisfluencyTracker records the peak
 *    whole-word count of each AppConfig.VOCAL_DISFLUENCY_WORDS token within the active segment
 *    (never summing repeated partial updates) and adds max(0, peakPartialCount - finalizedCount)
 *    into session-level recoveredDisfluencies when the segment finalizes.
 * 4. RMS Pause Tracking & Graceful Recovery: Preserves RmsPauseTracker (onRmsChanged) hesitation
 *    measurement, RECORD_AUDIO permission guards, zero-log onBufferReceived audio stripping, and
 *    automatic restarts on ERROR_NO_MATCH / ERROR_SPEECH_TIMEOUT while the 60s drill is active.
 *
 * Primary Use Cases:
 * 1. Live 60-Second Voice Drills & Boss Roleplays (Lessons 3 & 4): Streams verbatim en-IN transcripts,
 *    recovered vocal disfluencies, and exact RMS pause telemetry on-device.
 * 2. Emulator / Offline Resilience: Gracefully falls back or surfaces availability errors so the
 *    user can switch seamlessly to "Try Sample Speech" or manual transcript editing.
 */
package com.speakstreak.app.speech

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.model.CareerTrack
import java.util.Locale
import kotlin.math.max

/**
 * Pure RMS voice-activity state machine measuring inter-word and inter-utterance hesitation pauses.
 * Extracted into a standalone class so RMS pause math is deterministically unit-testable on JVM.
 */
class RmsPauseTracker {

    private var hasDetectedSpeech: Boolean = false
    private var silenceStartMs: Long = 0L
    private var longestPauseMs: Long = 0L

    /**
     * Resets all voice-activity and silence window state at the start or teardown of a session.
     */
    fun reset() {
        SpeakStreakLogger.logFunctionCall(fn = "RmsPauseTracker.reset")
        hasDetectedSpeech = false
        silenceStartMs = 0L
        longestPauseMs = 0L
    }

    /**
     * Evaluates a single RMS dB sample and returns a newly closed pause duration (ms) when voice
     * resumes after a silence window >= AppConfig.MIN_TRACKED_PAUSE_MS, or null otherwise.
     * Note: Intentionally omits per-frame logging because onRmsChanged fires ~10-30 times/second.
     *
     * @param rmsdB Current microphone RMS energy in dB reported by SpeechRecognizer.
     * @param nowElapsedMs Monotonic timestamp in milliseconds.
     * @return Clamped pause duration in ms when a valid hesitation pause closes, or null.
     */
    fun onRmsFrame(rmsdB: Float, nowElapsedMs: Long): Long? {
        val isVoiceActive = rmsdB >= AppConfig.RMS_SPEECH_ACTIVE_THRESHOLD_DB
        return if (isVoiceActive) {
            closeSilenceWindowAndMarkVoice(nowElapsedMs)
        } else {
            markSilenceOnsetIfSpeakingOccurred(nowElapsedMs)
            null
        }
    }

    /**
     * Marks explicit speech onset (e.g., RecognitionListener.onBeginningOfSpeech) and closes any
     * pending silence gap measured since previous speech ended.
     *
     * @param nowElapsedMs Monotonic timestamp in milliseconds.
     * @return Clamped pause duration in ms if a valid hesitation gap closed, or null.
     */
    fun onSpeechStarted(nowElapsedMs: Long): Long? {
        SpeakStreakLogger.logFunctionCall(
            fn = "RmsPauseTracker.onSpeechStarted",
            params = mapOf("nowElapsedMs" to nowElapsedMs),
        )
        return closeSilenceWindowAndMarkVoice(nowElapsedMs)
    }

    /**
     * Marks explicit speech end (e.g., RecognitionListener.onEndOfSpeech) so silence across
     * continuous recognizer restarts is measured seamlessly.
     *
     * @param nowElapsedMs Monotonic timestamp in milliseconds.
     */
    fun onSpeechEnded(nowElapsedMs: Long) {
        SpeakStreakLogger.logFunctionCall(
            fn = "RmsPauseTracker.onSpeechEnded",
            params = mapOf("nowElapsedMs" to nowElapsedMs),
        )
        markSilenceOnsetIfSpeakingOccurred(nowElapsedMs)
    }

    /**
     * Returns the longest hesitation pause recorded in the active session.
     *
     * @return Longest measured pause duration in milliseconds.
     */
    fun getLongestPauseMs(): Long {
        SpeakStreakLogger.logFunctionCall(
            fn = "RmsPauseTracker.getLongestPauseMs",
            params = mapOf("longestPauseMs" to longestPauseMs),
        )
        return longestPauseMs
    }

    /**
     * Closes an open silence window when vocal energy resumes and updates longestPauseMs if above threshold.
     *
     * @param nowElapsedMs Current monotonic timestamp in milliseconds.
     * @return Newly measured pause in ms if >= MIN_TRACKED_PAUSE_MS, else null.
     */
    private fun closeSilenceWindowAndMarkVoice(nowElapsedMs: Long): Long? {
        var closedPauseMs: Long? = null
        if (hasDetectedSpeech && silenceStartMs > 0L && nowElapsedMs > silenceStartMs) {
            val rawGapMs = nowElapsedMs - silenceStartMs
            if (rawGapMs >= AppConfig.MIN_TRACKED_PAUSE_MS) {
                val clampedMs = rawGapMs.coerceAtMost(AppConfig.MAX_TRACKED_PAUSE_MS)
                longestPauseMs = max(longestPauseMs, clampedMs)
                closedPauseMs = clampedMs
            }
        }
        hasDetectedSpeech = true
        silenceStartMs = 0L
        return closedPauseMs
    }

    /**
     * Opens a silence window once at least one vocal segment has occurred in the active session.
     *
     * @param nowElapsedMs Current monotonic timestamp in milliseconds.
     */
    private fun markSilenceOnsetIfSpeakingOccurred(nowElapsedMs: Long) {
        if (hasDetectedSpeech && silenceStartMs == 0L) {
            silenceStartMs = nowElapsedMs
        }
    }
}

/**
 * Pure JVM-testable per-segment state machine recovering transient vocal disfluencies ("um", "uh",
 * "er", "ah", "hmm", etc.) that appear in SpeechRecognizer.onPartialResults(Bundle) but get
 * stripped when the recognizer finalizes onSegmentResults(Bundle) or onResults(Bundle).
 *
 * Strictly tracks the MAXIMUM count per word seen across partial updates of a single segment
 * (never summing repeated partials) and commits max(0, segmentPeak[word] - finalSegmentCount[word])
 * when the segment finalizes so surviving fillers are never double-counted.
 */
class SegmentDisfluencyTracker {

    private val currentSegmentPeakCounts = LinkedHashMap<String, Int>()
    private val sessionRecoveredCounts = LinkedHashMap<String, Int>()
    private var latestPartialCounts: Map<String, Int> = emptyMap()

    /**
     * Clears both active segment peaks and cumulative session recovered counts for a fresh drill.
     */
    fun reset() {
        SpeakStreakLogger.logFunctionCall(fn = "SegmentDisfluencyTracker.reset")
        currentSegmentPeakCounts.clear()
        sessionRecoveredCounts.clear()
        latestPartialCounts = emptyMap()
    }

    /**
     * Inspects an in-flight partial hypothesis, updates per-word peak counts for the current
     * segment without summing repeated partial callbacks, and returns the live effective recovered
     * disfluency map (session recovered + any peak disfluencies already dropped from latest partial).
     *
     * @param partialText Latest partial hypothesis string for the active segment.
     * @return Immutable snapshot of recovered disfluency counts not currently visible in partialText.
     */
    fun onPartialHypothesis(partialText: String): Map<String, Int> {
        val countsInPartial = countVocalDisfluencies(partialText)
        latestPartialCounts = countsInPartial
        for ((word, count) in countsInPartial) {
            val prevPeak = currentSegmentPeakCounts[word] ?: 0
            if (count > prevPeak) {
                currentSegmentPeakCounts[word] = count
            }
        }
        return getEffectiveRecoveredSnapshot()
    }

    /**
     * Finalizes the current segment by computing max(0, peakPartialCount - finalizedSegmentCount)
     * for each vocal disfluency word, accumulating positive deltas into sessionRecoveredCounts,
     * and resetting active segment peak tracking for the next utterance.
     *
     * @param finalSegmentText Finalized utterance text emitted by onSegmentResults or onResults.
     * @return Immutable snapshot of cumulative session-level recovered vocal disfluencies.
     */
    fun onSegmentFinalized(finalSegmentText: String): Map<String, Int> {
        val finalCounts = countVocalDisfluencies(finalSegmentText)
        for ((word, peakCount) in currentSegmentPeakCounts) {
            val survivingCount = finalCounts[word] ?: 0
            val strippedDelta = max(0, peakCount - survivingCount)
            if (strippedDelta > 0) {
                sessionRecoveredCounts[word] = (sessionRecoveredCounts[word] ?: 0) + strippedDelta
            }
        }
        currentSegmentPeakCounts.clear()
        latestPartialCounts = emptyMap()

        SpeakStreakLogger.logFunctionCall(
            fn = "SegmentDisfluencyTracker.onSegmentFinalized",
            params = mapOf(
                "finalCharLength" to finalSegmentText.length,
                "recoveredTotal" to sessionRecoveredCounts.values.sum(),
            ),
        )
        return getSessionRecoveredDisfluencies()
    }

    /**
     * Commits any stripped disfluencies from an interrupted/stopped active partial segment against
     * the latest partial text (which ViewModel promotes to committedTranscript on stop), preventing
     * both loss and double-counting when the user pauses/stops mid-utterance.
     *
     * @return Immutable snapshot of cumulative session-level recovered vocal disfluencies.
     */
    fun flushActivePartialOnStop(): Map<String, Int> {
        if (currentSegmentPeakCounts.isNotEmpty()) {
            for ((word, peakCount) in currentSegmentPeakCounts) {
                val visibleInLatestPartial = latestPartialCounts[word] ?: 0
                val strippedDelta = max(0, peakCount - visibleInLatestPartial)
                if (strippedDelta > 0) {
                    sessionRecoveredCounts[word] = (sessionRecoveredCounts[word] ?: 0) + strippedDelta
                }
            }
            currentSegmentPeakCounts.clear()
            latestPartialCounts = emptyMap()
        }
        return getSessionRecoveredDisfluencies()
    }

    /**
     * Returns cumulative finalized session-level recovered vocal disfluencies.
     *
     * @return Immutable map of vocal disfluency word to recovered count.
     */
    fun getSessionRecoveredDisfluencies(): Map<String, Int> {
        if (sessionRecoveredCounts.isEmpty()) return emptyMap()
        return LinkedHashMap(sessionRecoveredCounts)
    }

    /**
     * Returns the live effective recovered disfluencies combining committed session recoveries
     * with any mid-segment peak disfluencies already stripped from the latest partial text.
     *
     * @return Immutable map safe to add to TelemetryEngine.detectFillers(displayTranscript).
     */
    fun getEffectiveRecoveredSnapshot(): Map<String, Int> {
        val snapshot = LinkedHashMap<String, Int>(sessionRecoveredCounts)
        for ((word, peakCount) in currentSegmentPeakCounts) {
            val visibleNow = latestPartialCounts[word] ?: 0
            val inFlightDelta = max(0, peakCount - visibleNow)
            if (inFlightDelta > 0) {
                snapshot[word] = (snapshot[word] ?: 0) + inFlightDelta
            }
        }
        return snapshot
    }

    companion object {
        private val tokenSplitRegex = Regex("[^a-z0-9'’-]+")

        /**
         * Counts whole-word occurrences of AppConfig.VOCAL_DISFLUENCY_WORDS in a segment string.
         *
         * @param text Partial or final speech hypothesis string.
         * @return Map of vocal disfluency token to exact whole-word occurrence count.
         */
        fun countVocalDisfluencies(text: String): Map<String, Int> {
            if (text.isBlank()) return emptyMap()
            val targetSet = AppConfig.VOCAL_DISFLUENCY_WORDS.toSet()
            val counts = LinkedHashMap<String, Int>()
            text.lowercase(Locale.ROOT)
                .split(tokenSplitRegex)
                .forEach { rawToken ->
                    val token = rawToken.trim('\'', '’', '-')
                    if (token in targetSet) {
                        counts[token] = (counts[token] ?: 0) + 1
                    }
                }
            return counts
        }
    }
}

/**
 * Main-thread lifecycle-safe controller around Android API 33+ on-device and fallback SpeechRecognizer.
 *
 * @property context Application context preventing Activity memory leaks.
 * @property listener Callback consumer notified of partial/final segments, recovered disfluencies, RMS pauses, and errors.
 */
class SpeechCaptureManager(
    private val context: Context,
    private val listener: SpeechCaptureListener,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val rmsPauseTracker = RmsPauseTracker()
    private val disfluencyTracker = SegmentDisfluencyTracker()
    private val committedSegmentsBuilder = StringBuilder()

    private var recognizer: SpeechRecognizer? = null
    private var isUsingOnDeviceRecognizer: Boolean = false
    private var isSessionActive: Boolean = false
    private var activeTrack: CareerTrack = CareerTrack.SALES

    /**
     * Verifies whether Manifest.permission.RECORD_AUDIO is currently granted at runtime.
     *
     * @return True when RECORD_AUDIO permission is granted.
     */
    fun hasRecordAudioPermission(): Boolean {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeechCaptureManager.hasRecordAudioPermission",
            params = mapOf("granted" to granted),
        )
        return granted
    }

    /**
     * Checks whether on-device or standard Android SpeechRecognizer is available on this device.
     *
     * @return True when either on-device or standard recognition is available.
     */
    fun isRecognitionAvailable(): Boolean {
        SpeakStreakLogger.logFunctionCall(fn = "SpeechCaptureManager.isRecognitionAvailable")
        return try {
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context) ||
                SpeechRecognizer.isRecognitionAvailable(context)
        } catch (e: Exception) {
            SpeakStreakLogger.logError("SpeechCaptureManager.isRecognitionAvailable", "Availability query failed", e)
            false
        }
    }

    /**
     * Resets session transcript, RMS pause tracker, and recovered vocal disfluencies when preparing
     * a brand-new drill or switching away from sample speech.
     */
    fun resetSessionTelemetry() {
        SpeakStreakLogger.logFunctionCall(fn = "SpeechCaptureManager.resetSessionTelemetry")
        runOnMain {
            rmsPauseTracker.reset()
            disfluencyTracker.reset()
            committedSegmentsBuilder.clear()
            listener.onRecoveredDisfluenciesChanged(emptyMap())
        }
    }

    /**
     * Starts continuous API 33+ segmented on-device speech capture strictly on the Main thread
     * with CareerTrack domain biasing after verifying RECORD_AUDIO permission and availability.
     *
     * @param track Active CareerTrack used to attach domain-specific EXTRA_BIASING_STRINGS.
     * @param resetAccumulatedSession True when starting a fresh drill (clears prior recovered disfluencies & pauses).
     */
    fun startCapture(
        track: CareerTrack = CareerTrack.SALES,
        resetAccumulatedSession: Boolean = false,
    ) {
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeechCaptureManager.startCapture",
            params = mapOf(
                "track" to track.name,
                "wasActive" to isSessionActive,
                "resetAccumulatedSession" to resetAccumulatedSession,
                "locale" to AppConfig.STT_DEFAULT_LOCALE,
                "enableFormatting" to AppConfig.STT_ENABLE_FORMATTING,
            ),
        )
        runOnMain {
            activeTrack = track

            if (!hasRecordAudioPermission()) {
                isSessionActive = false
                listener.onCaptureError(
                    errorCode = SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS,
                    isRecoverableSilence = false,
                )
                return@runOnMain
            }

            if (!isRecognitionAvailable()) {
                isSessionActive = false
                listener.onCaptureError(
                    errorCode = SpeechRecognizer.ERROR_CLIENT,
                    isRecoverableSilence = false,
                )
                return@runOnMain
            }

            if (resetAccumulatedSession) {
                rmsPauseTracker.reset()
                disfluencyTracker.reset()
                committedSegmentsBuilder.clear()
                listener.onRecoveredDisfluenciesChanged(emptyMap())
            }
            isSessionActive = true
            ensureRecognizerInitializedOnMain()
            launchRecognizerIntentOnMain(track)
        }
    }

    /**
     * Stops or pauses active speech capture strictly on the Main thread without destroying the manager,
     * flushing any mid-segment stripped vocal disfluencies cleanly.
     */
    fun stopCapture() {
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeechCaptureManager.stopCapture",
            params = mapOf("wasActive" to isSessionActive),
        )
        runOnMain {
            val wasActive = isSessionActive
            isSessionActive = false
            mainHandler.removeCallbacksAndMessages(null)
            val flushedRecovered = disfluencyTracker.flushActivePartialOnStop()
            listener.onRecoveredDisfluenciesChanged(flushedRecovered)
            try {
                recognizer?.stopListening()
                recognizer?.cancel()
            } catch (e: Exception) {
                SpeakStreakLogger.logError("SpeechCaptureManager.stopCapture", "Failed to stop SpeechRecognizer", e)
            }
            if (wasActive) {
                listener.onCaptureStopped()
            }
        }
    }

    /**
     * Returns the longest RMS-tracked pause (milliseconds) observed during the current drill session.
     *
     * @return Longest measured pause duration in milliseconds.
     */
    fun getLongestMeasuredPauseMs(): Long {
        SpeakStreakLogger.logFunctionCall(fn = "SpeechCaptureManager.getLongestMeasuredPauseMs")
        return rmsPauseTracker.getLongestPauseMs()
    }

    /**
     * Returns the immutable map of transient vocal disfluencies ("um", "uh", "hmm", etc.)
     * observed in partial hypotheses that were stripped by STT segment finalization.
     *
     * @return Map of lowercase vocal disfluency word to recovered count.
     */
    fun getRecoveredDisfluencies(): Map<String, Int> {
        val snapshot = disfluencyTracker.getEffectiveRecoveredSnapshot()
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeechCaptureManager.getRecoveredDisfluencies",
            params = mapOf("recoveredTotal" to snapshot.values.sum()),
        )
        return snapshot
    }

    /**
     * Returns the full stitched transcript accumulated in the internal StringBuilder for the active session.
     *
     * @return Committed session transcript string.
     */
    fun getCommittedSessionTranscript(): String {
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeechCaptureManager.getCommittedSessionTranscript",
            params = mapOf("charLength" to committedSegmentsBuilder.length),
        )
        return committedSegmentsBuilder.toString().trim()
    }

    /**
     * Releases all pending Main-thread callbacks, clears buffers/RMS/disfluency state, and destroys
     * the native SpeechRecognizer instance strictly on the Main thread.
     */
    fun destroy() {
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeechCaptureManager.destroy",
            params = mapOf(
                "hadRecognizer" to (recognizer != null),
                "wasOnDevice" to isUsingOnDeviceRecognizer,
            ),
        )
        runOnMain {
            isSessionActive = false
            mainHandler.removeCallbacksAndMessages(null)
            rmsPauseTracker.reset()
            disfluencyTracker.reset()
            committedSegmentsBuilder.clear()
            try {
                recognizer?.stopListening()
                recognizer?.cancel()
                recognizer?.destroy()
            } catch (e: Exception) {
                SpeakStreakLogger.logError("SpeechCaptureManager.destroy", "Failed to destroy SpeechRecognizer", e)
            }
            recognizer = null
            isUsingOnDeviceRecognizer = false
        }
    }

    /**
     * Creates and attaches the preferred on-device SpeechRecognizer (or standard fallback)
     * strictly on the Main thread and logs the active recognition mode.
     */
    private fun ensureRecognizerInitializedOnMain() {
        check(Looper.myLooper() == Looper.getMainLooper()) {
            "SpeechRecognizer must be initialized on the Main thread."
        }
        if (recognizer != null) return

        val onDeviceAvailable = try {
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        } catch (_: Exception) {
            false
        }

        val instance = if (onDeviceAvailable) {
            isUsingOnDeviceRecognizer = true
            SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
        } else {
            isUsingOnDeviceRecognizer = false
            SpeechRecognizer.createSpeechRecognizer(context)
        }

        SpeakStreakLogger.logFunctionCall(
            fn = "SpeechCaptureManager.ensureRecognizerInitializedOnMain",
            params = mapOf(
                "recognizerMode" to if (isUsingOnDeviceRecognizer) "ON_DEVICE" else "STANDARD_FALLBACK",
                "segmentedSessionEnabled" to AppConfig.STT_ENABLE_SEGMENTED_SESSION,
                "formattingEnabled" to AppConfig.STT_ENABLE_FORMATTING,
            ),
        )

        instance.setRecognitionListener(buildRecognitionListener())
        recognizer = instance
    }

    /**
     * Builds the Android API 33+ RecognizerIntent configured for Indian English ("en-IN"),
     * verbatim disfluency preservation (EXTRA_ENABLE_FORMATTING gated on AppConfig.STT_ENABLE_FORMATTING),
     * domain biasing strings, and continuous segmented sessions.
     *
     * @param track Active CareerTrack providing domain-specific vocabulary hints.
     * @return Configured RecognizerIntent ready for SpeechRecognizer.startListening(intent).
     */
    private fun buildRecognizerIntent(track: CareerTrack): Intent {
        val biasingWords = AppConfig.DOMAIN_BIASING_STRINGS[track].orEmpty()
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, AppConfig.STT_DEFAULT_LOCALE)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, AppConfig.STT_DEFAULT_LOCALE)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, AppConfig.STT_MAX_RESULTS)
            if (AppConfig.STT_ENABLE_FORMATTING) {
                putExtra(
                    RecognizerIntent.EXTRA_ENABLE_FORMATTING,
                    RecognizerIntent.FORMATTING_OPTIMIZE_QUALITY,
                )
            }
            putExtra(RecognizerIntent.EXTRA_HIDE_PARTIAL_TRAILING_PUNCTUATION, true)

            if (biasingWords.isNotEmpty()) {
                putStringArrayListExtra(
                    RecognizerIntent.EXTRA_BIASING_STRINGS,
                    ArrayList(biasingWords),
                )
            }

            if (AppConfig.STT_ENABLE_SEGMENTED_SESSION) {
                putExtra(
                    RecognizerIntent.EXTRA_SEGMENTED_SESSION,
                    RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS,
                )
                putExtra(
                    RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS,
                    AppConfig.STT_SEGMENT_MIN_LENGTH_MS,
                )
            } else {
                putExtra(
                    RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,
                    AppConfig.SPEECH_COMPLETE_SILENCE_MS,
                )
                putExtra(
                    RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS,
                    AppConfig.SPEECH_POSSIBLY_COMPLETE_SILENCE_MS,
                )
            }
        }
    }

    /**
     * Launches the configured RecognizerIntent strictly on the Main thread.
     *
     * @param track Active CareerTrack used for domain biasing.
     */
    private fun launchRecognizerIntentOnMain(track: CareerTrack) {
        check(Looper.myLooper() == Looper.getMainLooper()) {
            "SpeechRecognizer.startListening must execute on the Main thread."
        }
        if (!hasRecordAudioPermission()) {
            isSessionActive = false
            listener.onCaptureError(
                errorCode = SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS,
                isRecoverableSilence = false,
            )
            return
        }

        val intent = buildRecognizerIntent(track)
        try {
            recognizer?.startListening(intent)
        } catch (e: Exception) {
            SpeakStreakLogger.logError("SpeechCaptureManager.launchRecognizerIntentOnMain", "startListening failed", e)
            isSessionActive = false
            listener.onCaptureError(
                errorCode = SpeechRecognizer.ERROR_CLIENT,
                isRecoverableSilence = false,
            )
        }
    }

    /**
     * Schedules a Main-thread restart of SpeechRecognizer so 60-second drills continue seamlessly
     * after non-segmented onResults, segmented session closure, ERROR_NO_MATCH, or ERROR_SPEECH_TIMEOUT.
     */
    private fun scheduleContinuousRestart() {
        if (!isSessionActive) return
        mainHandler.removeCallbacksAndMessages(null)
        mainHandler.postDelayed(
            {
                if (isSessionActive) {
                    launchRecognizerIntentOnMain(activeTrack)
                }
            },
            AppConfig.STT_RESTART_DELAY_MS,
        )
    }

    /**
     * Appends a finalized segment to committedSegmentsBuilder, computes partial-to-final stripped
     * vocal disfluency deltas via SegmentDisfluencyTracker, updates RMS pause boundaries, and
     * notifies SpeechCaptureListener.
     *
     * @param segmentText Highest-confidence finalized speech segment.
     */
    private fun commitFinalizedSegment(segmentText: String) {
        val recovered = disfluencyTracker.onSegmentFinalized(segmentText)
        listener.onRecoveredDisfluenciesChanged(recovered)

        if (segmentText.isBlank()) return
        val now = SystemClock.elapsedRealtime()
        val closedPauseMs = rmsPauseTracker.onSpeechStarted(now)
        if (closedPauseMs != null) {
            listener.onPauseMeasured(closedPauseMs)
        }
        rmsPauseTracker.onSpeechEnded(now)

        if (committedSegmentsBuilder.isNotEmpty()) {
            committedSegmentsBuilder.append(' ')
        }
        committedSegmentsBuilder.append(segmentText)
        listener.onFinalUtterance(segmentText)
    }

    /**
     * Builds the Android API 33+ RecognitionListener supporting segmented callbacks
     * (onSegmentResults / onEndOfSegmentedSession), standard fallback callbacks (onResults),
     * transient vocal disfluency recovery, confidence-score selection, and RMS pause tracking.
     *
     * @return Configured RecognitionListener bound to the Main thread.
     */
    private fun buildRecognitionListener(): RecognitionListener {
        return object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                listener.onCaptureStarted()
            }

            override fun onBeginningOfSpeech() {
                val closedPauseMs = rmsPauseTracker.onSpeechStarted(SystemClock.elapsedRealtime())
                if (closedPauseMs != null) {
                    listener.onPauseMeasured(closedPauseMs)
                }
            }

            override fun onRmsChanged(rmsdB: Float) {
                val closedPauseMs = rmsPauseTracker.onRmsFrame(
                    rmsdB = rmsdB,
                    nowElapsedMs = SystemClock.elapsedRealtime(),
                )
                if (closedPauseMs != null) {
                    listener.onPauseMeasured(closedPauseMs)
                }
            }

            override fun onBufferReceived(buffer: ByteArray?) {
                // Zero-burn invariant: raw audio bytes stay strictly on-device and are NEVER stored or logged.
            }

            override fun onEndOfSpeech() {
                rmsPauseTracker.onSpeechEnded(SystemClock.elapsedRealtime())
            }

            override fun onError(error: Int) {
                SpeakStreakLogger.logFunctionCall(
                    fn = "SpeechCaptureManager.onError",
                    params = mapOf(
                        "errorCode" to error,
                        "isSessionActive" to isSessionActive,
                        "recognizerMode" to if (isUsingOnDeviceRecognizer) "ON_DEVICE" else "STANDARD_FALLBACK",
                    ),
                )
                val isRecoverableSilence = error == SpeechRecognizer.ERROR_NO_MATCH ||
                    error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT

                if (isRecoverableSilence && isSessionActive) {
                    // If the user uttered a standalone "um..." followed by silence/NO_MATCH, preserve the stripped disfluency.
                    val recovered = disfluencyTracker.onSegmentFinalized("")
                    listener.onRecoveredDisfluenciesChanged(recovered)
                    rmsPauseTracker.onSpeechEnded(SystemClock.elapsedRealtime())
                    listener.onCaptureError(errorCode = error, isRecoverableSilence = true)
                    scheduleContinuousRestart()
                } else {
                    isSessionActive = false
                    val flushed = disfluencyTracker.flushActivePartialOnStop()
                    listener.onRecoveredDisfluenciesChanged(flushed)
                    listener.onCaptureError(errorCode = error, isRecoverableSilence = false)
                    listener.onCaptureStopped()
                }
            }

            override fun onSegmentResults(segmentResults: Bundle) {
                val hypotheses = segmentResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val scores = segmentResults.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)
                val bestSegment = selectBestHypothesis(hypotheses, scores)

                SpeakStreakLogger.logFunctionCall(
                    fn = "SpeechCaptureManager.onSegmentResults",
                    params = mapOf(
                        "candidateCount" to (hypotheses?.size ?: 0),
                        "hasConfidenceScores" to (scores != null),
                        "selectedCharLength" to bestSegment.length,
                    ),
                )
                commitFinalizedSegment(bestSegment)
            }

            override fun onEndOfSegmentedSession() {
                SpeakStreakLogger.logFunctionCall(
                    fn = "SpeechCaptureManager.onEndOfSegmentedSession",
                    params = mapOf("isSessionActive" to isSessionActive),
                )
                rmsPauseTracker.onSpeechEnded(SystemClock.elapsedRealtime())
                if (isSessionActive) {
                    scheduleContinuousRestart()
                }
            }

            override fun onResults(results: Bundle?) {
                val hypotheses = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val scores = results?.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)
                val bestText = selectBestHypothesis(hypotheses, scores)

                SpeakStreakLogger.logFunctionCall(
                    fn = "SpeechCaptureManager.onResults",
                    params = mapOf(
                        "candidateCount" to (hypotheses?.size ?: 0),
                        "hasConfidenceScores" to (scores != null),
                        "selectedCharLength" to bestText.length,
                    ),
                )
                commitFinalizedSegment(bestText)
                if (isSessionActive) {
                    scheduleContinuousRestart()
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val hypotheses = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val scores = partialResults?.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)
                val bestPartial = selectBestHypothesis(hypotheses, scores)
                if (bestPartial.isNotBlank()) {
                    val closedPauseMs = rmsPauseTracker.onSpeechStarted(SystemClock.elapsedRealtime())
                    if (closedPauseMs != null) {
                        listener.onPauseMeasured(closedPauseMs)
                    }
                    val effectiveRecovered = disfluencyTracker.onPartialHypothesis(bestPartial)
                    listener.onRecoveredDisfluenciesChanged(effectiveRecovered)
                    listener.onPartialTranscript(bestPartial)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {
                // Reserved Android platform callback.
            }
        }
    }

    /**
     * Executes an operation immediately if already on the Main thread, or posts it to mainHandler.
     *
     * @param action Main-thread work block.
     */
    private fun runOnMain(action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            mainHandler.post(action)
        }
    }

    companion object {
        /**
         * Selects the highest-scoring non-blank recognition hypothesis using CONFIDENCE_SCORES
         * when available, falling back cleanly to the first non-blank hypothesis otherwise.
         *
         * @param results Ordered recognition hypotheses from SpeechRecognizer.RESULTS_RECOGNITION.
         * @param confidenceScores Optional confidence float array from SpeechRecognizer.CONFIDENCE_SCORES.
         * @return Trimmed highest-confidence transcript string, or empty string if none exist.
         */
        fun selectBestHypothesis(
            results: List<String>?,
            confidenceScores: FloatArray?,
        ): String {
            if (results.isNullOrEmpty()) return ""

            if (confidenceScores != null && confidenceScores.isNotEmpty()) {
                var bestIndex = -1
                var bestScore = Float.NEGATIVE_INFINITY
                val limit = minOf(results.size, confidenceScores.size)
                for (index in 0 until limit) {
                    val candidate = results[index].trim()
                    val score = confidenceScores[index]
                    if (candidate.isNotBlank() && score > bestScore) {
                        bestScore = score
                        bestIndex = index
                    }
                }
                if (bestIndex >= 0) {
                    return results[bestIndex].trim()
                }
            }

            return results.firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        }
    }
}
