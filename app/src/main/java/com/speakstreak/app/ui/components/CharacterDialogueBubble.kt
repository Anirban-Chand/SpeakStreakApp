/*
 * Feature: Duolingo Comic Speech Bubble with Animated Upper-Body Avatar & en-IN TTS (CharacterDialogueBubble)
 *
 * Detailed Overview:
 * Pairs an expressive upper-body CharacterAvatar on the left (animating syllable lip-sync and an
 * open-palm presenting hand gesture while speaking, or a friendly wave/celebration pose otherwise)
 * with a crisp Duolingo-styled rounded speech bubble (2.dp border, pointer triangle, persona name +
 * contextual role badge, and an accessible 48.dp speaker IconButton triggering en-IN TTS).
 *
 * Primary Use Cases:
 * 1. Interactive Skill Lessons (Lessons 1 & 2): Mentor character introduces Sharp Opener & Cut the Fluff.
 * 2. Reusable Dialogue Prompts: Clean comic bubble layout across Light and Dark themes.
 */
package com.speakstreak.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import com.speakstreak.app.model.CharacterMood
import com.speakstreak.app.model.CoachCharacter
import com.speakstreak.app.ui.theme.SpeakStreakTheme

/**
 * Renders a borderless 1.3x upper-body corporate character portrait + comic speech bubble row with an en-IN speaker button.
 *
 * @param character Persona speaking the line.
 * @param mood Facial expression rendered on the avatar.
 * @param dialogueText Spoken/displayed scenario or coaching text.
 * @param isSpeakingTts True when CharacterVoicePlayer is currently synthesizing speech.
 * @param onToggleSpeak Callback triggered when the speaker/stop button is pressed.
 * @param modifier Compose Modifier applied to the outer Row.
 * @param roleOverride Optional domain-contextual role title (defaults to character.roleTitle).
 * @param headlineBadge Optional bold headline above the dialogue text.
 */
@Composable
fun CharacterDialogueBubble(
    character: CoachCharacter,
    mood: CharacterMood,
    dialogueText: String,
    isSpeakingTts: Boolean,
    onToggleSpeak: () -> Unit,
    modifier: Modifier = Modifier,
    roleOverride: String? = null,
    headlineBadge: String? = null,
) {
    val ext = SpeakStreakTheme.extendedColors
    val accentColor = Color(character.accentHex)
    val bubbleShape = RoundedCornerShape(20.dp)

    val infiniteAnim = rememberInfiniteTransition(label = "bubble_avatar_anim")
    val wavePhase by infiniteAnim.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "bubble_wave_phase",
    )
    val mouthSync by infiniteAnim.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.90f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 190, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "bubble_mouth_sync",
    )

    val armPose = when {
        isSpeakingTts -> CharacterArmPose.SPEAKING_PALM
        mood == CharacterMood.CHEERING -> CharacterArmPose.CELEBRATE_DOUBLE_UP
        mood == CharacterMood.SKEPTICAL -> CharacterArmPose.COACHING_NUDGE
        else -> CharacterArmPose.WAVE
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CharacterAvatar(
            character = character,
            mood = mood,
            size = AppConfig.AVATAR_BUBBLE_SIZE_DP.dp,
            armPose = armPose,
            gestureWave = wavePhase,
            mouthOpenFraction = if (isSpeakingTts) mouthSync else 0f,
        )

        Canvas(
            modifier = Modifier
                .width(10.dp)
                .height(16.dp),
        ) {
            val triangle = Path().apply {
                moveTo(size.width, 0f)
                lineTo(0f, size.height * 0.5f)
                lineTo(size.width, size.height)
                close()
            }
            drawPath(path = triangle, color = ext.cardLip)
        }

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
                        text = roleOverride ?: character.roleTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                IconButton(
                    onClick = onToggleSpeak,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("character_speak_button"),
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

            if (!headlineBadge.isNullOrBlank()) {
                Text(
                    text = headlineBadge,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            Text(
                text = dialogueText,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
