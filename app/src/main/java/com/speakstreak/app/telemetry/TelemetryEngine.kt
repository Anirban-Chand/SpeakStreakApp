/*
 * Feature: Deterministic On-Device Speech Telemetry Engine (TelemetryEngine)
 *
 * Detailed Overview:
 * Computes all quantitative speech delivery analytics purely on-device prior to sending the
 * text-only coaching prompt to Gemini 4. Zero raw audio leaves the device and zero LLM tokens
 * are burned on counting words, WPM, or fillers:
 * 1. Word Count & WPM Cadence: Tokenizes words and classifies WPM against AppConfig.TARGET_WPM_MIN
 *    (125), AppConfig.TARGET_WPM_MAX (155), and AppConfig.RUSHING_WPM_THRESHOLD (170).
 * 2. Expanded Filler/Fluff Lexicon, Punctuation Normalization & STT Disfluency Merging:
 *    - Normalizes transcripts cleanly (lowercasing, replacing punctuation , . ? ! ; : — and quotes
 *      with spaces while preserving intra-word apostrophes inside contractions such as "won't",
 *      "we've", "you're" and intra-word hyphens inside compounds such as "like-minded").
 *    - Matches AppConfig.FILLER_WORDS longest-phrases-first using strict word boundaries so
 *      multi-word expressions ("at the end of the day", "to be honest", "you know", "kind of")
 *      mask their spans before single-word tokens run and substrings ("likely", "dislike",
 *      "umbrella", "like-minded") never trigger false positives.
 *    - Merges extraDetectedFillers recovered from transient STT partial hypotheses in Lessons 3 & 4
 *      directly into fillerCountsByWord and total fillerCount.
 * 3. Longest Pause Duration: Evaluates live RMS-tracked millisecond pauses (or bundled sample
 *    pause / punctuation heuristics for untimed manual edits) against AppConfig.STEADY_PAUSE_MAX_MS.
 *
 * Primary Use Cases:
 * 1. Live Recorder Feedback: Computes real-time word and filler counts (including STT-recovered
 *    vocal disfluencies) as the user speaks or edits in Lessons 3 & 4.
 * 2. Pre-Gemini Telemetry Snapshot: Supplies verified local metrics to both CoachingResultScreen
 *    and GeminiCoachClient.
 */
package com.speakstreak.app.telemetry

import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.model.FillerOccurrence
import com.speakstreak.app.model.PaceStatus
import com.speakstreak.app.model.SpeechTelemetry
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure on-device speech analytics engine computing WPM, expanded filler/fluff breakdown, and pause steadiness.
 */
object TelemetryEngine {

    private val wordTokenRegex = Regex("[A-Za-z0-9₹]+(?:['’.-][A-Za-z0-9]+)*")
    private val multiDashOrPunctuationRegex = Regex("(?:--|—|–|…|[,\\.\\?!;:“”\"()\\[\\]{}/\\\\])+")
    private val standaloneApostropheOrHyphenRegex = Regex("(?<![A-Za-z0-9])['’-]+|['’-]+(?![A-Za-z0-9])")
    private val multiWhitespaceRegex = Regex("\\s+")

