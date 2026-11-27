/*
 * Feature: Duolingo-Style Expressive Compose Vector Character Avatars (CharacterAvatar)
 *
 * Detailed Overview:
 * Renders SpeakStreak's 4 Indian workplace personas (Vikram, Meera, Kabir, Dr. Ananya) purely via
 * crisp Jetpack Compose Canvas geometry—zero external bitmap files required—with distinct hairstyles,
 * outfits, accessories, and expressive facial moods (NEUTRAL, SKEPTICAL, HAPPY, CHEERING):
 * - Vikram: Silver-streaked hair, warm full beard, rectangular CFO glasses, Streak Orange blazer.
 * - Meera: Deadpan Lily-inspired purple bob bangs, dark plum collar, cool minimal eyebrows.
 * - Kabir: Energetic swept hair tuft, Feather Green varsity collar, bright confident smile.
 * - Dr. Ananya: Composed dark bun, crimson bindi, Sky Blue medical/mentor lapel.
 *
 * Primary Use Cases:
 * 1. Winding Path Mascots: Positioned standing beside path lesson nodes on HomePathScreen.
 * 2. Dialogue Speech Bubbles: Anchors CharacterDialogueBubble in Skill Lessons, Voice Drills,
 *    and CoachingResultScreen.
 */
package com.speakstreak.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.speakstreak.app.model.CharacterMood
import com.speakstreak.app.model.CoachCharacter
import com.speakstreak.app.ui.theme.SpeakStreakTheme

/**
 * Draws an expressive circular Duolingo-style vector portrait for any CoachCharacter and CharacterMood.
 *
 * @param character Persona to illustrate (VIKRAM, MEERA, KABIR, DR_ANANYA).
 * @param mood Facial expression (NEUTRAL, SKEPTICAL, HAPPY, CHEERING).
 * @param size Diameter of the circular avatar badge.
 * @param modifier Additional Compose Modifier.
 */
@Composable
fun CharacterAvatar(
    character: CoachCharacter,
    mood: CharacterMood,
    size: Dp = 68.dp,
    modifier: Modifier = Modifier,
) {
    val ext = SpeakStreakTheme.extendedColors
    val accentColor = Color(character.accentHex)
    val secondaryColor = Color(character.secondaryHex)
    val bgTint = accentColor.copy(alpha = if (ext.isDark) 0.22f else 0.16f)

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgTint)
            .border(width = 2.5.dp, color = accentColor, shape = CircleShape)
            .semantics {
                contentDescription = "${character.displayName}, ${character.roleTitle}"
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height

            val skinTone = when (character) {
                CoachCharacter.VIKRAM -> Color(0xFFD59B6A)
                CoachCharacter.MEERA -> Color(0xFFE0AC7E)
                CoachCharacter.KABIR -> Color(0xFFCF9363)
                CoachCharacter.DR_ANANYA -> Color(0xFFD99E6E)
            }
            val hairColor = when (character) {
                CoachCharacter.VIKRAM -> Color(0xFF2D333B)
                CoachCharacter.MEERA -> Color(0xFF4A2574)
                CoachCharacter.KABIR -> Color(0xFF1E242B)
                CoachCharacter.DR_ANANYA -> Color(0xFF231F20)
            }

            // Shoulders / blazer torso
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(w * 0.18f, h * 0.68f),
                size = Size(w * 0.64f, h * 0.40f),
                cornerRadius = CornerRadius(w * 0.24f, w * 0.24f),
            )
            // Shirt V-neck / lapel detail
            drawCircle(
                color = secondaryColor,
                radius = w * 0.09f,
                center = Offset(w * 0.50f, h * 0.74f),
            )

            // Back hair silhouettes for Dr. Ananya (top bun) and Meera (sleek bob)
            if (character == CoachCharacter.DR_ANANYA) {
                drawCircle(
                    color = hairColor,
                    radius = w * 0.14f,
                    center = Offset(w * 0.50f, h * 0.18f),
                )
            }
            if (character == CoachCharacter.MEERA) {
                drawRoundRect(
                    color = hairColor,
                    topLeft = Offset(w * 0.22f, h * 0.24f),
                    size = Size(w * 0.56f, h * 0.46f),
                    cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
                )
            }

            // Head base
            drawCircle(
                color = skinTone,
                radius = w * 0.25f,
                center = Offset(w * 0.50f, h * 0.46f),
            )

            // Character-specific hair & accessories
            drawCharacterFeatures(
                character = character,
                hairColor = hairColor,
                secondaryColor = secondaryColor,
            )

            // Expressive eyes, brows, and mouth for mood
            drawFacialExpression(
                character = character,
                mood = mood,
                accentColor = secondaryColor,
            )
        }
    }
}

