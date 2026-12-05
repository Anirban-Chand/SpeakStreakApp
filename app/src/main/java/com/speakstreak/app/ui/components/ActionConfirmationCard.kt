package com.speakstreak.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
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
import com.speakstreak.app.ui.theme.SpeakStreakTheme

/**
 * Elevated human-in-the-loop governance card rendered when `/ops/propose` returns
 * `AWAITING_CONFIRMATION`. Lets the operator review/edit arguments and Approve or Reject.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActionConfirmationCard(
    proposal: OpsProposalResult.AwaitingConfirmation,
    isExecuting: Boolean,
    errorMessage: String?,
    onApprove: (Map<String, String>) -> Unit,
    onReject: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = SpeakStreakTheme.extendedColors
    val isHighRisk = proposal.riskTier.equals("HIGH", ignoreCase = true)
    val riskColor = if (isHighRisk) ext.coralRed else ext.streakOrange

    val editableValues = remember(proposal.sessionId, proposal.approvalId) {
        mutableStateMapOf<String, String>().apply {
            proposal.proposedArgs.forEach { (key, value) ->
                put(key, value.toString())
            }
        }
    }

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 2.dp,
                color = riskColor.copy(alpha = 0.65f),
                shape = RoundedCornerShape(20.dp),
            )
            .testTag("action_confirmation_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = ext.cardFace),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header row: Risk tier pill, formatted tool name badge, ADK Gate label
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(riskColor.copy(alpha = 0.18f))
                        .border(1.dp, riskColor, RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "${proposal.riskTier.uppercase()} RISK",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = riskColor,
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(ext.skyBlue.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = proposal.toolName,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = ext.skyBlue,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    tint = riskColor,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "ADK Gate \u00b7 Awaiting Approval",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            if (proposal.agentNote.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ext.surfaceElevated)
                        .padding(12.dp),
                ) {
                    Text(
                        text = proposal.agentNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Editable fields for every proposed_args key/value
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                proposal.proposedArgs.entries.forEach { (key, originalValue) ->
                    val isNumericField = originalValue is Int ||
                        originalValue is Long ||
                        key == "delay_hours"
                    val isLongText = key.contains("msg", ignoreCase = true) ||
                        key.contains("draft", ignoreCase = true) ||
                        key.contains("update", ignoreCase = true) ||
                        key.contains("impact", ignoreCase = true)

                    OutlinedTextField(
                        value = editableValues[key] ?: "",
                        onValueChange = { updated -> editableValues[key] = updated },
                        enabled = !isExecuting,
                        label = {
                            Text(
                                text = formatOpsFieldLabel(key),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        },
                        singleLine = !isLongText,
                        minLines = if (isLongText) 2 else 1,
                        maxLines = if (isLongText) 4 else 1,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (isNumericField) KeyboardType.Number else KeyboardType.Text,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ext.skyBlue,
                            unfocusedBorderColor = ext.cardLip,
                            focusedContainerColor = ext.surfaceElevated,
                            unfocusedContainerColor = ext.surfaceElevated,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ops_field_$key"),
                    )
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = ext.coralRed,
                )
            }

            // Action row: Approve & Execute + Reject
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onReject,
                    enabled = !isExecuting,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(2.dp, ext.cardLip),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    modifier = Modifier
                        .weight(0.38f)
                        .height(54.dp)
                        .testTag("ops_reject_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Reject",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    )
                }

                Duo3DButton(
                    onClick = { onApprove(editableValues.toMap()) },
                    enabled = !isExecuting,
                    style = DuoButtonStyle.GREEN,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                    modifier = Modifier
                        .weight(0.62f)
                        .testTag("ops_approve_execute_button"),
                ) {
                    if (isExecuting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.5.dp,
                            color = Color.White,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "EXECUTING...")
                    } else {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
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
 * Clean info card displayed when `/ops/propose` returns `NO_ACTION`.
 */
@Composable
fun ActionNoActionCard(
    message: String,
    onRespeak: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = SpeakStreakTheme.extendedColors

    Duo3DCard(
        containerColor = ext.cardFace,
        borderColor = ext.skyBlue,
        modifier = modifier
            .fillMaxWidth()
            .testTag("action_no_action_card"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = ext.skyBlue,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = "No Action Triggered",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(12.dp))

        Duo3DButton(
            onClick = onRespeak,
            style = DuoButtonStyle.BLUE,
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
