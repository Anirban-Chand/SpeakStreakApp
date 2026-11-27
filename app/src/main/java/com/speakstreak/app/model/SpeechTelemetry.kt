/*
 * Feature: On-Device Speech Telemetry Models (SpeechTelemetry)
 *
 * Detailed Overview:
 * Captures purely local, deterministic speech delivery analytics computed by TelemetryEngine
 * before any text-only call to Gemini 4. Zero raw audio ever leaves the device. Stores exact
 * speaking pace (WPM), pace band classification (125-155 target, >=170 rushing), total filler
 * count, per-word filler frequency breakdown (fillerCountsByWord), exact character spans
 * (fillerOccurrences) for UI highlighting, and longest measured hesitation pause in both
 * milliseconds and rounded seconds.
 *
 * Primary Use Cases:
 * 1. Telemetry Bento Row & Filler Breakdown Chips: Supplies WPM, Fillers, per-word filler counts,
 *    and Longest Pause badges on CoachingResultScreen.
 * 2. Before-Transcript Highlighting: Provides non-overlapping FillerOccurrence spans so
 *    CoachingResultScreen highlights detected fillers cleanly in #FF8AAF.
 * 3. Grounded AI Prompting: Passes verified local numbers and per-word filler breakdown to Gemini 4.
 */
package com.speakstreak.app.model

/**
 * Exact character span of a filler word or phrase detected inside the user's raw transcript.
 *
 * @property word Normalized lowercase filler phrase matched from AppConfig.FILLER_WORDS.
 * @property startIndex Inclusive character start offset in the raw transcript.
 * @property endIndex Exclusive character end offset in the raw transcript.
 */
data class FillerOccurrence(
    val word: String,
    val startIndex: Int,
    val endIndex: Int,
)

/**
 * Executive speaking pace classification relative to AppConfig WPM thresholds.
 */
enum class PaceStatus {
    TOO_SLOW,
    ON_TARGET,
    SLIGHTLY_FAST,
    RUSHING,
}

/**
 * Deterministic speech delivery snapshot computed purely on-device by TelemetryEngine.
 *
 * @property wordCount Total number of tokenized words in the transcript.
 * @property durationSeconds Effective speaking duration in seconds used for WPM computation.
 * @property wordsPerMinute Calculated speaking cadence in words per minute.
 * @property paceStatus Classification relative to TARGET_WPM_MIN (125), TARGET_WPM_MAX (155), and RUSHING_WPM_THRESHOLD (170).
 * @property fillerCount Total number of detected filler word/phrase occurrences.
 * @property fillerCountsByWord Ordered per-word breakdown mapping each detected filler phrase to its exact count.
 * @property topFillerWord Most frequently used filler phrase, or null when clean (0 fillers).
 * @property fillerOccurrences Sorted non-overlapping character spans for highlighting in the UI.
 * @property longestPauseMs Longest hesitation pause in milliseconds.
 * @property longestPauseSeconds Longest hesitation pause in seconds (rounded to 0.1s).
 * @property isPauseSteady True when longestPauseMs is within AppConfig.STEADY_PAUSE_MAX_MS.
 */
data class SpeechTelemetry(
    val wordCount: Int,
    val durationSeconds: Int,
    val wordsPerMinute: Int,
    val paceStatus: PaceStatus,
    val fillerCount: Int,
    val fillerCountsByWord: Map<String, Int>,
    val topFillerWord: String?,
    val fillerOccurrences: List<FillerOccurrence>,
    val longestPauseMs: Long,
    val longestPauseSeconds: Double,
    val isPauseSteady: Boolean,
)