/**
 * Draws hair, beard, glasses, or bindi details unique to each CoachCharacter using Canvas geometry.
 *
 * @param character Persona being drawn.
 * @param hairColor Primary hair fill color.
 * @param secondaryColor Secondary detail color.
 */
private fun DrawScope.drawCharacterFeatures(
    character: CoachCharacter,
    hairColor: Color,
    secondaryColor: Color,
) {
    val w = size.width
    val h = size.height

    when (character) {
        CoachCharacter.VIKRAM -> {
            // Top hair + silver temples
            drawArc(
                color = hairColor,
                startAngle = 185f,
                sweepAngle = 170f,
                useCenter = true,
                topLeft = Offset(w * 0.24f, h * 0.19f),
                size = Size(w * 0.52f, h * 0.34f),
            )
            // Full CFO beard along lower jaw
            drawArc(
                color = hairColor,
                startAngle = 10f,
                sweepAngle = 160f,
                useCenter = true,
                topLeft = Offset(w * 0.26f, h * 0.38f),
                size = Size(w * 0.48f, h * 0.34f),
            )
            // Crisp rectangular glasses
            val frameStroke = Stroke(width = w * 0.026f)
            drawRoundRect(
                color = Color(0xFF1B2B32),
                topLeft = Offset(w * 0.31f, h * 0.40f),
                size = Size(w * 0.16f, h * 0.10f),
                cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
                style = frameStroke,
            )
            drawRoundRect(
                color = Color(0xFF1B2B32),
                topLeft = Offset(w * 0.53f, h * 0.40f),
                size = Size(w * 0.16f, h * 0.10f),
                cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
                style = frameStroke,
            )
            drawLine(
                color = Color(0xFF1B2B32),
                start = Offset(w * 0.47f, h * 0.45f),
                end = Offset(w * 0.53f, h * 0.45f),
                strokeWidth = w * 0.025f,
            )
        }

        CoachCharacter.MEERA -> {
            // Straight purple bangs across forehead
            drawRoundRect(
                color = hairColor,
                topLeft = Offset(w * 0.24f, h * 0.20f),
                size = Size(w * 0.52f, h * 0.18f),
                cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
            )
        }

        CoachCharacter.KABIR -> {
            // Swept energetic hair crown + quiff
            drawArc(
                color = hairColor,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(w * 0.24f, h * 0.18f),
                size = Size(w * 0.52f, h * 0.34f),
            )
            drawCircle(
                color = hairColor,
                radius = w * 0.09f,
                center = Offset(w * 0.60f, h * 0.21f),
            )
        }

        CoachCharacter.DR_ANANYA -> {
            // Side-parted smooth hair + crimson bindi
            drawArc(
                color = hairColor,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(w * 0.24f, h * 0.20f),
                size = Size(w * 0.52f, h * 0.30f),
            )
            drawCircle(
                color = Color(0xFFD92D20),
                radius = w * 0.022f,
                center = Offset(w * 0.50f, h * 0.38f),
            )
            // Subtle gold earrings
            drawCircle(
                color = secondaryColor,
                radius = w * 0.028f,
                center = Offset(w * 0.24f, h * 0.50f),
            )
            drawCircle(
                color = secondaryColor,
                radius = w * 0.028f,
                center = Offset(w * 0.76f, h * 0.50f),
            )
        }
    }
}

/**
 * Draws eyes, eyebrows, mouth, and celebratory sparkles matching CharacterMood.
 *
 * @param character Persona being drawn (adjusts mouth contrast over Vikram's beard).
 * @param mood Active CharacterMood.
 * @param accentColor Sparkle color used in CHEERING mood.
 */
