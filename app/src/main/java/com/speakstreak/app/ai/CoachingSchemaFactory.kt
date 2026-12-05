/*
 * Feature: Gemini 4 Structured JSON Schema & GenerationConfig Factory (CoachingSchemaFactory)
 *
 * Detailed Overview:
 * Centralizes construction of SpeakStreak's strict Gemini 4 JSON responseSchema (using
 * Schema.obj(...)) and GenerationConfig for Firebase AI Logic. Enforces all mandatory Gemini 4
 * generation rules:
 * 1. Configures thinkingConfig with AppConfig.DEFAULT_THINKING_LEVEL (ThinkingLevel.LOW; never
 *    ThinkingLevel.MINIMAL or thinkingBudget).
 * 2. Completely omits temperature, topP, and topK from GenerationConfig so Gemini 4 uses its
 *    calibrated native reasoning sampler.
 * 3. Sets responseMimeType = "application/json" and attaches the exact SpeakStreak_Coach_v2
 *    coaching + grammar schema:
 *    {
 *      clarity_score: INTEGER,
 *      framework_used: STRING ("PREP"|"STAR"),
 *      one_line_verdict: STRING,
 *      top_fix: STRING,
 *      rewritten_answer: STRING,
 *      framework_breakdown: ARRAY[{ step: STRING, text: STRING }],
 *      grammar_summary: STRING,
 *      grammar_corrections: ARRAY[{ original: STRING, corrected: STRING, reason: STRING }]
 *    }
 *
 * Primary Use Cases:
 * 1. Schema Enforcement: Guarantees Gemini 4 returns raw, valid JSON matching CoachingResultParser
 *    without markdown code fences or conversational preamble.
 * 2. Audit Logging: Exposes buildAuditConfigMap() so SpeakStreakLogger.logGenAiCall(...) records
 *    the exact active model configuration on every request.
 */
package com.speakstreak.app.ai

import com.google.firebase.ai.type.GenerationConfig
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.logging.SpeakStreakLogger

/**
 * Factory producing SpeakStreak's Gemini 4 structured JSON responseSchema and GenerationConfig.
 */
object CoachingSchemaFactory {

    /**
     * Constructs the Firebase AI Logic Schema.obj(...) matching SpeakStreak_Coach_v2's 8-field
     * Gemini 4 JSON coaching and workplace grammar contract.
     *
     * @return Strict Schema enforcing clarity_score, framework_used ("PREP"|"STAR"),
     * one_line_verdict, top_fix, rewritten_answer, framework_breakdown ([{ step, text }]),
     * grammar_summary, and grammar_corrections ([{ original, corrected, reason }]).
     */
    fun createCoachingSchema(): Schema {
        SpeakStreakLogger.logFunctionCall(fn = "CoachingSchemaFactory.createCoachingSchema")
        return Schema.obj(
            properties = mapOf(
                "clarity_score" to Schema.integer(
                    description = "Overall executive communication clarity score from 0 to 100.",
                ),
                "framework_used" to Schema.enumeration(
                    values = listOf("PREP", "STAR"),
                    description = "Executive speaking framework applied: PREP or STAR.",
                ),
                "one_line_verdict" to Schema.string(
                    description = "Single concise verdict sentence under 14 words summarizing clarity.",
                ),
                "top_fix" to Schema.string(
                    description = "Single highest-impact behavioral fix grounded in the user's transcript and telemetry.",
                ),
                "rewritten_answer" to Schema.string(
                    description = "Polished 2-3 sentence executive rewrite preserving all user facts with zero invented stats.",
                ),
                "framework_breakdown" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "step" to Schema.string(
                                description = "Framework step name (Point, Reason, Example, Point or Situation, Task, Action, Result).",
                            ),
                            "text" to Schema.string(
                                description = "Concise single-sentence coaching breakdown grounded in the user's spoken words.",
                            ),
                        ),
                    ),
                    description = "Ordered 4-step breakdown matching the PREP or STAR framework.",
                ),
                "grammar_summary" to Schema.string(
                    description = "Concise 1-sentence takeaway evaluating the speaker's workplace grammar.",
                ),
                "grammar_corrections" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "original" to Schema.string(
                                description = "Exact grammatically flawed or redundant phrase spoken in the user's transcript.",
                            ),
                            "corrected" to Schema.string(
                                description = "Crisp grammatically correct workplace replacement phrase.",
                            ),
                            "reason" to Schema.string(
                                description = "Plain-English explanation of why the fix sharpens workplace grammar (max 12 words).",
                            ),
                        ),
                    ),
                    description = "Up to 3 concrete workplace grammar corrections, or empty array [] if spoken grammar is already clean.",
                ),
                "executive_vocab_upgrades" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "weak_phrase" to Schema.string(
                                description = "Casual, weak, or vague phrase spoken by the user.",
                            ),
                            "executive_upgrade" to Schema.string(
                                description = "High-impact executive domain phrasing replacing weak_phrase.",
                            ),
                            "domain_context" to Schema.string(
                                description = "Short domain track or leadership tag (e.g., LOGISTICS, SALES, SRE_OPS, Leadership).",
                            ),
                        ),
                    ),
                    description = "Up to 3 domain-tailored executive vocabulary upgrades, or empty array [] if wording is already executive-grade.",
                ),
            ),
        )
    }

    /**
     * Builds the Gemini 4 compliant GenerationConfig using AppConfig.DEFAULT_THINKING_LEVEL
     * (ThinkingLevel.LOW) and responseMimeType = "application/json", while completely omitting
     * temperature, topP, and topK.
     *
     * @return Gemini 4 compliant GenerationConfig with structured JSON schema and ThinkingLevel.LOW.
     */
    fun createGenerationConfig(): GenerationConfig {
        SpeakStreakLogger.logFunctionCall(
            fn = "CoachingSchemaFactory.createGenerationConfig",
            params = mapOf(
                "thinkingLevel" to AppConfig.DEFAULT_THINKING_LEVEL.toString(),
                "responseMimeType" to "application/json",
                "samplingParams" to "omitted",
            ),
        )
        val schema = createCoachingSchema()
        return generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            thinkingConfig = thinkingConfig {
                thinkingLevel = AppConfig.DEFAULT_THINKING_LEVEL
            }
        }
    }

    /**
     * Produces a structured configuration map logged via SpeakStreakLogger.logGenAiCall(...).
     *
     * @return Auditable map of active Gemini 4 configuration parameters and schema keys.
     */
    fun buildAuditConfigMap(): Map<String, Any?> {
        SpeakStreakLogger.logFunctionCall(fn = "CoachingSchemaFactory.buildAuditConfigMap")
        return mapOf(
            "backend" to "GenerativeBackend.agentPlatform(global)",
            "thinkingLevel" to AppConfig.DEFAULT_THINKING_LEVEL.toString(),
            "temperature" to "OMITTED",
            "topP" to "OMITTED",
            "topK" to "OMITTED",
            "contextCaching" to "NONE",
            "responseMimeType" to "application/json",
            "timeoutMs" to AppConfig.COACHING_TIMEOUT_MS,
            "responseSchema" to "clarity_score,framework_used,one_line_verdict,top_fix,rewritten_answer,framework_breakdown[{step,text}],grammar_summary,grammar_corrections[{original,corrected,reason}],executive_vocab_upgrades[{weak_phrase,executive_upgrade,domain_context}]",
        )
    }
}
