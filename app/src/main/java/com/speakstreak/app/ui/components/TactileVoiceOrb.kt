package com.speakstreak.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.speakstreak.app.speech.SpeechCaptureState
import com.speakstreak.app.speech.SpeechModelState
import com.speakstreak.app.ui.theme.SpatialGlassCard
import com.speakstreak.app.ui.theme.SpeakStreakTheme
import java.util.Locale

/**
 * Sculpted 3D Voice Capture Orb card replacing the legacy timer/FAB deck.
 * Features a centerpiece 84.dp 3D sphere with dual RMS-reactive radial ripples, frosted live
 * transcript caption strip, and a low-profile sample trigger pill.
 */
@Composable
fun TactileVoiceOrbCard(
    isRecording: Boolean,
    remainingSeconds: Int,
    captureState: SpeechCaptureState,
    speechModelState: SpeechModelState,
    liveSpeechEnergy: Float,
    liveTranscript: String,
    isSampleLoaded: Boolean,
    samplePillLabel: String,
    onToggleMic: () -> Unit,
    onTriggerSample: () -> Unit,
    modifier: Modifier = Modifier,
    showSamplePill: Boolean = true,
) {
    val spatial = SpeakStreakTheme.spatial
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressOffset by animateDpAsState(
        targetValue = if (isPressed) 4.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "voice_orb_press",
    )

    val infinite = rememberInfiniteTransition(label = "voice_orb_ripples")
    val ripplePrimary by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orb_ripple_primary",
    )
    val rippleSecondary by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 1_400,
                delayMillis = 650,
                easing = FastOutSlowInEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orb_ripple_secondary",
    )
    val smoothedEnergy by animateFloatAsState(
        targetValue = liveSpeechEnergy.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "orb_live_energy",
    )

    val liveCyan = Color(0xFF06B6D4)
    val orbCoreColor by animateColorAsState(
        targetValue = if (isRecording) {
            spatial.emerald
        } else if (spatial.isDark) {
            Color(0xFF0F172A)
        } else {
            spatial.emerald
        },
        label = "orb_core_color",
    )

    SpatialGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tactile_voice_orb_card"),
        contentPadding = PaddingValues(18.dp),
        accentBorderTint = if (isRecording) spatial.emerald else null,
    ) {
        // Top telemetry status header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OrbCaptureStatusPill(
                captureState = captureState,
                isSampleLoaded = isSampleLoaded,
            )
            OrbModelStatusChip(modelState = speechModelState)
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Centerpiece 84.dp 3D Sculpted Voice Orb + Dual Animated Ripples
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .size(150.dp)
                    .testTag("countdown_timer_ring"),
            ) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = 44.dp.toPx()

                // Ambient under-glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            if (isRecording) {
                                spatial.emerald.copy(alpha = 0.36f + smoothedEnergy * 0.22f)
                            } else {
                                spatial.emerald.copy(alpha = 0.18f)
                            },
                            if (isRecording) liveCyan.copy(alpha = 0.16f) else Color.Transparent,
                            Color.Transparent,
                        ),
                        center = center,
                        radius = size.minDimension * 0.50f,
                    ),
                )

                if (isRecording) {
                    val energyBoost = 1f + smoothedEnergy * 0.35f
                    listOf(
                        ripplePrimary to spatial.emeraldHighlight,
                        rippleSecondary to liveCyan,
                    ).forEach { (phase, ringColor) ->
                        val radius = baseRadius + (26.dp.toPx() * phase * energyBoost)
                        val alpha = ((1f - phase) * (0.55f + smoothedEnergy * 0.3f)).coerceIn(0f, 1f)
                        drawCircle(
                            color = ringColor.copy(alpha = alpha),
                            radius = radius,
                            center = center,
                            style = Stroke(width = 2.5.dp.toPx()),
                        )
                    }
                }
            }

            // Physical 3D 84.dp Sphere
            Box(
                modifier = Modifier
                    .size(width = 84.dp, height = 88.dp)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleMic()
                        },
                    )
                    .testTag("record_mic_button"),
            ) {
                // Deep bottom bevel / 4dp shadow base
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .offset(y = 4.dp)
                        .clip(CircleShape)
                        .background(spatial.emeraldLip),
                )

                // Always use primary emerald radial sphere with top specular highlight in both Light & Dark rooms
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .offset(y = pressOffset)
                        .shadow(
                            elevation = if (isRecording) 14.dp else 8.dp,
                            shape = CircleShape,
                            ambientColor = spatial.emerald,
                            spotColor = spatial.emerald,
                        )
                        .clip(CircleShape)
                        .background(
                            brush = if (isRecording) {
                                Brush.radialGradient(
                                    colors = listOf(
                                        spatial.emeraldHighlight,
                                        orbCoreColor,
                                        liveCyan.copy(alpha = 0.85f),
                                        spatial.emeraldLip,
                                    ),
                                    center = Offset(28f, 24f),
                                    radius = 120f,
                                )
                            } else {
                                Brush.radialGradient(
                                    colors = listOf(
                                        spatial.emeraldHighlight,
                                        spatial.emerald,
                                        spatial.emeraldLip,
                                    ),
                                    center = Offset(26f, 22f),
                                    radius = 125f,
                                )
                            },
                        )
                        .border(
                            width = 1.2.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.45f),
                                    spatial.emeraldLip,
                                ),
                            ),
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = if (isRecording) {
                            stringResource(R.string.cd_stop_recording)
                        } else {
                            stringResource(R.string.cd_start_recording)
                        },
                        tint = spatial.onEmerald,
                        modifier = Modifier.size(34.dp),
                    )
                }
            }
        }

        // Countdown timer + "Tap to speak" + "Captured on device" + low-profile sample trigger pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = String.format(Locale.US, "00:%02d", remainingSeconds),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (remainingSeconds <= 10 && isRecording) {
                        spatial.riskHighHighlight
                    } else {
                        spatial.textPrimary
                    },
                )
                Column {
                    Text(
                        text = if (isRecording) "Tap to pause" else "Tap to speak",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isRecording) spatial.emeraldHighlight else spatial.textPrimary,
                    )
                    Text(
                        text = "Captured on device",
                        style = MaterialTheme.typography.labelSmall,
                        color = spatial.textSecondary,
                    )
                }
            }

            // Optional low-profile glass sample pill (shown in Practice; demoted to ? Examples sheet in Action Ops)
            if (showSamplePill) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (isSampleLoaded) {
                                spatial.emerald.copy(alpha = 0.16f)
                            } else {
                                spatial.elevatedSurface
                            },
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSampleLoaded) spatial.emeraldHighlight else spatial.borderTop,
                            shape = RoundedCornerShape(999.dp),
                        )
                        .clickable(
                            role = Role.Button,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onTriggerSample()
                            },
                        )
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                        .testTag("sample_speech_pill"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = if (isSampleLoaded) spatial.emeraldHighlight else spatial.textPrimary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = samplePillLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isSampleLoaded) spatial.emeraldHighlight else spatial.textPrimary,
                        maxLines = 1,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Frosted glass live streaming caption strip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(spatial.elevatedSurface.copy(alpha = 0.85f))
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(colors = listOf(spatial.borderTop, spatial.borderBottom)),
                    shape = RoundedCornerShape(12.dp),
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .testTag("voice_orb_caption_strip"),
        ) {
            Text(
                text = liveTranscript.ifBlank {
                    if (isRecording) {
                        "Listening \u00b7 Native OS STT \u00b7 Zero Cloud Audio Storage"
                    } else {
                        "Native OS STT \u00b7 Zero Cloud Audio Storage"
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (liveTranscript.isBlank()) spatial.textSecondary else spatial.textPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun OrbCaptureStatusPill(
    captureState: SpeechCaptureState,
    isSampleLoaded: Boolean,
) {
    val spatial = SpeakStreakTheme.spatial
    val (dotColor, label) = when {
        isSampleLoaded -> spatial.emeraldHighlight to stringResource(R.string.status_sample_loaded)
        captureState == SpeechCaptureState.LISTENING -> spatial.emerald to stringResource(R.string.status_listening)
        captureState == SpeechCaptureState.PAUSED -> spatial.riskMedium to stringResource(R.string.status_paused)
        captureState == SpeechCaptureState.COMPLETED -> spatial.emeraldHighlight to stringResource(R.string.status_completed)
        captureState == SpeechCaptureState.PERMISSION_DENIED -> spatial.riskHigh to stringResource(R.string.status_permission_needed)
        captureState == SpeechCaptureState.RECOGNIZER_UNAVAILABLE -> spatial.riskMedium to stringResource(R.string.status_recognizer_unavailable)
        captureState == SpeechCaptureState.NO_SPEECH_DETECTED -> spatial.riskMedium to stringResource(R.string.status_no_speech_detected)
        else -> spatial.textSecondary to stringResource(R.string.status_ready)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = spatial.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun OrbModelStatusChip(modelState: SpeechModelState) {
    val spatial = SpeakStreakTheme.spatial
    val label = when (modelState) {
        SpeechModelState.Ready -> "Native OS STT"
        SpeechModelState.Installed -> "Native OS STT"
        is SpeechModelState.Downloading -> stringResource(
            R.string.model_status_downloading_format,
            modelState.progress,
        )
        SpeechModelState.FallbackOnlineOnly -> "Native OS STT"
        is SpeechModelState.Error -> "Native OS STT"
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(spatial.elevatedSurface)
            .border(1.dp, spatial.borderTop, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = spatial.emeraldHighlight,
            maxLines = 1,
        )
    }
}
