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
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
import com.speakstreak.app.speech.SpeechCaptureState
import com.speakstreak.app.speech.SpeechModelState
import com.speakstreak.app.ui.components.CharacterStageMode
import com.speakstreak.app.ui.components.Duo3DButton
import com.speakstreak.app.ui.components.Duo3DCard
import com.speakstreak.app.ui.components.DuoButtonStyle
import com.speakstreak.app.ui.components.InteractiveCharacterStage
import com.speakstreak.app.ui.state.SpeakStreakUiState
import com.speakstreak.app.ui.theme.SpeakStreakTheme
import java.util.Locale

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
) {
    val context = LocalContext.current
    val lesson = uiState.activeLesson
    val isBossRoleplay = lesson.type == LessonType.BOSS_ROLEPLAY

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

    val stageMode = when {
        uiState.isCharacterSpeaking -> CharacterStageMode.SPEAKING
        uiState.isRecording -> CharacterStageMode.LISTENING
        else -> CharacterStageMode.IDLE_READY
    }

    // Reactive speech energy signal pulsing ear-listening motion as words stream in
    val liveSpeechEnergy = if (uiState.isRecording) {
        val partialMod = (uiState.partialTranscript.length % 10) / 10f
        (0.35f + partialMod * 0.65f).coerceIn(0f, 1f)
    } else {
        0f
    }

    Scaffold(
        topBar = {
            RecorderLessonTopBar(
                lesson = lesson,
                frameworkLabel = uiState.activePrompt.framework.displayName,
                canRequestCoaching = uiState.canRequestCoaching,
                onBack = onBack,
            )
        },
        bottomBar = {
            RecorderBottomCtaBar(
                canRequestCoaching = uiState.canRequestCoaching,
                isBossRoleplay = isBossRoleplay,
                onGetCoaching = onGetCoaching,
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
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
                // Interactive Upper-Body Character Stage + Scenario Bubble + en-IN Speaker Button
                InteractiveCharacterStage(
                    character = lesson.character,
                    roleLabel = lesson.characterRoleLabel,
                    stageMode = stageMode,
                    dialogueText = uiState.activePrompt.scenarioText,
                    isSpeakingTts = uiState.isCharacterSpeaking,
                    liveSpeechEnergy = liveSpeechEnergy,
                    onToggleSpeak = onToggleCharacterVoice,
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
                )

                // Timer Ring + 3D Mic Control + Status Pill Card
                TimerAndMicDeckCard(
                    uiState = uiState,
                    isBossRoleplay = isBossRoleplay,
                    onToggleMic = handleMicToggle,
                )

                // Prominent "Try Sample Speech" Toggle Card
                SampleSpeechToggleCard(
                    enabled = uiState.isSampleSpeechEnabled,
                    sampleDurationSeconds = uiState.activePrompt.sampleDurationSeconds,
                    samplePauseSeconds = uiState.activePrompt.sampleLongestPauseMs / 1_000.0,
                    onToggle = onToggleSampleSpeech,
                )

                // Live Editable Transcript Box + Word & Filler Badges
                TranscriptEditorCard(
                    transcript = uiState.displayTranscript,
                    wordCount = uiState.wordCount,
                    fillerCount = uiState.liveFillerCount,
                    errorMessage = uiState.transcriptErrorMessage,
                    onTranscriptChange = onTranscriptChange,
                )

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
    onBack: () -> Unit,
) {
    val ext = SpeakStreakTheme.extendedColors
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
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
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

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .weight(1f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(50)),
                color = if (lesson.awardsCrown) ext.masteryPurple else ext.featherGreen,
                trackColor = ext.cardLip,
            )

            FrameworkBadgePill(frameworkLabel = frameworkLabel)

            XpBadgePill(
                xpText = stringResource(R.string.path_xp_pill_format, lesson.xpReward),
            )
        }
    }
}

/**
 * Central Duolingo 3D card housing the API 33+ model status chip, 60-second tabular countdown ring,
 * and bouncy spring 3D circular microphone button.
 *
 * @param uiState Current SpeakStreakUiState.
 * @param isBossRoleplay True for Lesson 4 Boss Roleplay styling.
 * @param onToggleMic Callback starting or stopping recording.
 */
