/*
 * Feature: Interactive Gesture Character Stage for Live Voice & Coaching Screens (InteractiveCharacterStage)
 *
 * Detailed Overview:
 * Dedicated Duolingo-grade interactive character stage engineered for SpeakStreak's direct speaking
 * lessons (DrillRecorderScreen: Voice Drill & Boss Roleplay) and CoachingResultScreen. Connects
 * live lesson, microphone, TTS, and Clarity Score states directly to expressive upper-body body &
 * hand gestures on CharacterAvatar:
 * 1. IDLE_READY: Friendly waving hand gesture + subtle breathing torso motion welcoming the learner.
 * 2. LISTENING (Live Mic Active): Character leans forward attentively (+4.5°), nods gently, lifts
 *    one hand near their ear, and pulses rhythmic listening beats synced smoothly via
 *    animateFloatAsState to live spoken word/partial speech energy.
 * 3. SPEAKING (en-IN TTS Playing): Animated open/close syllable mouth sync + open-palm presenting
 *    hand gesture.
 * 4. ANALYZING (Gemini 4 Loading): Hand-on-chin thinking pose with curious head tilt (-3.5°).
 * 5. RESULT REACTIONS:
 *    - 80+ Clarity (RESULT_CELEBRATE): Energetic double-hand celebration bounce!
 *    - 65-79 Clarity (RESULT_ENCOURAGE): Encouraging applause & rhythmic nod!
 *    - <65 Clarity (RESULT_NUDGE): Supportive open-hand coaching nudge with raised eyebrow.
 *
 * Primary Use Cases:
 * 1. DrillRecorderScreen Stage: Reacts live as the user listens to TTS, records on mic, or pauses.
 * 2. CoachingResultScreen Stage: Performs hand-on-chin thinking during Gemini 4 loading and score-tier
 *    celebration/applause/nudge reactions on completion.
 */
package com.speakstreak.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.model.CharacterMood
import com.speakstreak.app.model.CoachCharacter
import com.speakstreak.app.ui.theme.SpeakStreakTheme

/**
 * High-level interactive gesture states performed on InteractiveCharacterStage.
 */
enum class CharacterStageMode {
    /** Friendly waving hand + gentle breathing motion before recording starts. */
    IDLE_READY,

    /** Lean-forward nod + hand cupped near ear synced to live speech activity. */
    LISTENING,

    /** Open/close lip-sync + open-palm presenting gesture while en-IN TTS plays. */
    SPEAKING,

    /** Hand-on-chin thinking pose + head tilt while Gemini 4 analyzes delivery. */
    ANALYZING,

    /** Energetic double-hand celebration bounce for Clarity Score >= 80. */
    RESULT_CELEBRATE,

    /** Encouraging applause & nod for Clarity Score 65..79. */
    RESULT_ENCOURAGE,

    /** Supportive open-hand coaching nudge with raised eyebrow for Clarity Score < 65. */
    RESULT_NUDGE,
}

/**
 * Renders the animated upper-body character stage paired with a comic speech prompt/reaction bubble
 * and optional Indian English ("en-IN") TTS speaker button.
 *
 * @param character Active CoachCharacter persona.
 * @param roleLabel Domain-contextual role subtitle (e.g., "Sharp Enterprise Buyer").
 * @param stageMode Current CharacterStageMode driving body tilt, nod, lip-sync, and hand gestures.
 * @param dialogueText Scenario prompt or coaching reaction text displayed in the bubble.
 * @param isSpeakingTts True while CharacterVoicePlayer is playing audio.
 * @param modifier Optional Compose Modifier.
 * @param headlineBadge Optional bold headline badge above dialogueText.
 * @param liveSpeechEnergy Normalized [0f..1f] live speech energy pulsing ear-cupping motion during LISTENING.
 * @param onToggleSpeak Optional callback for the speaker button (null hides button during ANALYZING).
 */
