/*
 * Feature: Structured Gemini Coaching Result Models (CoachingResult)
 *
 * Detailed Overview:
 * Defines the strongly typed domain objects parsed from Gemini's structured JSON coaching
 * response by CoachingResultParser. Keeps generative coaching insights cleanly typed and
 * decoupled from raw JSON transport details and local SpeechTelemetry calculations.
 *
 * Primary Use Cases:
 * 1. Hero Clarity Card: Supplies clarityScore (0-100), strengthTag, frameworkName, and oneLineVerdict.
 * 2. Top Fix Callout Card: Supplies the single highest-impact delivery improvement.
 * 3. Before vs. After Rewrite: Supplies Gemini's grounded executive rewrite.
 * 4. PREP / STAR Breakdown: Supplies the 4 ordered FrameworkStepFeedback items.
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
 * Complete structured coaching response produced by GeminiCoachClient and CoachingResultParser.
 *
 * @property clarityScore Overall communication clarity rating in 0..100.
 * @property strengthTag Short 2-3 word positive strength label (e.g., "Strong ROI").
 * @property oneLineVerdict Crisp single-sentence executive verdict shown beside the clarity ring.
 * @property topFix Single highest-leverage behavioral fix shown in the #FF8AAF callout card.
 * @property rewrittenTranscript Grounded executive rewrite preserving all user-stated facts.
 * @property frameworkName Evaluated speaking framework name ("PREP" or "STAR").
 * @property frameworkSteps Ordered 4-step breakdown matching the track's framework.
 */
data class CoachingResult(
    val clarityScore: Int,
    val strengthTag: String,
    val oneLineVerdict: String,
    val topFix: String,
    val rewrittenTranscript: String,
    val frameworkName: String,
    val frameworkSteps: List<FrameworkStepFeedback>,
)
