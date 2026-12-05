/*
 * Feature: Duolingo 60-Second Voice Drill & Boss Roleplay Recorder Screen (DrillRecorderScreen)
 *
 * Detailed Overview:
 * Powers Lesson 3 (Character Voice Drill, +35 XP) and Lesson 4 (Boss Roleplay, +50 XP + Unit Crown)
 * with InteractiveCharacterStage while strictly preserving our API 33+ Indian English on-device
 * SpeechRecognizer pipeline:
 * 1. Live Interactive Character Stage: Renders the Mentor or Challenger upper-body persona
 *    performing IDLE_READY waving, SPEAKING lip-sync + open-palm presenting when en-IN TTS plays,
 *    and LISTENING lean-in + cupped-ear rhythmic pulses while live mic capture is active.
 * 2. API 33+ STT Status & 60s Tabular Timer Ring: Displays non-blocking SpeechModelState readiness,
 *    smooth circular countdown ring with tabular numerals ("tnum"), and a MediumBouncy 3D Mic button.
 * 3. Prominent No-Mic Sample Toggle & Editable Transcript: Preserves the "Try Sample Speech" Switch
 *    card and editable OutlinedTextField with live word + filler counters.
 *
 * Primary Use Cases:
 * 1. Live 60s Speaking Rep: Zero-cloud-audio on-device Indian English transcription + RMS pause tracking.
 * 2. Boss Escalation Roleplay: High-stakes Lesson 4 scenario against Naina, Kabir, Rohan, Tara, or Arjun.
 * 3. No-Mic Fallback Verification: One-tap sample transcript + calibrated duration/pause loading.
 */
package com.speakstreak.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.model.Lesson
import com.speakstreak.app.model.LessonType
import com.speakstreak.app.model.OpsProposalResult
import com.speakstreak.app.model.OpsTrack
import com.speakstreak.app.model.SpeakingScreenMode
import com.speakstreak.app.ui.components.ActionConfirmationCard
import com.speakstreak.app.ui.components.ActionNoActionCard
import com.speakstreak.app.ui.components.ActionReceiptCard
import com.speakstreak.app.ui.components.PersonaStageCard
import com.speakstreak.app.ui.components.RecentOpsAuditLogSection
import com.speakstreak.app.ui.components.TactileVoiceOrbCard
import com.speakstreak.app.ui.state.SpeakStreakUiState
import com.speakstreak.app.ui.theme.SpatialButtonVariant
import com.speakstreak.app.ui.theme.SpatialGlassCard
import com.speakstreak.app.ui.theme.SpatialSegmentedToggle
import com.speakstreak.app.ui.theme.SpeakStreakTheme
import com.speakstreak.app.ui.theme.Tactile3DButton

/**
 * Renders the 60-second Voice Drill (Lesson 3) or Boss Roleplay (Lesson 4) screen with live
 * InteractiveCharacterStage gestures.
 *
 * @param uiState Immutable SpeakStreakUiState snapshot.
 * @param onBack Callback navigating back to HomePathScreen.
 * @param onToggleCharacterVoice Callback playing/stopping the character's en-IN scenario line.
 * @param onStartRecording Callback starting API 33+ SpeechCaptureManager + 60s timer.
 * @param onStopRecording Callback pausing/stopping SpeechCaptureManager.
 * @param onPermissionDenied Callback updating state when RECORD_AUDIO permission is denied.
 * @param onTranscriptChange Callback updating editable transcript text.
 * @param onToggleSampleSpeech Callback toggling the "Try Sample Speech" fallback.
 * @param onGetCoaching Callback validating text, running TelemetryEngine, and navigating to CoachingResultScreen.
 */
