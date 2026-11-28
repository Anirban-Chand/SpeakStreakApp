/*
 * Feature: Duolingo 4-Lesson Winding Path Domain Models (Lesson)
 *
 * Detailed Overview:
 * Models SpeakStreak's gamified 4-node progression path inside each of the 6 workplace domains:
 * 1. Lesson 1 — SHARP_OPENER (+15 XP): Bite-sized 3-option multiple choice teaching how to lead
 *    with an executive PREP/STAR headline instead of rambling or apologizing.
 * 2. Lesson 2 — CUT_THE_FLUFF (+20 XP): Interactive word-chip strikeout exercise where users tap
 *    every weak filler/hedge chip ("um", "basically", "actually", "like", "you know") to leave a
 *    razor-sharp executive sentence.
 * 3. Lesson 3 — VOICE_DRILL (+35 XP): 60-second On-Device STT + Gemini 4 speaking rep guided by
 *    the domain's Mentor character, preserving the "Try Sample Speech" fallback.
 * 4. Lesson 4 — BOSS_ROLEPLAY (+50 XP + Unit Crown): High-stakes stakeholder escalation using the
 *    live 60s STT + Gemini 4 pipeline against the domain's distinct Challenger character.
 *
 * Primary Use Cases:
 * 1. Winding S-Curve Path Rendering: Supplies node metadata, Mentor + Challenger pair, XP reward,
 *    and boss crown status to HomePathScreen.
 * 2. Interactive Skill Lessons: Supplies multiple-choice options and word-chip tokens to
 *    InteractiveSkillLessonScreen.
 * 3. Live Voice & Boss Drills: Links Lesson 3 and Lesson 4 directly to grounded DrillPrompts.
 */
package com.speakstreak.app.model

/**
 * Four sequential lesson archetypes in each CareerTrack unit path.
 */
enum class LessonType {
    /** Lesson 1 (+15 XP): Pick the strongest PREP/STAR opening line from 3 realistic choices. */
    SHARP_OPENER,

    /** Lesson 2 (+20 XP): Tap filler/hedge word chips to strike out fluff from an executive sentence. */
    CUT_THE_FLUFF,

    /** Lesson 3 (+35 XP): 60s On-Device Indian English STT + Gemini 4 coaching rep with Mentor. */
    VOICE_DRILL,

    /** Lesson 4 (+50 XP + Crown): High-pressure stakeholder escalation 60s STT + Gemini 4 rep with Challenger. */
    BOSS_ROLEPLAY,
}

/**
 * Single selectable answer card inside a Lesson 1 (SHARP_OPENER) multiple-choice challenge.
 *
 * @property id Stable option key ("A", "B", or "C").
 * @property text Candidate spoken opening sentence.
 * @property isCorrect True when this option demonstrates crisp PREP/STAR executive framing.
 * @property feedback Short explanation surfaced in Duolingo's slide-up bottom check banner.
 */
data class MultipleChoiceOption(
    val id: String,
    val text: String,
    val isCorrect: Boolean,
    val feedback: String,
)

/**
 * Single tappable word or multi-word phrase chip inside Lesson 2 (CUT_THE_FLUFF).
 *
 * @property index Zero-based position in the sentence chip list.
 * @property text Display token text (e.g., "Basically," or "saves 14 hours").
 * @property isFluff True if the user must tap/strike out this filler or hedge chip to pass.
 */
data class WordChipItem(
    val index: Int,
    val text: String,
    val isFluff: Boolean,
)

/**
 * Colored Unit Header & Mentor/Challenger pairing metadata displayed on HomePathScreen.
 * Guarantees leadCharacter != challengerCharacter on every domain.
 *
 * @property track Associated workplace CareerTrack.
 * @property unitNumber 1-based unit number shown in the unit pill (e.g., "UNIT 1").
 * @property unitTitle Bold Duolingo-style unit headline.
 * @property tagline Action-oriented workplace skill summary.
 * @property bannerColorHex Dominant ARGB hex for the Unit Header card.
 * @property bannerLipHex Darker 3D bottom lip ARGB hex for the Unit Header card.
 * @property flagEmoji Compact domain icon symbol rendered inside the top-bar Domain Switcher pill.
 * @property leadCharacter Domain Mentor CoachCharacter guiding Lessons 1..3.
 * @property challengerCharacter Distinct Domain Challenger CoachCharacter leading Lesson 4 Boss Roleplay.
 */
data class DomainUnitMeta(
    val track: CareerTrack,
    val unitNumber: Int,
    val unitTitle: String,
    val tagline: String,
    val bannerColorHex: Long,
    val bannerLipHex: Long,
    val flagEmoji: String,
    val leadCharacter: CoachCharacter,
    val challengerCharacter: CoachCharacter,
)

/**
 * Immutable definition of a single gamified lesson node on a CareerTrack's 4-lesson path.
 *
 * @property id Unique lesson identifier (e.g., "sales_l1_opener", "sales_l4_boss").
 * @property track Parent CareerTrack domain.
 * @property stepNumber 1-based position in the domain path (1..4).
 * @property type Archetype governing which screen and interaction mechanic opens.
 * @property title Short punchy node title shown below the circular 3D node.
 * @property subtitle Brief description of the exercise goal.
 * @property xpReward XP awarded upon completing this lesson (+15, +20, +35, or +50).
 * @property character CoachCharacter hosting or challenging the learner in this lesson.
 * @property characterRoleLabel Domain-contextual role label for character (e.g., "Sharp Enterprise Buyer").
 * @property characterMood Initial facial mood shown when entering the lesson.
 * @property characterPromptLine Spoken/written character bubble prompt introducing the challenge.
 * @property multipleChoiceOptions 3 options when type == SHARP_OPENER; empty otherwise.
 * @property wordChips Ordered tappable sentence chips when type == CUT_THE_FLUFF; empty otherwise.
 * @property cleanTargetSentence Crisp target sentence revealed on Lesson 2 completion.
 * @property drillPrompt Linked 60s DrillPrompt (with messy sample speech) for VOICE_DRILL and BOSS_ROLEPLAY.
 * @property awardsCrown True on Lesson 4 (BOSS_ROLEPLAY), awarding the domain's Unit Crown.
 */
data class Lesson(
    val id: String,
    val track: CareerTrack,
    val stepNumber: Int,
    val type: LessonType,
    val title: String,
    val subtitle: String,
    val xpReward: Int,
    val character: CoachCharacter,
    val characterRoleLabel: String,
    val characterMood: CharacterMood,
    val characterPromptLine: String,
    val multipleChoiceOptions: List<MultipleChoiceOption> = emptyList(),
    val wordChips: List<WordChipItem> = emptyList(),
    val cleanTargetSentence: String = "",
    val drillPrompt: DrillPrompt? = null,
    val awardsCrown: Boolean = false,
)
