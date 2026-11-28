/*
 * Feature: Pure JVM Unit Tests for Telemetry, 6-Character Cast, Curriculum, ProgressStore, StreakStore, API 33+ STT & Gemini 4 (SpeechTelemetryAnalyzerTest)
 *
 * Detailed Overview:
 * Comprehensive pure-JVM unit test suite verifying SpeakStreak's deterministic on-device layers
 * without requiring an emulator or network access:
 * 1. LessonCatalog & Non-Repeating 6-Character Pair Verification: Confirms all 6 workplace domains
 *    pair two DISTINCT characters (Kabir/Naina, Ananya/Kabir, Rohan/Naina, Ananya/Rohan, Arjun/Tara,
 *    Tara/Arjun), expose 24 lessons (+15/+20/+35/+50 XP), and bundle realistic sample speech.
 * 2. CoachCharacter & Interactive Stage Verification: Validates Clarity Score reaction tiers (<65
 *    SKEPTICAL / RESULT_NUDGE, 65-79 HAPPY / RESULT_ENCOURAGE, >=80 CHEERING / RESULT_CELEBRATE).
 * 3. TelemetryEngine, RmsPauseTracker & SpeechCaptureManager Verification: Validates WPM cadence,
 *    whole-word filler breakdown, millisecond pause tracking, and API 33+ STT confidence selection.
 * 4. StreakStore, Gemini 4 Schema & Logger Verification: Validates calendar-day streak rules,
 *    ThinkingLevel.LOW, omitted temperature/topP/topK, and SpeakStreakLogger sanitization.
 *
 * Primary Use Cases:
 * 1. Fast Automated Regression Testing: Runs deterministically in ~3s via Gradle JVM unit tests.
 * 2. Architecture Contract Auditing: Guards non-repeating character pairs, XP/Streak math, and Gemini 4 rules.
 */
package com.example

import com.google.firebase.ai.type.ThinkingLevel
import com.speakstreak.app.ai.CoachingSchemaFactory
import com.speakstreak.app.ai.GeminiCoachClient
import com.speakstreak.app.audio.PcmSoundSynthesizer
import com.speakstreak.app.audio.SoundEffect
import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.data.LessonCatalog
import com.speakstreak.app.data.ProgressStore
import com.speakstreak.app.data.PromptCatalog
import com.speakstreak.app.data.StreakStore
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.model.CareerTrack
import com.speakstreak.app.model.CharacterGender
import com.speakstreak.app.model.CharacterMood
import com.speakstreak.app.model.CoachCharacter
import com.speakstreak.app.model.LessonType
import com.speakstreak.app.model.PaceStatus
import com.speakstreak.app.speech.CharacterVoicePlayer
import com.speakstreak.app.speech.RmsPauseTracker
import com.speakstreak.app.speech.SegmentDisfluencyTracker
import com.speakstreak.app.speech.SpeechCaptureManager
import com.speakstreak.app.speech.SpeechModelHelper
import com.speakstreak.app.speech.VoiceCandidateDescriptor
import com.speakstreak.app.telemetry.TelemetryEngine
import com.speakstreak.app.ui.components.CharacterStageMode
import com.speakstreak.app.ui.components.stageModeForClarityScore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files
import java.time.LocalDate
import kotlin.math.abs

/**
 * Pure JVM unit tests validating LessonCatalog, 6-character pairings, CoachCharacter, ProgressStore,
 * PromptCatalog, TelemetryEngine, RmsPauseTracker, StreakStore, API 33+ STT helpers, and Gemini 4.
 */
class SpeechTelemetryAnalyzerTest {