@Composable
fun DrillRecorderScreen(
    uiState: SpeakStreakUiState,
    onBack: () -> Unit,
    onToggleCharacterVoice: () -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onPermissionDenied: () -> Unit,
    onTranscriptChange: (String) -> Unit,
    onToggleSampleSpeech: (Boolean) -> Unit,
    onGetCoaching: () -> Unit,
    onSelectSpeakingMode: (SpeakingScreenMode) -> Unit = {},
    onSelectOpsTrack: (OpsTrack) -> Unit = {},
    onLoadSampleDispatch: () -> Unit = {},
    onProposeOpsAction: () -> Unit = {},
    onApproveOpsAction: (Map<String, String>) -> Unit = {},
    onRejectOpsAction: () -> Unit = {},
    onResetOpsDispatch: () -> Unit = {},
    onToggleAuditLog: () -> Unit = {},
    onRefreshAuditLog: () -> Unit = {},
) {
    val context = LocalContext.current
    val spatial = SpeakStreakTheme.spatial
    val lesson = uiState.activeLesson
    val isBossRoleplay = lesson.type == LessonType.BOSS_ROLEPLAY
    val isActionOps = uiState.speakingMode == SpeakingScreenMode.ACTION_OPS
    val opsState = uiState.opsState

    LaunchedEffect(lesson.id) {
        SpeakStreakLogger.logFunctionCall(
            fn = "DrillRecorderScreen",
            params = mapOf(
                "lessonId" to lesson.id,
                "track" to uiState.selectedTrack.name,
                "isBossRoleplay" to isBossRoleplay,
            ),
        )
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onStartRecording()
        } else {
            onPermissionDenied()
        }
    }

    val handleMicToggle: () -> Unit = {
        if (uiState.isRecording) {
            onStopRecording()
        } else {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPermission) {
                onStartRecording()
            } else {
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    // Reactive speech energy signal pulsing orb ripples as words stream in
    val liveSpeechEnergy = if (uiState.isRecording) {
        val partialMod = (uiState.partialTranscript.length % 10) / 10f
        (0.35f + partialMod * 0.65f).coerceIn(0f, 1f)
    } else {
        0f
    }

    val showOpsBottomProposeBar = isActionOps &&
        opsState.proposalResult !is OpsProposalResult.AwaitingConfirmation &&
        opsState.executionResult == null

    Scaffold(
        topBar = {
            RecorderLessonTopBar(
                lesson = lesson,
                frameworkLabel = uiState.activePrompt.framework.displayName,
                canRequestCoaching = uiState.canRequestCoaching,
                speakingMode = uiState.speakingMode,
                onSelectSpeakingMode = onSelectSpeakingMode,
                onBack = onBack,
            )
        },
        bottomBar = {
            if (!isActionOps) {
                RecorderBottomCtaBar(
                    canRequestCoaching = uiState.canRequestCoaching,
                    isBossRoleplay = isBossRoleplay,
                    onGetCoaching = onGetCoaching,
                )
            } else if (showOpsBottomProposeBar) {
                ActionOpsBottomProposeBar(
                    canPropose = uiState.canRequestCoaching && !opsState.isProposing,
                    isProposing = opsState.isProposing,
                    onPropose = onProposeOpsAction,
                )
            }
        },
        containerColor = spatial.canvas,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 580.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (!isActionOps) {
                    // 3D Persona Command Stage + Scenario Prompt + en-IN Voice Replay
                    PersonaStageCard(
                        character = lesson.character,
                        roleLabel = lesson.characterRoleLabel,
                        dialogueText = uiState.activePrompt.scenarioText,
                        isSpeakingTts = uiState.isCharacterSpeaking,
                        headlineBadge = if (isBossRoleplay) {
                            stringResource(
                                R.string.recorder_title_boss_format,
                                uiState.selectedTrack.title,
                            )
                        } else {
                            stringResource(
                                R.string.recorder_title_voice_format,
                                uiState.selectedTrack.title,
                            )
                        },
                        onToggleSpeak = onToggleCharacterVoice,
                    )

                    // Sculpted 3D Voice Capture Orb + Frosted Live Caption Strip + Sample Pill
                    TactileVoiceOrbCard(
                        isRecording = uiState.isRecording,
                        remainingSeconds = uiState.remainingSeconds,
                        captureState = uiState.captureState,
                        speechModelState = uiState.speechModelState,
                        liveSpeechEnergy = liveSpeechEnergy,
                        liveTranscript = uiState.displayTranscript,
                        isSampleLoaded = uiState.isSampleSpeechEnabled,
                        samplePillLabel = stringResource(R.string.sample_toggle_title),
                        onToggleMic = handleMicToggle,
                        onTriggerSample = { onToggleSampleSpeech(!uiState.isSampleSpeechEnabled) },
                    )

                    // Live Editable Transcript Box + Word & Filler Badges
                    TranscriptEditorCard(
                        transcript = uiState.displayTranscript,
                        wordCount = uiState.wordCount,
                        fillerCount = uiState.liveFillerCount,
                        errorMessage = uiState.transcriptErrorMessage,
                        onTranscriptChange = onTranscriptChange,
                    )
                } else {
                    ActionOpsTrackSelectorCard(
                        selectedTrack = opsState.selectedOpsTrack,
                        onSelectTrack = onSelectOpsTrack,
                    )

                    // Reuse identical Sculpted 3D Voice Orb + on-device en-IN STT + Sample Dispatch pill
                    TactileVoiceOrbCard(
                        isRecording = uiState.isRecording,
                        remainingSeconds = uiState.remainingSeconds,
                        captureState = uiState.captureState,
                        speechModelState = uiState.speechModelState,
                        liveSpeechEnergy = liveSpeechEnergy,
                        liveTranscript = uiState.displayTranscript,
                        isSampleLoaded = uiState.isSampleSpeechEnabled,
                        samplePillLabel = stringResource(R.string.action_ops_sample_dispatch_cta),
                        onToggleMic = handleMicToggle,
                        onTriggerSample = onLoadSampleDispatch,
                    )

                    // Reuse identical live transcript + word/filler telemetry badges
                    TranscriptEditorCard(
                        transcript = uiState.displayTranscript,
                        wordCount = uiState.wordCount,
                        fillerCount = uiState.liveFillerCount,
                        errorMessage = uiState.transcriptErrorMessage,
                        onTranscriptChange = onTranscriptChange,
                    )

                    if (!opsState.opsErrorMessage.isNullOrBlank() &&
                        opsState.proposalResult !is OpsProposalResult.AwaitingConfirmation
                    ) {
                        SpatialGlassCard(
                            accentBorderTint = spatial.riskHigh,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Text(
                                text = opsState.opsErrorMessage,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = spatial.riskHigh,
                            )
                        }
                    }

                    when (val proposal = opsState.proposalResult) {
                        is OpsProposalResult.AwaitingConfirmation -> {
                            ActionConfirmationCard(
                                proposal = proposal,
                                isExecuting = opsState.isExecuting,
                                errorMessage = opsState.opsErrorMessage,
                                spokenTranscript = uiState.displayTranscript,
                                onApprove = onApproveOpsAction,
                                onReject = onRejectOpsAction,
                            )
                        }

                        is OpsProposalResult.NoAction -> {
                            ActionNoActionCard(
                                message = proposal.message,
                                onRespeak = onResetOpsDispatch,
                            )
                        }

                        null -> Unit
                    }

                    opsState.executionResult?.let { receipt ->
                        ActionReceiptCard(
                            result = receipt,
                            onNewDispatch = onResetOpsDispatch,
                        )
                    }

                    RecentOpsAuditLogSection(
                        expanded = opsState.isAuditLogExpanded,
                        actions = opsState.recentActions,
                        isLoading = opsState.isLoadingActions,
                        errorMessage = opsState.actionsErrorMessage,
                        onToggleExpand = onToggleAuditLog,
                        onRefresh = onRefreshAuditLog,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

/**
 * Top bar for Lessons 3 & 4 featuring back button, animated progress bar, PREP/STAR pill, and XP pill.
 *
 * @param lesson Active Voice or Boss Lesson.
 * @param frameworkLabel Framework badge ("PREP" or "STAR").
 * @param canRequestCoaching True when 3+ words have been captured.
 * @param onBack Callback returning to HomePathScreen.
 */
@Composable
private fun RecorderLessonTopBar(
    lesson: Lesson,
    frameworkLabel: String,
    canRequestCoaching: Boolean,
    speakingMode: SpeakingScreenMode,
    onSelectSpeakingMode: (SpeakingScreenMode) -> Unit,
    onBack: () -> Unit,
) {
    val spatial = SpeakStreakTheme.spatial
    val isActionOps = speakingMode == SpeakingScreenMode.ACTION_OPS
    val animatedProgress by animateFloatAsState(
        targetValue = if (canRequestCoaching) 0.78f else 0.35f,
        animationSpec = tween(
            durationMillis = AppConfig.PROGRESS_ANIM_DURATION_MS,
            easing = FastOutSlowInEasing,
        ),
        label = "recorder_top_progress",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(spatial.canvas)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CircularBackButton(
                contentDescription = stringResource(R.string.cd_back_to_path),
                testTag = "recorder_back_button",
                onClick = onBack,
            )

            if (!isActionOps) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(50)),
                    color = spatial.emerald,
                    trackColor = spatial.recessedTrack,
                )

                FrameworkBadgePill(frameworkLabel = frameworkLabel)

                XpBadgePill(
                    xpText = stringResource(R.string.path_xp_pill_format, lesson.xpReward),
                )
            } else {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = spatial.emerald,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Action Ops",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = spatial.textPrimary,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(spatial.emerald.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "On-Device STT",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = spatial.emerald,
                    )
                }
            }
        }

        SpatialSegmentedToggle(
            options = SpeakingScreenMode.entries,
            selected = speakingMode,
            onSelect = onSelectSpeakingMode,
            labelProvider = { it.label },
            modifier = Modifier.testTag("speaking_mode_segmented_toggle"),
        )
    }
}