@Composable
private fun TimerAndMicDeckCard(
    uiState: SpeakStreakUiState,
    isBossRoleplay: Boolean,
    onToggleMic: () -> Unit,
) {
    val ext = SpeakStreakTheme.extendedColors
    val ringColor by animateColorAsState(
        targetValue = when {
            uiState.remainingSeconds <= 10 && uiState.isRecording -> ext.coralRed
            isBossRoleplay -> ext.masteryPurple
            else -> ext.featherGreen
        },
        label = "timer_ring_color",
    )

    Duo3DCard(
        containerColor = ext.cardFace,
        borderColor = ext.cardLip,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CaptureStatusPill(
                captureState = uiState.captureState,
                isSampleLoaded = uiState.isSampleSpeechEnabled,
            )
            SpeechModelStatusChip(modelState = uiState.speechModelState)
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            Box(
                modifier = Modifier
                    .size(124.dp)
                    .testTag("countdown_timer_ring"),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 10.dp.toPx()
                    drawCircle(
                        color = ext.cardLip,
                        style = Stroke(width = strokeWidth),
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = 360f * uiState.timerProgressFraction,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = String.format(Locale.US, "%02d", uiState.remainingSeconds),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.timer_sublabel_remaining),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            DuoCircularMicButton(
                isRecording = uiState.isRecording,
                isBossRoleplay = isBossRoleplay,
                onClick = onToggleMic,
            )
        }
    }
}

/**
 * Tactile 3D circular microphone button with MediumBouncy spring press physics.
 *
 * @param isRecording True while actively capturing speech.
 * @param isBossRoleplay True for Lesson 4 Boss Roleplay purple accent when idle.
 * @param onClick Callback toggling speech capture.
 */
@Composable
private fun DuoCircularMicButton(
    isRecording: Boolean,
    isBossRoleplay: Boolean,
    onClick: () -> Unit,
) {
    val ext = SpeakStreakTheme.extendedColors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val lip = 6.dp
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed) lip else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "mic_3d_spring_press",
    )

    val faceColor = when {
        isRecording -> ext.coralRed
        isBossRoleplay -> ext.masteryPurple
        else -> ext.featherGreen
    }
    val lipColor = when {
        isRecording -> ext.coralRedLip
        isBossRoleplay -> ext.masteryPurpleLip
        else -> ext.featherGreenLip
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(width = 84.dp, height = 90.dp)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                )
                .testTag("record_mic_button"),
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .offset(y = lip)
                    .clip(CircleShape)
                    .background(lipColor),
            )
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .offset(y = pressOffset)
                    .clip(CircleShape)
                    .background(faceColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                    contentDescription = if (isRecording) {
                        stringResource(R.string.cd_stop_recording)
                    } else {
                        stringResource(R.string.cd_start_recording)
                    },
                    tint = Color.White,
                    modifier = Modifier.size(36.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (isRecording) "TAP TO PAUSE" else "TAP TO SPEAK",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = faceColor,
        )
    }
}

/**
 * Renders the finite SpeechCaptureState pill with a live colored indicator dot.
 *
 * @param captureState Current SpeechCaptureState.
 * @param isSampleLoaded True when sample speech is populated.
 */
