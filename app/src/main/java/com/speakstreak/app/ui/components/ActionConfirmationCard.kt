package com.speakstreak.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.speakstreak.app.model.OpsProposalResult
import com.speakstreak.app.ui.theme.SpatialButtonVariant
import com.speakstreak.app.ui.theme.SpatialGlassCard
import com.speakstreak.app.ui.theme.SpeakStreakTheme
import com.speakstreak.app.ui.theme.Tactile3DButton

private val OUTBOUND_MESSAGE_KEYS = setOf(
    "polished_dispatch",
    "client_eta_msg",
    "followup_draft",
    "status_update",
)

/**
 * High-trust Action Ops human-in-the-loop governance card rendered when `/ops/propose` returns
 * `AWAITING_CONFIRMATION`. Separates structured parameters from the multi-line editable
 * `polished_dispatch` message synced back to `/ops/confirm`.
 */
@Composable
fun ActionConfirmationCard(
    proposal: OpsProposalResult.AwaitingConfirmation,
    isExecuting: Boolean,
    errorMessage: String?,
    onApprove: (editedArgs: Map<String, String>, polishedDispatch: String) -> Unit,
    onReject: () -> Unit,
    modifier: Modifier = Modifier,
    spokenTranscript: String = "",
) {
    val spatial = SpeakStreakTheme.spatial
    val riskUpper = proposal.riskTier.uppercase()
    val riskColor = when (riskUpper) {
        "HIGH" -> spatial.riskHigh
        "LOW" -> spatial.emerald
        else -> spatial.riskMedium
    }
    val riskPillTextColor = if (riskUpper == "LOW") {
        spatial.onEmerald
    } else if (spatial.isDark) {
        Color(0xFF0A1214)
    } else {
        Color.White
    }
    val roomCorner = 12.dp

    val structuredEntries = remember(proposal.sessionId, proposal.approvalId) {
        proposal.proposedArgs.entries.filter { (key, _) -> key !in OUTBOUND_MESSAGE_KEYS }
    }
    val messageKey = remember(proposal.sessionId, proposal.approvalId) {
        OUTBOUND_MESSAGE_KEYS.firstOrNull { it in proposal.proposedArgs }
    }
    val initialDispatch = remember(proposal.sessionId, proposal.approvalId) {
        val raw = messageKey?.let { proposal.proposedArgs[it]?.toString() }.orEmpty()
        raw.ifBlank { proposal.proposedArgs["polished_dispatch"]?.toString().orEmpty() }
    }

    val editableValues = remember(proposal.sessionId, proposal.approvalId) {
        mutableStateMapOf<String, String>().apply {
            structuredEntries.forEach { (key, value) ->
                put(key, value.toString())
            }
        }
    }
    var polishedDispatchDraft by remember(proposal.sessionId, proposal.approvalId) {
        mutableStateOf(initialDispatch)
    }

    SpatialGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("action_confirmation_card"),
        contentPadding = PaddingValues(0.dp),
        accentBorderTint = riskColor,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(riskColor),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (spokenTranscript.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(roomCorner))
                        .background(spatial.elevatedSurface)
                        .border(1.dp, spatial.borderBottom, RoundedCornerShape(roomCorner))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "YOU SAID",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = spatial.textSecondary,
                    )
                    Text(
                        text = "\"$spokenTranscript\"",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = spatial.textPrimary,
                    )
                }
            }

            // Header: ADK HUMAN GATE + tool title + solid HIGH / MEDIUM / LOW risk pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = riskColor,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "ADK HUMAN GATE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = spatial.textSecondary,
                        )
                    }
                    Text(
                        text = proposal.toolName,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = spatial.textPrimary,
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(riskColor)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .testTag("ops_risk_tier_pill"),
                ) {
                    Text(
                        text = riskUpper,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = riskPillTextColor,
                    )
                }
            }

            if (proposal.agentNote.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(roomCorner))
                        .background(spatial.elevatedSurface)
                        .border(1.dp, spatial.borderBottom, RoundedCornerShape(roomCorner))
                        .padding(12.dp),
                ) {
                    Text(
                        text = proposal.agentNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = spatial.textSecondary,
                    )
                }
            }

            // Structured parameter fields (monospace on IDs/numbers)
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                structuredEntries.forEach { (key, originalValue) ->
                    val isNumericField = originalValue is Int ||
                        originalValue is Long ||
                        key == "delay_hours"
                    val isIdOrNumeric = isNumericField ||
                        key.contains("id", ignoreCase = true) ||
                        key.contains("urgency", ignoreCase = true) ||
                        key.contains("severity", ignoreCase = true) ||
                        key.contains("hours", ignoreCase = true)

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = formatOpsFieldLabel(key),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = spatial.textSecondary,
                        )

                        OutlinedTextField(
                            value = editableValues[key] ?: "",
                            onValueChange = { updated -> editableValues[key] = updated },
                            enabled = !isExecuting,
                            singleLine = true,
                            textStyle = if (isIdOrNumeric) {
                                MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                )
                            } else {
                                MaterialTheme.typography.bodyMedium
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (isNumericField) KeyboardType.Number else KeyboardType.Text,
                            ),
                            shape = RoundedCornerShape(roomCorner),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = spatial.emerald,
                                unfocusedBorderColor = spatial.borderTop,
                                focusedContainerColor = spatial.elevatedSurface,
                                unfocusedContainerColor = spatial.elevatedSurface,
                                disabledContainerColor = spatial.elevatedSurface,
                                focusedTextColor = spatial.textPrimary,
                                unfocusedTextColor = spatial.textPrimary,
                                disabledTextColor = spatial.textSecondary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ops_field_$key"),
                        )
                    }
                }
            }

            // Editable Outgoing Message (polished_dispatch) synced to /ops/confirm + receipt
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Outgoing Dispatch (polished_dispatch)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = spatial.textPrimary,
                    )
                    Text(
                        text = "Editable",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = spatial.emerald,
                    )
                }

                OutlinedTextField(
                    value = polishedDispatchDraft,
                    onValueChange = { polishedDispatchDraft = it },
                    enabled = !isExecuting,
                    singleLine = false,
                    minLines = 3,
                    maxLines = 6,
                    placeholder = {
                        Text(
                            text = "Edit outgoing message before confirming...",
                            style = MaterialTheme.typography.bodySmall,
                            color = spatial.textSecondary,
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyMedium,
                    shape = RoundedCornerShape(roomCorner),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = spatial.emerald,
                        unfocusedBorderColor = spatial.borderTop,
                        focusedContainerColor = spatial.elevatedSurface,
                        unfocusedContainerColor = spatial.elevatedSurface,
                        disabledContainerColor = spatial.elevatedSurface,
                        focusedTextColor = spatial.textPrimary,
                        unfocusedTextColor = spatial.textPrimary,
                        disabledTextColor = spatial.textSecondary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ops_field_polished_dispatch"),
                )
            }

            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = spatial.riskHigh,
                )
            }

            // Bottom row: Reject + Approve & Execute
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onReject,
                    enabled = !isExecuting,
                    shape = RoundedCornerShape(roomCorner),
                    border = BorderStroke(1.dp, spatial.borderTop),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = spatial.textPrimary,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                    modifier = Modifier
                        .weight(0.36f)
                        .height(52.dp)
                        .testTag("ops_reject_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Reject",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }

                Tactile3DButton(
                    onClick = {
                        val combinedArgs = LinkedHashMap<String, String>(editableValues)
                        val trimmedDispatch = polishedDispatchDraft.trim()
                        if (messageKey != null && trimmedDispatch.isNotEmpty()) {
                            combinedArgs[messageKey] = trimmedDispatch
                        }
                        onApprove(combinedArgs, trimmedDispatch)
                    },
                    enabled = !isExecuting,
                    variant = SpatialButtonVariant.PRIMARY,
                    cornerRadius = roomCorner,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 13.dp),
                    modifier = Modifier
                        .weight(0.64f)
                        .testTag("ops_approve_execute_button"),
                ) {
                    if (isExecuting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.5.dp,
                            color = spatial.onEmerald,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "CONFIRMING...")
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Approve & Execute")
                    }
                }
            }
        }
    }
}

/**
 * Clean 12.dp info card displayed when `/ops/propose` returns `NO_ACTION`.
 */
@Composable
fun ActionNoActionCard(
    message: String,
    onRespeak: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spatial = SpeakStreakTheme.spatial

    SpatialGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("action_no_action_card"),
        contentPadding = PaddingValues(18.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = spatial.emerald,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = "No Action Triggered",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = spatial.textPrimary,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = spatial.textSecondary,
        )

        Spacer(modifier = Modifier.height(14.dp))

        Tactile3DButton(
            onClick = onRespeak,
            variant = SpatialButtonVariant.NEUTRAL,
            cornerRadius = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ops_respeak_button"),
        ) {
            Icon(
                imageVector = Icons.Filled.Mic,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Re-speak Dispatch")
        }
    }
}

internal fun formatOpsFieldLabel(rawKey: String): String =
    rawKey.split("_")
        .filter { it.isNotBlank() }
        .joinToString(" ") { part ->
            part.replaceFirstChar { ch -> ch.uppercaseChar() }
        }
