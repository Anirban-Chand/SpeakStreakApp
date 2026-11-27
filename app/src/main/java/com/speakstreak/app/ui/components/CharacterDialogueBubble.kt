/*
 * Feature: Duolingo Comic Speech Bubble with Indian English TTS Playback (CharacterDialogueBubble)
 *
 * Detailed Overview:
 * Pairs an expressive CharacterAvatar on the left with a crisp Duolingo-styled rounded speech
 * bubble (2.dp border, pointer tail toward the speaker, persona name/role badge, optional reaction
 * headline, and a 48.dp speaker IconButton) that speaks or stops the character's dialogue line via
 * CharacterVoicePlayer ("en-IN" TextToSpeech).
 *
 * Primary Use Cases:
 * 1. Lesson 1 & 2 Skill Prompts: Kabir, Meera, Vikram, or Dr. Ananya introduces the scenario.
 * 2. Lesson 3 & 4 Voice / Boss Prompts: Speaks the 60s workplace scenario aloud on tap.
 * 3. Coaching Result Reaction: Speaks dynamic Clarity Score feedback (<65 skeptical, 65-79 happy,
 *    80+ cheering) right at the top of CoachingResultScreen.
 */
package com.speakstreak.app.ui.components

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
import com.speakstreak.app.model.CharacterMood
import com.speakstreak.app.model.CoachCharacter
import com.speakstreak.app.ui.theme.SpeakStreakTheme

/**
 * Renders a Duolingo character + comic speech bubble row with an accessible en-IN speaker button.
 *
 * @param character Persona speaking the line.
 * @param mood Facial expression rendered on the avatar.
 * @param dialogueText Spoken/displayed scenario or coaching reaction text.
 * @param isSpeakingTts True when CharacterVoicePlayer is currently synthesizing speech.
 * @param onToggleSpeak Callback triggered when the speaker/stop button is pressed.
 * @param modifier Compose Modifier applied to the outer Row.
 * @param headlineBadge Optional bold pill headline above the dialogue text (e.g., "Boardroom Ready!").
 */
@Composable
fun CharacterDialogueBubble(
    character: CoachCharacter,
    mood: CharacterMood,
    dialogueText: String,
    isSpeakingTts: Boolean,
    onToggleSpeak: () -> Unit,
    modifier: Modifier = Modifier,
    headlineBadge: String? = null,
) {
    val ext = SpeakStreakTheme.extendedColors
    val accentColor = Color(character.accentHex)
    val bubbleShape = RoundedCornerShape(18.dp)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        CharacterAvatar(
            character = character,
            mood = mood,
            size = 68.dp,
            modifier = Modifier.padding(top = 4.dp),
        )

        // Left-pointing comic speech pointer triangle
        Canvas(
            modifier = Modifier
                .padding(top = 26.dp)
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = character.displayName,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = accentColor,
                    )
                    Text(
                        text = "· ${character.roleTitle}",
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
                            .size(34.dp)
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
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
