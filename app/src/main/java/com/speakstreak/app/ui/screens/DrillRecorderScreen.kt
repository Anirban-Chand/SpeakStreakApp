/*
 * Feature: 60-Second Drill Recorder Screen (DrillRecorderScreen)
 *
 * Detailed Overview:
 * Faithfully reproduces SpeakStreak's Drill Recorder Stitch layout while wiring real Android
 * on-device speech capture (SpeechCaptureManager) and a prominent no-mic fallback ("Try Sample
 * Speech" toggle + editable transcript field). Displays:
 * - Active workplace Scenario Prompt card with PREP/STAR pill.
 * - Animated 60-second Canvas circular countdown ring and real-time SpeechCaptureState pill.
 * - Editable Live Transcript card with real-time word count and live filler count badges.
 * - Prominent "Try Sample Speech" toggle card that loads the active track's slightly messy
 *   sampleTranscript, sampleDurationSeconds, and sampleLongestPauseMs for end-to-end no-mic testing.
 * - Pulsing 80dp circular Mic/Stop FAB with RECORD_AUDIO runtime permission request flow, paired
 *   with the "Get Gemini Coaching" primary CTA.
 *
 * Primary Use Cases:
 * 1. Live Voice Recording: Requests RECORD_AUDIO via ActivityResultContracts.RequestPermission(),
 *    captures live speech on-device at ₹0 cloud audio cost, and tracks RMS hesitation pauses.
 * 2. Emulator / Quiet-Space Practice: Toggle "Try Sample Speech" and optionally edit the text to
 *    exercise the full TelemetryEngine -> Gemini 4 -> CoachingResultScreen loop without a mic.
 * 3. Lifecycle Safety: Automatically stops active recording if the user navigates away.
 */
package com.speakstreak.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.speech.SpeechCaptureState
import com.speakstreak.app.speech.SpeechModelState
import com.speakstreak.app.ui.state.SpeakStreakUiState
import com.speakstreak.app.ui.theme.SpeakStreakTheme
import java.util.Locale

/**
 * 60-second workplace drill recorder screen with live speech capture, timer ring, and sample fallback.
 *
 * @param uiState Immutable SpeakStreakUiState snapshot.
 * @param onBack Callback returning to TrackSelectionScreen.
 * @param onStartRecording Callback starting on-device speech capture and 60s timer.
 * @param onStopRecording Callback stopping/pausing active capture.
 * @param onPermissionDenied Callback invoked when RECORD_AUDIO permission is denied.
 * @param onTranscriptChange Callback invoked when the user edits the transcript directly.
 * @param onToggleSampleSpeech Callback invoked when the user toggles Try Sample Speech.
 * @param onGetCoaching Callback triggering local telemetry analysis and Gemini 4 coaching navigation.
 */
