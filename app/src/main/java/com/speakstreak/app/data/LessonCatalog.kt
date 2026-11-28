/*
 * Feature: 24-Lesson Indian Workplace Curriculum with Non-Repeating Character Pairs (LessonCatalog)
 *
 * Detailed Overview:
 * Supplies the complete 6-domain × 4-lesson gamified workplace curriculum across Sales, HR,
 * Finance, Healthcare, Ops, and Tech. Enforces strict non-repeating Mentor + Challenger pairs on
 * every domain path:
 * - Sales: Kabir (Growth Sales Lead) & Naina (Sharp Enterprise Buyer)
 * - HR: Ananya (People Partner) & Kabir (Hiring Manager)
 * - Finance: Rohan (FP&A Director) & Naina (Skeptical CFO)
 * - Healthcare: Ananya (Clinical Coach) & Rohan (Hospital Ops Lead)
 * - Ops: Arjun (Operations Lead) & Tara (Incident Escalation Head)
 * - Tech: Tara (Staff Architect) & Arjun (Product Stakeholder)
 *
 * Lessons 1..3 are hosted by the domain's Mentor, while Lesson 4 (Boss Roleplay +50 XP + Unit Crown)
 * pits the learner against the domain's distinct Challenger character.
 *
 * Primary Use Cases:
 * 1. HomePathScreen Winding Path: Renders Unit Header banner + 4 nodes + 2 distinct path mascots.
 * 2. Top-Bar Domain Switcher Sheet: Lists all 6 courses with unit titles, icons, and progress.
 * 3. Skill & Voice Drills: Feeds InteractiveSkillLessonScreen and DrillRecorderScreen.
 */
package com.speakstreak.app.data

import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.model.CareerTrack
import com.speakstreak.app.model.CharacterMood
import com.speakstreak.app.model.CoachCharacter
import com.speakstreak.app.model.DomainUnitMeta
import com.speakstreak.app.model.DrillPrompt
import com.speakstreak.app.model.Lesson
import com.speakstreak.app.model.LessonType
import com.speakstreak.app.model.MultipleChoiceOption
import com.speakstreak.app.model.SpeakingFramework
import com.speakstreak.app.model.WordChipItem

/**
 * In-memory curriculum catalog providing DomainUnitMeta and 4 sequential Lessons per CareerTrack.
 */
object LessonCatalog {

    private val unitMetaByTrack: Map<CareerTrack, DomainUnitMeta> = mapOf(
        CareerTrack.SALES to DomainUnitMeta(
            track = CareerTrack.SALES,
            unitNumber = 1,
            unitTitle = "Defend Renewal ROI",
            tagline = "Coach with Kabir & win over Mumbai enterprise buyer Naina using PREP.",
            bannerColorHex = AppConfig.DUO_FEATHER_GREEN_HEX,
            bannerLipHex = AppConfig.DUO_GREEN_LIP_DARK_HEX,
            flagEmoji = "💼",
            leadCharacter = CoachCharacter.KABIR,
            challengerCharacter = CoachCharacter.NAINA,
        ),
        CareerTrack.HR to DomainUnitMeta(
            track = CareerTrack.HR,
            unitNumber = 2,
            unitTitle = "De-escalate Hiring Delays",
            tagline = "Practice calm STAR updates with Ananya & align hiring manager Kabir.",
            bannerColorHex = AppConfig.DUO_SKY_BLUE_HEX,
            bannerLipHex = AppConfig.DUO_SKY_BLUE_LIP_HEX,
            flagEmoji = "🤝",
            leadCharacter = CoachCharacter.ANANYA,
            challengerCharacter = CoachCharacter.KABIR,
        ),
        CareerTrack.FINANCE to DomainUnitMeta(
            track = CareerTrack.FINANCE,
            unitNumber = 3,
            unitTitle = "Justify Budget Variance",
            tagline = "Sharpen variance defense with Rohan before facing skeptical CFO Naina.",
            bannerColorHex = AppConfig.DUO_STREAK_ORANGE_HEX,
            bannerLipHex = AppConfig.DUO_STREAK_ORANGE_LIP_HEX,
            flagEmoji = "📊",
            leadCharacter = CoachCharacter.ROHAN,
            challengerCharacter = CoachCharacter.NAINA,
        ),
        CareerTrack.HEALTHCARE to DomainUnitMeta(
            track = CareerTrack.HEALTHCARE,
            unitNumber = 4,
            unitTitle = "Empathetic Clinical Updates",
            tagline = "Deliver reassuring Chennai ward updates with Ananya & brief ops lead Rohan.",
            bannerColorHex = AppConfig.DUO_CORAL_RED_HEX,
            bannerLipHex = AppConfig.DUO_CORAL_RED_LIP_HEX,
            flagEmoji = "🩺",
            leadCharacter = CoachCharacter.ANANYA,
            challengerCharacter = CoachCharacter.ROHAN,
        ),
        CareerTrack.OPS to DomainUnitMeta(
            track = CareerTrack.OPS,
            unitNumber = 5,
            unitTitle = "Recover Missed Dispatch SLAs",
            tagline = "Build Bhiwandi recovery plans with Arjun & brief escalation head Tara.",
            bannerColorHex = AppConfig.DUO_SKY_BLUE_HEX,
            bannerLipHex = AppConfig.DUO_SKY_BLUE_LIP_HEX,
            flagEmoji = "🚚",
            leadCharacter = CoachCharacter.ARJUN,
            challengerCharacter = CoachCharacter.TARA,
        ),
        CareerTrack.TECH to DomainUnitMeta(
            track = CareerTrack.TECH,
            unitNumber = 6,
            unitTitle = "Crisp Incident Debriefs",
            tagline = "Frame UPI latency postmortems with Tara & update stakeholder Arjun.",
            bannerColorHex = AppConfig.DUO_MASTERY_PURPLE_HEX,
            bannerLipHex = AppConfig.DUO_MASTERY_PURPLE_LIP_HEX,
            flagEmoji = "⚡",
            leadCharacter = CoachCharacter.TARA,
            challengerCharacter = CoachCharacter.ARJUN,
        ),
    )