    /**
     * Verifies all 6 workplace domains enforce distinct Mentor + Challenger pairs, explicit
     * CharacterGender + corporate visual styles, 1.3x avatar sizes, and 24 total lessons.
     */
    @Test
    fun `lesson catalog enforces distinct 6-character mentor challenger pairs across 24 lessons`() {
        assertEquals(6, CoachCharacter.entries.size)
        assertEquals(CharacterGender.MALE, CoachCharacter.KABIR.gender)
        assertEquals(CharacterGender.FEMALE, CoachCharacter.NAINA.gender)
        assertEquals(CharacterGender.FEMALE, CoachCharacter.ANANYA.gender)
        assertEquals(CharacterGender.MALE, CoachCharacter.ROHAN.gender)
        assertEquals(CharacterGender.MALE, CoachCharacter.ARJUN.gender)
        assertEquals(CharacterGender.FEMALE, CoachCharacter.TARA.gender)
        assertEquals(6, CoachCharacter.entries.map { it.visualStyle.hairStyle }.toSet().size)
        assertEquals(6, CoachCharacter.entries.map { it.visualStyle.attireStyle }.toSet().size)
        assertTrue(AppConfig.AVATAR_PATH_SIZE_DP in 96..102)
        assertTrue(AppConfig.AVATAR_BUBBLE_SIZE_DP >= 108)
        assertTrue(AppConfig.AVATAR_STAGE_SIZE_DP >= 132)

        assertEquals(CoachCharacter.KABIR to CoachCharacter.NAINA, CoachCharacter.pairForTrack(CareerTrack.SALES))
        assertEquals(CoachCharacter.ANANYA to CoachCharacter.KABIR, CoachCharacter.pairForTrack(CareerTrack.HR))
        assertEquals(CoachCharacter.ROHAN to CoachCharacter.NAINA, CoachCharacter.pairForTrack(CareerTrack.FINANCE))
        assertEquals(CoachCharacter.ANANYA to CoachCharacter.ROHAN, CoachCharacter.pairForTrack(CareerTrack.HEALTHCARE))
        assertEquals(CoachCharacter.ARJUN to CoachCharacter.TARA, CoachCharacter.pairForTrack(CareerTrack.OPS))
        assertEquals(CoachCharacter.TARA to CoachCharacter.ARJUN, CoachCharacter.pairForTrack(CareerTrack.TECH))

        for (track in CareerTrack.entries) {
            val meta = LessonCatalog.getUnitMeta(track)
            assertNotEquals(
                "Mentor and Challenger must never be identical on $track",
                meta.leadCharacter,
                meta.challengerCharacter,
            )

            val lessons = LessonCatalog.getLessonsForTrack(track)
            assertEquals("Expected 4 lessons for $track", AppConfig.LESSONS_PER_DOMAIN, lessons.size)

            val l1 = lessons[0]
            assertEquals(LessonType.SHARP_OPENER, l1.type)
            assertEquals(meta.leadCharacter, l1.character)
            assertEquals(AppConfig.XP_LESSON_1_SHARP_OPENER, l1.xpReward)
            assertEquals(1, l1.multipleChoiceOptions.count { it.isCorrect })

            val l2 = lessons[1]
            assertEquals(LessonType.CUT_THE_FLUFF, l2.type)
            assertEquals(meta.leadCharacter, l2.character)
            assertEquals(AppConfig.XP_LESSON_2_CUT_THE_FLUFF, l2.xpReward)
            assertTrue(l2.wordChips.count { it.isFluff } >= 3)

            val l3 = lessons[2]
            assertEquals(LessonType.VOICE_DRILL, l3.type)
            assertEquals(meta.leadCharacter, l3.character)
            assertEquals(AppConfig.XP_LESSON_3_VOICE_DRILL, l3.xpReward)
            assertNotNull(l3.drillPrompt)
            assertFalse(l3.awardsCrown)

            val l4 = lessons[3]
            assertEquals(LessonType.BOSS_ROLEPLAY, l4.type)
            assertEquals(meta.challengerCharacter, l4.character)
            assertNotEquals(l3.character, l4.character)
            assertEquals(AppConfig.XP_LESSON_4_BOSS_ROLEPLAY, l4.xpReward)
            assertTrue(l4.awardsCrown)

            val bossPrompt = requireNotNull(l4.drillPrompt)
            val bossTelemetry = TelemetryEngine.analyze(
                transcript = bossPrompt.sampleTranscript,
                elapsedSeconds = 0,
                measuredLongestPauseMs = null,
                isSampleSpeech = true,
                sampleDurationSeconds = bossPrompt.sampleDurationSeconds,
                sampleLongestPauseMs = bossPrompt.sampleLongestPauseMs,
            )
            assertTrue(
                "Expected boss sample transcript for $track to contain >= 3 fillers",
                bossTelemetry.fillerCount >= 3,
            )
        }
    }