@Composable
fun DrillRecorderScreen(
    uiState: SpeakStreakUiState,
    onBack: () -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onPermissionDenied: () -> Unit,
    onTranscriptChange: (String) -> Unit,
    onToggleSampleSpeech: (Boolean) -> Unit,
    onGetCoaching: () -> Unit,
) {
    val context = LocalContext.current

    LaunchedEffect(uiState.selectedTrack) {
        SpeakStreakLogger.logFunctionCall(
            fn = "DrillRecorderScreen",
            params = mapOf(
                "track" to uiState.selectedTrack.name,
                "remainingSeconds" to uiState.remainingSeconds,
            ),
        )
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        SpeakStreakLogger.logFunctionCall(
            fn = "DrillRecorderScreen.audioPermissionResult",
            params = mapOf("isGranted" to isGranted),
        )
        if (isGranted) {
            onStartRecording()
        } else {
            onPermissionDenied()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (uiState.isRecording) {
                onStopRecording()
            }
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            DrillRecorderBottomControls(
                isRecording = uiState.isRecording,
                canRequestCoaching = uiState.canRequestCoaching,
                onMicToggle = {
                    SpeakStreakLogger.logFunctionCall(
                        fn = "DrillRecorderScreen.onMicToggle",
                        params = mapOf("currentlyRecording" to uiState.isRecording),
                    )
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
                },
                onGetCoaching = {
                    SpeakStreakLogger.logFunctionCall(
                        fn = "DrillRecorderScreen.onGetCoachingClick",
                        params = mapOf("wordCount" to uiState.wordCount),
                    )
                    onGetCoaching()
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CircularBackButton(
                            contentDesc = stringResource(R.string.cd_back_to_tracks),
                            testTag = "recorder_back_button",
                            onClick = {
                                if (uiState.isRecording) onStopRecording()
                                onBack()
                            },
                        )
                        Text(
                            text = stringResource(
                                R.string.recorder_title_format,
                                uiState.selectedTrack.title,
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    StreakBadgePill(streakDays = uiState.streakDays)
                }

                ScenarioPromptCard(
                    frameworkName = uiState.activePrompt.framework.displayName,
                    scenarioText = uiState.activePrompt.scenarioText,
                )

                TimerRingSection(
                    remainingSeconds = uiState.remainingSeconds,
                    progressFraction = uiState.timerProgressFraction,
                    isRecording = uiState.isRecording,
                    isSampleSpeechEnabled = uiState.isSampleSpeechEnabled,
                    captureState = uiState.captureState,
                    speechModelState = uiState.speechModelState,
                )

                LiveTranscriptCard(
                    transcript = uiState.displayTranscript,
                    wordCount = uiState.wordCount,
                    fillerCount = uiState.liveFillerCount,
                    validationError = uiState.transcriptErrorMessage,
                    onTranscriptChange = onTranscriptChange,
                )

                SampleSpeechToggleCard(
                    checked = uiState.isSampleSpeechEnabled,
                    sampleDurationSeconds = uiState.activePrompt.sampleDurationSeconds,
                    samplePauseSeconds = uiState.activePrompt.sampleLongestPauseMs / 1000.0,
                    onCheckedChange = onToggleSampleSpeech,
                )

                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}

/**
 * Compact Bento card reminding the speaker of the active workplace scenario and PREP/STAR framework.
 *
 * @param frameworkName Active framework name ("PREP" or "STAR").
 * @param scenarioText Scenario prompt text from DrillPrompt.
 */
@Composable
private fun ScenarioPromptCard(
    frameworkName: String,
    scenarioText: String,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("recorder_scenario_card"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.scenario_prompt_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                FrameworkBadgePill(frameworkName = frameworkName)
            }
            Text(
                text = scenarioText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/**
 * Centered 144dp circular countdown ring paired with live SpeechCaptureState and API 33+ model status chips.
 *
 * @param remainingSeconds Seconds left on the 60s countdown.
 * @param progressFraction Normalized [0f, 1f] remaining progress fraction.
 * @param isRecording True while SpeechCaptureManager is listening.
 * @param isSampleSpeechEnabled True when sample speech mode is active.
 * @param captureState Current finite SpeechCaptureState displayed in the status pill.
 * @param speechModelState Non-blocking API 33+ "en-IN" speech pack status.
 */
@Composable
private fun TimerRingSection(
    remainingSeconds: Int,
    progressFraction: Float,
    isRecording: Boolean,
    isSampleSpeechEnabled: Boolean,
    captureState: SpeechCaptureState,
    speechModelState: SpeechModelState,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "timer_ring_sweep",
    )
    val arcColor by animateColorAsState(
        targetValue = if (isRecording) {
            MaterialTheme.colorScheme.secondary
        } else {
            MaterialTheme.colorScheme.primary
        },
        animationSpec = tween(durationMillis = 200),
        label = "timer_arc_color",
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val formattedClock = formatClockSeconds(remainingSeconds)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(144.dp)
                .testTag("timer_ring"),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidthPx = 9.dp.toPx()
                val diameter = size.minDimension - strokeWidthPx
                val topLeft = Offset(
                    x = (size.width - diameter) / 2f,
                    y = (size.height - diameter) / 2f,
                )
                val arcSize = Size(diameter, diameter)

                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round),
                )
                drawArc(
                    color = arcColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round),
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = formattedClock,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("timer_display_text"),
                )
                Text(
                    text = stringResource(R.string.timer_sublabel_remaining),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        RecorderStatusPill(
            captureState = captureState,
            isSampleSpeechEnabled = isSampleSpeechEnabled,
        )

        SpeechModelStatusChip(modelState = speechModelState)
    }
}

/**
 * Status pill beneath the timer ring summarizing live on-device capture or sample speech state.
 *
 * @param captureState Current SpeechCaptureState value.
 * @param isSampleSpeechEnabled True when sample transcript mode is loaded.
 */
@Composable
private fun RecorderStatusPill(
    captureState: SpeechCaptureState,
    isSampleSpeechEnabled: Boolean,
) {
    val dotColor: Color = when {
        captureState == SpeechCaptureState.LISTENING -> MaterialTheme.colorScheme.secondary
        isSampleSpeechEnabled -> MaterialTheme.colorScheme.primary
        captureState == SpeechCaptureState.PERMISSION_DENIED ||
            captureState == SpeechCaptureState.RECOGNIZER_UNAVAILABLE -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val statusText = when {
        captureState == SpeechCaptureState.LISTENING -> stringResource(R.string.status_listening)
        isSampleSpeechEnabled -> stringResource(R.string.status_sample_loaded)
        captureState == SpeechCaptureState.READY -> stringResource(R.string.status_ready)
        captureState == SpeechCaptureState.PAUSED -> stringResource(R.string.status_paused)
        captureState == SpeechCaptureState.COMPLETED -> stringResource(R.string.status_completed)
        captureState == SpeechCaptureState.PERMISSION_DENIED -> stringResource(R.string.status_permission_needed)
        captureState == SpeechCaptureState.RECOGNIZER_UNAVAILABLE -> stringResource(R.string.status_recognizer_unavailable)
        captureState == SpeechCaptureState.NO_SPEECH_DETECTED -> stringResource(R.string.status_no_speech_detected)
        else -> stringResource(R.string.status_ready)
    }

    Surface(
        modifier = Modifier.testTag("recorder_status_pill"),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(color = dotColor, shape = CircleShape),
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Compact non-blocking status chip surfacing the API 33+ "en-IN" on-device STT pack state.
 *
 * @param modelState Current SpeechModelState emitted by SpeechModelHelper.
 */
@Composable
private fun SpeechModelStatusChip(
    modelState: SpeechModelState,
) {
    val accentColor = when (modelState) {
        SpeechModelState.Installed,
        SpeechModelState.Ready,
        -> SpeakStreakTheme.extendedColors.success
        is SpeechModelState.Downloading -> MaterialTheme.colorScheme.primary
        SpeechModelState.FallbackOnlineOnly -> SpeakStreakTheme.extendedColors.warning
        is SpeechModelState.Error -> MaterialTheme.colorScheme.error
    }

    val labelText = when (modelState) {
        SpeechModelState.Ready -> stringResource(R.string.model_status_ready)
        SpeechModelState.Installed -> stringResource(R.string.model_status_installed)
        is SpeechModelState.Downloading -> stringResource(
            R.string.model_status_downloading_format,
            modelState.progress,
        )
        SpeechModelState.FallbackOnlineOnly -> stringResource(R.string.model_status_online_fallback)
        is SpeechModelState.Error -> stringResource(
            R.string.model_status_error_format,
            modelState.message,
        )
    }

    Surface(
        modifier = Modifier.testTag("speech_model_status_chip"),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(color = accentColor, shape = CircleShape),
            )
            Text(
                text = labelText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Editable multi-line transcript card displaying live recognized text, word count, filler badge,
 * and optional blank-transcript validation feedback.
 *
 * @param transcript Combined committed + partial speech text.
 * @param wordCount On-device word count computed by TelemetryEngine.
 * @param fillerCount On-device live filler count computed by TelemetryEngine.
 * @param validationError Optional validation message shown when coaching is attempted on empty text.
 * @param onTranscriptChange Callback invoked when the user edits text manually.
 */
@Composable
private fun LiveTranscriptCard(
    transcript: String,
    wordCount: Int,
    fillerCount: Int,
    validationError: String?,
    onTranscriptChange: (String) -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_transcript_card"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.live_transcript_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (fillerCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Text(
                                text = stringResource(R.string.live_fillers_badge_format, fillerCount),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = SpeakStreakTheme.extendedColors.warning,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                    .testTag("live_fillers_badge"),
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.word_count_format, wordCount),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("word_count_text"),
                    )
                }
            }

            OutlinedTextField(
                value = transcript,
                onValueChange = onTranscriptChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transcript_text_field"),
                minLines = 4,
                maxLines = 6,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                placeholder = {
                    Text(
                        text = stringResource(R.string.transcript_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    cursorColor = MaterialTheme.colorScheme.primary,
                ),
            )

            if (!validationError.isNullOrBlank()) {
                Text(
                    text = validationError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("transcript_validation_error"),
                )
            }
        }
    }
}

/**
 * Prominent switch card enabling instant no-mic sample speech loading (with bundled duration & pause).
 *
 * @param checked True when sample speech is active.
 * @param sampleDurationSeconds Bundled sample duration in seconds for the active track.
 * @param samplePauseSeconds Bundled sample longest pause in seconds for the active track.
 * @param onCheckedChange Callback invoked when toggled.
 */
@Composable
private fun SampleSpeechToggleCard(
    checked: Boolean,
    sampleDurationSeconds: Int,
    samplePauseSeconds: Double,
    onCheckedChange: (Boolean) -> Unit,
) {
    val borderStroke = if (checked) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    }

    val subtitleText = if (checked) {
        stringResource(
            R.string.sample_toggle_active_description_format,
            sampleDurationSeconds,
            samplePauseSeconds,
        )
    } else {
        stringResource(R.string.sample_toggle_description)
    }

    Surface(
        onClick = { onCheckedChange(!checked) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sample_speech_toggle_card"),
        shape = RoundedCornerShape(16.dp),
        color = if (checked) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
        border = borderStroke,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.sample_toggle_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (checked) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag("sample_speech_switch"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                    uncheckedBorderColor = MaterialTheme.colorScheme.outline,
                ),
            )
        }
    }
}

/**
 * Sticky thumb-zone footer containing the 80dp circular Mic/Stop FAB and "Get Gemini Coaching" CTA.
 *
 * @param isRecording True while SpeechCaptureManager is listening.
 * @param canRequestCoaching True when enough words exist for coaching analysis.
 * @param onMicToggle Callback toggling microphone capture.
 * @param onGetCoaching Callback launching TelemetryEngine + GeminiCoachClient.
 */
@Composable
private fun DrillRecorderBottomControls(
    isRecording: Boolean,
    canRequestCoaching: Boolean,
    onMicToggle: () -> Unit,
    onGetCoaching: () -> Unit,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "mic_halo_pulse")
    val haloScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isRecording) 1.14f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "mic_halo_scale",
    )

    val micButtonDesc = if (isRecording) {
        stringResource(R.string.cd_stop_recording)
    } else {
        stringResource(R.string.cd_start_recording)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(92.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (isRecording) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .scale(haloScale)
                        .background(
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f),
                            shape = CircleShape,
                        ),
                )
            }
            Surface(
                onClick = onMicToggle,
                modifier = Modifier
                    .size(76.dp)
                    .testTag("mic_record_fab")
                    .semantics { contentDescription = micButtonDesc },
                shape = CircleShape,
                color = if (isRecording) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.primary
                },
                contentColor = if (isRecording) {
                    MaterialTheme.colorScheme.onSecondary
                } else {
                    MaterialTheme.colorScheme.onPrimary
                },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
        }

        Button(
            onClick = onGetCoaching,
            enabled = canRequestCoaching,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .height(52.dp)
                .testTag("get_gemini_coaching_button"),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = stringResource(R.string.cd_sparkles_coaching),
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.cta_get_coaching),
                style = MaterialTheme.typography.labelLarge,
            )
        }

        if (!canRequestCoaching) {
            Text(
                text = stringResource(R.string.min_words_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Formats remaining seconds as a two-digit MM:SS string (e.g., 42 -> "00:42").
 *
 * @param totalSeconds Remaining seconds in [0, 60].
 * @return Formatted MM:SS readout.
 */
private fun formatClockSeconds(totalSeconds: Int): String {
    val clamped = totalSeconds.coerceAtLeast(0)
    val minutes = clamped / 60
    val seconds = clamped % 60
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}
