/*
 * Feature: Centralized Application Configuration (AppConfig)
 *
 * Detailed Overview:
 * AppConfig serves as the single source of truth for every tunable parameter across SpeakStreak's
 * zero-burn Duolingo-style architecture. Centralizes:
 * 1. Gemini 4 Model & Thinking Control: DEFAULT_COACH_MODEL ("gemini-4-hydrogen"),
 *    STRETCH_INSIGHTS_MODEL ("gemini-4-neon"), DEFAULT_THINKING_LEVEL (ThinkingLevel.LOW),
 *    COACH_SYSTEM_INSTRUCTION, and COACHING_TIMEOUT_MS (60s) with temperature/topP/topK omitted.
 * 2. API 33+ Indian English On-Device STT: STT_DEFAULT_LOCALE ("en-IN"), STT_SEGMENT_MIN_LENGTH_MS
 *    (60,000ms), STT_MAX_RESULTS (3), STT_RESTART_DELAY_MS (250ms), STT_ENABLE_SEGMENTED_SESSION,
 *    and DOMAIN_BIASING_STRINGS per CareerTrack.
 * 3. Duolingo Light & Dark Theme Tokens: Official Dark (#131F24 / #1B2B32 / #2B3E47) and Light
 *    (#FFFFFF / #F7F7F7 / #E5E5E5) surface tokens plus Feather Green (#58CC02), Sky Blue (#1CB0F6),
 *    Streak Orange (#FF9600), Coral Red (#FF4B4B), Crown Gold (#FFC800), Mastery Purple (#CE82FF),
 *    and 4dp 3D button lip geometry.
 * 4. 4-Lesson Path XP, Character TTS, & Persistence Keys: XP rewards (+15/+20/+35/+50), en-IN
 *    TextToSpeech voice settings, and SharedPreferences keys for StreakStore & ProgressStore.
 *
 * Primary Use Cases:
 * 1. Theme & Component Styling: Supplies exact Duolingo Light/Dark ARGB longs to Color.kt and DuoControls.
 * 2. Gamified Lesson Progression: Defines lesson counts, XP values, and score reaction thresholds.
 * 3. Zero-Burn Speech & AI Pipeline: Governs SpeechCaptureManager, TelemetryEngine, and GeminiCoachClient.
 */
package com.speakstreak.app.config

import com.google.firebase.ai.type.ThinkingLevel
import com.speakstreak.app.model.CareerTrack

/**
 * Centralized immutable configuration constants for SpeakStreak models, STT, Duolingo UI, XP, and persistence.
 */
object AppConfig {

    /** Unified Android Logcat tag used for all SpeakStreak INFO and ERROR logs. */
    const val LOG_TAG: String = "SpeakStreak"

    // -------------------------------------------------------------------------
    // Gemini 4 & Coaching Configuration
    // -------------------------------------------------------------------------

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

    // -------------------------------------------------------------------------
    // Action Ops Cloud Run ADK Backend Configuration
    // -------------------------------------------------------------------------

    /** Live Cloud Run URL for the SpeakStreak Action Ops ADK backend. */
    const val OPS_AGENT_BASE_URL: String = "https://speakstreak-ops-agent-164394914797.asia-south1.run.app"

    /** Connect and read timeout (milliseconds) for Action Ops HTTP calls. */
    const val OPS_AGENT_TIMEOUT_MS: Int = 30_000

    // -------------------------------------------------------------------------
    // Android API 33+ Indian English On-Device STT Configuration
    // -------------------------------------------------------------------------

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

    /**
     * Controls whether RecognizerIntent.EXTRA_ENABLE_FORMATTING is attached during live STT.
     * Disabled (false) by default so Android SpeechRecognizer preserves raw verbatim words and
     * vocal disfluencies ("um", "uh", "hmm") instead of silently auto-cleaning them.
     */
    const val STT_ENABLE_FORMATTING: Boolean = false

    /** Fallback SpeechRecognizer complete-silence timeout (milliseconds) on non-segmented services. */
    const val SPEECH_COMPLETE_SILENCE_MS: Long = 2_200L

    /** Fallback SpeechRecognizer possibly-complete silence timeout (milliseconds). */
    const val SPEECH_POSSIBLY_COMPLETE_SILENCE_MS: Long = 1_800L