    /**
     * Verifies all 6 characters map Clarity Scores deterministically to SKEPTICAL/RESULT_NUDGE (<65),
     * HAPPY/RESULT_ENCOURAGE (65..79), and CHEERING/RESULT_CELEBRATE (>=80), and ProgressStore computes XP & Crowns.
     */
    @Test
    fun `character score reactions stage modes and progress store xp crown math work deterministically`() {
        for (character in CoachCharacter.entries) {
            assertEquals(CharacterMood.SKEPTICAL, character.reactionForScore(52).mood)
            assertEquals(CharacterMood.HAPPY, character.reactionForScore(72).mood)
            assertEquals(CharacterMood.CHEERING, character.reactionForScore(88).mood)
        }
        assertEquals(CharacterStageMode.RESULT_NUDGE, stageModeForClarityScore(50))
        assertEquals(CharacterStageMode.RESULT_ENCOURAGE, stageModeForClarityScore(74))
        assertEquals(CharacterStageMode.RESULT_CELEBRATE, stageModeForClarityScore(85))

        val salesLessons = LessonCatalog.getLessonsForTrack(CareerTrack.SALES)
        val firstPass = ProgressStore.computeCompletionUpdate(
            existingCompletedIds = emptySet(),
            existingTotalXp = 0,
            lesson = salesLessons[0],
        )
        assertEquals(15, firstPass.xpEarnedThisRep)
        assertEquals(15, firstPass.totalXp)
        assertFalse(firstPass.unlockedCrownNow)

        val repeatPass = ProgressStore.computeCompletionUpdate(
            existingCompletedIds = firstPass.completedLessonIds,
            existingTotalXp = firstPass.totalXp,
            lesson = salesLessons[0],
        )
        assertEquals(5, repeatPass.xpEarnedThisRep)
        assertEquals(20, repeatPass.totalXp)

        val bossPass = ProgressStore.computeCompletionUpdate(
            existingCompletedIds = repeatPass.completedLessonIds,
            existingTotalXp = repeatPass.totalXp,
            lesson = salesLessons[3],
        )
        assertEquals(50, bossPass.xpEarnedThisRep)
        assertEquals(70, bossPass.totalXp)
        assertTrue(bossPass.unlockedCrownNow)
        assertTrue(ProgressStore.isUnitCrownUnlocked(CareerTrack.SALES, bossPass.completedLessonIds))
    }

    /**
     * Verifies all 6 Indian workplace prompts in PromptCatalog bundle realistic scenarios,
     * messy sample transcripts with detectable fillers, sampleDurationSeconds, and sampleLongestPauseMs.
     */
    @Test
    fun `all six indian workplace prompts bundle messy sample transcripts and timing metadata`() {
        val prompts = PromptCatalog.getAllPrompts()
        assertEquals(6, prompts.size)
        assertEquals(CareerTrack.entries.toSet(), prompts.map { it.track }.toSet())

        for (prompt in prompts) {
            assertTrue("Prompt id blank for ${prompt.track}", prompt.id.isNotBlank())
            assertTrue("Scenario text blank for ${prompt.track}", prompt.scenarioText.isNotBlank())
            assertTrue("Sample transcript blank for ${prompt.track}", prompt.sampleTranscript.isNotBlank())
            assertTrue(
                "Sample duration must be >= ${AppConfig.MIN_EFFECTIVE_SPEECH_SECONDS}s for ${prompt.track}",
                prompt.sampleDurationSeconds >= AppConfig.MIN_EFFECTIVE_SPEECH_SECONDS,
            )
            assertTrue(
                "Sample longest pause must be >= ${AppConfig.MIN_TRACKED_PAUSE_MS}ms for ${prompt.track}",
                prompt.sampleLongestPauseMs >= AppConfig.MIN_TRACKED_PAUSE_MS,
            )

            val telemetry = TelemetryEngine.analyze(
                transcript = prompt.sampleTranscript,
                elapsedSeconds = 0,
                measuredLongestPauseMs = null,
                isSampleSpeech = true,
                sampleDurationSeconds = prompt.sampleDurationSeconds,
                sampleLongestPauseMs = prompt.sampleLongestPauseMs,
            )
            assertTrue(
                "Expected messy sample speech for ${prompt.track} to contain >= 4 fillers, got ${telemetry.fillerCount}",
                telemetry.fillerCount >= 4,
            )
            assertEquals(
                "Sum of per-word filler breakdown must equal total fillerCount for ${prompt.track}",
                telemetry.fillerCount,
                telemetry.fillerCountsByWord.values.sum(),
            )
            assertEquals(prompt.sampleLongestPauseMs, telemetry.longestPauseMs)
            assertEquals(prompt.sampleDurationSeconds, telemetry.durationSeconds)
        }
    }