    private val bossPromptsByTrack: Map<CareerTrack, DrillPrompt> = mapOf(
        CareerTrack.SALES to DrillPrompt(
            id = "sales_boss_procurement_discount",
            track = CareerTrack.SALES,
            framework = SpeakingFramework.PREP,
            scenarioText = "Boss Roleplay: Enterprise Buyer Naina demands a flat 25% discount or threatens to pause your Mumbai annual SaaS renewal today. Hold value and propose a structured trade-off in 60s.",
            sampleTranscript = "Um, Naina, actually we cannot do a flat 25 percent cut without dropping dedicated support, you know? Basically, our GST reconciliation automation already saves your Mumbai desk ₹18 lakh a year, so if you sign a two-year term by Friday, we can lock a 10 percent multi-year rate.",
            sampleDurationSeconds = 20,
            sampleLongestPauseMs = 1_900L,
        ),
        CareerTrack.HR to DrillPrompt(
            id = "hr_boss_vp_attrition_spike",
            track = CareerTrack.HR,
            framework = SpeakingFramework.STAR,
            scenarioText = "Boss Roleplay: Hiring Manager Kabir interrupts your sync asking why two senior Pune offer approvals slipped past Friday's sprint cutoff. Present root cause and immediate closure steps.",
            sampleTranscript = "Uh, Kabir, basically two Pune offer approvals waited on Q2 band calibration, like, right after the release crunch. Actually, you know, we cleared finance sign-off at 11 AM today and scheduled closing calls with both candidates before 5 PM.",
            sampleDurationSeconds = 19,
            sampleLongestPauseMs = 2_000L,
        ),
        CareerTrack.FINANCE to DrillPrompt(
            id = "finance_boss_board_ebitda_pushback",
            track = CareerTrack.FINANCE,
            framework = SpeakingFramework.PREP,
            scenarioText = "Boss Roleplay: During Q3 pre-board review, CFO Naina challenges why marketing spend stayed flat while Bengaluru EBITDA dipped 2%. Defend the unit-economics payback.",
            sampleTranscript = "Um, Naina, actually Q3 EBITDA dipped 2 percent because we front-loaded ₹22 lakh into Bengaluru enterprise onboarding, you know? Basically, like, those cohorts already show a 4-month payback and 94 percent net retention, lifting Q4 operating margin back above target.",
            sampleDurationSeconds = 19,
            sampleLongestPauseMs = 1_750L,
        ),
        CareerTrack.HEALTHCARE to DrillPrompt(
            id = "healthcare_boss_opd_wait_escalation",
            track = CareerTrack.HEALTHCARE,
            framework = SpeakingFramework.PREP,
            scenarioText = "Boss Roleplay: Hospital Ops Lead Rohan asks why morning Chennai OPD triage wait times crossed 45 minutes today. Deliver a calm, patient-safe recovery brief.",
            sampleTranscript = "Uh, Rohan, basically morning Chennai OPD wait times crossed 45 minutes after three emergency cardiac admissions pulled our triage nurse, you know? Actually, like, we opened a second fast-track vitals desk at 10:30 AM and wait times are already down to 18 minutes.",
            sampleDurationSeconds = 19,
            sampleLongestPauseMs = 1_850L,
        ),
        CareerTrack.OPS to DrillPrompt(
            id = "ops_boss_monsoon_sla_breach",
            track = CareerTrack.OPS,
            framework = SpeakingFramework.STAR,
            scenarioText = "Boss Roleplay: Incident Escalation Head Tara asks how you will protect 99% next-day SLA after heavy rain flooded an arterial Bhiwandi feeder route.",
            sampleTranscript = "Um, Tara, heavy rain blocked our primary Bhiwandi feeder lane at 6 AM, like, putting 120 express shipments at risk. Basically, you know, we rerouted line-haul trucks through Navi Mumbai cross-dock by 7 AM and kept next-day SLA at 99.2 percent.",
            sampleDurationSeconds = 18,
            sampleLongestPauseMs = 1_650L,
        ),
        CareerTrack.TECH to DrillPrompt(
            id = "tech_boss_cto_postmortem_challenge",
            track = CareerTrack.TECH,
            framework = SpeakingFramework.STAR,
            scenarioText = "Boss Roleplay: Product Stakeholder Arjun asks why last night's UPI retry storm impacted peak checkout conversion and what hard guardrail blocks a repeat before festive sale.",
            sampleTranscript = "Uh, Arjun, actually staging missed the UPI retry storm because mock bank webhooks returned fixed 50ms latency, you know? Like, basically we shipped circuit-breaker jitter last night and added chaos timeout injection to CI so deploys block automatically if p99 crosses 500ms.",
            sampleDurationSeconds = 20,
            sampleLongestPauseMs = 1_950L,
        ),
    )