/**
 * Editable OutlinedTextField card displaying live speech transcription plus word & filler counts.
 */
@Composable
private fun TranscriptEditorCard(
    transcript: String,
    wordCount: Int,
    fillerCount: Int,
    errorMessage: String?,
    onTranscriptChange: (String) -> Unit,
) {
    val spatial = SpeakStreakTheme.spatial
    val innerCorner = 12.dp

    SpatialGlassCard(
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.live_transcript_label),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = spatial.textPrimary,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(spatial.elevatedSurface)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.word_count_format, wordCount),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontFeatureSettings = "tnum",
                        ),
                        color = spatial.textSecondary,
                    )
                }

                val fillerTint = if (fillerCount == 0) spatial.emerald else spatial.riskMedium
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(fillerTint.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.live_fillers_badge_format, fillerCount),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = fillerTint,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = transcript,
            onValueChange = onTranscriptChange,
            modifier = Modifier
                .fillMaxWidth()
                .height(138.dp)
                .testTag("transcript_input_field"),
            placeholder = {
                Text(
                    text = stringResource(R.string.transcript_placeholder),
                    style = MaterialTheme.typography.bodyMedium,
                    color = spatial.textSecondary,
                )
            },
            textStyle = MaterialTheme.typography.bodyLarge,
            shape = RoundedCornerShape(innerCorner),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = spatial.emerald,
                unfocusedBorderColor = spatial.borderTop,
                focusedContainerColor = spatial.elevatedSurface,
                unfocusedContainerColor = spatial.elevatedSurface,
                focusedTextColor = spatial.textPrimary,
                unfocusedTextColor = spatial.textPrimary,
            ),
        )

        if (!errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = spatial.riskHigh,
            )
        }
    }
}