    /**
     * Verifies Sales sample speech computes on-target WPM (125-155), exact filler breakdown, and steady pause.
     */
    @Test
    fun `sales sample speech computes on-target wpm and per-word filler breakdown`() {
        val salesPrompt = PromptCatalog.getPromptForTrack(CareerTrack.SALES)
        val telemetry = TelemetryEngine.analyze(
            transcript = salesPrompt.sampleTranscript,
            elapsedSeconds = salesPrompt.sampleDurationSeconds,
            measuredLongestPauseMs = salesPrompt.sampleLongestPauseMs,
            isSampleSpeech = true,
            sampleDurationSeconds = salesPrompt.sampleDurationSeconds,
            sampleLongestPauseMs = salesPrompt.sampleLongestPauseMs,
        )

        assertTrue("Expected at least 35 words", telemetry.wordCount >= 35)
        assertTrue(
            "Expected WPM inside 125..155 range, was ${telemetry.wordsPerMinute}",
            telemetry.wordsPerMinute in AppConfig.TARGET_WPM_MIN..AppConfig.TARGET_WPM_MAX,
        )
        assertEquals(PaceStatus.ON_TARGET, telemetry.paceStatus)
        assertTrue(telemetry.fillerCountsByWord.containsKey("you know"))
        assertTrue(telemetry.fillerCountsByWord.containsKey("basically"))
        assertTrue(telemetry.isPauseSteady)
    }

    /**
     * Verifies whole-word and whole-phrase matching counts exact configured fillers while ignoring
     * substrings inside legitimate workplace vocabulary ("umbrella", "summary", "liked", "like-minded").
     */
    @Test
    fun `whole word filler matching computes exact breakdown and ignores substring false positives`() {
        val transcript =
            "Um, our umbrella summary liked like-minded teams, uh, you know, like we basically and actually shipped, um, fast!"
        val occurrences = TelemetryEngine.detectFillers(transcript)
        val breakdown = TelemetryEngine.computeFillerBreakdown(occurrences)

        assertEquals(7, occurrences.size)
        assertEquals(2, breakdown["um"])
        assertEquals(1, breakdown["you know"])
        assertEquals(1, breakdown["basically"])
        assertEquals(1, breakdown["actually"])
        assertEquals(1, breakdown["like"])
        assertEquals(1, breakdown["uh"])
    }