    private val lessonsByTrack: Map<CareerTrack, List<Lesson>> = CareerTrack.entries.associateWith { track ->
        buildTrackLessons(track)
    }

    /**
     * Returns the DomainUnitMeta styling and non-repeating character pair for a CareerTrack.
     *
     * @param track Target CareerTrack.
     * @return Matching DomainUnitMeta.
     */
    fun getUnitMeta(track: CareerTrack): DomainUnitMeta {
        SpeakStreakLogger.logFunctionCall(
            fn = "LessonCatalog.getUnitMeta",
            params = mapOf("track" to track.name),
        )
        return unitMetaByTrack[track]
            ?: error("Missing DomainUnitMeta for track ${track.name}")
    }

    /**
     * Returns all 6 DomainUnitMeta entries in canonical switcher display order.
     *
     * @return Ordered list of DomainUnitMeta for all 6 domains.
     */
    fun getAllUnitMetas(): List<DomainUnitMeta> {
        SpeakStreakLogger.logFunctionCall(fn = "LessonCatalog.getAllUnitMetas")
        return CareerTrack.entries.map { track ->
            unitMetaByTrack[track] ?: error("Missing DomainUnitMeta for track ${track.name}")
        }
    }

    /**
     * Returns the 4 ordered Duolingo path lessons for the requested CareerTrack.
     *
     * @param track Target CareerTrack.
     * @return Ordered list of 4 Lesson nodes.
     */
    fun getLessonsForTrack(track: CareerTrack): List<Lesson> {
        SpeakStreakLogger.logFunctionCall(
            fn = "LessonCatalog.getLessonsForTrack",
            params = mapOf("track" to track.name),
        )
        return lessonsByTrack[track]
            ?: error("Missing lessons for track ${track.name}")
    }

    /**
     * Looks up any lesson across all 6 tracks by its unique lesson ID.
     *
     * @param lessonId Unique lesson identifier.
     * @return Matching Lesson, or null if not found.
     */
    fun getLessonById(lessonId: String): Lesson? {
        SpeakStreakLogger.logFunctionCall(
            fn = "LessonCatalog.getLessonById",
            params = mapOf("lessonId" to lessonId),
        )
        return lessonsByTrack.values.flatten().firstOrNull { it.id == lessonId }
    }