@Composable
private fun CaptureStatusPill(
    captureState: SpeechCaptureState,
    isSampleLoaded: Boolean,
) {
    val ext = SpeakStreakTheme.extendedColors
    val (dotColor, label) = when {
        isSampleLoaded -> ext.skyBlue to stringResource(R.string.status_sample_loaded)
        captureState == SpeechCaptureState.LISTENING -> ext.featherGreen to stringResource(R.string.status_listening)
        captureState == SpeechCaptureState.PAUSED -> ext.streakOrange to stringResource(R.string.status_paused)
        captureState == SpeechCaptureState.COMPLETED -> ext.skyBlue to stringResource(R.string.status_completed)
        captureState == SpeechCaptureState.PERMISSION_DENIED -> ext.coralRed to stringResource(R.string.status_permission_needed)
        captureState == SpeechCaptureState.RECOGNIZER_UNAVAILABLE -> ext.streakOrange to stringResource(R.string.status_recognizer_unavailable)
        captureState == SpeechCaptureState.NO_SPEECH_DETECTED -> ext.streakOrange to stringResource(R.string.status_no_speech_detected)
        else -> MaterialTheme.colorScheme.onSurfaceVariant to stringResource(R.string.status_ready)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/**
 * Compact pill displaying Android API 33+ "en-IN" speech model readiness.
 *
 * @param modelState Current SpeechModelState.
 */
@Composable
private fun SpeechModelStatusChip(modelState: SpeechModelState) {
    val ext = SpeakStreakTheme.extendedColors
    val label = when (modelState) {
        SpeechModelState.Ready -> stringResource(R.string.model_status_ready)
        SpeechModelState.Installed -> stringResource(R.string.model_status_installed)
        is SpeechModelState.Downloading -> stringResource(
            R.string.model_status_downloading_format,
            modelState.progress,
        )
        SpeechModelState.FallbackOnlineOnly -> stringResource(R.string.model_status_online_fallback)
        is SpeechModelState.Error -> stringResource(R.string.model_status_error_format, modelState.message)
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(ext.surfaceElevated)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = ext.skyBlue,
        )
    }
}

/**
 * Prominent Duolingo card with Switch loading the active DrillPrompt's messy sample speech,
 * calibrated duration, and longest pause for zero-mic testing.
 *
 * @param enabled True when sample speech is toggled ON.
 * @param sampleDurationSeconds Calibrated duration of sample speech.
 * @param samplePauseSeconds Calibrated longest pause in seconds.
 * @param onToggle Callback invoked when the Switch changes.
 */
@Composable
private fun SampleSpeechToggleCard(
    enabled: Boolean,
    sampleDurationSeconds: Int,
    samplePauseSeconds: Double,
    onToggle: (Boolean) -> Unit,
) {
    val ext = SpeakStreakTheme.extendedColors
    val borderColor = if (enabled) ext.skyBlue else ext.cardLip

    Duo3DCard(
        containerColor = if (enabled) ext.skyBlue.copy(alpha = 0.12f) else ext.cardFace,
        borderColor = borderColor,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.sample_toggle_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (enabled) {
                        stringResource(
                            R.string.sample_toggle_active_description_format,
                            sampleDurationSeconds,
                            samplePauseSeconds,
                        )
                    } else {
                        stringResource(R.string.sample_toggle_description)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = ext.skyBlue,
                ),
                modifier = Modifier.testTag("sample_speech_switch"),
            )
        }
    }
}

/**
 * Editable OutlinedTextField card displaying live speech transcription plus word & filler counts.
 *
 * @param transcript Current displayTranscript string.
 * @param wordCount Live deterministic word count.
 * @param fillerCount Live deterministic filler count.
 * @param errorMessage Validation notice if user submits < 3 words.
 * @param onTranscriptChange Callback invoked on manual text edits.
 */
@Composable
private fun TranscriptEditorCard(
    transcript: String,
    wordCount: Int,
    fillerCount: Int,
    errorMessage: String?,
    onTranscriptChange: (String) -> Unit,
) {
    val ext = SpeakStreakTheme.extendedColors

    Duo3DCard(
        containerColor = ext.cardFace,
        borderColor = ext.cardLip,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.live_transcript_label),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(ext.surfaceElevated)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.word_count_format, wordCount),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                val fillerTint = if (fillerCount == 0) ext.featherGreen else ext.streakOrange
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(fillerTint.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.live_fillers_badge_format, fillerCount),
                        style = MaterialTheme.typography.labelSmall.copy(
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
                )
            },
            textStyle = MaterialTheme.typography.bodyLarge,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ext.skyBlue,
                unfocusedBorderColor = ext.cardLip,
                focusedContainerColor = ext.surfaceElevated,
                unfocusedContainerColor = ext.surfaceElevated,
            ),
        )

        if (!errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = ext.coralRed,
            )
        }
    }
}

/**
 * Sticky bottom bar rendering the 3D "GET GEMINI COACHING" CTA button.
 *
 * @param canRequestCoaching True when word count >= AppConfig.MIN_WORDS_FOR_COACHING.
 * @param isBossRoleplay True for Lesson 4 Boss Roleplay purple/crown accent.
 * @param onGetCoaching Callback triggering local telemetry + Gemini 4 evaluation.
 */
@Composable
private fun RecorderBottomCtaBar(
    canRequestCoaching: Boolean,
    isBossRoleplay: Boolean,
    onGetCoaching: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (!canRequestCoaching) {
            Text(
                text = stringResource(R.string.min_words_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }

        Duo3DButton(
            onClick = onGetCoaching,
            enabled = canRequestCoaching,
            style = if (isBossRoleplay) DuoButtonStyle.PURPLE else DuoButtonStyle.GREEN,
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