    /**
     * Verifies expanded multi-word fluff phrases, punctuation normalization with contractions
     * ("won't", "we've", "you're"), non-false-positive words ("likely", "dislike", "like-minded"),
     * and SegmentDisfluencyTracker partial-to-final delta recovery without double-counting.
     */
    @Test
    fun `expanded filler lexicon contractions and stt segment disfluency recovery work without double counting`() {
        assertFalse(AppConfig.STT_ENABLE_FORMATTING)
        assertTrue(AppConfig.VOCAL_DISFLUENCY_WORDS.containsAll(listOf("um", "umm", "uh", "uhh", "hmm", "hm")))

        val trickySpeech =
            "At the end of the day, we've shipped quickly and won't likely dislike like-minded teams—to be honest, you're kind of ready, hmm, right?"
        val normalized = TelemetryEngine.normalizeForFillerAnalysis(trickySpeech)
        assertTrue(normalized.contains("we've"))
        assertTrue(normalized.contains("won't"))
        assertTrue(normalized.contains("you're"))
        assertTrue(normalized.contains("like-minded"))

        val tracker = SegmentDisfluencyTracker()
        // Partial updates within Segment 1: repeated "um" across partials must take MAX (=2), never sum!
        tracker.onPartialHypothesis("um we")
        tracker.onPartialHypothesis("um we um")
        val liveDuringDrop = tracker.onPartialHypothesis("we discussed about the renewal")
        assertEquals(2, liveDuringDrop["um"])

        // Segment 1 finalizes with 1 "um" kept and 1 "um" stripped -> recovered delta = max(0, 2 - 1) = 1
        val afterSeg1 = tracker.onSegmentFinalized("Um, we discussed about the renewal.")
        assertEquals(1, afterSeg1["um"])

        // Segment 2 has "uhh" and "hmm" in partials, both stripped in finalized segment
        tracker.onPartialHypothesis("uhh hmm we will revert back")
        val afterSeg2 = tracker.onSegmentFinalized("We will revert back by Friday.")
        assertEquals(1, afterSeg2["um"])
        assertEquals(1, afterSeg2["uhh"])
        assertEquals(1, afterSeg2["hmm"])

        val telemetry = TelemetryEngine.analyze(
            transcript = trickySpeech,
            elapsedSeconds = 14,
            measuredLongestPauseMs = 1_200L,
            extraDetectedFillers = afterSeg2,
        )
        // Transcript fillers: "at the end of the day" (1), "to be honest" (1), "kind of" (1), "hmm" (1), "right" (1) = 5
        // Extra recovered fillers: "um" (1), "uhh" (1), "hmm" (+1 -> total 2) = 3 -> Total = 8, "like" = 0!
        assertNull("likely/dislike/like-minded must never match 'like'", telemetry.fillerCountsByWord["like"])
        assertEquals(1, telemetry.fillerCountsByWord["at the end of the day"])
        assertEquals(1, telemetry.fillerCountsByWord["to be honest"])
        assertEquals(1, telemetry.fillerCountsByWord["kind of"])
        assertEquals(2, telemetry.fillerCountsByWord["hmm"])
        assertEquals(1, telemetry.fillerCountsByWord["um"])
        assertEquals(1, telemetry.fillerCountsByWord["uhh"])
        assertEquals(1, telemetry.fillerCountsByWord["right"])
        assertEquals(8, telemetry.fillerCount)
    }

    /**
     * Verifies pace classification flags RUSHING at or above AppConfig.RUSHING_WPM_THRESHOLD (170).
     */
    @Test
    fun `rushing threshold and pace classification work deterministically`() {
        assertEquals(PaceStatus.TOO_SLOW, TelemetryEngine.classifyPace(110))
        assertEquals(PaceStatus.ON_TARGET, TelemetryEngine.classifyPace(125))
        assertEquals(PaceStatus.ON_TARGET, TelemetryEngine.classifyPace(155))
        assertEquals(PaceStatus.SLIGHTLY_FAST, TelemetryEngine.classifyPace(162))
        assertEquals(PaceStatus.RUSHING, TelemetryEngine.classifyPace(AppConfig.RUSHING_WPM_THRESHOLD))
    }

    /**
     * Verifies clean filler-free transcript reports zero fillers and flags pauses > 2500ms as non-steady.
     */
    @Test
    fun `clean executive transcript reports zero fillers and non-steady long pause`() {
        val cleanText =
            "Our platform saves your Mumbai finance team fourteen hours weekly on GST reconciliation. Locking the annual renewal today protects your onboarding tier."
        val telemetry = TelemetryEngine.analyze(
            transcript = cleanText,
            elapsedSeconds = 11,
            measuredLongestPauseMs = 3_100L,
            isSampleSpeech = false,
        )

        assertEquals(0, telemetry.fillerCount)
        assertTrue(telemetry.fillerCountsByWord.isEmpty())
        assertNull(telemetry.topFillerWord)
        assertEquals(3_100L, telemetry.longestPauseMs)
        assertEquals(3.1, telemetry.longestPauseSeconds, 0.01)
        assertFalse(telemetry.isPauseSteady)
    }

    /**
     * Verifies RmsPauseTracker measures hesitation pauses >= 350ms, ignores brief < 350ms micro-gaps,
     * retains the maximum pause across multiple utterances, and clears state on reset().
     */
    @Test
    fun `rms pause tracker measures valid hesitation gaps and ignores micro-silences`() {
        val tracker = RmsPauseTracker()

        assertNull(tracker.onRmsFrame(rmsdB = 0.5f, nowElapsedMs = 1_000L))
        assertNull(tracker.onRmsFrame(rmsdB = 6.0f, nowElapsedMs = 2_500L))
        assertEquals(0L, tracker.getLongestPauseMs())

        assertNull(tracker.onRmsFrame(rmsdB = 0.2f, nowElapsedMs = 2_600L))
        assertNull(tracker.onRmsFrame(rmsdB = 5.5f, nowElapsedMs = 2_800L))
        assertEquals(0L, tracker.getLongestPauseMs())

        assertNull(tracker.onRmsFrame(rmsdB = 0.0f, nowElapsedMs = 3_000L))
        val firstPause = tracker.onRmsFrame(rmsdB = 7.2f, nowElapsedMs = 4_450L)
        assertEquals(1_450L, firstPause)
        assertEquals(1_450L, tracker.getLongestPauseMs())

        tracker.onSpeechEnded(nowElapsedMs = 5_000L)
        val secondPause = tracker.onSpeechStarted(nowElapsedMs = 5_600L)
        assertEquals(600L, secondPause)
        assertEquals(1_450L, tracker.getLongestPauseMs())

        tracker.reset()
        assertEquals(0L, tracker.getLongestPauseMs())
    }

