/*
 * Feature: Structured Coaching JSON Parser (CoachingResultParser)
 *
 * Detailed Overview:
 * Deserializes raw schema-enforced JSON responses returned by Gemini 4 via Firebase AI Logic
 * directly into strongly typed CoachingResult domain models using Android's built-in
 * org.json.JSONObject—with zero regex hacking or markdown code-fence stripping. Enforces:
 * 1. Clamping clarity_score strictly to 0..100.
 * 2. Validating framework_used ("PREP" | "STAR"), one_line_verdict, top_fix, rewritten_answer,
 *    and framework_breakdown ([{ step, text }]).
 * 3. Aligning each framework_breakdown step badge ("P/R/E/P" or "S/T/A/R") and title cleanly
 *    for CoachingResultScreen rendering.
 *
 * Primary Use Cases:
 * 1. Direct JSON Deserialization: Converts Gemini's response.text into CoachingResult.
 * 2. Structural Validation: Throws descriptive IllegalStateException when required fields are
 *    absent or malformed so transparent error states surface cleanly in CoachingResultScreen.
 */
package com.speakstreak.app.ai

import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.model.CoachingResult
import com.speakstreak.app.model.DrillPrompt
import com.speakstreak.app.model.FrameworkStepFeedback
import com.speakstreak.app.model.SpeakingFramework
import org.json.JSONObject

/**
 * Pure parser converting raw schema-enforced Gemini 4 JSON into typed CoachingResult models.
 */
object CoachingResultParser {

    /**
     * Parses a raw JSON payload produced by GeminiCoachClient into a validated CoachingResult,
     * clamping clarity_score to 0..100.
     *
     * @param rawJson Valid JSON text emitted under responseMimeType="application/json".
     * @param drillPrompt Active DrillPrompt supplying fallback PREP/STAR step alignment.
     * @return Strongly typed CoachingResult ready for UI rendering.
     * @throws IllegalStateException If rawJson is empty or required coaching fields are missing.
     */
    fun parse(
        rawJson: String,
        drillPrompt: DrillPrompt,
    ): CoachingResult {
        SpeakStreakLogger.logFunctionCall(
            fn = "CoachingResultParser.parse",
            params = mapOf(
                "jsonLength" to rawJson.length,
                "expectedFramework" to drillPrompt.framework.displayName,
            ),
        )

        if (rawJson.isBlank()) {
            throw IllegalStateException("Gemini returned an empty coaching payload.")
        }

        val json = JSONObject(rawJson)
        if (!json.has("clarity_score")) {
            throw IllegalStateException("Structured coaching JSON was missing clarity_score.")
        }

        val clarityScore = json.getInt("clarity_score").coerceIn(0, 100)
        val resolvedFramework = resolveFramework(
            rawFrameworkUsed = json.optString("framework_used"),
            fallbackFramework = drillPrompt.framework,
        )
        val oneLineVerdict = json.optString("one_line_verdict").trim()
        val topFix = json.optString("top_fix").trim()
        val rewrittenAnswer = json.optString("rewritten_answer").trim()

        if (oneLineVerdict.isBlank() || topFix.isBlank() || rewrittenAnswer.isBlank()) {
            throw IllegalStateException(
                "Structured coaching JSON was missing one_line_verdict, top_fix, or rewritten_answer.",
            )
        }

        val expectedLabels = resolvedFramework.stepLabels
        val breakdownArray = json.optJSONArray("framework_breakdown")
            ?: throw IllegalStateException("Structured coaching JSON was missing framework_breakdown.")

        val parsedSteps = mutableListOf<FrameworkStepFeedback>()
        for (index in 0 until breakdownArray.length()) {
            val item = breakdownArray.optJSONObject(index) ?: continue
            val rawStep = item.optString("step").trim()
            val stepText = item.optString("text").trim()
            if (stepText.isNotBlank()) {
                val (badge, title) = resolveStepBadgeAndTitle(
                    rawStep = rawStep,
                    fallback = expectedLabels.getOrNull(index),
                    stepNumber = index + 1,
                )
                parsedSteps.add(
                    FrameworkStepFeedback(
                        badge = badge,
                        title = title,
                        guidance = stepText,
                    ),
                )
            }
        }

        if (parsedSteps.isEmpty()) {
            throw IllegalStateException("Structured coaching JSON contained no valid framework_breakdown entries.")
        }

        return CoachingResult(
            clarityScore = clarityScore,
            strengthTag = deriveStrengthTag(clarityScore),
            oneLineVerdict = oneLineVerdict,
            topFix = topFix,
            rewrittenTranscript = rewrittenAnswer,
            frameworkName = resolvedFramework.displayName,
            frameworkSteps = parsedSteps.take(4),
        )
    }

    /**
     * Resolves the returned framework_used string ("PREP" or "STAR") to a SpeakingFramework enum.
     *
     * @param rawFrameworkUsed Raw string value from JSON field "framework_used".
     * @param fallbackFramework Scenario's configured SpeakingFramework if unrecognized.
     * @return Matching SpeakingFramework enum value.
     */
    private fun resolveFramework(
        rawFrameworkUsed: String,
        fallbackFramework: SpeakingFramework,
    ): SpeakingFramework {
        return when (rawFrameworkUsed.trim().uppercase()) {
            "PREP" -> SpeakingFramework.PREP
            "STAR" -> SpeakingFramework.STAR
            else -> fallbackFramework
        }
    }

    /**
     * Normalizes a raw step label (e.g. "Point", "P - Point", "Situation") into a single-letter
     * circular badge and clean step heading.
     *
     * @param rawStep Step label returned in framework_breakdown[i].step.
     * @param fallback Expected (badge, title) pair from SpeakingFramework.stepLabels.
     * @param stepNumber 1-based step index used only if both rawStep and fallback are absent.
     * @return Pair of (single-character uppercase badge, display title).
     */
    private fun resolveStepBadgeAndTitle(
        rawStep: String,
        fallback: Pair<String, String>?,
        stepNumber: Int,
    ): Pair<String, String> {
        val cleaned = rawStep
            .replace(Regex("^[A-Za-z]\\s*[:\\-–]\\s*"), "")
            .trim()
        val title = cleaned.ifBlank { fallback?.second ?: "Step $stepNumber" }
        val badge = fallback?.first
            ?: title.firstOrNull()?.uppercaseChar()?.toString()
            ?: stepNumber.toString()
        return badge to title
    }

    /**
     * Derives a concise 2-word UI badge tag from the clamped 0..100 clarity_score so the Stitch
     * Hero Split Card displays a grounded score tier without adding extra fields to responseSchema.
     *
     * @param clarityScore Clamped clarity score in 0..100.
     * @return Grounded 2-word clarity tier tag.
     */
    private fun deriveStrengthTag(clarityScore: Int): String {
        return when {
            clarityScore >= 85 -> "Executive Clarity"
            clarityScore >= 70 -> "Strong Structure"
            clarityScore >= 55 -> "Solid Core"
            else -> "Needs Focus"
        }
    }
}