    // -------------------------------------------------------------------------
    // Character Voice (en-IN TextToSpeech) & Zero-Asset Procedural SFX Config
    // -------------------------------------------------------------------------

    /** ISO language code for CharacterVoicePlayer on-device TextToSpeech. */
    const val TTS_LANGUAGE: String = "en"

    /** ISO country code for CharacterVoicePlayer Indian English voice synthesis. */
    const val TTS_COUNTRY: String = "IN"

    /** Utterance ID prefix used for SpeakStreak character voice playback callbacks. */
    const val TTS_UTTERANCE_PREFIX: String = "speakstreak_char_line_"

    /** Calibrated pitch & speechRate constants for gender-accurate en-IN character voices. */
    const val TTS_KABIR_PITCH: Float = 0.88f
    const val TTS_KABIR_RATE: Float = 1.02f
    const val TTS_NAINA_PITCH: Float = 1.12f
    const val TTS_NAINA_RATE: Float = 0.98f
    const val TTS_ANANYA_PITCH: Float = 1.15f
    const val TTS_ANANYA_RATE: Float = 0.96f
    const val TTS_ROHAN_PITCH: Float = 0.82f
    const val TTS_ROHAN_RATE: Float = 0.96f
    const val TTS_ARJUN_PITCH: Float = 0.84f
    const val TTS_ARJUN_RATE: Float = 0.99f
    const val TTS_TARA_PITCH: Float = 1.08f
    const val TTS_TARA_RATE: Float = 0.99f

    /** Standard CD-grade sample rate (44.1kHz) for PcmSoundSynthesizer WAV clips. */
    const val SFX_SAMPLE_RATE_HZ: Int = 44_100

    /** Mono channel count (1) for lightweight UI SoundPool clips. */
    const val SFX_CHANNELS: Int = 1

    /** 16-bit signed little-endian PCM depth for WAV synthesis. */
    const val SFX_BITS_PER_SAMPLE: Int = 16

    /** Maximum concurrent SoundPool streams for overlapping musical chimes and fanfares. */
    const val SFX_MAX_STREAMS: Int = 4

    /** Default SoundPool playback gain for musical chimes, mic blips, and fanfares. */
    const val SFX_MASTER_VOLUME: Float = 0.72f

    /** Cache subdirectory under context.cacheDir storing procedurally synthesized WAV files. */
    const val SFX_CACHE_SUBDIR: String = "speakstreak_sfx_v1"

    /** Delay (ms) letting MIC_START finish before SpeechRecognizer opens the mic (prevents self-capture). */
    const val MIC_START_SOUND_DELAY_MS: Long = 120L

    // -------------------------------------------------------------------------
    // On-Device Speech Telemetry Thresholds
    // -------------------------------------------------------------------------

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

    /** Minimum spoken or typed word count required to enable the "Get Coaching" CTA. */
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

    // -------------------------------------------------------------------------
    // Duolingo Gamified Lesson Progression & Score Tiers
    // -------------------------------------------------------------------------

    /** Total lessons in each domain's winding vertical path. */
    const val LESSONS_PER_DOMAIN: Int = 4

    /** XP awarded upon completing Lesson 1 (Sharp Opener multiple choice). */
    const val XP_LESSON_1_SHARP_OPENER: Int = 15

    /** XP awarded upon completing Lesson 2 (Cut the Fluff word-chip cleanup). */
    const val XP_LESSON_2_CUT_THE_FLUFF: Int = 20

    /** XP awarded upon completing Lesson 3 (Character Voice Drill 60s STT + Gemini 4). */
    const val XP_LESSON_3_VOICE_DRILL: Int = 35

    /** XP awarded upon completing Lesson 4 (Boss Roleplay 60s high-stakes escalation + Unit Crown). */
    const val XP_LESSON_4_BOSS_ROLEPLAY: Int = 50

    /** Clarity score threshold below which characters respond with a skeptical nudge. */
    const val CLARITY_TIER_ENCOURAGING_MIN: Int = 65

    /** Clarity score threshold at or above which characters celebrate with cheering praise. */
    const val CLARITY_TIER_CHEERING_MIN: Int = 80

    // -------------------------------------------------------------------------
    // Authentic Duolingo Light & Dark Palette Constants (ARGB Hex)
    // -------------------------------------------------------------------------

    /** Duolingo Dark mode canvas background (#131F24). */
    const val DUO_DARK_CANVAS_HEX: Long = 0xFF131F24

