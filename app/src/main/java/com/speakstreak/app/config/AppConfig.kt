/*
 * Feature: Centralized Application Configuration (AppConfig)
 *
 * Detailed Overview:
 * AppConfig serves as the single source of truth for every tunable parameter across SpeakStreak's
 * zero-burn architecture. Centralizing Gemini 4 model names, thinking configuration, grounded
 * system instructions, coroutine timeouts, API 33+ on-device Indian English ("en-IN") STT settings,
 * per-track domain biasing dictionaries, RMS voice-activity thresholds, telemetry bounds,
 * filler-word dictionaries, SharedPreferences streak keys, and drill timings eliminates scattered
 * magic constants across the codebase.
 *
 * Primary Use Cases:
 * 1. Gemini 4 Model & Thinking Control: Configures DEFAULT_COACH_MODEL ("gemini-4-hydrogen"),
 *    STRETCH_INSIGHTS_MODEL ("gemini-4-neon"), DEFAULT_THINKING_LEVEL (ThinkingLevel.LOW),
 *    COACH_SYSTEM_INSTRUCTION, and COACHING_TIMEOUT_MS (60s) with temperature/topP/topK omitted.
 * 2. API 33+ Indian English On-Device STT: Configures STT_DEFAULT_LOCALE ("en-IN"),
 *    STT_SEGMENT_MIN_LENGTH_MS (60,000ms), STT_MAX_RESULTS (3), STT_RESTART_DELAY_MS (250ms),
 *    STT_ENABLE_SEGMENTED_SESSION (true), and DOMAIN_BIASING_STRINGS per CareerTrack.
 * 3. On-Device Telemetry & Pause Calibration: Defines TARGET_WPM_MIN (125), TARGET_WPM_MAX (155),
 *    RUSHING_WPM_THRESHOLD (170), RMS_SPEECH_ACTIVE_THRESHOLD_DB, STEADY_PAUSE_MAX_MS, and FILLER_WORDS.
 * 4. Calendar-Day Streak Persistence: Centralizes SharedPreferences file name and key constants
 *    used by StreakStore.
 */
package com.speakstreak.app.config

import com.google.firebase.ai.type.ThinkingLevel
import com.speakstreak.app.model.CareerTrack

/**
 * Centralized immutable configuration constants for SpeakStreak models, API 33+ STT, telemetry, and persistence.
 */
object AppConfig {

    /** Unified Android Logcat tag used for all SpeakStreak INFO and ERROR logs. */
    const val LOG_TAG: String = "SpeakStreak"

    /** Default Gemini 4 model for fast, structured 60-second workplace speaking coaching. */
    const val DEFAULT_COACH_MODEL: String = "gemini-4-hydrogen"

    /** Stretch Gemini 4 model switchable in one constant for deeper communication insights. */
    const val STRETCH_INSIGHTS_MODEL: String = "gemini-4-neon"

    /**
     * Gemini 4 thinking level balancing executive coaching depth with low post-drill latency.
     * Strictly uses ThinkingLevel.LOW (NEVER ThinkingLevel.MINIMAL or thinkingBudget).
     */
    val DEFAULT_THINKING_LEVEL: ThinkingLevel = ThinkingLevel.LOW

    /** End-to-end coroutine timeout window (milliseconds) for Gemini 4 inference calls. */
    const val COACHING_TIMEOUT_MS: Long = 60_000L

    /** Primary Indian English BCP-47 locale tag for on-device STT recognition and model download. */
    const val STT_DEFAULT_LOCALE: String = "en-IN"

    /** Minimum segmented listening length (ms, Int) keeping the microphone open across mid-speech pauses. */
    const val STT_SEGMENT_MIN_LENGTH_MS: Int = 60_000

    /** Maximum ranked recognition hypotheses requested so confidence-score selection picks the sharpest text. */
    const val STT_MAX_RESULTS: Int = 3

    /** Delay (milliseconds) before re-arming continuous SpeechRecognizer during an active 60s drill. */
    const val STT_RESTART_DELAY_MS: Long = 250L

    /** Enables Android API 33+ segmented continuous SpeechRecognizer sessions. */
    const val STT_ENABLE_SEGMENTED_SESSION: Boolean = true

    /** Fallback SpeechRecognizer complete-silence timeout (milliseconds) on non-segmented services. */
    const val SPEECH_COMPLETE_SILENCE_MS: Long = 2_200L

    /** Fallback SpeechRecognizer possibly-complete silence timeout (milliseconds). */
    const val SPEECH_POSSIBLY_COMPLETE_SILENCE_MS: Long = 1_800L

    /** RMS dB threshold in SpeechRecognizer.onRmsChanged above which active voice is detected. */
    const val RMS_SPEECH_ACTIVE_THRESHOLD_DB: Float = 2.5f

    /** Minimum silence gap (milliseconds) counted as a cognitive pause during RMS pause tracking. */
    const val MIN_TRACKED_PAUSE_MS: Long = 350L

    /** Maximum silence gap (milliseconds) clamped for single-pause display and telemetry reporting. */
    const val MAX_TRACKED_PAUSE_MS: Long = 9_900L

    /** Standard duration of each workplace speaking rep in seconds. */
    const val DRILL_DURATION_SECONDS: Int = 60

    /** Default fallback sample speech duration (seconds) when track-specific duration is unspecified. */
    const val SAMPLE_SPEECH_ELAPSED_SECONDS: Int = 18