    /**
     * Verifies StreakStore.computeNextStreak enforces once-per-calendar-day increments, consecutive
     * day increments, and reset-to-1 when more than 1 calendar day was missed.
     */
    @Test
    fun `streak store increments once per calendar day and resets after missed days`() {
        val today = LocalDate.of(2026, 11, 27)

        val first = StreakStore.computeNextStreak(
            currentStreak = 0,
            lastCompletedDateIso = null,
            today = today,
        )
        assertEquals(1, first.streakDays)
        assertEquals("2026-11-27", first.lastCompletedDate)
        assertTrue(first.incrementedToday)

        val sameDay = StreakStore.computeNextStreak(
            currentStreak = 4,
            lastCompletedDateIso = "2026-11-27",
            today = today,
        )
        assertEquals(4, sameDay.streakDays)
        assertFalse(sameDay.incrementedToday)

        val consecutive = StreakStore.computeNextStreak(
            currentStreak = 4,
            lastCompletedDateIso = "2026-11-26",
            today = today,
        )
        assertEquals(5, consecutive.streakDays)
        assertTrue(consecutive.incrementedToday)

        val missed = StreakStore.computeNextStreak(
            currentStreak = 9,
            lastCompletedDateIso = "2026-11-24",
            today = today,
        )
        assertEquals(1, missed.streakDays)
        assertTrue(missed.incrementedToday)
    }

    /**
     * Verifies API 33+ en-IN STT config constants, per-track DOMAIN_BIASING_STRINGS,
     * SpeechCaptureManager.selectBestHypothesis confidence scoring, and SpeechModelHelper locale matching.
     */
    @Test
    fun `api 33 stt config confidence selection and locale matching work accurately`() {
        assertEquals("en-IN", AppConfig.STT_DEFAULT_LOCALE)
        assertEquals(60_000, AppConfig.STT_SEGMENT_MIN_LENGTH_MS)
        assertEquals(3, AppConfig.STT_MAX_RESULTS)
        assertEquals(250L, AppConfig.STT_RESTART_DELAY_MS)
        assertTrue(AppConfig.STT_ENABLE_SEGMENTED_SESSION)

        for (track in CareerTrack.entries) {
            val biasing = AppConfig.DOMAIN_BIASING_STRINGS[track]
            assertNotNull("Missing biasing strings for $track", biasing)
            assertTrue("Biasing list too small for $track", (biasing?.size ?: 0) >= 4)
        }

        val selected = SpeechCaptureManager.selectBestHypothesis(
            results = listOf("sass arr billing", "SaaS ARR quarterly billing", "saw a r billing"),
            confidenceScores = floatArrayOf(0.62f, 0.94f, 0.41f),
        )
        assertEquals("SaaS ARR quarterly billing", selected)

        val fallbackFirst = SpeechCaptureManager.selectBestHypothesis(
            results = listOf("   ", "Mumbai GST renewal"),
            confidenceScores = null,
        )
        assertEquals("Mumbai GST renewal", fallbackFirst)

        assertTrue(SpeechModelHelper.matchesLocale(listOf("en-US", "en_IN"), "en-IN"))
        assertFalse(SpeechModelHelper.matchesLocale(listOf("en-US", "hi-IN"), "en-IN"))
    }

