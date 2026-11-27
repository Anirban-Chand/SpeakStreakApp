/*
 * Feature: Duolingo-Style Workplace Characters & Dynamic Score Reactions (CoachCharacter)
 *
 * Detailed Overview:
 * Models SpeakStreak's four expressive Indian workplace coach personas inspired by Duolingo's
 * iconic cast:
 * 1. Vikram (Falstaff vibe): Skeptical, numbers-first CFO & enterprise procurement buyer for
 *    Finance and Sales boss escalations.
 * 2. Meera (Lily vibe): Deadpan, zero-fluff Principal SRE & Ops lead for Tech and Ops drills.
 * 3. Kabir (Eddy/Zari energy): High-energy SaaS Sales & commercial growth coach.
 * 4. Dr. Ananya (Bea/Oscar warmth): Composed, empathetic HR & Healthcare communication mentor.
 *
 * Each character exposes custom visual palette hexes for Compose Canvas rendering, calibrated
 * Indian English (en-IN) TextToSpeech pitch/speechRate parameters, winding-path callout quips,
 * and deterministic Clarity Score reactions (<65 SKEPTICAL nudge, 65-79 HAPPY push, 80+ CHEERING
 * celebration).
 *
 * Primary Use Cases:
 * 1. Winding Path Mascots: Renders expressive characters beside lesson nodes on HomePathScreen.
 * 2. Interactive Lesson Prompts: Speaks and displays scenario dialogue inside comic speech bubbles.
 * 3. Post-Drill Coaching Reactions: Reacts dynamically to Gemini 4's clarity_score on CoachingResultScreen.
 */
package com.speakstreak.app.model

import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.logging.SpeakStreakLogger

/**
 * Expressive facial/posture mood rendered by CharacterAvatar's Compose Canvas vector illustrations.
 */
enum class CharacterMood {
    /** Calm, attentive listening posture for lesson introductions and path idle states. */
    NEUTRAL,

    /** Raised eyebrow / unimpressed expression for tough boss prompts, wrong checks, or <65 clarity. */
    SKEPTICAL,

    /** Warm, encouraging smile for solid 65-79 clarity scores and correct skill drills. */
    HAPPY,

    /** Celebratory wide grin with raised energy accents for 80+ clarity scores and Unit Crowns. */
    CHEERING,
}

/**
 * Dynamic post-drill character feedback pairing an expressive CharacterMood with spoken dialogue.
 *
 * @property mood Visual expression rendered on CharacterAvatar.
 * @property headline Short punchy reaction badge (e.g., "Sharp executive delivery!").
 * @property spokenLine Character-voiced Indian workplace coaching line playable via en-IN TTS.
 */
data class CharacterReaction(
    val mood: CharacterMood,
    val headline: String,
    val spokenLine: String,
)

/**
 * Four Indian workplace coach personas driving SpeakStreak's Duolingo-style lessons and voice lines.
 *
 * @property displayName Character first name / honorific shown on dialogue bubbles.
 * @property roleTitle Concise workplace role badge shown beside the character's name.
 * @property accentHex Signature ARGB accent hex for avatar clothing/background ring.
 * @property secondaryHex Supporting ARGB hex for collar/glasses/accessory details.
 * @property ttsPitch Calibrated Android TextToSpeech pitch multiplier for distinct vocal personality.
 * @property ttsSpeechRate Calibrated Android TextToSpeech rate multiplier for crisp en-IN delivery.
 * @property pathPepTalk Short encouraging quip displayed beside the winding 4-lesson path.
 */