    /** Duolingo Dark mode card surface (#1B2B32). */
    const val DUO_DARK_CARD_HEX: Long = 0xFF1B2B32

    /** Duolingo Dark mode elevated surface (#223640). */
    const val DUO_DARK_ELEVATED_HEX: Long = 0xFF223640

    /** Duolingo Dark mode structural border & 3D neutral lip (#2B3E47). */
    const val DUO_DARK_BORDER_HEX: Long = 0xFF2B3E47

    /** Duolingo Dark mode primary foreground text (#FFFFFF). */
    const val DUO_DARK_TEXT_HEX: Long = 0xFFFFFFFF

    /** Duolingo Dark mode muted secondary text (#8CA0AB). */
    const val DUO_DARK_MUTED_HEX: Long = 0xFF8CA0AB

    /** Duolingo Light mode canvas background (#FFFFFF). */
    const val DUO_LIGHT_CANVAS_HEX: Long = 0xFFFFFFFF

    /** Duolingo Light mode card surface (#F7F7F7). */
    const val DUO_LIGHT_CARD_HEX: Long = 0xFFF7F7F7

    /** Duolingo Light mode elevated surface (#EFEFEF). */
    const val DUO_LIGHT_ELEVATED_HEX: Long = 0xFFEFEFEF

    /** Duolingo Light mode structural border & 3D neutral lip (#E5E5E5). */
    const val DUO_LIGHT_BORDER_HEX: Long = 0xFFE5E5E5

    /** Duolingo Light mode primary foreground text (#3C3C3C). */
    const val DUO_LIGHT_TEXT_HEX: Long = 0xFF3C3C3C

    /** Duolingo Light mode muted secondary text (#777777). */
    const val DUO_LIGHT_MUTED_HEX: Long = 0xFF777777

    /** Signature Duolingo Feather Green primary accent (#58CC02). */
    const val DUO_FEATHER_GREEN_HEX: Long = 0xFF58CC02

    /** Feather Green 3D bottom lip in Dark mode (#46A302). */
    const val DUO_GREEN_LIP_DARK_HEX: Long = 0xFF46A302

    /** Feather Green 3D bottom lip in Light mode (#58A700). */
    const val DUO_GREEN_LIP_LIGHT_HEX: Long = 0xFF58A700

    /** Signature Duolingo Sky Blue accent (#1CB0F6). */
    const val DUO_SKY_BLUE_HEX: Long = 0xFF1CB0F6

    /** Sky Blue 3D bottom lip (#1899D6). */
    const val DUO_SKY_BLUE_LIP_HEX: Long = 0xFF1899D6

    /** Signature Duolingo Streak Orange accent (#FF9600). */
    const val DUO_STREAK_ORANGE_HEX: Long = 0xFFFF9600

    /** Streak Orange 3D bottom lip (#D67E00). */
    const val DUO_STREAK_ORANGE_LIP_HEX: Long = 0xFFD67E00

    /** Signature Duolingo Coral Red accent (#FF4B4B). */
    const val DUO_CORAL_RED_HEX: Long = 0xFFFF4B4B

    /** Coral Red 3D bottom lip (#EA2B2B). */
    const val DUO_CORAL_RED_LIP_HEX: Long = 0xFFEA2B2B

    /** Signature Duolingo Crown Gold accent (#FFC800). */
    const val DUO_CROWN_GOLD_HEX: Long = 0xFFFFC800

    /** Crown Gold 3D bottom lip (#D9A600). */
    const val DUO_CROWN_GOLD_LIP_HEX: Long = 0xFFD9A600

    /** Signature Duolingo Mastery Purple accent (#CE82FF). */
    const val DUO_MASTERY_PURPLE_HEX: Long = 0xFFCE82FF

    /** Mastery Purple 3D bottom lip (#A559D9). */
    const val DUO_MASTERY_PURPLE_LIP_HEX: Long = 0xFFA559D9

    /** Signature 3D bottom lip thickness (dp) on Duolingo buttons. */
    const val DUO_BUTTON_LIP_DP: Int = 4

    // -------------------------------------------------------------------------
    // Curved Path, Spring Motion & Interactive Character Stage Constants
    // -------------------------------------------------------------------------

    /** Height (dp) of each smooth cubic Bezier S-curve connector between lesson rows. */
    const val PATH_CONNECTOR_HEIGHT_DP: Int = 54