    /**
     * Verifies Gemini 4 GenerationConfig enforces ThinkingLevel.LOW, sets application/json + schema,
     * completely omits temperature/topP/topK, and exposes AppConfig.COACH_SYSTEM_INSTRUCTION.
     */
    @Test
    fun `gemini 4 generation config enforces thinking level low omits sampling params and parses grammar schema`() {
        assertEquals(ThinkingLevel.LOW, AppConfig.DEFAULT_THINKING_LEVEL)
        assertTrue(AppConfig.COACH_SYSTEM_INSTRUCTION.contains("SpeakStreak_Coach_v2"))
        assertTrue(AppConfig.COACH_SYSTEM_INSTRUCTION.contains("clarity_score"))
        assertTrue(AppConfig.COACH_SYSTEM_INSTRUCTION.contains("rewritten_answer"))
        assertTrue(AppConfig.COACH_SYSTEM_INSTRUCTION.contains("grammar_corrections"))
        assertTrue(AppConfig.COACH_SYSTEM_INSTRUCTION.contains("revert back"))

        val config = CoachingSchemaFactory.createGenerationConfig()
        assertNotNull(config)
        val temperatureField = config.javaClass.getDeclaredField("temperature").apply { isAccessible = true }
        val topPField = config.javaClass.getDeclaredField("topP").apply { isAccessible = true }
        val topKField = config.javaClass.getDeclaredField("topK").apply { isAccessible = true }
        val mimeField = config.javaClass.getDeclaredField("responseMimeType").apply { isAccessible = true }
        val schemaField = config.javaClass.getDeclaredField("responseSchema").apply { isAccessible = true }
        val thinkingField = config.javaClass.getDeclaredField("thinkingConfig").apply { isAccessible = true }

        assertNull("temperature must be omitted", temperatureField.get(config))
        assertNull("topP must be omitted", topPField.get(config))
        assertNull("topK must be omitted", topKField.get(config))
        assertEquals("application/json", mimeField.get(config))
        assertNotNull(schemaField.get(config))
        assertNotNull(thinkingField.get(config))

        val auditMap = CoachingSchemaFactory.buildAuditConfigMap()
        val schemaAudit = auditMap["responseSchema"].toString()
        assertTrue(schemaAudit.contains("grammar_summary"))
        assertTrue(schemaAudit.contains("grammar_corrections"))

        val salesPrompt = PromptCatalog.getPromptForTrack(CareerTrack.SALES)
        val telemetry = TelemetryEngine.analyze(
            transcript = salesPrompt.sampleTranscript,
            elapsedSeconds = salesPrompt.sampleDurationSeconds,
            measuredLongestPauseMs = salesPrompt.sampleLongestPauseMs,
            isSampleSpeech = true,
        )
        val client = GeminiCoachClient()
        val groundedPrompt = client.buildGroundedPrompt(
            drillPrompt = salesPrompt,
            transcript = salesPrompt.sampleTranscript,
            telemetry = telemetry,
        )
        assertTrue(groundedPrompt.contains("clarity_score"))
        assertTrue(groundedPrompt.contains("framework_breakdown"))
        assertTrue(groundedPrompt.contains("grammar_corrections"))
        assertTrue(groundedPrompt.contains("Do NOT claim 'zero fluff'"))
    }