@Composable
fun InteractiveCharacterStage(
    character: CoachCharacter,
    roleLabel: String,
    stageMode: CharacterStageMode,
    dialogueText: String,
    isSpeakingTts: Boolean,
    modifier: Modifier = Modifier,
    headlineBadge: String? = null,
    liveSpeechEnergy: Float = 0f,
    onToggleSpeak: (() -> Unit)? = null,
) {
    LaunchedEffect(character, stageMode) {
        SpeakStreakLogger.logFunctionCall(
            fn = "InteractiveCharacterStage",
            params = mapOf(
                "character" to character.name,
                "stageMode" to stageMode.name,
            ),
        )
    }

    val ext = SpeakStreakTheme.extendedColors
    val accentColor = Color(character.accentHex)

    val infiniteStage = rememberInfiniteTransition(label = "character_stage_loop")
    val oscillation by infiniteStage.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 560, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "gesture_oscillation",
    )
    val slowBreath by infiniteStage.animateFloat(
        initialValue = -2f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "torso_breathing",
    )
    val ttsSyllableOpen by infiniteStage.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 190, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "tts_lip_sync",
    )

    val smoothedSpeechEnergy by animateFloatAsState(
        targetValue = liveSpeechEnergy.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "smoothed_speech_energy",
    )

    val targetTilt by animateFloatAsState(
        targetValue = when (stageMode) {
            CharacterStageMode.LISTENING -> 4.5f + (oscillation * 1.4f)
            CharacterStageMode.ANALYZING -> -3.8f
            CharacterStageMode.RESULT_NUDGE -> -2.0f
            else -> 0f
        },
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "stage_body_tilt",
    )

    val armPose = when (stageMode) {
        CharacterStageMode.IDLE_READY -> CharacterArmPose.WAVE
        CharacterStageMode.LISTENING -> CharacterArmPose.LISTENING_EAR
        CharacterStageMode.SPEAKING -> CharacterArmPose.SPEAKING_PALM
        CharacterStageMode.ANALYZING -> CharacterArmPose.THINKING_CHIN
        CharacterStageMode.RESULT_CELEBRATE -> CharacterArmPose.CELEBRATE_DOUBLE_UP
        CharacterStageMode.RESULT_ENCOURAGE -> CharacterArmPose.APPLAUSE_CLAP
        CharacterStageMode.RESULT_NUDGE -> CharacterArmPose.COACHING_NUDGE
    }

    val mood = when (stageMode) {
        CharacterStageMode.IDLE_READY -> CharacterMood.HAPPY
        CharacterStageMode.LISTENING -> CharacterMood.HAPPY
        CharacterStageMode.SPEAKING -> CharacterMood.HAPPY
        CharacterStageMode.ANALYZING -> CharacterMood.NEUTRAL
        CharacterStageMode.RESULT_CELEBRATE -> CharacterMood.CHEERING
        CharacterStageMode.RESULT_ENCOURAGE -> CharacterMood.HAPPY
        CharacterStageMode.RESULT_NUDGE -> CharacterMood.SKEPTICAL
    }

    val verticalBob = when (stageMode) {
        CharacterStageMode.RESULT_CELEBRATE -> oscillation * 3.5f
        CharacterStageMode.LISTENING -> (oscillation * 1.6f) - (smoothedSpeechEnergy * 2.2f)
        else -> slowBreath * 0.7f
    }

    val effectiveWave = when (stageMode) {
        CharacterStageMode.LISTENING -> (oscillation * 0.5f) + (smoothedSpeechEnergy * 0.8f)
        else -> oscillation
    }

    val bubbleShape = RoundedCornerShape(20.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("interactive_character_stage_${stageMode.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Borderless 1.3x Upper-Body Corporate Character Stage Portrait
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CharacterAvatar(
                character = character,
                mood = mood,
                size = AppConfig.AVATAR_STAGE_SIZE_DP.dp,
                armPose = armPose,
                gestureWave = effectiveWave,
                mouthOpenFraction = if (stageMode == CharacterStageMode.SPEAKING || isSpeakingTts) {
                    ttsSyllableOpen
                } else {
                    0f
                },
                bodyTiltDegrees = targetTilt,
                verticalBobDp = verticalBob,
            )
            Spacer(modifier = Modifier.height(2.dp))
            StageGesturePill(stageMode = stageMode, accentColor = accentColor)
        }

        // Speech pointer tail
        Canvas(
            modifier = Modifier
                .width(10.dp)
                .height(18.dp),
        ) {
            val pointer = Path().apply {
                moveTo(size.width, 0f)
                lineTo(0f, size.height * 0.5f)
                lineTo(size.width, size.height)
                close()
            }
            drawPath(path = pointer, color = ext.cardLip)
        }

        // Comic Speech Bubble
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(bubbleShape)
                .background(ext.cardFace)
                .border(width = 2.dp, color = ext.cardLip, shape = bubbleShape)
                .padding(start = 14.dp, top = 10.dp, end = 8.dp, bottom = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = character.displayName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = accentColor,
                    )
                    Text(
                        text = roleLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (onToggleSpeak != null) {
                    IconButton(
                        onClick = onToggleSpeak,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("stage_character_speak_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(ext.skyBlue.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isSpeakingTts) {
                                    Icons.Filled.Stop
                                } else {
                                    Icons.AutoMirrored.Filled.VolumeUp
                                },
                                contentDescription = if (isSpeakingTts) {
                                    stringResource(R.string.cd_stop_character_line)
                                } else {
                                    stringResource(R.string.cd_speak_character_line, character.displayName)
                                },
                                tint = ext.skyBlue,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            if (!headlineBadge.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = headlineBadge,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = dialogueText,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/**
 * Compact subtle status tag beneath the upper-body character stage describing the active gesture.
 */
@Composable
private fun StageGesturePill(
    stageMode: CharacterStageMode,
    accentColor: Color,
) {
    val label = when (stageMode) {
        CharacterStageMode.IDLE_READY -> "👋 Ready"
        CharacterStageMode.LISTENING -> "👂 Listening"
        CharacterStageMode.SPEAKING -> "🗣️ Speaking"
        CharacterStageMode.ANALYZING -> "🤔 Thinking"
        CharacterStageMode.RESULT_CELEBRATE -> "🙌 Nailed It!"
        CharacterStageMode.RESULT_ENCOURAGE -> "👏 Nice Rep"
        CharacterStageMode.RESULT_NUDGE -> "💡 Coach Tip"
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(accentColor.copy(alpha = 0.16f))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = accentColor,
        )
    }
}

/**
 * Resolves the appropriate post-drill CharacterStageMode from a 0..100 clarity_score.
 *
 * @param clarityScore Clamped 0..100 Gemini clarity score.
 * @return Matching CharacterStageMode.
 */
fun stageModeForClarityScore(clarityScore: Int): CharacterStageMode {
    return when {
        clarityScore >= AppConfig.CLARITY_TIER_CHEERING_MIN -> CharacterStageMode.RESULT_CELEBRATE
        clarityScore >= AppConfig.CLARITY_TIER_ENCOURAGING_MIN -> CharacterStageMode.RESULT_ENCOURAGE
        else -> CharacterStageMode.RESULT_NUDGE
    }
}