private fun DrawScope.drawFacialExpression(
    character: CoachCharacter,
    mood: CharacterMood,
    accentColor: Color,
) {
    val w = size.width
    val h = size.height
    val eyeColor = Color(0xFF141E24)
    val browStroke = w * 0.032f

    // Eyes
    if (mood == CharacterMood.CHEERING) {
        // Happy curved squinting eyes ^ ^
        drawArc(
            color = eyeColor,
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(w * 0.34f, h * 0.42f),
            size = Size(w * 0.10f, h * 0.08f),
            style = Stroke(width = browStroke, cap = StrokeCap.Round),
        )
        drawArc(
            color = eyeColor,
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(w * 0.56f, h * 0.42f),
            size = Size(w * 0.10f, h * 0.08f),
            style = Stroke(width = browStroke, cap = StrokeCap.Round),
        )
    } else {
        drawCircle(color = eyeColor, radius = w * 0.033f, center = Offset(w * 0.39f, h * 0.45f))
        drawCircle(color = eyeColor, radius = w * 0.033f, center = Offset(w * 0.61f, h * 0.45f))
        drawCircle(color = Color.White, radius = w * 0.012f, center = Offset(w * 0.40f, h * 0.44f))
        drawCircle(color = Color.White, radius = w * 0.012f, center = Offset(w * 0.62f, h * 0.44f))
    }

    // Eyebrows
    when (mood) {
        CharacterMood.SKEPTICAL -> {
            // Left brow flat/furrowed, right brow arched high
            drawLine(
                color = eyeColor,
                start = Offset(w * 0.33f, h * 0.38f),
                end = Offset(w * 0.44f, h * 0.40f),
                strokeWidth = browStroke,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = eyeColor,
                start = Offset(w * 0.56f, h * 0.39f),
                end = Offset(w * 0.67f, h * 0.34f),
                strokeWidth = browStroke,
                cap = StrokeCap.Round,
            )
        }
        else -> {
            drawLine(
                color = eyeColor,
                start = Offset(w * 0.34f, h * 0.37f),
                end = Offset(w * 0.44f, h * 0.37f),
                strokeWidth = browStroke * 0.85f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = eyeColor,
                start = Offset(w * 0.56f, h * 0.37f),
                end = Offset(w * 0.66f, h * 0.37f),
                strokeWidth = browStroke * 0.85f,
                cap = StrokeCap.Round,
            )
        }
    }

    // Mouth
    val mouthColor = if (character == CoachCharacter.VIKRAM) Color.White else Color(0xFF231F20)
    when (mood) {
        CharacterMood.NEUTRAL -> {
            drawArc(
                color = mouthColor,
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(w * 0.43f, h * 0.52f),
                size = Size(w * 0.14f, h * 0.07f),
                style = Stroke(width = browStroke, cap = StrokeCap.Round),
            )
        }
        CharacterMood.SKEPTICAL -> {
            // Slight asymmetric flat smirk
            drawLine(
                color = mouthColor,
                start = Offset(w * 0.42f, h * 0.57f),
                end = Offset(w * 0.58f, h * 0.55f),
                strokeWidth = browStroke,
                cap = StrokeCap.Round,
            )
        }
        CharacterMood.HAPPY -> {
            drawArc(
                color = mouthColor,
                startAngle = 10f,
                sweepAngle = 160f,
                useCenter = false,
                topLeft = Offset(w * 0.40f, h * 0.50f),
                size = Size(w * 0.20f, h * 0.11f),
                style = Stroke(width = browStroke, cap = StrokeCap.Round),
            )
        }
        CharacterMood.CHEERING -> {
            // Wide open grin + celebratory star dots
            drawArc(
                color = Color.White,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(w * 0.39f, h * 0.51f),
                size = Size(w * 0.22f, h * 0.13f),
            )
            drawCircle(color = accentColor, radius = w * 0.032f, center = Offset(w * 0.16f, h * 0.24f))
            drawCircle(color = accentColor, radius = w * 0.026f, center = Offset(w * 0.84f, h * 0.24f))
        }
    }
}
