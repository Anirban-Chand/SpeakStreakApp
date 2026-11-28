/*
 * Feature: Gender-Accurate Modern Corporate 6-Character Cast & Score Reactions (CoachCharacter)
 *
 * Detailed Overview:
 * Models SpeakStreak's six distinct, gender-accurate modern Indian corporate professionals—designed
 * so every single CareerTrack pairs two DIFFERENT characters (Mentor + Challenger) with zero
 * duplicate pairings on any domain's path:
 * 1. Kabir (MALE) — Growth Sales Lead (Sales Mentor) & Hiring Manager (HR Challenger).
 *    Neat textured side-part, clean masculine jawline, fitted navy blazer + crisp white shirt + teal tie.
 * 2. Naina (FEMALE) — Sharp Enterprise Buyer (Sales Challenger) & Skeptical CFO (Finance Challenger).
 *    Flowing shoulder-length layered hair with side-swept bangs, sleek gold geometric glasses, gold studs,
 *    and tailored burgundy women's lapel blazer over ivory V-neck blouse.
 * 3. Ananya (FEMALE) — People Partner (HR Mentor) & Clinical Coach (Healthcare Mentor).
 *    Sleek executive low bun with curved side part, pearl studs, subtle bindi, and sapphire women's blazer
 *    over a smart modern formal kurti collar.
 * 4. Rohan (MALE) — FP&A Director (Finance Mentor) & Hospital Ops Lead (Healthcare Challenger).
 *    Sleek swept-back hair, trimmed executive beard/stubble, refined titanium rectangular glasses, and
 *    tailored charcoal blazer + white collared shirt + amber-ochre executive tie.
 * 5. Arjun (MALE) — Operations Lead (Ops Mentor) & Product Stakeholder (Tech Challenger).
 *    Sharp short crop, structured masculine jaw, and deep-teal blazer over crisp open-collar white shirt.
 * 6. Tara (FEMALE) — Staff Architect (Tech Mentor) & Incident Escalation Head (Ops Challenger).
 *    Sleek angled executive bob, pearl/silver studs, and tailored regal plum women's blazer over V-neck blouse.
 *
 * Primary Use Cases:
 * 1. Gender-Accurate Vector Rendering: Supplies explicit CharacterGender and CharacterVisualStyle metadata
 *    to CharacterAvatar for sculpted jawlines, hairstyles, brows, eyelashes, lips, and corporate attire.
 * 2. Non-Repeating Path Mascots: Displays distinct Mentor & Challenger characters along every path.
 * 3. Post-Drill Score Reactions: Maps 0-100 clarity_score to character-voiced coaching feedback.
 */
package com.speakstreak.app.model

import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.logging.SpeakStreakLogger

/**
 * Explicit presentation gender driving facial contour, neck/shoulder proportions, brows, lashes, and lips.
 */
enum class CharacterGender {
    /** Structured masculine jaw/chin, thicker neck, and broad tailored blazer shoulders. */
    MALE,

    /** Softly sculpted feminine face contour, slender neck, subtle lashes, arched brows, and natural lip tone. */
    FEMALE,
}

/**
 * Distinct modern corporate hairstyle silhouettes drawn with smooth Bezier curves in CharacterAvatar.
 */
enum class CharacterHairStyle {
    /** Neat textured side-part with tapered temples (Kabir). */
    MALE_TEXTURED_SIDE_PART,

    /** Sleek swept-back executive hair (Rohan). */
    MALE_SWEPT_BACK_EXECUTIVE,

    /** Sharp short modern textured crop (Arjun). */
    MALE_SHARP_SHORT_CROP,

    /** Flowing shoulder-length layered waves with side-swept bangs (Naina). */
    FEMALE_LAYERED_SHOULDER_WAVES,

    /** Sleek executive low chignon bun with curved side part (Ananya). */
    FEMALE_SLEEK_EXECUTIVE_LOW_BUN,

    /** Sleek chin-to-collarbone angled executive bob (Tara). */
    FEMALE_ANGLED_SLEEK_BOB,
}

/**
 * Tailored corporate outfit archetypes replacing casual/neon tops with refined Indian executive attire.
 */
enum class CorporateAttireStyle {
    /** Fitted deep-navy blazer, crisp white collared shirt, teal silk tie, and lapel pin (Kabir). */
    MALE_NAVY_TIE_BLAZER,

