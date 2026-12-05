/*
 * Feature: Firebase AI Logic Gemini 4 Coaching Client (GeminiCoachClient)
 *
 * Detailed Overview:
 * Orchestrates SpeakStreak's text-only executive coaching call against Gemini 4 via Firebase AI
 * Logic initialized strictly with Firebase.ai(backend = GenerativeBackend.googleAI()) and App
 * Check attestation—zero client-side API keys, zero cloud audio upload, and zero explicit context
 * caching. Lazily constructs the GenerativeModel with:
 * - modelName = AppConfig.DEFAULT_COACH_MODEL ("gemini-4-hydrogen", switchable in one constant to
 *   AppConfig.STRETCH_INSIGHTS_MODEL = "gemini-4-neon").
 * - generationConfig = CoachingSchemaFactory.createGenerationConfig() (ThinkingLevel.LOW,
 *   responseMimeType = "application/json", strict responseSchema, and NO temperature/topP/topK).
 * - systemInstruction = AppConfig.COACH_SYSTEM_INSTRUCTION (SpeakStreak_Coach_v2).
 *
 * Primary Use Cases:
 * 1. Grounded Coaching & Grammar Evaluation: Combines DrillPrompt, verbatim transcript, and
 *    deterministic on-device SpeechTelemetry (WPM, full fillerCountsByWord breakdown including
 *    STT-recovered vocal disfluencies, longestPauseMs) into a concise text prompt evaluated under
 *    AppConfig.COACH_SYSTEM_INSTRUCTION.
 * 2. Model Switching: Supports toggling between DEFAULT_COACH_MODEL and STRETCH_INSIGHTS_MODEL
 *    via a single constructor default without modifying ViewModels or Compose screens.
 * 3. Full Audit Logging: Logs model name, generation config, system instruction + prompt, and raw
 *    JSON response (or failure details) via SpeakStreakLogger.logGenAiCall(...).
 */
package com.speakstreak.app.ai

import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.model.CoachingResult
import com.speakstreak.app.model.DrillPrompt
import com.speakstreak.app.model.SpeechTelemetry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeout

/**
 * Firebase AI Logic client executing structured Gemini 4 speaking coaching and grammar evaluations.
 *
 * @property modelName Gemini 4 model identifier defaulting to AppConfig.DEFAULT_COACH_MODEL.
 */
