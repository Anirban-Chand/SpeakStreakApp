/*
 * Feature: Indian Workplace Drill Prompt Catalog (PromptCatalog)
 *
 * Detailed Overview:
 * Central repository providing six realistic Indian enterprise communication scenarios across
 * Sales, HR, Finance, Healthcare, Ops, and Tech. Every DrillPrompt bundles:
 * - An executive scenario anchored in Indian workplace contexts (Mumbai, Pune, Bengaluru,
 *   Chennai, Bhiwandi, Hyderabad/peak checkout).
 * - Its paired speaking framework (PREP or STAR).
 * - A slightly messy, natural sampleTranscript containing realistic workplace fillers from
 *   AppConfig.FILLER_WORDS ("um", "uh", "basically", "actually", "like", "you know").
 * - Calibrated sampleDurationSeconds and sampleLongestPauseMs so toggling "Try Sample Speech"
 *   exercises deterministic local telemetry and Gemini 4 coaching end-to-end without a live mic.
 *
 * Primary Use Cases:
 * 1. Track Selection Grid: Supplies the ordered list of CareerTracks and their preview scenarios.
 * 2. No-Mic Sample Mode: Supplies authentic transcript, duration, and pause telemetry per track.
 * 3. Grounded Coaching: Supplies exact scenario context to GeminiCoachClient.
 */
package com.speakstreak.app.data

import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.model.CareerTrack
import com.speakstreak.app.model.DrillPrompt
import com.speakstreak.app.model.SpeakingFramework

/**
 * In-memory catalog of curated Indian workplace speaking prompts indexed by CareerTrack.
 */
object PromptCatalog {

    private val promptsByTrack: Map<CareerTrack, DrillPrompt> = listOf(
        DrillPrompt(
            id = "sales_mumbai_q4_renewal_roi",
            track = CareerTrack.SALES,
            framework = SpeakingFramework.PREP,
            scenarioText = "Your Mumbai enterprise client says your SaaS renewal quote exceeds their Q4 budget. Defend the ROI clearly in 60 seconds.",
            sampleTranscript = "So, uh, actually I understand the Q4 budget constraint for your Mumbai finance desk, you know? Basically, our platform saves your ops team around 14 hours every week on GST invoice reconciliation, and if we lock the annual plan now, you keep last year's onboarding tier.",
            sampleDurationSeconds = 19,
            sampleLongestPauseMs = 1_800L,
        ),
        DrillPrompt(
            id = "hr_pune_offer_escalation",
            track = CareerTrack.HR,
            framework = SpeakingFramework.STAR,
            scenarioText = "A Pune hiring manager escalated a delayed offer letter to leadership. Explain the root cause and next steps calmly.",
            sampleTranscript = "Um, actually the offer letter for our Pune backend lead got held up because the revised CTC band needed final compensation sign-off, like, right before quarter close. Basically, I aligned with finance at 10 AM, cleared the parity check, and we are releasing the signed letter by 4 PM today.",
            sampleDurationSeconds = 21,
            sampleLongestPauseMs = 2_100L,
        ),
        DrillPrompt(
            id = "finance_bengaluru_cloud_spend",
            track = CareerTrack.FINANCE,
            framework = SpeakingFramework.PREP,
            scenarioText = "Your CFO asks why cloud spend jumped before the Bengaluru product launch. Justify the variance in 60 seconds.",
            sampleTranscript = "Uh, basically our cloud spend rose 18 percent in ₹14 lakh variance this month because we ran multi-region load tests ahead of the Bengaluru festive launch, you know? Like, actually that prevented UPI checkout timeouts at peak traffic, and auto-scaling rules bring spend back to baseline on Monday.",
            sampleDurationSeconds = 21,
            sampleLongestPauseMs = 1_600L,
        ),
        DrillPrompt(
            id = "healthcare_chennai_discharge_update",
            track = CareerTrack.HEALTHCARE,
            framework = SpeakingFramework.PREP,
            scenarioText = "A worried family in Chennai asks why their discharge summary is delayed. Deliver an empathetic, structured update.",
            sampleTranscript = "Um, I completely understand waiting since morning is stressful for your family, you know? Basically, uh, the Chennai ward pharmacy and cardiology consultant are doing one final post-op dosage check so your father's home medication chart is 100 percent safe, and I will bring the signed summary within 30 minutes.",
            sampleDurationSeconds = 22,
            sampleLongestPauseMs = 2_400L,
        ),
        DrillPrompt(
            id = "ops_bhiwandi_vendor_delay",
            track = CareerTrack.OPS,
            framework = SpeakingFramework.STAR,
            scenarioText = "A key logistics partner in Bhiwandi missed a morning dispatch window. Brief the warehouse lead on your recovery plan.",
            sampleTranscript = "Uh, actually our primary line-haul carrier in Bhiwandi missed the 7 AM dock cutoff due to Thane highway congestion, like, right during morning dispatch. Basically, you know, I reassigned the 40 urgent retail pallets to our backup fleet at 8:15 AM, so every Mumbai store still hits evening replenishment.",
            sampleDurationSeconds = 17,
            sampleLongestPauseMs = 1_400L,
        ),
        DrillPrompt(
            id = "tech_upi_checkout_latency_debrief",
            track = CareerTrack.TECH,
            framework = SpeakingFramework.STAR,
            scenarioText = "Checkout latency spiked during peak evening traffic. Summarize the mitigation and prevention plan for stakeholders.",
            sampleTranscript = "Um, basically our Hyderabad payment gateway p95 latency jumped to 4.2 seconds at 8 PM because a Redis cache eviction loop hit UPI callbacks, you know? Actually, like, we rolled back the feature flag in 9 minutes, restored 220ms checkout speed, and added an automated canary gate before tomorrow's deploy.",
            sampleDurationSeconds = 21,
            sampleLongestPauseMs = 2_800L,
        ),
    ).associateBy { it.track }

    /**
     * Returns all six career tracks in the canonical Bento-grid display order.
     *
     * @return Ordered list of all CareerTrack values.
     */
    fun getOrderedTracks(): List<CareerTrack> {
        SpeakStreakLogger.logFunctionCall(fn = "PromptCatalog.getOrderedTracks")
        return CareerTrack.entries
    }

    /**
     * Returns all six curated Indian workplace DrillPrompts in display order.
     *
     * @return Ordered list of DrillPrompt entries.
     */
    fun getAllPrompts(): List<DrillPrompt> {
        SpeakStreakLogger.logFunctionCall(fn = "PromptCatalog.getAllPrompts")
        return CareerTrack.entries.mapNotNull { promptsByTrack[it] }
    }

    /**
     * Resolves today's workplace DrillPrompt for the requested CareerTrack.
     *
     * @param track Selected CareerTrack enum value.
     * @return Matching DrillPrompt containing scenario, sampleTranscript, duration, and pause metadata.
     */
    fun getPromptForTrack(track: CareerTrack): DrillPrompt {
        SpeakStreakLogger.logFunctionCall(
            fn = "PromptCatalog.getPromptForTrack",
            params = mapOf("track" to track.name),
        )
        return promptsByTrack[track]
            ?: error("Missing DrillPrompt configuration for track: ${track.name}")
    }
}
