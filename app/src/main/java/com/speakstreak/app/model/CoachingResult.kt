/*
 * Feature: Structured Gemini Coaching Result & Grammar Correction Models (CoachingResult)
 *
 * Detailed Overview:
 * Defines the strongly typed domain objects parsed from Gemini 4's structured JSON coaching
 * response by CoachingResultParser. Keeps generative coaching insights—including executive
 * clarity scoring, grounded rewrites, PREP/STAR breakdowns, and concrete workplace grammar
 * corrections—cleanly typed and decoupled from raw JSON transport details.
 *
 * Primary Use Cases:
 * 1. Hero Clarity Card: Supplies clarityScore (0-100), strengthTag, frameworkName, and oneLineVerdict.
 * 2. Top Fix Callout Card: Supplies the single highest-impact delivery improvement.
 * 3. Grammar Check Card: Supplies grammarSummary and up to 3 GrammarCorrection items (original -> corrected + reason).
 * 4. Before vs. After Rewrite & PREP/STAR Breakdown: Supplies rewrittenTranscript and 4 ordered FrameworkStepFeedback items.
 */
package com.speakstreak.app.model

/**
 * Single coaching step rendered inside the PREP or STAR framework breakdown section.
 *
 * @property badge Single uppercase letter badge ("P", "R", "E", "P" or "S", "T", "A", "R").
 * @property title Step title (e.g., "Point", "Reason", "Example", "Situation").
 * @property guidance Concise single-sentence coaching note grounded in the user's transcript.
 */
data class FrameworkStepFeedback(
    val badge: String,
    val title: String,
    val guidance: String,
)

/**
 * Concrete workplace grammar improvement item extracted from the user's verbatim transcript.
 *
 * @property original Exact grammatically flawed or redundant phrase spoken by the user.
 * @property corrected Crisp, grammatically sharp executive replacement phrase.
 * @property reason Concise plain-English explanation (max 12 words) of why the correction improves clarity.
 */
data class GrammarCorrection(
    val original: String,
    val corrected: String,
    val reason: String,
)

/**
 * Domain-specific executive vocabulary upgrade pairing a casual spoken phrase with an executive replacement.
 *
 * @property weakPhrase Casual or vague phrase spoken by the user.
 * @property executiveUpgrade Crisp executive phrasing tailored to the active domain.
 * @property domainContext Short domain or leadership context label (e.g., "LOGISTICS", "SALES", "SRE_OPS", "Leadership").
 */
data class ExecutiveVocabUpgrade(
    val weakPhrase: String,
    val executiveUpgrade: String,
    val domainContext: String,
)

/**
 * Compact persisted delivery snapshot used by the Compose Canvas trend chart.
 */
data class SessionMetricPoint(
    val timestampMs: Long,
    val track: String,
    val wpm: Int,
    val fillerCount: Int,
    val longestPauseSeconds: Double,
    val clarityScore: Int,
)

/**
 * Complete structured coaching response produced by GeminiCoachClient and CoachingResultParser.
 *
 * @property clarityScore Overall communication clarity rating in 0..100.
 * @property strengthTag Short 2-3 word positive strength label (e.g., "Executive Clarity").
 * @property oneLineVerdict Crisp single-sentence executive verdict shown beside the clarity ring.
 * @property topFix Single highest-leverage behavioral fix shown in the Top Fix callout card.
 * @property rewrittenTranscript Grounded executive rewrite preserving all user-stated facts.
 * @property frameworkName Evaluated speaking framework name ("PREP" or "STAR").
 * @property frameworkSteps Ordered 4-step breakdown matching the track's framework.
 * @property grammarSummary Concise single-sentence summary of the user's workplace grammar quality.
 * @property grammarCorrections Up to 3 concrete GrammarCorrection fixes (empty when spoken grammar is already clean).
 */
data class CoachingResult(
    val clarityScore: Int,
    val strengthTag: String,
    val oneLineVerdict: String,
    val topFix: String,
    val rewrittenTranscript: String,
    val frameworkName: String,
    val frameworkSteps: List<FrameworkStepFeedback>,
    val grammarSummary: String = "",
    val grammarCorrections: List<GrammarCorrection> = emptyList(),
    val executiveVocabUpgrades: List<ExecutiveVocabUpgrade> = emptyList(),
)
