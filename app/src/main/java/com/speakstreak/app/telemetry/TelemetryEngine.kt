/*
 * Feature: Deterministic On-Device Speech Telemetry Engine (TelemetryEngine)
 *
 * Detailed Overview:
 * Computes all quantitative speech delivery analytics purely on-device prior to sending the
 * text-only coaching prompt to Gemini 4. Zero raw audio leaves the device and zero LLM tokens
 * are burned on counting words, WPM, or fillers:
 * 1. Word Count & WPM Cadence: Tokenizes words and classifies WPM against AppConfig.TARGET_WPM_MIN
 *    (125), AppConfig.TARGET_WPM_MAX (155), and AppConfig.RUSHING_WPM_THRESHOLD (170).
 * 2. Exact Filler-Word Count & Per-Word Breakdown: Matches whole words and multi-word phrases
 *    from AppConfig.FILLER_WORDS (["um", "uh", "basically", "actually", "like", "you know"])
 *    without substring false positives (e.g., "umbrella", "summary", "liked" never match),
 *    returning both character spans (fillerOccurrences) and an ordered frequency map
 *    (fillerCountsByWord).
 * 3. Longest Pause Duration: Evaluates live RMS-tracked millisecond pauses (or bundled sample
 *    pause / punctuation heuristics for untimed manual edits) against AppConfig.STEADY_PAUSE_MAX_MS.
 *
 * Primary Use Cases:
 * 1. Live Recorder Feedback: Computes real-time word and filler counts as the user speaks or edits.
 * 2. Pre-Gemini Telemetry Snapshot: Supplies verified local metrics to both CoachingResultScreen
 *    and GeminiCoachClient.
 */
package com.speakstreak.app.telemetry

import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.model.FillerOccurrence
import com.speakstreak.app.model.PaceStatus
import com.speakstreak.app.model.SpeechTelemetry
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure on-device speech analytics engine computing WPM, filler breakdown, and pause steadiness.
 */
object TelemetryEngine {

    private val wordTokenRegex = Regex("[A-Za-z0-9₹]+(?:['’.-][A-Za-z0-9]+)*")

    /**
     * Counts tokenized words in a raw speech transcript.
     *
     * @param transcript Raw spoken or manually edited text.
     * @return Total number of words detected.
     */
    fun countWords(transcript: String): Int {
        SpeakStreakLogger.logFunctionCall(
            fn = "TelemetryEngine.countWords",
            params = mapOf("charLength" to transcript.length),
        )
        if (transcript.isBlank()) return 0
        return wordTokenRegex.findAll(transcript).count()
    }

    /**
     * Computes a complete deterministic SpeechTelemetry snapshot from transcript and timing data.
     *
     * @param transcript Verbatim spoken or edited transcript text.
     * @param elapsedSeconds Active speaking duration in seconds recorded by the countdown timer.
     * @param measuredLongestPauseMs Longest hesitation pause in milliseconds from SpeechCaptureManager or DrillPrompt sample, or null.
     * @param isSampleSpeech True when evaluating a bundled DrillPrompt sample transcript.
     * @param sampleDurationSeconds Track-specific sample duration in seconds used if elapsedSeconds < MIN_EFFECTIVE_SPEECH_SECONDS.
     * @param sampleLongestPauseMs Track-specific sample longest pause in milliseconds used when measuredLongestPauseMs is null.
     * @return Deterministic SpeechTelemetry ready for UI rendering and Gemini 4 grounding.
     */
    fun analyze(
        transcript: String,
        elapsedSeconds: Int,
        measuredLongestPauseMs: Long?,
        isSampleSpeech: Boolean = false,
        sampleDurationSeconds: Int = AppConfig.SAMPLE_SPEECH_ELAPSED_SECONDS,
        sampleLongestPauseMs: Long = AppConfig.SAMPLE_SPEECH_LONGEST_PAUSE_MS,
    ): SpeechTelemetry {
        SpeakStreakLogger.logFunctionCall(
            fn = "TelemetryEngine.analyze",
            params = mapOf(
                "charLength" to transcript.length,
                "elapsedSeconds" to elapsedSeconds,
                "measuredLongestPauseMs" to measuredLongestPauseMs,
                "isSampleSpeech" to isSampleSpeech,
                "sampleDurationSeconds" to sampleDurationSeconds,
                "sampleLongestPauseMs" to sampleLongestPauseMs,
            ),
        )

        val wordCount = countWords(transcript)
        val effectiveDuration = resolveEffectiveDurationSeconds(
            wordCount = wordCount,
            elapsedSeconds = elapsedSeconds,
            isSampleSpeech = isSampleSpeech,
            sampleDurationSeconds = sampleDurationSeconds,
        )
        val wordsPerMinute = if (wordCount == 0) {
            0
        } else {
            ((wordCount.toDouble() / effectiveDuration.toDouble()) * 60.0)
                .roundToInt()
                .coerceIn(30, 260)
        }
        val paceStatus = classifyPace(wordsPerMinute)
        val fillerOccurrences = detectFillers(transcript)
        val fillerBreakdown = computeFillerBreakdown(fillerOccurrences)
        val topFiller = fillerBreakdown.keys.firstOrNull()

        val resolvedPauseMs = resolveLongestPauseMs(
            transcript = transcript,
            measuredLongestPauseMs = measuredLongestPauseMs,
            isSampleSpeech = isSampleSpeech,
            sampleLongestPauseMs = sampleLongestPauseMs,
        )
        val roundedPauseSeconds = ((resolvedPauseMs / 1000.0) * 10.0).roundToInt() / 10.0

        return SpeechTelemetry(
            wordCount = wordCount,
            durationSeconds = effectiveDuration,
            wordsPerMinute = wordsPerMinute,
            paceStatus = paceStatus,
            fillerCount = fillerOccurrences.size,
            fillerCountsByWord = fillerBreakdown,
            topFillerWord = topFiller,
            fillerOccurrences = fillerOccurrences,
            longestPauseMs = resolvedPauseMs,
            longestPauseSeconds = roundedPauseSeconds,
            isPauseSteady = resolvedPauseMs <= AppConfig.STEADY_PAUSE_MAX_MS,
        )
    }