    /**
     * Pre-compiled longest-phrase-first regex table paired with canonical lowercase filler labels.
     */
    private val orderedFillerMatchers: List<Pair<String, Regex>> by lazy {
        AppConfig.FILLER_WORDS
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotEmpty() }
            .distinct()
            .sortedWith(compareByDescending<String> { it.length }.thenBy { it })
            .map { filler -> filler to buildWholePhraseRegex(filler) }
    }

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
     * Normalizes a spoken transcript for deterministic filler/fluff analysis by lowercasing,
     * replacing sentence punctuation (, . ? ! ; : —) with spaces while preserving intra-word
     * apostrophes in contractions ("won't", "we've", "you're") and intra-word hyphens in compounds
     * ("like-minded", "post-op"), and collapsing whitespace.
     *
     * @param transcript Raw spoken or edited transcript string.
     * @return Clean lowercase whitespace-normalized string.
     */
    fun normalizeForFillerAnalysis(transcript: String): String {
        SpeakStreakLogger.logFunctionCall(
            fn = "TelemetryEngine.normalizeForFillerAnalysis",
            params = mapOf("charLength" to transcript.length),
        )
        if (transcript.isBlank()) return ""
        return transcript
            .lowercase(Locale.ROOT)
            .replace(multiDashOrPunctuationRegex, " ")
            .replace(standaloneApostropheOrHyphenRegex, " ")
            .replace(multiWhitespaceRegex, " ")
            .trim()
    }

    /**
     * Computes the live total filler count during recording or editing by combining deterministic
     * transcript filler matches with any transient vocal disfluencies recovered from STT partials.
     *
     * @param transcript Active display transcript (committed + partial).
     * @param extraDetectedFillers Extra vocal disfluencies recovered by SpeechCaptureManager.
     * @return Combined non-negative filler count.
     */
    fun countLiveFillers(
        transcript: String,
        extraDetectedFillers: Map<String, Int> = emptyMap(),
    ): Int {
        val transcriptFillers = detectFillers(transcript)
        val extraCount = extraDetectedFillers.values.filter { it > 0 }.sum()
        return transcriptFillers.size + extraCount
    }

    /**
     * Computes a complete deterministic SpeechTelemetry snapshot from transcript, timing data,
     * and optional STT-recovered vocal disfluencies.
     *
     * @param transcript Verbatim spoken or edited transcript text.
     * @param elapsedSeconds Active speaking duration in seconds recorded by the countdown timer.
     * @param measuredLongestPauseMs Longest hesitation pause in milliseconds from SpeechCaptureManager or DrillPrompt sample, or null.
     * @param isSampleSpeech True when evaluating a bundled DrillPrompt sample transcript.
     * @param sampleDurationSeconds Track-specific sample duration in seconds used if elapsedSeconds < MIN_EFFECTIVE_SPEECH_SECONDS.
     * @param sampleLongestPauseMs Track-specific sample longest pause in milliseconds used when measuredLongestPauseMs is null.
     * @param extraDetectedFillers Optional map of transient vocal disfluencies recovered from partial STT segments.
     * @return Deterministic SpeechTelemetry ready for UI rendering and Gemini 4 grounding.
     */
    fun analyze(
        transcript: String,
        elapsedSeconds: Int,
        measuredLongestPauseMs: Long?,
        isSampleSpeech: Boolean = false,
        sampleDurationSeconds: Int = AppConfig.SAMPLE_SPEECH_ELAPSED_SECONDS,
        sampleLongestPauseMs: Long = AppConfig.SAMPLE_SPEECH_LONGEST_PAUSE_MS,
        extraDetectedFillers: Map<String, Int> = emptyMap(),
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
                "extraFillerTypes" to extraDetectedFillers.size,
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

        val rawOccurrences = detectFillers(transcript)
        val normalizedCounts = detectNormalizedFillerCounts(transcript)
        val rawBreakdown = computeFillerBreakdown(rawOccurrences)
        val baseBreakdown = reconcileTranscriptBreakdowns(rawBreakdown, normalizedCounts)
        val mergedBreakdown = mergeFillerBreakdowns(baseBreakdown, extraDetectedFillers)
        val totalFillerCount = mergedBreakdown.values.sum()
        val topFiller = mergedBreakdown.keys.firstOrNull()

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
            fillerCount = totalFillerCount,
            fillerCountsByWord = mergedBreakdown,
            topFillerWord = topFiller,
            fillerOccurrences = rawOccurrences,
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
     * Detects non-overlapping whole-word and whole-phrase filler matches from AppConfig.FILLER_WORDS
     * directly on the verbatim transcript (preserving exact character indices for UI highlighting).
     * Multi-word phrases match longest-first and mask their character spans before single-word tokens
     * are evaluated so "you know" or "like that" is never double-counted and "like" never matches
     * "likely", "dislike", "liked", or "like-minded".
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
        val workingBuffer = StringBuilder(transcript)

        for ((filler, regex) in orderedFillerMatchers) {
            val snapshot = workingBuffer.toString()
            regex.findAll(snapshot).forEach { match ->
                val start = match.range.first
                val end = match.range.last + 1
                occurrences.add(
                    FillerOccurrence(
                        word = filler,
                        startIndex = start,
                        endIndex = end,
                    ),
                )
                // Mask matched span with spaces of identical length to block overlapping sub-phrase double-counts.
                for (idx in start until end) {
                    workingBuffer.setCharAt(idx, ' ')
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
        return sortFillerMap(occurrences.groupingBy { it.word }.eachCount())
    }

    /**
     * Runs longest-phrase-first masked matching on the punctuation-normalized transcript so multi-word
     * phrases split by mid-phrase punctuation (e.g., "okay, so" or "so—yeah") are never missed.
     *
     * @param transcript Raw spoken transcript.
     * @return Frequency map of detected normalized fillers.
     */
    private fun detectNormalizedFillerCounts(transcript: String): Map<String, Int> {
        val normalized = normalizeForFillerAnalysis(transcript)
        if (normalized.isEmpty()) return emptyMap()

        val workingBuffer = StringBuilder(normalized)
        val counts = LinkedHashMap<String, Int>()

        for ((filler, regex) in orderedFillerMatchers) {
            val snapshot = workingBuffer.toString()
            var matchCount = 0
            regex.findAll(snapshot).forEach { match ->
                matchCount += 1
                for (idx in match.range.first..match.range.last) {
                    workingBuffer.setCharAt(idx, ' ')
                }
            }
            if (matchCount > 0) {
                counts[filler] = matchCount
            }
        }
        return counts
    }

    /**
     * Reconciles raw span counts with punctuation-normalized counts, preferring normalized phrase
     * counts whenever mid-phrase punctuation yielded a cleaner match.
     *
     * @param rawBreakdown Breakdown derived from raw character spans.
     * @param normalizedBreakdown Breakdown derived from normalizeForFillerAnalysis(transcript).
     * @return Ordered reconciled transcript filler map.
     */
    private fun reconcileTranscriptBreakdowns(
        rawBreakdown: Map<String, Int>,
        normalizedBreakdown: Map<String, Int>,
    ): Map<String, Int> {
        if (normalizedBreakdown.isEmpty()) return rawBreakdown
        return sortFillerMap(normalizedBreakdown)
    }

    /**
     * Merges deterministic transcript filler counts with transient vocal disfluencies recovered
     * from SpeechRecognizer partial hypotheses.
     *
     * @param baseBreakdown Filler counts present in the final transcript.
     * @param extraDetectedFillers Delta counts of vocal disfluencies stripped during STT finalization.
     * @return Sorted LinkedHashMap of total per-word filler counts.
     */
    fun mergeFillerBreakdowns(
        baseBreakdown: Map<String, Int>,
        extraDetectedFillers: Map<String, Int>,
    ): Map<String, Int> {
        if (extraDetectedFillers.isEmpty()) return sortFillerMap(baseBreakdown)
        val combined = LinkedHashMap<String, Int>(baseBreakdown)
        for ((rawWord, delta) in extraDetectedFillers) {
            val word = rawWord.trim().lowercase(Locale.ROOT)
            if (word.isNotEmpty() && delta > 0) {
                combined[word] = (combined[word] ?: 0) + delta
            }
        }
        return sortFillerMap(combined)
    }

    /**
     * Sorts a filler frequency map by descending count, descending phrase length, and alphabetical key.
     *
     * @param unsorted Raw filler count map.
     * @return Deterministic LinkedHashMap for UI chips and Gemini grounding.
     */
    private fun sortFillerMap(unsorted: Map<String, Int>): Map<String, Int> {
        val positiveEntries = unsorted.entries
            .filter { it.key.isNotBlank() && it.value > 0 }
            .sortedWith(
                compareByDescending<Map.Entry<String, Int>> { it.value }
                    .thenByDescending { it.key.length }
                    .thenBy { it.key },
            )
        val orderedMap = LinkedHashMap<String, Int>(positiveEntries.size)
        for ((word, count) in positiveEntries) {
            orderedMap[word] = count
        }
        return orderedMap
    }

    /**
     * Builds a whole-word / whole-phrase case-insensitive regex for a configured filler entry.
     * Protects contractions ("won't", "we've") and hyphenated compounds ("like-minded", "uh-oh")
     * while matching across flexible whitespace or spoken punctuation pauses (", ", " — ", "--").
     *
     * @param filler Normalized filler word or phrase from AppConfig.FILLER_WORDS.
     * @return Compiled case-insensitive Regex enforcing strict word boundaries.
     */
    private fun buildWholePhraseRegex(filler: String): Regex {
        val separatorPattern = "(?:\\s+|(?:[,;.?!:;—–]|--)+\\s*)"
        val phrasePattern = filler
            .trim()
            .split(multiWhitespaceRegex)
            .joinToString(separatorPattern) { token -> Regex.escape(token) }
        return Regex(
            "(?<![A-Za-z0-9'’-])$phrasePattern(?![A-Za-z0-9'’-])",
            RegexOption.IGNORE_CASE,
        )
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