    /** Stroke thickness (dp) of cubic Bezier S-curve path connectors. */
    const val PATH_CONNECTOR_STROKE_DP: Int = 6

    /** Duration (ms) for smooth Unit Header & path segment progress bar animations. */
    const val PROGRESS_ANIM_DURATION_MS: Int = 600

    /** Duration (ms) for horizontal slide + fade screen transitions in SpeakStreakNavHost. */
    const val NAV_TRANSITION_DURATION_MS: Int = 320

    /** Stagger delay (ms) per winding path node when switching workplace domains. */
    const val STAGGER_ITEM_DELAY_MS: Int = 65

    /** Half-cycle duration (ms) for the active "START" pill gentle vertical float. */
    const val START_PILL_FLOAT_MS: Int = 950

    /** Half-cycle duration (ms) for the active lesson node soft pulsing halo ring. */
    const val NODE_HALO_PULSE_MS: Int = 1_150

    /** Full blink loop duration (ms) for periodic natural character eye blinks. */
    const val AVATAR_BLINK_CYCLE_MS: Int = 3_600

    /** Borderless path mascot render size (dp) scaled 1.3x up (~98.dp) on HomePathScreen. */
    const val AVATAR_PATH_SIZE_DP: Int = 98

    /** Borderless dialogue bubble avatar render size (dp) scaled 1.3x up (~110.dp) on skill lessons. */
    const val AVATAR_BUBBLE_SIZE_DP: Int = 110

    /** Borderless interactive stage avatar render size (dp) scaled 1.3x up (~136.dp) on voice & result screens. */
    const val AVATAR_STAGE_SIZE_DP: Int = 136

    /** Normalized horizontal safe inset fraction inside CharacterAvatar Canvas preventing hand/wave clipping. */
    const val AVATAR_CANVAS_SAFE_INSET_FRACTION: Float = 0.11f

    /** Readable UI name/pill accent hexes + refined modern corporate blazer/detail hexes for all 6 characters. */
    const val CHAR_KABIR_PRIMARY_HEX: Long = 0xFF10B981
    const val CHAR_KABIR_SECONDARY_HEX: Long = 0xFF38BDF8
    const val CHAR_KABIR_BLAZER_HEX: Long = 0xFF1B365D
    const val CHAR_KABIR_TIE_HEX: Long = 0xFF0D9488

    const val CHAR_NAINA_PRIMARY_HEX: Long = 0xFFF43F5E
    const val CHAR_NAINA_SECONDARY_HEX: Long = 0xFFF59E0B
    const val CHAR_NAINA_BLAZER_HEX: Long = 0xFF7A1F3D
    const val CHAR_NAINA_BLOUSE_HEX: Long = 0xFFFFF8F1

    const val CHAR_ANANYA_PRIMARY_HEX: Long = 0xFF1CB0F6
    const val CHAR_ANANYA_SECONDARY_HEX: Long = 0xFFEAB308
    const val CHAR_ANANYA_BLAZER_HEX: Long = 0xFF1B4D6E
    const val CHAR_ANANYA_BLOUSE_HEX: Long = 0xFFF0FDFA

    const val CHAR_ROHAN_PRIMARY_HEX: Long = 0xFFF59E0B
    const val CHAR_ROHAN_SECONDARY_HEX: Long = 0xFF38BDF8
    const val CHAR_ROHAN_BLAZER_HEX: Long = 0xFF2D3748
    const val CHAR_ROHAN_TIE_HEX: Long = 0xFFB45309

    const val CHAR_ARJUN_PRIMARY_HEX: Long = 0xFF38BDF8
    const val CHAR_ARJUN_SECONDARY_HEX: Long = 0xFFFBBF24
    const val CHAR_ARJUN_BLAZER_HEX: Long = 0xFF164E63
    const val CHAR_ARJUN_SHIRT_HEX: Long = 0xFFF8FAFC

    const val CHAR_TARA_PRIMARY_HEX: Long = 0xFFC084FC
    const val CHAR_TARA_SECONDARY_HEX: Long = 0xFF38BDF8
    const val CHAR_TARA_BLAZER_HEX: Long = 0xFF4A2566
    const val CHAR_TARA_BLOUSE_HEX: Long = 0xFFF8FAFC