    /**
     * Classifies a WPM value against AppConfig's executive cadence thresholds (125-155 target, >=170 rushing).
     *
     * @param wordsPerMinute Calculated speaking cadence in words per minute.
     * @return PaceStatus enum classifying slow, target, slightly fast, or rushing delivery.
     */
    fun classifyPace(wordsPerMinute: Int): PaceStatus {
        SpeakStreakLogger.logFunctionCall(
            fn = "TelemetryEngine.classifyPace",
            params = mapOf("wordsPerMinute" to wordsPerMinute),
        )
        return when {
            wordsPerMinute < AppConfig.TARGET_WPM_MIN -> PaceStatus.TOO_SLOW
            wordsPerMinute <= AppConfig.TARGET_WPM_MAX -> PaceStatus.ON_TARGET
            wordsPerMinute < AppConfig.RUSHING_WPM_THRESHOLD -> PaceStatus.SLIGHTLY_FAST
            else -> PaceStatus.RUSHING
        }
    }

    /**
     * Detects non-overlapping whole-word and whole-phrase filler matches from AppConfig.FILLER_WORDS.
     * Multi-word phrases (e.g., "you know") match across flexible whitespace and take precedence
     * over shorter single words; strict word boundaries prevent false matches inside normal words.
     *
     * @param transcript Verbatim user transcript.
     * @return Start-index sorted list of FillerOccurrence character spans.
     */
    fun detectFillers(transcript: String): List<FillerOccurrence> {
        SpeakStreakLogger.logFunctionCall(
            fn = "TelemetryEngine.detectFillers",
            params = mapOf("charLength" to transcript.length),
        )
        if (transcript.isBlank()) return emptyList()

        val occurrences = mutableListOf<FillerOccurrence>()
        val orderedFillers = AppConfig.FILLER_WORDS.sortedByDescending { it.length }

        for (filler in orderedFillers) {
            val regex = buildWholePhraseRegex(filler)
            regex.findAll(transcript).forEach { match ->
                val start = match.range.first
                val end = match.range.last + 1
                val overlaps = occurrences.any { existing ->
                    start < existing.endIndex && end > existing.startIndex
                }
                if (!overlaps) {
                    occurrences.add(
                        FillerOccurrence(
                            word = filler.lowercase(),
                            startIndex = start,
                            endIndex = end,
                        ),
                    )
                }
            }
        }
        return occurrences.sortedBy { it.startIndex }
    }

