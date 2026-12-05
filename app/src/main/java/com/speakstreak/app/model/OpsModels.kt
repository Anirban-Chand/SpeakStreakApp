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
 * Frontline operational tracks supported by the SpeakStreak Action Ops ADK backend.
 *
 * @property apiValue Wire value expected by `POST /ops/propose` (`track`).
 * @property chipTitle Short chip title rendered in the Action Ops track bar.
 * @property actionLabel Human-readable action type subtitle.
 * @property careerTrack Corresponding CareerTrack used for on-device en-IN STT domain biasing.
 * @property sampleDispatchTranscript Realistic spoken voice dispatch sample for no-mic demos.
 * @property sampleDurationSeconds Calibrated speaking duration (s) for sample dispatch telemetry.
 * @property sampleLongestPauseMs Calibrated hesitation pause (ms) for sample dispatch telemetry.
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
        sampleDispatchTranscript = "Uh quick dispatch update from Bhiwandi hub, order ORD-8492 is delayed by around 6 hours due to highway fog near Pune. This is high severity because client delivery misses the 4 PM SLA, so please send them a polite ETA update that the truck reaches by 10 PM.",
        sampleDurationSeconds = 16,
        sampleLongestPauseMs = 1_400L,
    ),
    SALES(
        apiValue = "SALES",
        chipTitle = "SALES",
        actionLabel = "CRM Deal Risk",
        careerTrack = CareerTrack.SALES,
        sampleDispatchTranscript = "Hey logging a deal risk for Acme FinTech India. The Q3 renewal is basically blocked on InfoSec vendor questionnaire sign-off, next step is getting our security lead on a call with their CISO tomorrow at 11 AM, and please draft a crisp follow-up email confirming the slot.",
        sampleDurationSeconds = 17,
        sampleLongestPauseMs = 1_500L,
    ),
    SRE_OPS(
        apiValue = "SRE_OPS",
        chipTitle = "SRE_OPS",
        actionLabel = "P1 Incident",
        careerTrack = CareerTrack.TECH,
        sampleDispatchTranscript = "Filing a P1 incident on checkout-upi-gateway. Payment authorization error rate spiked to 18 percent across Mumbai and Bengaluru after the 11:30 deploy. Owner is Priya Nair on payments SRE, and draft a concise executive status update saying rollback is in progress.",
        sampleDurationSeconds = 16,
        sampleLongestPauseMs = 1_200L,
    ),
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
 * Response returned by `POST /ops/execute`.
 */
sealed interface OpsExecutionResult {
    data class Executed(
        val auditId: String,
        val toolName: String,
        val finalPayload: Map<String, Any>,
        val summary: String,
    ) : OpsExecutionResult

    data class Rejected(
        val toolName: String,
        val summary: String,
    ) : OpsExecutionResult
}

/**
 * Persisted Firestore audit record returned by `GET /ops/actions`.
 */
data class OpsActionRecord(
    val auditId: String,
    val toolName: String,
    val riskTier: String,
    val status: String,
    val payload: Map<String, Any>,
    val speakerId: String,
    val telemetry: Map<String, Any>,
    val createdAt: String,
)

/**
 * Immutable UI state governing Action Ops dispatches, confirmation gate, receipt, and audit log.
 */
data class OpsUiState(
    val selectedOpsTrack: OpsTrack = OpsTrack.LOGISTICS,
    val proposalResult: OpsProposalResult? = null,
    val executionResult: OpsExecutionResult? = null,
    val isProposing: Boolean = false,
    val isExecuting: Boolean = false,
    val opsErrorMessage: String? = null,
    val recentActions: List<OpsActionRecord> = emptyList(),
    val isLoadingActions: Boolean = false,
    val actionsErrorMessage: String? = null,
    val isAuditLogExpanded: Boolean = false,
) {
    val activeSampleDurationSeconds: Int
        get() = selectedOpsTrack.sampleDurationSeconds.coerceAtLeast(AppConfig.MIN_EFFECTIVE_SPEECH_SECONDS)
}