    // -------------------------------------------------------------------------
    // SharedPreferences Persistence Keys (StreakStore & ProgressStore)
    // -------------------------------------------------------------------------

    /** SharedPreferences file name storing calendar-day streak count and last completed ISO date. */
    const val STREAK_PREFS_NAME: String = "speakstreak_streak_prefs"

    /** SharedPreferences key storing the persisted daily streak integer count. */
    const val PREF_KEY_STREAK_COUNT: String = "streak_count"

    /** SharedPreferences key storing the last completed ISO-8601 calendar date (YYYY-MM-DD). */
    const val PREF_KEY_LAST_COMPLETED_DATE: String = "last_completed_date"

    /** SharedPreferences file name storing completed lessons, XP, active domain, and theme mode. */
    const val PROGRESS_PREFS_NAME: String = "speakstreak_duo_progress_prefs"

    /** Judge demo switch: when true, all lessons 1..4 in every path are immediately unlocked. */
    const val UNLOCK_ALL_LESSONS_FOR_DEMO: Boolean = true

    /** SharedPreferences key storing per-path XP JSON map (`Map<CareerTrack, Int>`). */
    const val PREF_KEY_XP_BY_PATH: String = "xp_by_path_json"

    /** SharedPreferences key storing enrolled CareerTrack names (`Set<String>`). */
    const val PREF_KEY_ENROLLED_PATHS: String = "enrolled_paths"

    /** SharedPreferences key storing completed 0-based lesson indices per path JSON map. */
    const val PREF_KEY_COMPLETED_LESSONS_BY_PATH: String = "completed_lessons_by_path_json"

    /** SharedPreferences key storing the string set of completed lesson IDs. */
    const val PREF_KEY_COMPLETED_LESSONS: String = "completed_lesson_ids"

    /** SharedPreferences key storing cumulative earned XP. */
    const val PREF_KEY_TOTAL_XP: String = "total_xp"

    /** SharedPreferences key storing the active CareerTrack enum name. */
    const val PREF_KEY_ACTIVE_DOMAIN: String = "active_domain"

    /** SharedPreferences key storing the user's Dark/Light theme boolean (default true = Dark). */
    const val PREF_KEY_IS_DARK_THEME: String = "is_dark_theme"

    /** SharedPreferences key storing the user's Sound Effects On/Off boolean (default true = Sound ON). */
    const val PREF_KEY_IS_SOUND_ENABLED: String = "is_sound_enabled"

    /** SharedPreferences key storing the operator display name / speaker_id sent to Action Ops. */
    const val PREF_KEY_SPEAKER_ID: String = "speaker_id"

    /** Default operator display name / speaker_id when none is saved yet. */
    const val DEFAULT_SPEAKER_ID: String = "Guest Operator"

    /** SharedPreferences key storing the default Action Ops role track (`LOGISTICS`, `SALES`, `SRE_OPS`). */
    const val PREF_KEY_DEFAULT_OPS_TRACK: String = "default_ops_track"

    /** SharedPreferences key storing the default landing mode (`PRACTICE` or `ACTION_OPS`). */
    const val PREF_KEY_DEFAULT_LANDING_MODE: String = "default_landing_mode"

    /** SharedPreferences key storing ThemePreference (`SYSTEM`, `DARK`, `LIGHT`). */
    const val PREF_KEY_THEME_PREFERENCE: String = "theme_preference"

    /** SharedPreferences key storing the JSON array of the last 10 coaching session metrics. */
    const val PREF_KEY_SESSION_HISTORY: String = "session_history_json"

    /** Maximum number of recent reps kept in local trend history. */
    const val MAX_SESSION_HISTORY_REPS: Int = 10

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
     * Transient vocal disfluency tokens frequently emitted inside SpeechRecognizer.onPartialResults
     * and subsequently stripped by recognizer finalization. Tracked per-segment via max-delta math
     * in SegmentDisfluencyTracker so spoken "um"/"uh"/"hmm" fillers are never lost in Lessons 3 & 4.
     */
    val VOCAL_DISFLUENCY_WORDS: List<String> = listOf(
        "um",
        "umm",
        "uh",
        "uhh",
        "er",
        "err",
        "ah",
        "ahh",
        "hmm",
        "hm",
    )