    /**
     * Aggregates detected FillerOccurrence items into an ordered per-word frequency map.
     * Ordered by descending occurrence count, then descending phrase length, then alphabetical order.
     *
     * @param occurrences Detected filler spans from detectFillers(transcript).
     * @return LinkedHashMap mapping each normalized filler word/phrase to its exact count.
     */
    fun computeFillerBreakdown(occurrences: List<FillerOccurrence>): Map<String, Int> {
        SpeakStreakLogger.logFunctionCall(
            fn = "TelemetryEngine.computeFillerBreakdown",
            params = mapOf("occurrenceCount" to occurrences.size),
        )
        if (occurrences.isEmpty()) return emptyMap()

        val sortedEntries = occurrences
            .groupingBy { it.word }
            .eachCount()
            .entries
            .sortedWith(
                compareByDescending<Map.Entry<String, Int>> { it.value }
                    .thenByDescending { it.key.length }
                    .thenBy { it.key },
            )

        val orderedMap = LinkedHashMap<String, Int>(sortedEntries.size)
        for ((word, count) in sortedEntries) {
            orderedMap[word] = count
        }
        return orderedMap
    }

    /**
     * Builds a whole-word / whole-phrase case-insensitive regex for a configured filler entry.
     * Avoids matching hyphenated compounds (e.g., "uh-oh" or "like-minded") while matching
     * punctuation-bounded workplace speech (e.g., "Um, you know, basically...").
     *
     * @param filler Normalized filler word or phrase from AppConfig.FILLER_WORDS.
     * @return Compiled case-insensitive Regex enforcing strict word boundaries.
     */
    private fun buildWholePhraseRegex(filler: String): Regex {
        val whitespaceFlexiblePattern = filler
            .trim()
            .split(Regex("\\s+"))
            .joinToString("\\s+") { token -> Regex.escape(token) }
        return Regex("(?<![A-Za-z0-9-])$whitespaceFlexiblePattern(?![A-Za-z0-9-])", RegexOption.IGNORE_CASE)
    }

    /**
     * Resolves effective speaking duration in seconds for WPM calculation.
     *
     * @param wordCount Tokenized word count.
     * @param elapsedSeconds Timer-measured speaking duration in seconds.
     * @param isSampleSpeech True when sample mode is active.
     * @param sampleDurationSeconds Bundled sample duration for the active DrillPrompt.
     * @return Positive duration in seconds.
     */
    private fun resolveEffectiveDurationSeconds(
        wordCount: Int,
        elapsedSeconds: Int,
        isSampleSpeech: Boolean,
        sampleDurationSeconds: Int,
    ): Int {
        if (elapsedSeconds >= AppConfig.MIN_EFFECTIVE_SPEECH_SECONDS) return elapsedSeconds
        if (isSampleSpeech && sampleDurationSeconds >= AppConfig.MIN_EFFECTIVE_SPEECH_SECONDS) {
            return sampleDurationSeconds
        }
        return max(
            AppConfig.MIN_EFFECTIVE_SPEECH_SECONDS,
            ((wordCount / AppConfig.MANUAL_TYPING_REFERENCE_WPM) * 60.0).roundToInt(),
        )
    }

    /**
     * Resolves longest hesitation pause in milliseconds from live RMS measurements, bundled sample
     * pause metadata, or punctuation heuristics when typing manually without live mic input.
     *
     * @param transcript Raw user transcript.
     * @param measuredLongestPauseMs Live RMS pause or sample pause in milliseconds, if available.
     * @param isSampleSpeech True when sample speech mode is active.
     * @param sampleLongestPauseMs Bundled sample pause in milliseconds from DrillPrompt.
     * @return Clamped longest pause duration in milliseconds.
     */
    private fun resolveLongestPauseMs(
        transcript: String,
        measuredLongestPauseMs: Long?,
        isSampleSpeech: Boolean,
        sampleLongestPauseMs: Long,
    ): Long {
        if (measuredLongestPauseMs != null && measuredLongestPauseMs > 0L) {
            return measuredLongestPauseMs.coerceIn(
                AppConfig.MIN_TRACKED_PAUSE_MS,
                AppConfig.MAX_TRACKED_PAUSE_MS,
            )
        }
        if (isSampleSpeech && sampleLongestPauseMs > 0L) {
            return sampleLongestPauseMs.coerceIn(
                AppConfig.MIN_TRACKED_PAUSE_MS,
                AppConfig.MAX_TRACKED_PAUSE_MS,
            )
        }
        val ellipsisCount = Regex("\\.{3}|—|--").findAll(transcript).count()
        val sentenceBreaks = Regex("[.?!]").findAll(transcript).count()
        val estimatedMs = when {
            ellipsisCount > 0 -> 2_700L
            sentenceBreaks >= 3 -> 1_600L
            sentenceBreaks >= 1 -> 1_300L
            else -> 900L
        }
        return estimatedMs.coerceIn(AppConfig.MIN_TRACKED_PAUSE_MS, AppConfig.MAX_TRACKED_PAUSE_MS)
    }
}
