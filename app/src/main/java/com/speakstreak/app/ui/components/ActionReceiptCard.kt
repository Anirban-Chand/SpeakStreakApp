package com.speakstreak.app.ui.components

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.speakstreak.app.model.OpsExecutionResult
import com.speakstreak.app.ui.theme.SpatialButtonVariant
import com.speakstreak.app.ui.theme.SpatialGlassCard
import com.speakstreak.app.ui.theme.SpeakStreakTheme
import com.speakstreak.app.ui.theme.Tactile3DButton

private val RECEIPT_MESSAGE_KEYS = setOf(
    "polished_dispatch",
    "client_eta_msg",
    "followup_draft",
    "status_update",
)

/**
 * Verified execution receipt card rendered immediately after `POST /ops/confirm` succeeds,
 * with Copy button + 1-tap Share / Email / Calendar Follow-Up connectors (zero OAuth).
 */
@Composable
fun ActionReceiptCard(
    result: OpsExecutionResult,
    onNewDispatch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spatial = SpeakStreakTheme.spatial
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val roomCorner = 12.dp

    when (result) {
        is OpsExecutionResult.Executed -> {
            val (badgeTint, badgeBg) = auditBadgeColors(result.auditId, spatial.isDark)
            val dispatchMessage = remember(result.auditId, result.polishedDispatch, result.finalPayload) {
                result.polishedDispatch.ifBlank {
                    RECEIPT_MESSAGE_KEYS.firstNotNullOfOrNull { key ->
                        result.finalPayload[key]?.toString()?.takeIf { it.isNotBlank() }
                    }.orEmpty()
                }
            }
            val structuredEntries = remember(result.auditId, result.finalPayload) {
                result.finalPayload.entries.filter { (key, _) -> key !in RECEIPT_MESSAGE_KEYS }
            }
            val derivedSubject = remember(result.auditId, result.toolName, result.finalPayload) {
                deriveDispatchSubject(result)
            }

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
                                text = "Action Confirmed",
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

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = result.summary,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = spatial.textPrimary,
                )

                if (structuredEntries.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(roomCorner))
                            .background(spatial.elevatedSurface)
                            .border(
                                width = 1.dp,
                                brush = Brush.verticalGradient(colors = listOf(spatial.borderTop, spatial.borderBottom)),
                                shape = RoundedCornerShape(roomCorner),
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
                        structuredEntries.forEach { (key, value) ->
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

                if (dispatchMessage.isNotBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(roomCorner))
                            .background(spatial.elevatedSurface)
                            .border(1.dp, spatial.borderTop, RoundedCornerShape(roomCorner))
                            .padding(start = 12.dp, top = 8.dp, end = 6.dp, bottom = 12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "OUTGOING DISPATCH",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = spatial.emerald,
                            )
                            IconButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(dispatchMessage))
                                    Toast.makeText(context, "Dispatch copied", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("receipt_copy_dispatch_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copy dispatch message",
                                    tint = spatial.textSecondary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Text(
                            text = dispatchMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = spatial.textPrimary,
                            modifier = Modifier.padding(end = 6.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Persisted Firestore verification line matching web /dashboard
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(roomCorner))
                        .background(spatial.emerald.copy(alpha = 0.12f))
                        .border(1.dp, spatial.emerald.copy(alpha = 0.30f), RoundedCornerShape(roomCorner))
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
                        text = "Logged \u00b7 Firestore asia-south1",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = spatial.emerald,
                    )
                }

                // 3-Button Zero-OAuth External Dispatch Row: Share | Email | Follow-Up
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val sharePayload = dispatchMessage.ifBlank { result.summary }
                    ReceiptConnectorButton(
                        icon = Icons.Filled.Share,
                        label = "Share",
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, derivedSubject)
                                putExtra(Intent.EXTRA_TEXT, sharePayload)
                            }
                            launchIntentSafely(
                                context = context,
                                intent = Intent.createChooser(sendIntent, "Share dispatch"),
                                fallbackMessage = "No app available to share this message.",
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("receipt_share_button"),
                    )

                    ReceiptConnectorButton(
                        icon = Icons.Filled.Email,
                        label = "Email",
                        onClick = {
                            val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:")
                                putExtra(Intent.EXTRA_SUBJECT, derivedSubject)
                                putExtra(Intent.EXTRA_TEXT, sharePayload)
                            }
                            launchIntentSafely(
                                context = context,
                                intent = emailIntent,
                                fallbackMessage = "No email client configured on this device.",
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("receipt_email_button"),
                    )

                    ReceiptConnectorButton(
                        icon = Icons.Filled.CalendarMonth,
                        label = "Follow-Up",
                        onClick = {
                            val now = System.currentTimeMillis()
                            val startMs = now + 24L * 60L * 60L * 1000L
                            val calendarIntent = Intent(Intent.ACTION_INSERT).apply {
                                data = CalendarContract.Events.CONTENT_URI
                                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMs)
                                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, startMs + 30L * 60L * 1000L)
                                putExtra(CalendarContract.Events.TITLE, "[SpeakStreak] $derivedSubject")
                                putExtra(
                                    CalendarContract.Events.DESCRIPTION,
                                    "$sharePayload\n\nAudit ID: ${result.auditId}",
                                )
                            }
                            launchIntentSafely(
                                context = context,
                                intent = calendarIntent,
                                fallbackMessage = "No calendar app available on this device.",
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("receipt_followup_button"),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Tactile3DButton(
                    onClick = onNewDispatch,
                    variant = SpatialButtonVariant.PRIMARY,
                    cornerRadius = roomCorner,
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
                    cornerRadius = roomCorner,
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
private fun ReceiptConnectorButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spatial = SpeakStreakTheme.spatial
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, spatial.borderTop),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = spatial.elevatedSurface,
            contentColor = spatial.textPrimary,
        ),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
        modifier = modifier.height(42.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = spatial.emerald,
            modifier = Modifier.size(15.dp),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
            tint = spatial.emerald,
            modifier = Modifier.size(22.dp),
        )
    }
}

private fun deriveDispatchSubject(result: OpsExecutionResult.Executed): String {
    val p = result.finalPayload
    val subject = p["subject"]?.toString()?.takeIf { it.isNotBlank() }
    val orderId = p["order_id"]?.toString()?.takeIf { it.isNotBlank() }
    val account = p["account_name"]?.toString()?.takeIf { it.isNotBlank() }
    val service = p["service"]?.toString()?.takeIf { it.isNotBlank() }
    return when {
        subject != null -> "$subject (${result.auditId})"
        orderId != null -> "SLA Update: $orderId (${result.auditId})"
        account != null -> "Account Update: $account (${result.auditId})"
        service != null -> "Incident Update: $service (${result.auditId})"
        else -> "${formatOpsFieldLabel(result.toolName)} (${result.auditId})"
    }
}

private fun launchIntentSafely(
    context: android.content.Context,
    intent: Intent,
    fallbackMessage: String,
) {
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, fallbackMessage, Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {
        Toast.makeText(context, fallbackMessage, Toast.LENGTH_SHORT).show()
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
        upper.startsWith("UPD-") -> if (isDark) {
            Color(0xFF93C5FD) to Color(0x2638BDF8)
        } else {
            Color(0xFF1D4ED8) to Color(0xFFDBEAFE)
        }
        else -> if (isDark) {
            Color(0xFF6EE7B7) to Color(0x2610B981)
        } else {
            Color(0xFF0B6B4F) to Color(0xFFD9F3E9)
        }
    }
}