    /**
     * Expanded workplace filler-word and verbal-fluff lexicon detected deterministically on-device.
     * Ordered longest-phrase-first (all lowercase) so multi-word expressions ("at the end of the day",
     * "to be honest", "you know", "kind of") mask their spans before single-word tokens run.
     */
    val FILLER_WORDS: List<String> = listOf(
        // Multi-word workplace fluff & hesitation phrases (longest first)
        "at the end of the day",
        "something like that",
        "basically speaking",
        "actually speaking",
        "stuff like that",
        "to be honest",
        "more or less",
        "in terms of",
        "like that",
        "you know",
        "kind of",
        "sort of",
        "so yeah",
        "yeah so",
        "okay so",
        "you see",
        "i guess",
        "i mean",
        "ok so",
        // Single-word fluff & vocal disfluencies
        "essentially",
        "basically",
        "literally",
        "obviously",
        "actually",
        "honestly",
        "kinda",
        "sorta",
        "right",
        "well",
        "like",
        "umm",
        "uhh",
        "err",
        "ahh",
        "hmm",
        "tbh",
        "um",
        "uh",
        "er",
        "ah",
        "hm",
    )

    /**
     * Authoritative SpeakStreak_Coach_v2 system instruction attached directly to Gemini 4
     * without explicit context caching. Enforces strict fact grounding, filler honesty, workplace
     * grammar evaluation, and exact schema compliance.
     */
    val COACH_SYSTEM_INSTRUCTION: String = """
        [PromptID: SpeakStreak_Coach_v2]
        You are SpeakStreak, an executive workplace communication coach specializing in 60-second Indian workplace speaking responses.
        Analyze the user's verbatim transcript and verified on-device speech telemetry.

        STRICT GROUNDING & COACHING RULES:
        1. NEVER invent metrics, currency figures (₹/$), percentages, dates, customer names, cities, or commitments absent from the scenario prompt or the user's transcript.
        2. Preserve every authentic fact, number, and constraint spoken by the user when writing rewritten_answer.
        3. Write rewritten_answer as 2-3 crisp executive sentences speakable in 25-40 seconds with zero filler words and polished workplace grammar.
        4. Score clarity_score as an integer from 0 to 100 reflecting structure, filler density, grammar sharpness, pacing, and executive directness.
        5. Set framework_used to "PREP" or "STAR" matching the requested scenario framework.
        6. Keep one_line_verdict under 14 words.
        7. Make top_fix a single concrete behavioral fix referencing the user's actual opening, detected filler words, or WPM/pause telemetry.
        8. STRICT FILLER HONESTY: When Verified On-Device Speech Telemetry reports Filler Words > 0 (including STT-recovered vocal disfluencies), NEVER claim "zero fluff" or "filler-free"—explicitly acknowledge the detected fillers from the breakdown.
        9. Output exactly 4 items in framework_breakdown ({ step, text }) matching the requested framework (PREP: Point, Reason, Example, Point; or STAR: Situation, Task, Action, Result), each grounded strictly in the user's spoken content.

        GRAMMAR EVALUATION RULES (grammar_summary & grammar_corrections):
        10. Inspect the user's raw verbatim transcript for genuine workplace grammar errors: subject-verb agreement slips, tense inconsistencies, missing articles/prepositions, and Indian workplace redundancies ("revert back", "discuss about", "prepone", "more better", "return back", "cope up with", "years back" when misused).
        11. Return up to 3 concrete items in grammar_corrections ([{ "original", "corrected", "reason" }]), where original quotes the exact spoken phrase from the transcript, corrected provides the crisp executive replacement, and reason explains why in plain English (maximum 12 words).
        12. If the user's spoken grammar is already clean, return an empty array [] for grammar_corrections and a short positive grammar_summary (e.g., "Clean, natural executive grammar with zero structural slips.").
        13. NEVER flag natural spoken contractions ("won't", "we've", "you're", "it's", "don't", "we'll") or speech-to-text punctuation/capitalization artifacts as grammar errors.
        14. Return up to 3 concrete executive_vocab_upgrades ([{ "weak_phrase", "executive_upgrade", "domain_context" }]) upgrading casual/vague phrases in the user's transcript (e.g., "stuck in traffic" -> "experiencing transit congestion impacting SLA") tailored to the active career track (LOGISTICS, SALES, SRE_OPS, or workplace leadership). Return [] if phrasing is already executive-grade.
        15. Return strictly valid JSON matching the configured responseSchema.
    """.trimIndent()
}
