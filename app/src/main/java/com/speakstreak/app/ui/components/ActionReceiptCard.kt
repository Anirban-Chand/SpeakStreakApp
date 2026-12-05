package com.speakstreak.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.speakstreak.app.model.OpsActionRecord
import com.speakstreak.app.model.OpsExecutionResult
import com.speakstreak.app.ui.theme.SpatialButtonVariant
import com.speakstreak.app.ui.theme.SpatialGlassCard
import com.speakstreak.app.ui.theme.SpeakStreakTheme
import com.speakstreak.app.ui.theme.Tactile3DButton

/**
 * Verified execution receipt card rendered after `POST /ops/execute` completes.
 */
@Composable
fun ActionReceiptCard(
    result: OpsExecutionResult,
    onNewDispatch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spatial = SpeakStreakTheme.spatial

    when (result) {
        is OpsExecutionResult.Executed -> {
            val (badgeTint, badgeBg) = auditBadgeColors(result.auditId, spatial.isDark)

            SpatialGlassCard(
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("action_receipt_executed_card"),
                contentPadding = PaddingValues(18.dp),
                accentBorderTint = spatial.emerald,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AnimatedEmeraldCheckBadge()
                        Column {
                            Text(
                                text = "Action Executed",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = spatial.emerald,
                            )
                            Text(
                                text = result.toolName,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = spatial.textSecondary,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(badgeBg)
                            .border(1.dp, badgeTint.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("receipt_audit_id_badge"),
                    ) {
                        Text(
                            text = result.auditId.ifBlank { "EXECUTED" },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = badgeTint,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = result.summary,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = spatial.textPrimary,
                )

                if (result.finalPayload.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(spatial.elevatedSurface)
                            .border(
                                width = 1.dp,
                                brush = Brush.verticalGradient(colors = listOf(spatial.borderTop, spatial.borderBottom)),
                                shape = RoundedCornerShape(12.dp),
                            )
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "GOVERNED PAYLOAD",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = spatial.emerald,
                        )
                        result.finalPayload.forEach { (key, value) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "${formatOpsFieldLabel(key)}:",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = spatial.textSecondary,
                                )
                                Text(
                                    text = value.toString(),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    color = spatial.textPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Persisted Firestore verification footer matching Cloud Run /dashboard
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(spatial.emerald.copy(alpha = 0.12f))
                        .border(1.dp, spatial.emerald.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(spatial.emerald),
                    )
                    Text(
                        text = "Persisted \u00b7 Firestore asia-south1",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = spatial.emerald,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Tactile3DButton(
                    onClick = onNewDispatch,
                    variant = SpatialButtonVariant.PRIMARY,
                    cornerRadius = 12.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ops_new_dispatch_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddCircleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "New Dispatch")
                }
            }
        }

        is OpsExecutionResult.Rejected -> {
            SpatialGlassCard(
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("action_receipt_rejected_card"),
                contentPadding = PaddingValues(18.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Block,
                        contentDescription = null,
                        tint = spatial.textSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Action Cancelled",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = spatial.textPrimary,
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = result.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = spatial.textSecondary,
                )

                Spacer(modifier = Modifier.height(14.dp))

                Tactile3DButton(
                    onClick = onNewDispatch,
                    variant = SpatialButtonVariant.NEUTRAL,
                    cornerRadius = 12.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ops_new_dispatch_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddCircleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "New Dispatch")
                }
            }
        }
    }
}

@Composable
private fun AnimatedEmeraldCheckBadge() {
    val spatial = SpeakStreakTheme.spatial
    val infinite = rememberInfiniteTransition(label = "receipt_check_ring")
    val ringPulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "receipt_ring_pulse",
    )

    Box(
        modifier = Modifier.size(34.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension * (0.36f + ringPulse * 0.14f)
            val alpha = ((1f - ringPulse) * 0.6f).coerceIn(0f, 1f)
            drawCircle(
                color = spatial.emeraldHighlight.copy(alpha = alpha),
                radius = radius,
                style = Stroke(width = 1.6.dp.toPx()),
            )
        }
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = spatial.emeraldHighlight,
            modifier = Modifier.size(22.dp),
        )
    }
}

/**
 * Collapsible Firestore audit feed pulling live records from `GET /ops/actions`.
 */
@Composable
fun RecentOpsAuditLogSection(
    expanded: Boolean,
    actions: List<OpsActionRecord>,
    isLoading: Boolean,
    errorMessage: String?,
    onToggleExpand: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spatial = SpeakStreakTheme.spatial

    SpatialGlassCard(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("recent_ops_audit_log_card"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = null,
                    tint = spatial.emerald,
                    modifier = Modifier.size(20.dp),
                )
                Column {
                    Text(
                        text = "Recent Ops Audit Log",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = spatial.textPrimary,
                    )
                    Text(
                        text = if (actions.isEmpty()) {
                            "Tap to inspect live Firestore ops_actions"
                        } else {
                            "${actions.size} persisted records"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = spatial.textSecondary,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onRefresh,
                    enabled = !isLoading,
                    modifier = Modifier.testTag("ops_refresh_audit_button"),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = spatial.emeraldHighlight,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh audit log",
                            tint = spatial.emeraldHighlight,
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = spatial.textSecondary,
                )
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HorizontalDivider(color = spatial.borderBottom)

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.labelMedium,
                        color = spatial.riskHighHighlight,
                    )
                } else if (actions.isEmpty() && !isLoading) {
                    Text(
                        text = "No Firestore ops_actions recorded yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = spatial.textSecondary,
                    )
                } else {
                    actions.forEach { record ->
                        AuditRecordRow(record = record)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AuditRecordRow(record: OpsActionRecord) {
    val spatial = SpeakStreakTheme.spatial
    val isHighRisk = record.riskTier.equals("HIGH", ignoreCase = true)
    val riskColor = if (isHighRisk) spatial.riskHigh else spatial.riskMedium
    val (badgeTint, badgeBg) = auditBadgeColors(record.auditId, spatial.isDark)
    val previewSummary = record.payload.entries
        .take(3)
        .joinToString(" \u00b7 ") { (k, v) -> "$k=$v" }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(spatial.elevatedSurface)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(colors = listOf(spatial.borderTop, spatial.borderBottom)),
                shape = RoundedCornerShape(12.dp),
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(badgeBg)
                    .border(1.dp, badgeTint.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(
                    text = record.auditId,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = badgeTint,
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(riskColor.copy(alpha = 0.15f))
                    .border(1.dp, riskColor.copy(alpha = 0.4f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(
                    text = record.riskTier,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = riskColor,
                )
            }

            Text(
                text = record.toolName,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = spatial.emeraldHighlight,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
        }

        if (previewSummary.isNotBlank()) {
            Text(
                text = previewSummary,
                style = MaterialTheme.typography.bodySmall,
                color = spatial.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Text(
            text = "${record.status} \u00b7 ${record.speakerId} \u00b7 ${record.createdAt}",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            color = spatial.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun auditBadgeColors(auditId: String, isDark: Boolean): Pair<Color, Color> {
    val upper = auditId.uppercase()
    return when {
        upper.startsWith("CRM-") -> if (isDark) {
            Color(0xFFFCD34D) to Color(0x26F59E0B)
        } else {
            Color(0xFF9A5B06) to Color(0xFFFEF3DC)
        }
        upper.startsWith("INC-") -> if (isDark) {
            Color(0xFFDDD6FE) to Color(0x26A78BFA)
        } else {
            Color(0xFF5B21B6) to Color(0xFFEDE9FE)
        }
        else -> if (isDark) {
            Color(0xFF6EE7B7) to Color(0x2610B981)
        } else {
            Color(0xFF0B6B4F) to Color(0xFFD9F3E9)
        }
    }
}