    /** Tailored charcoal blazer, crisp white collared shirt, and warm amber executive tie (Rohan). */
    MALE_CHARCOAL_TIE_BLAZER,

    /** Deep-teal structured blazer over a crisp open-collar white dress shirt + gold lapel pin (Arjun). */
    MALE_TEAL_OPEN_COLLAR_BLAZER,

    /** Structured burgundy women's lapel blazer over an ivory V-neck silk blouse (Naina). */
    FEMALE_BURGUNDY_VBLOUSE_BLAZER,

    /** Tailored sapphire-slate women's blazer over a smart modern formal kurti collar (Ananya). */
    FEMALE_SAPPHIRE_KURTI_BLAZER,

    /** Tailored regal plum-slate women's lapel blazer over a dove-white V-neck blouse (Tara). */
    FEMALE_PLUM_VBLOUSE_BLAZER,
}

/**
 * Refined executive eyewear options rendered on CharacterAvatar.
 */
enum class EyewearStyle {
    /** No eyeglasses. */
    NONE,

    /** Sleek modern thin gold geometric eyeglasses (Naina). */
    MODERN_GOLD_GEOMETRIC,

    /** Refined thin titanium-slate rectangular executive frames (Rohan). */
    EXECUTIVE_TITANIUM_RECT,
}

/**
 * Facial hair styling for male corporate personas.
 */
enum class FacialHairStyle {
    /** Clean-shaven jawline with subtle cheekbone/chin contour. */
    CLEAN_SHAVEN,

    /** Neatly contoured executive stubble/short boxed beard & mustache (Rohan). */
    EXECUTIVE_TRIMMED_BEARD,
}

/**
 * Minimalist corporate jewelry/earring accents for female personas.
 */
enum class EarringStyle {
    /** No earrings. */
    NONE,

    /** Minimalist warm gold stud earrings. */
    MINIMALIST_GOLD_STUDS,

    /** Minimalist luminous pearl/silver stud earrings. */
    MINIMALIST_PEARL_STUDS,
}

/**
 * Structured visual design metadata ensuring every CoachCharacter renders unmistakably true to
 * their name, gender, and executive persona.
 *
 * @property hairStyle Bezier hair silhouette archetype.
 * @property attireStyle Tailored corporate blazer & collar archetype.
 * @property eyewearStyle Optional executive eyeglasses style.
 * @property facialHairStyle Clean-shaven or trimmed executive beard.
 * @property earringStyle Optional minimalist stud earrings.
 * @property hasBindi True when a delicate forehead bindi is rendered.
 * @property blazerHex Tailored corporate jacket ARGB hex from AppConfig.
 * @property innerGarmentHex Shirt, blouse, or tie accent ARGB hex from AppConfig.
 * @property skinHex Warm natural Indian skin tone ARGB hex.
 * @property hairHex Deep natural espresso/raven hair ARGB hex.
 * @property lipHex Natural lip tone ARGB hex (warm rose/berry for female personas, neutral dusk for male).
 */
data class CharacterVisualStyle(
    val hairStyle: CharacterHairStyle,
    val attireStyle: CorporateAttireStyle,
    val eyewearStyle: EyewearStyle,
    val facialHairStyle: FacialHairStyle,
    val earringStyle: EarringStyle,
    val hasBindi: Boolean,
    val blazerHex: Long,
    val innerGarmentHex: Long,
    val skinHex: Long,
    val hairHex: Long,
    val lipHex: Long,
)

/**
 * Expressive facial mood rendered on CharacterAvatar and InteractiveCharacterStage.
 */
enum class CharacterMood {
    /** Attentive, composed listening or ready expression. */
    NEUTRAL,

    /** Confident single-arched eyebrow executive expression for tough boss prompts or <65 clarity nudges. */
    SKEPTICAL,

    /** Warm, encouraging smile for 65-79 clarity scores and supportive coaching. */
    HAPPY,

    /** Energetic wide grin with celebratory sparkles for 80+ clarity scores and Unit Crowns. */
    CHEERING,
}

/**
 * Post-drill character reaction pairing a CharacterMood with headline and spoken coaching copy.
 *
 * @property mood Visual expression rendered on the avatar.
 * @property headline Punchy reaction badge shown above the dialogue line.
 * @property spokenLine Character-voiced Indian workplace feedback playable via en-IN TTS.
 */