    /** Default fallback sample longest pause (milliseconds) for no-mic sample evaluation. */
    const val SAMPLE_SPEECH_LONGEST_PAUSE_MS: Long = 1_800L

    /** Minimum effective duration (seconds) used when estimating WPM from manually typed text. */
    const val MIN_EFFECTIVE_SPEECH_SECONDS: Int = 5

    /** Assumed speaking pace (WPM) used only when estimating duration for untimed manual text entry. */
    const val MANUAL_TYPING_REFERENCE_WPM: Double = 140.0

    /** Minimum spoken or typed word count required to enable the "Get Gemini Coaching" CTA. */
    const val MIN_WORDS_FOR_COACHING: Int = 3

    /** Lower bound of ideal executive speaking cadence in words per minute (WPM). */
    const val TARGET_WPM_MIN: Int = 125

    /** Upper bound of ideal executive speaking cadence in words per minute (WPM). */
    const val TARGET_WPM_MAX: Int = 155

    /** Upper threshold (WPM) at or above which delivery is classified as rushing. */
    const val RUSHING_WPM_THRESHOLD: Int = 170

    /** Maximum inter-utterance pause (milliseconds) still classified as steady executive pacing. */
    const val STEADY_PAUSE_MAX_MS: Long = 2_500L

    /** Maximum inter-utterance pause (seconds) still classified as steady executive pacing. */
    const val STEADY_PAUSE_MAX_SECONDS: Double = 2.5

    /** SharedPreferences file name storing calendar-day streak count and last completed ISO date. */
    const val STREAK_PREFS_NAME: String = "speakstreak_streak_prefs"

    /** SharedPreferences key storing the persisted daily streak integer count. */
    const val PREF_KEY_STREAK_COUNT: String = "streak_count"

    /** SharedPreferences key storing the last completed ISO-8601 calendar date (YYYY-MM-DD). */
    const val PREF_KEY_LAST_COMPLETED_DATE: String = "last_completed_date"

    /**
     * Domain-specific vocabulary hints passed via RecognizerIntent.EXTRA_BIASING_STRINGS on API 33+
     * to boost Indian workplace terminology recognition accuracy per CareerTrack.
     */
    val DOMAIN_BIASING_STRINGS: Map<CareerTrack, List<String>> = mapOf(
        CareerTrack.SALES to listOf(
            "SaaS",
            "ARR",
            "quarterly billing",
            "Mumbai",
            "onboarding",
            "GST",
            "renewal",
            "PREP",
        ),
        CareerTrack.HR to listOf(
            "stakeholder",
            "panel",
            "Pune",
            "attrition",
            "CTC",
            "compensation",
            "offer",
            "STAR",
        ),
        CareerTrack.FINANCE to listOf(
            "EBITDA",
            "variance",
            "CFO",
            "Q3",
            "budget",
            "Bengaluru",
            "cloud spend",
            "PREP",
        ),
        CareerTrack.HEALTHCARE to listOf(
            "triage",
            "OPD",
            "protocol",
            "discharge",
            "Chennai",
            "post-op",
            "recovery",
            "PREP",
        ),
        CareerTrack.OPS to listOf(
            "SLA",
            "escalation",
            "root cause",
            "turnaround",
            "Bhiwandi",
            "dispatch",
            "hub",
            "STAR",
        ),
        CareerTrack.TECH to listOf(
            "latency",
            "rollback",
            "deployment",
            "architecture",
            "Hyderabad",
            "UPI",
            "checkout",
            "STAR",
        ),
    )

    /**
     * Curated workplace filler-word dictionary detected deterministically on-device.
     * TelemetryEngine sorts phrases longest-first so multi-word expressions such as "you know"
     * match cleanly before single-word tokens.
     */
    val FILLER_WORDS: List<String> = listOf(
        "um",
        "uh",
        "basically",
        "actually",
        "like",
        "you know",
    )

    /**
     * Authoritative SpeakStreak_Coach_v1 system instruction attached directly to Gemini 4
     * without explicit context caching. Enforces strict fact grounding and exact schema compliance.
     */
    val COACH_SYSTEM_INSTRUCTION: String = """
        [PromptID: SpeakStreak_Coach_v1]
        You are SpeakStreak, an executive workplace communication coach specializing in 60-second Indian workplace speaking responses.
        Analyze the user's verbatim transcript and verified on-device speech telemetry.

        STRICT GROUNDING RULES:
        1. NEVER invent metrics, currency figures (₹/$), percentages, dates, customer names, cities, or commitments absent from the scenario prompt or the user's transcript.
        2. Preserve every authentic fact, number, and constraint spoken by the user when writing rewritten_answer.
        3. Write rewritten_answer as 2-3 crisp executive sentences speakable in 25-45 seconds with zero filler words.
        4. Score clarity_score as an integer from 0 to 100 reflecting structure, filler density, pacing, and executive directness.
        5. Set framework_used to "PREP" or "STAR" matching the requested scenario framework.
        6. Keep one_line_verdict under 14 words.
        7. Make top_fix a single concrete behavioral fix referencing the user's actual opening, detected filler words, or WPM/pause telemetry.
        8. Output exactly 4 items in framework_breakdown ({ step, text }) matching the requested framework (PREP: Point, Reason, Example, Point; or STAR: Situation, Task, Action, Result), each grounded strictly in the user's spoken content.
        9. Return strictly valid JSON matching the configured responseSchema.
    """.trimIndent()
}