/**
 * Sticky bottom bar rendering the 3D "GET GEMINI COACHING" CTA button.
 *
 * @param canRequestCoaching True when word count >= AppConfig.MIN_WORDS_FOR_COACHING.
 * @param isBossRoleplay True for Lesson 4 Boss Roleplay crown accent.
 * @param onGetCoaching Callback triggering local telemetry + Gemini 4 evaluation.
 */
@Composable
private fun RecorderBottomCtaBar(
    canRequestCoaching: Boolean,
    isBossRoleplay: Boolean,
    onGetCoaching: () -> Unit,
) {
    val spatial = SpeakStreakTheme.spatial

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(spatial.canvas)
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (!canRequestCoaching) {
            Text(
                text = stringResource(R.string.min_words_hint),
                style = MaterialTheme.typography.labelSmall,
                color = spatial.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }

        Tactile3DButton(
            onClick = onGetCoaching,
            enabled = canRequestCoaching,
            variant = SpatialButtonVariant.PRIMARY,
            cornerRadius = spatial.cardCornerRadius,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .testTag("get_coaching_button"),
        ) {
            Icon(
                imageVector = if (isBossRoleplay) Icons.Filled.EmojiEvents else Icons.Filled.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.cta_get_coaching),
                letterSpacing = 0.6.sp,
            )
        }
    }
}

@Composable
private fun ActionOpsTrackSelectorCard(
    selectedTrack: OpsTrack,
    onSelectTrack: (OpsTrack) -> Unit,
) {
    val spatial = SpeakStreakTheme.spatial

    SpatialGlassCard(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Bolt,
                contentDescription = null,
                tint = spatial.emeraldHighlight,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = "Dispatch Track",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = spatial.textPrimary,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OpsTrack.entries.forEach { track ->
                val selected = track == selectedTrack
                FilterChip(
                    selected = selected,
                    onClick = { onSelectTrack(track) },
                    label = {
                        Column {
                            Text(
                                text = track.chipTitle,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            )
                            Text(
                                text = track.actionLabel,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = spatial.emerald.copy(alpha = 0.16f),
                        selectedLabelColor = spatial.emerald,
                        containerColor = spatial.elevatedSurface,
                        labelColor = spatial.textSecondary,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = spatial.borderTop,
                        selectedBorderColor = spatial.emerald,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("ops_track_chip_${track.name}"),
                )
            }
        }
    }
}

@Composable
private fun ActionOpsBottomProposeBar(
    canPropose: Boolean,
    isProposing: Boolean,
    onPropose: () -> Unit,
) {
    val spatial = SpeakStreakTheme.spatial

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(spatial.canvas)
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (!canPropose && !isProposing) {
            Text(
                text = "Speak or tap Try Sample Dispatch (at least 3 words) to propose an action",
                style = MaterialTheme.typography.labelSmall,
                color = spatial.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }

        Tactile3DButton(
            onClick = onPropose,
            enabled = canPropose,
            variant = SpatialButtonVariant.PRIMARY,
            cornerRadius = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .testTag("propose_action_button"),
        ) {
            if (isProposing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.5.dp,
                    color = spatial.onEmerald,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_ops_proposing_cta),
                    letterSpacing = 0.6.sp,
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Send,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_ops_propose_cta),
                    letterSpacing = 0.6.sp,
                )
            }
        }
    }
}