    /**
     * Constructs the 4 sequential lessons (Sharp Opener, Cut the Fluff, Voice Drill with Mentor,
     * and Boss Roleplay with distinct Challenger) for a CareerTrack.
     *
     * @param track CareerTrack being configured.
     * @return List of 4 Lesson definitions.
     */
    private fun buildTrackLessons(track: CareerTrack): List<Lesson> {
        val corePrompt = PromptCatalog.getPromptForTrack(track)
        val bossPrompt = bossPromptsByTrack[track]
            ?: error("Missing boss DrillPrompt for ${track.name}")
        val (mentor, challenger) = CoachCharacter.pairForTrack(track)
        val mentorRole = mentor.roleForTrack(track)
        val challengerRole = challenger.roleForTrack(track)
        val slug = track.name.lowercase()

        return when (track) {
            CareerTrack.SALES -> listOf(
                Lesson(
                    id = "${slug}_l1_opener",
                    track = track,
                    stepNumber = 1,
                    type = LessonType.SHARP_OPENER,
                    title = "Sharp Opener",
                    subtitle = "Lead with ROI, not apologies",
                    xpReward = AppConfig.XP_LESSON_1_SHARP_OPENER,
                    character = mentor,
                    characterRoleLabel = mentorRole,
                    characterMood = CharacterMood.HAPPY,
                    characterPromptLine = "Mumbai buyer Naina says our SaaS renewal quote exceeds Q4 budget. Pick the sharpest PREP opening line!",
                    multipleChoiceOptions = listOf(
                        MultipleChoiceOption(
                            id = "A",
                            text = "Um, sorry prices went up this quarter, let me check if my manager allows a discount.",
                            isCorrect = false,
                            feedback = "Apologizing first surrenders value before anchoring ROI.",
                        ),
                        MultipleChoiceOption(
                            id = "B",
                            text = "Locking the annual tier protects 14 hours of weekly GST reconciliation savings for your Mumbai team.",
                            isCorrect = true,
                            feedback = "Crisp PREP Point! You anchored concrete time savings in sentence one.",
                        ),
                        MultipleChoiceOption(
                            id = "C",
                            text = "Basically, you know, software costs rose across Bengaluru and Mumbai for everyone this year.",
                            isCorrect = false,
                            feedback = "Filler words + generic excuses weaken executive trust.",
                        ),
                    ),
                ),
                Lesson(
                    id = "${slug}_l2_fluff",
                    track = track,
                    stepNumber = 2,
                    type = LessonType.CUT_THE_FLUFF,
                    title = "Cut the Fluff",
                    subtitle = "Strike out 4 weak filler chips",
                    xpReward = AppConfig.XP_LESSON_2_CUT_THE_FLUFF,
                    character = mentor,
                    characterRoleLabel = mentorRole,
                    characterMood = CharacterMood.NEUTRAL,
                    characterPromptLine = "Tap every filler phrase so your pitch to Naina lands like a crisp executive one-liner!",
                    wordChips = chipsOf(
                        "Um," to true,
                        "basically" to true,
                        "our platform saves" to false,
                        "like" to true,
                        "14 hours weekly" to false,
                        "you know," to true,
                        "on GST reconciliation." to false,
                    ),
                    cleanTargetSentence = "Our platform saves 14 hours weekly on GST reconciliation.",
                ),
                Lesson(
                    id = "${slug}_l3_voice",
                    track = track,
                    stepNumber = 3,
                    type = LessonType.VOICE_DRILL,
                    title = "Character Voice Drill",
                    subtitle = "60s live pitch with Kabir",
                    xpReward = AppConfig.XP_LESSON_3_VOICE_DRILL,
                    character = mentor,
                    characterRoleLabel = mentorRole,
                    characterMood = CharacterMood.HAPPY,
                    characterPromptLine = corePrompt.scenarioText,
                    drillPrompt = corePrompt,
                ),
                Lesson(
                    id = "${slug}_l4_boss",
                    track = track,
                    stepNumber = 4,
                    type = LessonType.BOSS_ROLEPLAY,
                    title = "Boss Roleplay",
                    subtitle = "Hold margin vs. Buyer Naina",
                    xpReward = AppConfig.XP_LESSON_4_BOSS_ROLEPLAY,
                    character = challenger,
                    characterRoleLabel = challengerRole,
                    characterMood = CharacterMood.SKEPTICAL,
                    characterPromptLine = bossPrompt.scenarioText,
                    drillPrompt = bossPrompt,
                    awardsCrown = true,
                ),
            )

            CareerTrack.HR -> listOf(
                Lesson(
                    id = "${slug}_l1_opener",
                    track = track,
                    stepNumber = 1,
                    type = LessonType.SHARP_OPENER,
                    title = "Sharp Opener",
                    subtitle = "Own the timeline calmly",
                    xpReward = AppConfig.XP_LESSON_1_SHARP_OPENER,
                    character = mentor,
                    characterRoleLabel = mentorRole,
                    characterMood = CharacterMood.HAPPY,
                    characterPromptLine = "Hiring Manager Kabir escalated a delayed Pune offer letter. Which opening builds instant calm trust?",
                    multipleChoiceOptions = listOf(
                        MultipleChoiceOption(
                            id = "A",
                            text = "Compensation sign-off cleared at 10 AM, and the signed Pune backend offer goes out by 4 PM today.",
                            isCorrect = true,
                            feedback = "Exact resolution + firm 4 PM ETA—zero defensiveness!",
                        ),
                        MultipleChoiceOption(
                            id = "B",
                            text = "Uh, actually finance was super slow this week, like, it wasn't really HR's fault.",
                            isCorrect = false,
                            feedback = "Blaming another team erodes executive credibility.",
                        ),
                        MultipleChoiceOption(
                            id = "C",
                            text = "Um, you know, quarter close is always chaotic so offers basically take extra days.",
                            isCorrect = false,
                            feedback = "Vague excuses leave the hiring manager anxious.",
                        ),
                    ),
                ),
                Lesson(
                    id = "${slug}_l2_fluff",
                    track = track,
                    stepNumber = 2,
                    type = LessonType.CUT_THE_FLUFF,
                    title = "Cut the Fluff",
                    subtitle = "Clean up the escalation note",
                    xpReward = AppConfig.XP_LESSON_2_CUT_THE_FLUFF,
                    character = mentor,
                    characterRoleLabel = mentorRole,
                    characterMood = CharacterMood.NEUTRAL,
                    characterPromptLine = "Tap all filler words hiding your 4 PM commitment to Kabir!",
                    wordChips = chipsOf(
                        "Uh," to true,
                        "actually" to true,
                        "we aligned compensation parity" to false,
                        "like" to true,
                        "and release the signed offer" to false,
                        "basically" to true,
                        "by 4 PM today." to false,
                    ),
                    cleanTargetSentence = "We aligned compensation parity and release the signed offer by 4 PM today.",
                ),
                Lesson(
                    id = "${slug}_l3_voice",
                    track = track,
                    stepNumber = 3,
                    type = LessonType.VOICE_DRILL,
                    title = "Character Voice Drill",
                    subtitle = "60s STAR update with Ananya",
                    xpReward = AppConfig.XP_LESSON_3_VOICE_DRILL,
                    character = mentor,
                    characterRoleLabel = mentorRole,
                    characterMood = CharacterMood.HAPPY,
                    characterPromptLine = corePrompt.scenarioText,
                    drillPrompt = corePrompt,
                ),
                Lesson(
                    id = "${slug}_l4_boss",
                    track = track,
                    stepNumber = 4,
                    type = LessonType.BOSS_ROLEPLAY,
                    title = "Boss Roleplay",
                    subtitle = "Sprint hiring sync vs. Kabir",
                    xpReward = AppConfig.XP_LESSON_4_BOSS_ROLEPLAY,
                    character = challenger,
                    characterRoleLabel = challengerRole,
                    characterMood = CharacterMood.SKEPTICAL,
                    characterPromptLine = bossPrompt.scenarioText,
                    drillPrompt = bossPrompt,
                    awardsCrown = true,
                ),
            )

            CareerTrack.FINANCE -> listOf(
                Lesson(
                    id = "${slug}_l1_opener",
                    track = track,
                    stepNumber = 1,
                    type = LessonType.SHARP_OPENER,
                    title = "Sharp Opener",
                    subtitle = "Lead with variance + payback",
                    xpReward = AppConfig.XP_LESSON_1_SHARP_OPENER,
                    character = mentor,
                    characterRoleLabel = mentorRole,
                    characterMood = CharacterMood.HAPPY,
                    characterPromptLine = "CFO Naina spotted an 18% cloud spend jump before Bengaluru launch. Pick the sharpest first line!",
                    multipleChoiceOptions = listOf(
                        MultipleChoiceOption(
                            id = "A",
                            text = "Uh, engineering ran a bunch of big servers last week, you know how launches go.",
                            isCorrect = false,
                            feedback = "Too casual—CFOs need exact variance drivers and return.",
                        ),
                        MultipleChoiceOption(
                            id = "B",
                            text = "Our ₹14 lakh variance funded pre-launch load tests that prevented peak UPI timeouts, normalizing Monday.",
                            isCorrect = true,
                            feedback = "Spot on! Quantified variance + business protection + Monday normalization.",
                        ),
                        MultipleChoiceOption(
                            id = "C",
                            text = "Basically, actually I will pull the AWS billing CSV and get back to you next week.",
                            isCorrect = false,
                            feedback = "Punting without headline context stalls decision-making.",
                        ),
                    ),
                ),
                Lesson(
                    id = "${slug}_l2_fluff",
                    track = track,
                    stepNumber = 2,
                    type = LessonType.CUT_THE_FLUFF,
                    title = "Cut the Fluff",
                    subtitle = "Make it CFO-ready",
                    xpReward = AppConfig.XP_LESSON_2_CUT_THE_FLUFF,
                    character = mentor,
                    characterRoleLabel = mentorRole,
                    characterMood = CharacterMood.NEUTRAL,
                    characterPromptLine = "Strike out every filler chip before walking into Naina's Q3 review.",
                    wordChips = chipsOf(
                        "Um," to true,
                        "basically" to true,
                        "pre-launch load tests" to false,
                        "you know," to true,
                        "prevented UPI checkout timeouts" to false,
                        "actually" to true,
                        "and normalize Monday." to false,
                    ),
                    cleanTargetSentence = "Pre-launch load tests prevented UPI checkout timeouts and normalize Monday.",
                ),
                Lesson(
                    id = "${slug}_l3_voice",
                    track = track,
                    stepNumber = 3,
                    type = LessonType.VOICE_DRILL,
                    title = "Character Voice Drill",
                    subtitle = "60s variance prep with Rohan",
                    xpReward = AppConfig.XP_LESSON_3_VOICE_DRILL,
                    character = mentor,
                    characterRoleLabel = mentorRole,
                    characterMood = CharacterMood.HAPPY,
                    characterPromptLine = corePrompt.scenarioText,
                    drillPrompt = corePrompt,
                ),
                Lesson(
                    id = "${slug}_l4_boss",
                    track = track,
                    stepNumber = 4,
                    type = LessonType.BOSS_ROLEPLAY,
                    title = "Boss Roleplay",
                    subtitle = "EBITDA review vs. CFO Naina",
                    xpReward = AppConfig.XP_LESSON_4_BOSS_ROLEPLAY,
                    character = challenger,
                    characterRoleLabel = challengerRole,
                    characterMood = CharacterMood.SKEPTICAL,
                    characterPromptLine = bossPrompt.scenarioText,
                    drillPrompt = bossPrompt,
                    awardsCrown = true,
                ),
            )

            CareerTrack.HEALTHCARE -> listOf(
                Lesson(
                    id = "${slug}_l1_opener",
                    track = track,
                    stepNumber = 1,
                    type = LessonType.SHARP_OPENER,
                    title = "Sharp Opener",
                    subtitle = "Empathy + safety + clear ETA",
                    xpReward = AppConfig.XP_LESSON_1_SHARP_OPENER,
                    character = mentor,
                    characterRoleLabel = mentorRole,
                    characterMood = CharacterMood.HAPPY,
                    characterPromptLine = "A worried family in Chennai has waited since morning for discharge papers. Choose the best opener:",
                    multipleChoiceOptions = listOf(
                        MultipleChoiceOption(
                            id = "A",
                            text = "Um, pharmacy is super backed up today, like, you just have to wait outside.",
                            isCorrect = false,
                            feedback = "Dismissive phrasing heightens family anxiety.",
                        ),
                        MultipleChoiceOption(
                            id = "B",
                            text = "I know waiting is stressful; cardiology is completing one final dosage safety check and I'll return in 30 minutes.",
                            isCorrect = true,
                            feedback = "Warm empathy + patient safety reason + concrete 30-minute timeline!",
                        ),
                        MultipleChoiceOption(
                            id = "C",
                            text = "Basically, uh, post-op charts actually pass through three desks, you know.",
                            isCorrect = false,
                            feedback = "Internal bureaucracy jargon doesn't reassure families.",
                        ),
                    ),
                ),
                Lesson(
                    id = "${slug}_l2_fluff",
                    track = track,
                    stepNumber = 2,
                    type = LessonType.CUT_THE_FLUFF,
                    title = "Cut the Fluff",
                    subtitle = "Deliver calm bedside clarity",
                    xpReward = AppConfig.XP_LESSON_2_CUT_THE_FLUFF,
                    character = mentor,
                    characterRoleLabel = mentorRole,
                    characterMood = CharacterMood.NEUTRAL,
                    characterPromptLine = "Remove the nervous fillers so the family hears calm clinical confidence.",
                    wordChips = chipsOf(
                        "Um," to true,
                        "cardiology is completing" to false,
                        "like" to true,
                        "a final dosage safety check," to false,
                        "you know," to true,
                        "so summary arrives" to false,
                        "basically" to true,
                        "in 30 minutes." to false,
                    ),
                    cleanTargetSentence = "Cardiology is completing a final dosage safety check, so summary arrives in 30 minutes.",
                ),
                Lesson(
                    id = "${slug}_l3_voice",
                    track = track,
                    stepNumber = 3,
                    type = LessonType.VOICE_DRILL,
                    title = "Character Voice Drill",
                    subtitle = "60s ward update with Ananya",
                    xpReward = AppConfig.XP_LESSON_3_VOICE_DRILL,
                    character = mentor,
                    characterRoleLabel = mentorRole,
                    characterMood = CharacterMood.HAPPY,
                    characterPromptLine = corePrompt.scenarioText,
                    drillPrompt = corePrompt,
                ),
                Lesson(
                    id = "${slug}_l4_boss",
                    track = track,
                    stepNumber = 4,
                    type = LessonType.BOSS_ROLEPLAY,
                    title = "Boss Roleplay",
                    subtitle = "OPD triage brief vs. Rohan",
                    xpReward = AppConfig.XP_LESSON_4_BOSS_ROLEPLAY,
                    character = challenger,
                    characterRoleLabel = challengerRole,
                    characterMood = CharacterMood.SKEPTICAL,
                    characterPromptLine = bossPrompt.scenarioText,
                    drillPrompt = bossPrompt,
                    awardsCrown = true,
                ),
            )

            CareerTrack.OPS -> listOf(
                Lesson(
                    id = "${slug}_l1_opener",
                    track = track,
                    stepNumber = 1,
                    type = LessonType.SHARP_OPENER,
                    title = "Sharp Opener",
                    subtitle = "Impact + recovery action first",
                    xpReward = AppConfig.XP_LESSON_1_SHARP_OPENER,
                    character = mentor,
                    characterRoleLabel = mentorRole,
                    characterMood = CharacterMood.HAPPY,
                    characterPromptLine = "Bhiwandi line-haul missed the 7 AM dock cutoff. Give me the crispest Ops briefing opener.",
                    multipleChoiceOptions = listOf(
                        MultipleChoiceOption(
                            id = "A",
                            text = "Thane highway traffic delayed primary line-haul, so we shifted all 40 urgent pallets to backup fleet at 8:15 AM.",
                            isCorrect = true,
                            feedback = "Clean STAR Situation + Action! Store replenishment risk is answered immediately.",
                        ),
                        MultipleChoiceOption(
                            id = "B",
                            text = "Uh, basically Thane traffic was terrible again today, like, trucks are still stuck somewhere.",
                            isCorrect = false,
                            feedback = "Reporting the problem without a recovery plan triggers panic.",
                        ),
                        MultipleChoiceOption(
                            id = "C",
                            text = "Um, you know our primary carrier actually missed dock window so I'm thinking about options.",
                            isCorrect = false,
                            feedback = "Indecisive hedging wastes dispatch recovery time.",
                        ),
                    ),
                ),
                Lesson(
                    id = "${slug}_l2_fluff",
                    track = track,
                    stepNumber = 2,
                    type = LessonType.CUT_THE_FLUFF,
                    title = "Cut the Fluff",
                    subtitle = "Sharpen the dispatch recovery line",
                    xpReward = AppConfig.XP_LESSON_2_CUT_THE_FLUFF,
                    character = mentor,
                    characterRoleLabel = mentorRole,
                    characterMood = CharacterMood.NEUTRAL,
                    characterPromptLine = "Tap every filler word—warehouse standups run on pure signal.",
                    wordChips = chipsOf(
                        "Uh," to true,
                        "actually" to true,
                        "we reassigned 40 urgent pallets" to false,
                        "like" to true,
                        "at 8:15 AM" to false,
                        "you know," to true,
                        "protecting evening Mumbai replenishment." to false,
                    ),
                    cleanTargetSentence = "We reassigned 40 urgent pallets at 8:15 AM protecting evening Mumbai replenishment.",
                ),
                Lesson(
                    id = "${slug}_l3_voice",
                    track = track,
                    stepNumber = 3,
                    type = LessonType.VOICE_DRILL,
                    title = "Character Voice Drill",
                    subtitle = "60s Bhiwandi brief with Arjun",
                    xpReward = AppConfig.XP_LESSON_3_VOICE_DRILL,
                    character = mentor,
                    characterRoleLabel = mentorRole,
                    characterMood = CharacterMood.HAPPY,
                    characterPromptLine = corePrompt.scenarioText,
                    drillPrompt = corePrompt,
                ),
                Lesson(
                    id = "${slug}_l4_boss",
                    track = track,
                    stepNumber = 4,
                    type = LessonType.BOSS_ROLEPLAY,
                    title = "Boss Roleplay",
                    subtitle = "Monsoon SLA brief vs. Tara",
                    xpReward = AppConfig.XP_LESSON_4_BOSS_ROLEPLAY,
                    character = challenger,
                    characterRoleLabel = challengerRole,
                    characterMood = CharacterMood.SKEPTICAL,
                    characterPromptLine = bossPrompt.scenarioText,
                    drillPrompt = bossPrompt,
                    awardsCrown = true,
                ),
            )

            CareerTrack.TECH -> listOf(
                Lesson(
                    id = "${slug}_l1_opener",
                    track = track,
                    stepNumber = 1,
                    type = LessonType.SHARP_OPENER,
                    title = "Sharp Opener",
                    subtitle = "Mitigation status before deep dive",
                    xpReward = AppConfig.XP_LESSON_1_SHARP_OPENER,
                    character = mentor,
                    characterRoleLabel = mentorRole,
                    characterMood = CharacterMood.HAPPY,
                    characterPromptLine = "Peak evening UPI checkout latency spiked to 4.2s. How do you open the stakeholder debrief?",
                    multipleChoiceOptions = listOf(
                        MultipleChoiceOption(
                            id = "A",
                            text = "Um, Redis eviction keys were basically looping in Hyderabad pods at 8 PM, like, super weird.",
                            isCorrect = false,
                            feedback = "Stakeholders first need to know whether checkout is healthy right now.",
                        ),
                        MultipleChoiceOption(
                            id = "B",
                            text = "Checkout is restored to 220ms after a 9-minute flag rollback isolating a Redis eviction loop on UPI callbacks.",
                            isCorrect = true,
                            feedback = "Textbook SRE opening! Mitigation confirmed first, root cause second.",
                        ),
                        MultipleChoiceOption(
                            id = "C",
                            text = "Uh, actually someone merged a caching flag without testing, you know.",
                            isCorrect = false,
                            feedback = "Blame-first language violates blameless postmortem culture.",
                        ),
                    ),
                ),
                Lesson(
                    id = "${slug}_l2_fluff",
                    track = track,
                    stepNumber = 2,
                    type = LessonType.CUT_THE_FLUFF,
                    title = "Cut the Fluff",
                    subtitle = "Strip hedges from incident summary",
                    xpReward = AppConfig.XP_LESSON_2_CUT_THE_FLUFF,
                    character = mentor,
                    characterRoleLabel = mentorRole,
                    characterMood = CharacterMood.NEUTRAL,
                    characterPromptLine = "Cut all 4 filler chips before briefing Product Stakeholder Arjun.",
                    wordChips = chipsOf(
                        "Um," to true,
                        "basically" to true,
                        "we rolled back in 9 minutes," to false,
                        "you know," to true,
                        "restored 220ms UPI speed," to false,
                        "actually" to true,
                        "and added canary gates." to false,
                    ),
                    cleanTargetSentence = "We rolled back in 9 minutes, restored 220ms UPI speed, and added canary gates.",
                ),
                Lesson(
                    id = "${slug}_l3_voice",
                    track = track,
                    stepNumber = 3,
                    type = LessonType.VOICE_DRILL,
                    title = "Character Voice Drill",
                    subtitle = "60s incident debrief with Tara",
                    xpReward = AppConfig.XP_LESSON_3_VOICE_DRILL,
                    character = mentor,
                    characterRoleLabel = mentorRole,
                    characterMood = CharacterMood.HAPPY,
                    characterPromptLine = corePrompt.scenarioText,
                    drillPrompt = corePrompt,
                ),
                Lesson(
                    id = "${slug}_l4_boss",
                    track = track,
                    stepNumber = 4,
                    type = LessonType.BOSS_ROLEPLAY,
                    title = "Boss Roleplay",
                    subtitle = "Checkout guardrails vs. Arjun",
                    xpReward = AppConfig.XP_LESSON_4_BOSS_ROLEPLAY,
                    character = challenger,
                    characterRoleLabel = challengerRole,
                    characterMood = CharacterMood.SKEPTICAL,
                    characterPromptLine = bossPrompt.scenarioText,
                    drillPrompt = bossPrompt,
                    awardsCrown = true,
                ),
            )
        }
    }

    /**
     * Converts ordered pairs of (chipText, isFluff) into indexed WordChipItem models.
     *
     * @param pairs Vararg pairs of token text and filler flag.
     * @return Indexed list of WordChipItem instances.
     */
    private fun chipsOf(vararg pairs: Pair<String, Boolean>): List<WordChipItem> {
        return pairs.mapIndexed { index, (text, isFluff) ->
            WordChipItem(index = index, text = text, isFluff = isFluff)
        }
    }
}