enum class CoachCharacter(
    val displayName: String,
    val roleTitle: String,
    val accentHex: Long,
    val secondaryHex: Long,
    val ttsPitch: Float,
    val ttsSpeechRate: Float,
    val pathPepTalk: String,
) {
    VIKRAM(
        displayName = "Vikram",
        roleTitle = "Skeptical CFO",
        accentHex = AppConfig.DUO_STREAK_ORANGE_HEX,
        secondaryHex = AppConfig.DUO_CROWN_GOLD_HEX,
        ttsPitch = 0.86f,
        ttsSpeechRate = 0.95f,
        pathPepTalk = "Lead with the ₹ number. Skip the throat-clearing.",
    ),
    MEERA(
        displayName = "Meera",
        roleTitle = "Deadpan Tech & Ops Lead",
        accentHex = AppConfig.DUO_MASTERY_PURPLE_HEX,
        secondaryHex = AppConfig.DUO_SKY_BLUE_HEX,
        ttsPitch = 0.94f,
        ttsSpeechRate = 0.98f,
        pathPepTalk = "Root cause first. Zero fluff. Keep the SLA intact.",
    ),
    KABIR(
        displayName = "Kabir",
        roleTitle = "Enterprise Sales Coach",
        accentHex = AppConfig.DUO_FEATHER_GREEN_HEX,
        secondaryHex = AppConfig.DUO_SKY_BLUE_HEX,
        ttsPitch = 1.06f,
        ttsSpeechRate = 1.03f,
        pathPepTalk = "Anchor the ROI in 10 seconds and lock the renewal!",
    ),
    DR_ANANYA(
        displayName = "Dr. Ananya",
        roleTitle = "HR & Clinical Mentor",
        accentHex = AppConfig.DUO_SKY_BLUE_HEX,
        secondaryHex = AppConfig.DUO_FEATHER_GREEN_HEX,
        ttsPitch = 1.08f,
        ttsSpeechRate = 0.96f,
        pathPepTalk = "Calm tone, clear timeline, zero hedging.",
    );

    /**
     * Computes this character's mood and spoken line based on Gemini 4's 0-100 clarity_score.
     *
     * Tiers configured in AppConfig:
     * - < 65 (CLARITY_TIER_ENCOURAGING_MIN): SKEPTICAL constructive nudge
     * - 65..79: HAPPY encouraging push
     * - >= 80 (CLARITY_TIER_CHEERING_MIN): CHEERING executive praise
     *
     * @param clarityScore Clamped 0..100 clarity score returned by GeminiCoachClient.
     * @return CharacterReaction containing mood, headline, and character-voiced line.
     */
    fun reactionForScore(clarityScore: Int): CharacterReaction {
        SpeakStreakLogger.logFunctionCall(
            fn = "CoachCharacter.reactionForScore",
            params = mapOf(
                "character" to name,
                "clarityScore" to clarityScore,
            ),
        )
        return when {
            clarityScore >= AppConfig.CLARITY_TIER_CHEERING_MIN -> when (this) {
                VIKRAM -> CharacterReaction(
                    mood = CharacterMood.CHEERING,
                    headline = "Boardroom Ready!",
                    spokenLine = "Now that is how you defend a budget! Crisp numbers, zero waffling—approved.",
                )
                MEERA -> CharacterReaction(
                    mood = CharacterMood.CHEERING,
                    headline = "Clean Signal!",
                    spokenLine = "Impressive. Zero filler noise, clear root cause, and a tight recovery timeline.",
                )
                KABIR -> CharacterReaction(
                    mood = CharacterMood.CHEERING,
                    headline = "Deal-Closing Energy!",
                    spokenLine = "Boom! You led with ROI, stayed right in the pocket, and owned the objection!",
                )
                DR_ANANYA -> CharacterReaction(
                    mood = CharacterMood.CHEERING,
                    headline = "Calm & Authoritative!",
                    spokenLine = "Wonderful composure! Every stakeholder walks away reassured and aligned.",
                )
            }

            clarityScore >= AppConfig.CLARITY_TIER_ENCOURAGING_MIN -> when (this) {
                VIKRAM -> CharacterReaction(
                    mood = CharacterMood.HAPPY,
                    headline = "Solid Case—Tighten the Hook",
                    spokenLine = "Your numbers make sense, just land the headline faster before my next meeting.",
                )
                MEERA -> CharacterReaction(
                    mood = CharacterMood.HAPPY,
                    headline = "Good Structure, Trim Fillers",
                    spokenLine = "Solid status update. Shave off those filler words and your signal will be 10 out of 10.",
                )
                KABIR -> CharacterReaction(
                    mood = CharacterMood.HAPPY,
                    headline = "Strong Momentum!",
                    spokenLine = "Nice framing! Trim that opening hesitation and your client pitch will hit even harder.",
                )
                DR_ANANYA -> CharacterReaction(
                    mood = CharacterMood.HAPPY,
                    headline = "Clear & Empathetic",
                    spokenLine = "Good empathy and structure. One cleaner opening sentence will make this shine.",
                )
            }

            else -> when (this) {
                VIKRAM -> CharacterReaction(
                    mood = CharacterMood.SKEPTICAL,
                    headline = "Where's the Headline?",
                    spokenLine = "Hold on—you buried the main point under filler words. Give me the bottom line in sentence one.",
                )
                MEERA -> CharacterReaction(
                    mood = CharacterMood.SKEPTICAL,
                    headline = "Too Much Noise",
                    spokenLine = "I lost the root cause mid-way. Drop 'basically' and state action plus ETA first.",
                )
                KABIR -> CharacterReaction(
                    mood = CharacterMood.SKEPTICAL,
                    headline = "Don't Apologize—Anchor Value!",
                    spokenLine = "Careful—hedging early gives away leverage. Read the After rewrite and hit retry!",
                )
                DR_ANANYA -> CharacterReaction(
                    mood = CharacterMood.SKEPTICAL,
                    headline = "Steady Your Opening",
                    spokenLine = "Take a breath before speaking. Start with reassurance and a firm next step.",
                )
            }
        }
    }

    companion object {
        /**
         * Returns the primary lead mentor character assigned to a given CareerTrack.
         *
         * @param track Active workplace CareerTrack.
         * @return Lead CoachCharacter representing this domain's unit header.
         */
        fun primaryForTrack(track: CareerTrack): CoachCharacter {
            SpeakStreakLogger.logFunctionCall(
                fn = "CoachCharacter.primaryForTrack",
                params = mapOf("track" to track.name),
            )
            return when (track) {
                CareerTrack.SALES -> KABIR
                CareerTrack.HR -> DR_ANANYA
                CareerTrack.FINANCE -> VIKRAM
                CareerTrack.HEALTHCARE -> DR_ANANYA
                CareerTrack.OPS -> MEERA
                CareerTrack.TECH -> MEERA
            }
        }
    }
}