data class CharacterReaction(
    val mood: CharacterMood,
    val headline: String,
    val spokenLine: String,
)

/**
 * Six gender-accurate modern Indian corporate personas powering SpeakStreak's lessons and gestures.
 *
 * @property displayName Character first name displayed on path labels and speech bubbles.
 * @property roleTitle Default executive role label.
 * @property gender Explicit CharacterGender (MALE or FEMALE) governing anatomy and styling.
 * @property visualStyle Structured corporate hair, blazer, eyewear, and palette metadata.
 * @property accentHex Readable UI badge/headline accent ARGB hex from AppConfig.
 * @property secondaryHex Supporting lapel/cuff/wave highlight ARGB hex from AppConfig.
 * @property ttsPitch Calibrated Android TextToSpeech pitch multiplier.
 * @property ttsSpeechRate Calibrated Android TextToSpeech rate multiplier for crisp en-IN playback.
 * @property pathPepTalk Encouraging one-liner spoken when tapped on HomePathScreen.
 */
enum class CoachCharacter(
    val displayName: String,
    val roleTitle: String,
    val gender: CharacterGender,
    val visualStyle: CharacterVisualStyle,
    val accentHex: Long,
    val secondaryHex: Long,
    val ttsPitch: Float,
    val ttsSpeechRate: Float,
    val pathPepTalk: String,
) {
    KABIR(
        displayName = "Kabir",
        roleTitle = "Growth Sales Lead",
        gender = CharacterGender.MALE,
        visualStyle = CharacterVisualStyle(
            hairStyle = CharacterHairStyle.MALE_TEXTURED_SIDE_PART,
            attireStyle = CorporateAttireStyle.MALE_NAVY_TIE_BLAZER,
            eyewearStyle = EyewearStyle.NONE,
            facialHairStyle = FacialHairStyle.CLEAN_SHAVEN,
            earringStyle = EarringStyle.NONE,
            hasBindi = false,
            blazerHex = AppConfig.CHAR_KABIR_BLAZER_HEX,
            innerGarmentHex = AppConfig.CHAR_KABIR_TIE_HEX,
            skinHex = 0xFFD59B6E,
            hairHex = 0xFF1A222C,
            lipHex = 0xFF8C5347,
        ),
        accentHex = AppConfig.CHAR_KABIR_PRIMARY_HEX,
        secondaryHex = AppConfig.CHAR_KABIR_SECONDARY_HEX,
        ttsPitch = AppConfig.TTS_KABIR_PITCH,
        ttsSpeechRate = AppConfig.TTS_KABIR_RATE,
        pathPepTalk = "Anchor the ROI in sentence one and own the renewal!",
    ),
    NAINA(
        displayName = "Naina",
        roleTitle = "Sharp Enterprise Buyer",
        gender = CharacterGender.FEMALE,
        visualStyle = CharacterVisualStyle(
            hairStyle = CharacterHairStyle.FEMALE_LAYERED_SHOULDER_WAVES,
            attireStyle = CorporateAttireStyle.FEMALE_BURGUNDY_VBLOUSE_BLAZER,
            eyewearStyle = EyewearStyle.MODERN_GOLD_GEOMETRIC,
            facialHairStyle = FacialHairStyle.CLEAN_SHAVEN,
            earringStyle = EarringStyle.MINIMALIST_GOLD_STUDS,
            hasBindi = false,
            blazerHex = AppConfig.CHAR_NAINA_BLAZER_HEX,
            innerGarmentHex = AppConfig.CHAR_NAINA_BLOUSE_HEX,
            skinHex = 0xFFE3AE86,
            hairHex = 0xFF26171B,
            lipHex = 0xFFB84A62,
        ),
        accentHex = AppConfig.CHAR_NAINA_PRIMARY_HEX,
        secondaryHex = AppConfig.CHAR_NAINA_SECONDARY_HEX,
        ttsPitch = AppConfig.TTS_NAINA_PITCH,
        ttsSpeechRate = AppConfig.TTS_NAINA_RATE,
        pathPepTalk = "Convince me with hard ₹ payback—zero sales fluff.",
    ),
    ANANYA(
        displayName = "Ananya",
        roleTitle = "People Partner",
        gender = CharacterGender.FEMALE,
        visualStyle = CharacterVisualStyle(
            hairStyle = CharacterHairStyle.FEMALE_SLEEK_EXECUTIVE_LOW_BUN,
            attireStyle = CorporateAttireStyle.FEMALE_SAPPHIRE_KURTI_BLAZER,
            eyewearStyle = EyewearStyle.NONE,
            facialHairStyle = FacialHairStyle.CLEAN_SHAVEN,
            earringStyle = EarringStyle.MINIMALIST_PEARL_STUDS,
            hasBindi = true,
            blazerHex = AppConfig.CHAR_ANANYA_BLAZER_HEX,
            innerGarmentHex = AppConfig.CHAR_ANANYA_BLOUSE_HEX,
            skinHex = 0xFFD99E73,
            hairHex = 0xFF1F1B24,
            lipHex = 0xFFB55265,
        ),
        accentHex = AppConfig.CHAR_ANANYA_PRIMARY_HEX,
        secondaryHex = AppConfig.CHAR_ANANYA_SECONDARY_HEX,
        ttsPitch = AppConfig.TTS_ANANYA_PITCH,
        ttsSpeechRate = AppConfig.TTS_ANANYA_RATE,
        pathPepTalk = "Warm empathy first, firm timeline second—never hedge.",
    ),
    ROHAN(
        displayName = "Rohan",
        roleTitle = "FP&A Director",
        gender = CharacterGender.MALE,
        visualStyle = CharacterVisualStyle(
            hairStyle = CharacterHairStyle.MALE_SWEPT_BACK_EXECUTIVE,
            attireStyle = CorporateAttireStyle.MALE_CHARCOAL_TIE_BLAZER,
            eyewearStyle = EyewearStyle.EXECUTIVE_TITANIUM_RECT,
            facialHairStyle = FacialHairStyle.EXECUTIVE_TRIMMED_BEARD,
            earringStyle = EarringStyle.NONE,
            hasBindi = false,
            blazerHex = AppConfig.CHAR_ROHAN_BLAZER_HEX,
            innerGarmentHex = AppConfig.CHAR_ROHAN_TIE_HEX,
            skinHex = 0xFFCF9265,
            hairHex = 0xFF212730,
            lipHex = 0xFF824B3E,
        ),
        accentHex = AppConfig.CHAR_ROHAN_PRIMARY_HEX,
        secondaryHex = AppConfig.CHAR_ROHAN_SECONDARY_HEX,
        ttsPitch = AppConfig.TTS_ROHAN_PITCH,
        ttsSpeechRate = AppConfig.TTS_ROHAN_RATE,
        pathPepTalk = "Pair every variance number with a clear recovery date.",
    ),
    ARJUN(
        displayName = "Arjun",
        roleTitle = "Operations Lead",
        gender = CharacterGender.MALE,
        visualStyle = CharacterVisualStyle(
            hairStyle = CharacterHairStyle.MALE_SHARP_SHORT_CROP,
            attireStyle = CorporateAttireStyle.MALE_TEAL_OPEN_COLLAR_BLAZER,
            eyewearStyle = EyewearStyle.NONE,
            facialHairStyle = FacialHairStyle.CLEAN_SHAVEN,
            earringStyle = EarringStyle.NONE,
            hasBindi = false,
            blazerHex = AppConfig.CHAR_ARJUN_BLAZER_HEX,
            innerGarmentHex = AppConfig.CHAR_ARJUN_SHIRT_HEX,
            skinHex = 0xFFC98A5D,
            hairHex = 0xFF191E26,
            lipHex = 0xFF7D483B,
        ),
        accentHex = AppConfig.CHAR_ARJUN_PRIMARY_HEX,
        secondaryHex = AppConfig.CHAR_ARJUN_SECONDARY_HEX,
        ttsPitch = AppConfig.TTS_ARJUN_PITCH,
        ttsSpeechRate = AppConfig.TTS_ARJUN_RATE,
        pathPepTalk = "State customer impact and recovery action in 15 seconds.",
    ),
    TARA(
        displayName = "Tara",
        roleTitle = "Staff Architect",
        gender = CharacterGender.FEMALE,
        visualStyle = CharacterVisualStyle(
            hairStyle = CharacterHairStyle.FEMALE_ANGLED_SLEEK_BOB,
            attireStyle = CorporateAttireStyle.FEMALE_PLUM_VBLOUSE_BLAZER,
            eyewearStyle = EyewearStyle.NONE,
            facialHairStyle = FacialHairStyle.CLEAN_SHAVEN,
            earringStyle = EarringStyle.MINIMALIST_PEARL_STUDS,
            hasBindi = false,
            blazerHex = AppConfig.CHAR_TARA_BLAZER_HEX,
            innerGarmentHex = AppConfig.CHAR_TARA_BLOUSE_HEX,
            skinHex = 0xFFDFAB80,
            hairHex = 0xFF23182D,
            lipHex = 0xFFA84C68,
        ),
        accentHex = AppConfig.CHAR_TARA_PRIMARY_HEX,
        secondaryHex = AppConfig.CHAR_TARA_SECONDARY_HEX,
        ttsPitch = AppConfig.TTS_TARA_PITCH,
        ttsSpeechRate = AppConfig.TTS_TARA_RATE,
        pathPepTalk = "Mitigation status first, root cause second, zero filler.",
    );

    /**
     * Resolves this character's exact domain-contextual role title for a given CareerTrack.
     *
     * @param track Active CareerTrack where the character appears.
     * @return Contextual workplace role title (e.g., Naina -> "Sharp Enterprise Buyer" in Sales, "Skeptical CFO" in Finance).
     */
    fun roleForTrack(track: CareerTrack): String {
        SpeakStreakLogger.logFunctionCall(
            fn = "CoachCharacter.roleForTrack",
            params = mapOf("character" to name, "track" to track.name),
        )
        return when (this) {
            KABIR -> if (track == CareerTrack.HR) "Hiring Manager" else "Growth Sales Lead"
            NAINA -> if (track == CareerTrack.FINANCE) "Skeptical CFO" else "Sharp Enterprise Buyer"
            ANANYA -> if (track == CareerTrack.HEALTHCARE) "Clinical Coach" else "People Partner"
            ROHAN -> if (track == CareerTrack.HEALTHCARE) "Hospital Ops Lead" else "FP&A Director"
            ARJUN -> if (track == CareerTrack.TECH) "Product Stakeholder" else "Operations Lead"
            TARA -> if (track == CareerTrack.OPS) "Incident Escalation Head" else "Staff Architect"
        }
    }

    /**
     * Computes this character's mood, headline, and spoken line based on Gemini 4's 0-100 clarity_score.
     *
     * Tiers configured in AppConfig:
     * - < 65 (CLARITY_TIER_ENCOURAGING_MIN): SKEPTICAL supportive coaching nudge
     * - 65..79: HAPPY encouraging applause & push
     * - >= 80 (CLARITY_TIER_CHEERING_MIN): CHEERING double-hand celebration praise
     *
     * @param clarityScore Clamped 0..100 clarity score returned by GeminiCoachClient.
     * @return CharacterReaction with mood, headline, and character-voiced feedback.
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
                KABIR -> CharacterReaction(
                    mood = CharacterMood.CHEERING,
                    headline = "Deal-Closing Energy!",
                    spokenLine = "Boom! You led with hard ROI, stayed right in the pocket, and owned that conversation!",
                )
                NAINA -> CharacterReaction(
                    mood = CharacterMood.CHEERING,
                    headline = "Executive Approved!",
                    spokenLine = "Color me impressed—crisp numbers, zero waffling, and a commercial trade-off I can sign today.",
                )
                ANANYA -> CharacterReaction(
                    mood = CharacterMood.CHEERING,
                    headline = "Calm & Authoritative!",
                    spokenLine = "Wonderful poise! Every stakeholder walks away reassured, aligned, and clear on next steps.",
                )
                ROHAN -> CharacterReaction(
                    mood = CharacterMood.CHEERING,
                    headline = "Boardroom Precision!",
                    spokenLine = "Sharp unit economics and a rock-solid recovery timeline—ready for the leadership deck!",
                )
                ARJUN -> CharacterReaction(
                    mood = CharacterMood.CHEERING,
                    headline = "SLA Protected!",
                    spokenLine = "Crystal clear execution brief! You framed impact and recovery without wasting a second.",
                )
                TARA -> CharacterReaction(
                    mood = CharacterMood.CHEERING,
                    headline = "10/10 Pure Signal!",
                    spokenLine = "Textbook engineering brief—mitigation upfront, root cause tight, and zero filler noise.",
                )
            }

            clarityScore >= AppConfig.CLARITY_TIER_ENCOURAGING_MIN -> when (this) {
                KABIR -> CharacterReaction(
                    mood = CharacterMood.HAPPY,
                    headline = "Strong Momentum!",
                    spokenLine = "Nice framing! Trim that opening hesitation and your pitch will land with instant authority.",
                )
                NAINA -> CharacterReaction(
                    mood = CharacterMood.HAPPY,
                    headline = "Good Case—Sharpen Sentence One",
                    spokenLine = "Your logic holds up, just give me the bottom-line number two seconds earlier.",
                )
                ANANYA -> CharacterReaction(
                    mood = CharacterMood.HAPPY,
                    headline = "Warm & Structured",
                    spokenLine = "Great empathy and structure. Dropping those small filler words will elevate your calm presence.",
                )
                ROHAN -> CharacterReaction(
                    mood = CharacterMood.HAPPY,
                    headline = "Solid Variance Story",
                    spokenLine = "Good grasp of the numbers—tighten the transition into your payback timeline.",
                )
                ARJUN -> CharacterReaction(
                    mood = CharacterMood.HAPPY,
                    headline = "Steady Recovery Plan",
                    spokenLine = "Good operational ownership. Shave off the extra qualifiers so the team moves faster.",
                )
                TARA -> CharacterReaction(
                    mood = CharacterMood.HAPPY,
                    headline = "Clean Structure, Trim Hedges",
                    spokenLine = "Solid technical summary—drop 'basically' and 'like' so your architecture callout stands tall.",
                )
            }

            else -> when (this) {
                KABIR -> CharacterReaction(
                    mood = CharacterMood.SKEPTICAL,
                    headline = "Lead With Value First!",
                    spokenLine = "Easy there—hedging early gives away leverage. Check the After rewrite and give it one more rep!",
                )
                NAINA -> CharacterReaction(
                    mood = CharacterMood.SKEPTICAL,
                    headline = "Where's the Headline?",
                    spokenLine = "Hold on—you buried the ROI under filler words. Hit me with the business impact in sentence one.",
                )
                ANANYA -> CharacterReaction(
                    mood = CharacterMood.SKEPTICAL,
                    headline = "Breathe & Anchor Your Opening",
                    spokenLine = "Take one calm breath before speaking, then open directly with reassurance and a firm ETA.",
                )
                ROHAN -> CharacterReaction(
                    mood = CharacterMood.SKEPTICAL,
                    headline = "Tighten the Numbers",
                    spokenLine = "Too much wind-up before the variance driver. State the figure, cause, and fix upfront.",
                )
                ARJUN -> CharacterReaction(
                    mood = CharacterMood.SKEPTICAL,
                    headline = "Cut Straight to Action",
                    spokenLine = "In an escalation, skip the backstory—state customer status and your recovery action first.",
                )
                TARA -> CharacterReaction(
                    mood = CharacterMood.SKEPTICAL,
                    headline = "Too Much Signal Noise",
                    spokenLine = "I lost the mitigation status mid-way. Strip out the fillers and lead with system health.",
                )
            }
        }
    }

    companion object {
        /**
         * Returns the non-repeating (Mentor, Challenger) character pair assigned to a CareerTrack.
         *
         * @param track Target CareerTrack.
         * @return Pair of (Mentor CoachCharacter, Challenger CoachCharacter), guaranteed distinct.
         */
        fun pairForTrack(track: CareerTrack): Pair<CoachCharacter, CoachCharacter> {
            SpeakStreakLogger.logFunctionCall(
                fn = "CoachCharacter.pairForTrack",
                params = mapOf("track" to track.name),
            )
            return when (track) {
                CareerTrack.SALES -> KABIR to NAINA
                CareerTrack.HR -> ANANYA to KABIR
                CareerTrack.FINANCE -> ROHAN to NAINA
                CareerTrack.HEALTHCARE -> ANANYA to ROHAN
                CareerTrack.OPS -> ARJUN to TARA
                CareerTrack.TECH -> TARA to ARJUN
            }
        }
    }
}