    /**
     * Verifies PcmSoundSynthesizer generates valid 44-byte RIFF/WAVE headers, 44.1kHz 16-bit mono
     * PCM waveforms with non-silent musical amplitude for all 6 Duolingo SoundEffects, and caches
     * WAV files atomically on disk.
     */
    @Test
    fun `pcm sound synthesizer generates valid 44_1khz 16bit wav files for all six effects`() {
        assertEquals(6, SoundEffect.entries.size)
        val tempRoot = Files.createTempDirectory("speakstreak_sfx_test").toFile()
        try {
            val cachedMap = PcmSoundSynthesizer.ensureCachedWavFiles(tempRoot)
            assertEquals(6, cachedMap.size)

            for (effect in SoundEffect.entries) {
                val wavFile = requireNotNull(cachedMap[effect])
                assertTrue("WAV file missing for ${effect.name}", wavFile.exists())

                val bytes = wavFile.readBytes()
                assertTrue("WAV too short for ${effect.name}", bytes.size > PcmSoundSynthesizer.WAV_HEADER_BYTES + 2_000)

                val riff = String(bytes, 0, 4, Charsets.US_ASCII)
                val wave = String(bytes, 8, 4, Charsets.US_ASCII)
                val fmt = String(bytes, 12, 4, Charsets.US_ASCII)
                val data = String(bytes, 36, 4, Charsets.US_ASCII)
                assertEquals("RIFF", riff)
                assertEquals("WAVE", wave)
                assertEquals("fmt ", fmt)
                assertEquals("data", data)

                val header = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
                assertEquals(bytes.size - 8, header.getInt(4))
                assertEquals(1, header.getShort(20).toInt()) // PCM = 1
                assertEquals(1, header.getShort(22).toInt()) // Mono = 1
                assertEquals(44_100, header.getInt(24))
                assertEquals(16, header.getShort(34).toInt())
                val dataSize = header.getInt(40)
                assertEquals(bytes.size - PcmSoundSynthesizer.WAV_HEADER_BYTES, dataSize)

                var peakSample = 0
                var sampleIdx = PcmSoundSynthesizer.WAV_HEADER_BYTES
                while (sampleIdx + 1 < bytes.size) {
                    val sample = header.getShort(sampleIdx).toInt()
                    peakSample = maxOf(peakSample, abs(sample))
                    sampleIdx += 2
                }
                assertTrue(
                    "Expected audible non-silent peak for ${effect.name}, got $peakSample",
                    peakSample in 6_000..32_767,
                )
            }
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    /**
     * Verifies CharacterVoicePlayer infers male vs. female Google/Samsung TTS voices accurately,
     * prioritizes Indian English ("en-IN") gender-matched offline voices, and calibrates pitch.
     */
    @Test
    fun `character voice player selects gender matched indian english voices across all six characters`() {
        val sampleVoices = listOf(
            VoiceCandidateDescriptor(
                name = "en-us-x-sfg-local",
                language = "en",
                country = "US",
                quality = 400,
                requiresNetwork = false,
            ),
            VoiceCandidateDescriptor(
                name = "en-in-x-end-local",
                language = "en",
                country = "IN",
                quality = 400,
                requiresNetwork = false,
                features = setOf("gender=male"),
            ),
            VoiceCandidateDescriptor(
                name = "en-in-x-enc-local",
                language = "en",
                country = "IN",
                quality = 400,
                requiresNetwork = false,
                features = setOf("gender=female"),
            ),
        )

        assertEquals(CharacterGender.MALE, CharacterVoicePlayer.inferVoiceGender(sampleVoices[1]))
        assertEquals(CharacterGender.FEMALE, CharacterVoicePlayer.inferVoiceGender(sampleVoices[2]))

        for (character in CoachCharacter.entries) {
            val selected = CharacterVoicePlayer.selectBestVoiceDescriptor(
                candidates = sampleVoices,
                targetGender = character.gender,
                personaSeed = character.ordinal,
            )
            assertNotNull("Expected matched voice for ${character.name}", selected)
            assertEquals(character.gender, CharacterVoicePlayer.inferVoiceGender(selected!!))
            assertEquals("IN", selected.country)

            val fallbackPitch = CharacterVoicePlayer.resolveEffectivePitch(
                character = character,
                matchedNativeGenderVoice = false,
            )
            val nativePitch = CharacterVoicePlayer.resolveEffectivePitch(
                character = character,
                matchedNativeGenderVoice = true,
            )
            if (character.gender == CharacterGender.MALE) {
                assertTrue("Male fallback pitch should be < 1.0f for ${character.name}", fallbackPitch < 1.0f)
                assertTrue(nativePitch <= 1.0f)
            } else {
                assertTrue("Female fallback pitch should be > 1.0f for ${character.name}", fallbackPitch > 1.0f)
                assertTrue(nativePitch >= 1.0f)
            }
        }
    }

    /**
     * Verifies SpeakStreakLogger strips inline data URIs and redacts API keys/tokens.
     */
    @Test
    fun `logger sanitizes inline data and redacts keys`() {
        val raw = "audio=data:audio/wav;base64,UklGRiQAAABXQVZF key=AIzaSy1234567890abcdefghijk token=secret123"
        val sanitized = SpeakStreakLogger.sanitize(raw)

        assertTrue(sanitized.contains("[INLINE_DATA_STRIPPED]"))
        assertTrue(sanitized.contains("[REDACTED_API_KEY]"))
        assertFalse(sanitized.contains("AIzaSy"))
        assertFalse(sanitized.contains("secret123"))
    }
}