class GeminiCoachClient(
    private val modelName: String = AppConfig.DEFAULT_COACH_MODEL,
) {
    /**
     * Lazily instantiated GenerativeModel initialized strictly via
     * Firebase.ai(backend = GenerativeBackend.googleAI()) without explicit context caching.
     */
    private val generativeModel: GenerativeModel by lazy {
        Firebase.ai(backend = GenerativeBackend.agentPlatform()).generativeModel(
            modelName = modelName,
            generationConfig = CoachingSchemaFactory.createGenerationConfig(),
            systemInstruction = content {
                text(AppConfig.COACH_SYSTEM_INSTRUCTION)
            },
        )
    }

    /**
     * Evaluates a user's spoken or edited transcript with Gemini 4, logs the full request and
     * raw JSON response via SpeakStreakLogger.logGenAiCall(...), and parses the result via
     * CoachingResultParser.
     *
     * @param drillPrompt Active DrillPrompt specifying career track, scenario, and PREP/STAR framework.
     * @param transcript Verbatim spoken or manually edited transcript from DrillRecorderScreen.
     * @param telemetry Deterministic on-device speech metrics computed by TelemetryEngine.
     * @return Validated CoachingResult parsed from Gemini 4's structured JSON output.
     */
    suspend fun coach(
        drillPrompt: DrillPrompt,
        transcript: String,
        telemetry: SpeechTelemetry,
    ): CoachingResult {
        SpeakStreakLogger.logFunctionCall(
            fn = "GeminiCoachClient.coach",
            params = mapOf(
                "modelName" to modelName,
                "promptId" to drillPrompt.id,
                "track" to drillPrompt.track.name,
                "framework" to drillPrompt.framework.displayName,
                "wordCount" to telemetry.wordCount,
                "wpm" to telemetry.wordsPerMinute,
                "fillerCount" to telemetry.fillerCount,
                "longestPauseMs" to telemetry.longestPauseMs,
            ),
        )

        val userPrompt = buildGroundedPrompt(
            drillPrompt = drillPrompt,
            transcript = transcript,
            telemetry = telemetry,
        )
        val fullLoggedPrompt = buildString {
            append("[SystemInstruction]\n")
            append(AppConfig.COACH_SYSTEM_INSTRUCTION)
            append("\n\n[UserPrompt]\n")
            append(userPrompt)
        }
        val auditConfig = CoachingSchemaFactory.buildAuditConfigMap() +
            ("systemInstructionId" to "SpeakStreak_Coach_v2")

        val rawOutput = try {
            val response = withTimeout(AppConfig.COACHING_TIMEOUT_MS) {
                generativeModel.generateContent(userPrompt)
            }
            val text = response.text?.trim().orEmpty()
            SpeakStreakLogger.logGenAiCall(
                model = modelName,
                config = auditConfig,
                prompt = fullLoggedPrompt,
                output = text,
            )
            text
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            SpeakStreakLogger.logGenAiCall(
                model = modelName,
                config = auditConfig,
                prompt = fullLoggedPrompt,
                output = "ERROR: ${e.javaClass.simpleName}: ${e.localizedMessage.orEmpty()}",
            )
            throw e
        }

        return CoachingResultParser.parse(
            rawJson = rawOutput,
            drillPrompt = drillPrompt,
        )
    }

    /**
     * Assembles the grounded text-only user prompt combining scenario, verified local telemetry
     * (including exact per-word filler breakdown & STT-recovered vocal disfluencies), and the
     * user's verbatim transcript for coaching + workplace grammar evaluation.
     *
     * @param drillPrompt Active DrillPrompt metadata.
     * @param transcript User's verbatim spoken or edited response.
     * @param telemetry Verified local speech delivery metrics including per-word filler breakdown.
     * @return Grounded text prompt passed to Firebase AI Logic.
     */
    fun buildGroundedPrompt(
        drillPrompt: DrillPrompt,
        transcript: String,
        telemetry: SpeechTelemetry,
    ): String {
        SpeakStreakLogger.logFunctionCall(
            fn = "GeminiCoachClient.buildGroundedPrompt",
            params = mapOf(
                "track" to drillPrompt.track.name,
                "wordCount" to telemetry.wordCount,
                "fillerCount" to telemetry.fillerCount,
            ),
        )

        val frameworkStepsGuide = drillPrompt.framework.stepLabels.joinToString(", ") { (badge, title) ->
            "$badge=$title"
        }
        val fillersSummary = if (telemetry.fillerCountsByWord.isEmpty()) {
            "none"
        } else {
            telemetry.fillerCountsByWord.entries.joinToString(", ") { (word, count) ->
                "\"$word\" (x$count)"
            }
        }
        val fillerGroundingNote = if (telemetry.fillerCount > 0) {
            "NOTE: ${telemetry.fillerCount} filler/fluff occurrences were verified on-device ($fillersSummary, including any STT-recovered vocal disfluencies). Do NOT claim 'zero fluff' or 'filler-free'."
        } else {
            "NOTE: Zero filler words were detected."
        }

        return """
            Career Track: ${drillPrompt.track.title} (${drillPrompt.track.subtitle})
            Target Framework: ${drillPrompt.framework.displayName} ($frameworkStepsGuide)
            Scenario Prompt: ${drillPrompt.scenarioText}

            Verified On-Device Speech Telemetry:
            - Word Count: ${telemetry.wordCount} (${telemetry.durationSeconds}s speaking duration)
            - Speaking Pace: ${telemetry.wordsPerMinute} WPM (Target: ${AppConfig.TARGET_WPM_MIN}-${AppConfig.TARGET_WPM_MAX} WPM; Rushing >= ${AppConfig.RUSHING_WPM_THRESHOLD} WPM; Status: ${telemetry.paceStatus.name})
            - Filler Words (${telemetry.fillerCount}): $fillersSummary
            - Longest Pause: ${telemetry.longestPauseSeconds}s (${telemetry.longestPauseMs}ms; Steady <= ${AppConfig.STEADY_PAUSE_MAX_SECONDS}s)
            $fillerGroundingNote

            User's Verbatim Transcript:
            "$transcript"

            Return strictly valid JSON with keys clarity_score, framework_used, one_line_verdict, top_fix, rewritten_answer, framework_breakdown, grammar_summary, and grammar_corrections following SpeakStreak_Coach_v2 grounding and grammar rules.
        """.trimIndent()
    }
}
