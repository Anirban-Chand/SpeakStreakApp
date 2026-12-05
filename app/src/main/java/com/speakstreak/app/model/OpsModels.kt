package com.speakstreak.app.model

import com.speakstreak.app.config.AppConfig

/**
 * Top-level mode on the main speaking screen distinguishing Practice coaching from Action Ops.
 */
enum class SpeakingScreenMode(val label: String) {
    PRACTICE("Practice"),
    ACTION_OPS("Action Ops"),
}

/**
 * Legacy operational tracks preserved for Profile Default Role Track preference compatibility.
 */
enum class OpsTrack(
    val apiValue: String,
    val chipTitle: String,
    val actionLabel: String,
    val careerTrack: CareerTrack,
    val sampleDispatchTranscript: String,
    val sampleDurationSeconds: Int,
    val sampleLongestPauseMs: Long,
) {
    LOGISTICS(
        apiValue = "LOGISTICS",
        chipTitle = "LOGISTICS",
        actionLabel = "SLA Escalation",
        careerTrack = CareerTrack.OPS,
        sampleDispatchTranscript = "Quick dispatch update from Bhiwandi hub, order ORD-8492 is delayed by 6 hours due to highway fog near Pune. This is high severity because delivery misses the 4 PM SLA, so please send an ETA update that the truck arrives by 10 PM.",
        sampleDurationSeconds = 16,
        sampleLongestPauseMs = 1_400L,
    ),
    SALES(
        apiValue = "SALES",
        chipTitle = "SALES",
        actionLabel = "CRM Deal Risk",
        careerTrack = CareerTrack.SALES,
        sampleDispatchTranscript = "Logging a deal risk for Acme FinTech India. The Q3 renewal is blocked on InfoSec vendor questionnaire sign-off, next step is getting our security lead on a call with their CISO tomorrow at 11 AM, and please draft a concise follow-up email confirming the slot.",
        sampleDurationSeconds = 17,
        sampleLongestPauseMs = 1_500L,
    ),
    SRE_OPS(
        apiValue = "SRE_OPS",
        chipTitle = "SRE_OPS",
        actionLabel = "P1 Incident",
        careerTrack = CareerTrack.TECH,
        sampleDispatchTranscript = "Filing a P1 incident on checkout-upi-gateway. Payment authorization error rate spiked to 18 percent across Mumbai and Bengaluru after the 11:30 deploy. Owner is Priya Nair on payments SRE, and draft a concise status update saying rollback is in progress.",
        sampleDurationSeconds = 16,
        sampleLongestPauseMs = 1_200L,
    ),
}

/**
 * Realistic example utterances available in the quiet "? Examples" Action Ops sheet.
 */
data class OpsExampleUtterance(
    val id: String,
    val workflowTitle: String,
    val utterance: String,
    val durationSeconds: Int,
    val longestPauseMs: Long,
) {
    companion object {
        val CATALOG: List<OpsExampleUtterance> = listOf(
            OpsExampleUtterance(
                id = "example_sla",
                workflowTitle = "SLA Escalation",
                utterance = OpsTrack.LOGISTICS.sampleDispatchTranscript,
                durationSeconds = OpsTrack.LOGISTICS.sampleDurationSeconds,
                longestPauseMs = OpsTrack.LOGISTICS.sampleLongestPauseMs,
            ),
            OpsExampleUtterance(
                id = "example_crm",
                workflowTitle = "CRM Deal Risk",
                utterance = OpsTrack.SALES.sampleDispatchTranscript,
                durationSeconds = OpsTrack.SALES.sampleDurationSeconds,
                longestPauseMs = OpsTrack.SALES.sampleLongestPauseMs,
            ),
            OpsExampleUtterance(
                id = "example_p1",
                workflowTitle = "P1 Incident",
                utterance = OpsTrack.SRE_OPS.sampleDispatchTranscript,
                durationSeconds = OpsTrack.SRE_OPS.sampleDurationSeconds,
                longestPauseMs = OpsTrack.SRE_OPS.sampleLongestPauseMs,
            ),
            OpsExampleUtterance(
                id = "example_stakeholder",
                workflowTitle = "Stakeholder Update",
                utterance = "Quick stakeholder update for Product Leadership and Clinic Ops on the South Asia onboarding launch. Urgency is medium, follow up tomorrow at 10 AM, and draft an update that Phase 1 went live across 14 clinics with zero booking failures.",
                durationSeconds = 15,
                longestPauseMs = 1_100L,
            ),
        )
    }
}

/**
 * Response returned by `POST /ops/propose`.
 */
sealed interface OpsProposalResult {
    data class AwaitingConfirmation(
        val sessionId: String,
        val approvalId: String,
        val toolName: String,
        val riskTier: String,
        val proposedArgs: Map<String, Any>,
        val agentNote: String,
    ) : OpsProposalResult

    data class NoAction(
        val message: String,
    ) : OpsProposalResult
}

/**
 * Response returned by `POST /ops/confirm`.
 */
sealed interface OpsExecutionResult {
    data class Executed(
        val auditId: String,
        val toolName: String,
        val finalPayload: Map<String, Any>,
        val summary: String,
        val polishedDispatch: String = "",
    ) : OpsExecutionResult

    data class Rejected(
        val toolName: String,
        val summary: String,
    ) : OpsExecutionResult
}

/**
 * Immutable UI state governing Action Ops auto-routing, human gate, and execution receipt.
 */
data class OpsUiState(
    val selectedOpsTrack: OpsTrack = OpsTrack.LOGISTICS,
    val proposalResult: OpsProposalResult? = null,
    val executionResult: OpsExecutionResult? = null,
    val isProposing: Boolean = false,
    val isExecuting: Boolean = false,
    val opsErrorMessage: String? = null,
) {
    val activeSampleDurationSeconds: Int
        get() = selectedOpsTrack.sampleDurationSeconds.coerceAtLeast(AppConfig.MIN_EFFECTIVE_SPEECH_SECONDS)
}
