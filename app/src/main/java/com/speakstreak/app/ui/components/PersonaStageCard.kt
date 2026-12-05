package com.speakstreak.app.ui.components

import android.annotation.SuppressLint
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Replay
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.speakstreak.app.model.CoachCharacter
import com.speakstreak.app.ui.theme.IbmPlexMono
import com.speakstreak.app.ui.theme.SpatialGlassCard
import com.speakstreak.app.ui.theme.SpeakStreakTheme
import java.util.Locale

private val StudioBackdrop = Color(0xFF0D181A)
private val StudioRimGlow = Color(0xFF2FD6A1)

/**
 * Option 2 Studio-Matted 3D Persona Stage (`18.dp` radius):
 * - Dark studio-matted frame (`#0D181A` backdrop + `#2FD6A1` radial rim glow) so bundled 512x512
 *   obsidian PNG portraits (`persona_<id>`) blend seamlessly in both Light and Dark themes.
 * - Top-right `Chirp 3 HD · en-IN` micro-pill with animated pulse when speaking + Replay tap action.
 * - Bottom-left Character Name + Role subtitle in crisp white over dark studio scrim.
 * - Optional sleek horizontal row of circular 3D portrait chips below stage with 2.dp primary ring.
 */
@SuppressLint("DiscouragedApi")
@Composable
fun PersonaStageCard(
    character: CoachCharacter,
    roleLabel: String,
    dialogueText: String,
    isSpeakingTts: Boolean,
    modifier: Modifier = Modifier,
    headlineBadge: String? = null,
    onToggleSpeak: (() -> Unit)? = null,
    selectorCharacters: List<CoachCharacter>? = null,
    onSelectCharacter: ((CoachCharacter) -> Unit)? = null,
) {
    val spatial = SpeakStreakTheme.spatial
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val personaId = character.name.lowercase(Locale.ROOT)
    val drawableResId = remember(personaId) {
        context.resources.getIdentifier("persona_$personaId", "drawable", context.packageName)
    }

    val infinite = rememberInfiniteTransition(label = "persona_voice_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "chirp_pulse",
    )

    val stageShape = RoundedCornerShape(18.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("persona_stage_card_$personaId"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Wide Dark Studio-Matted 3D Portrait Stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(198.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = stageShape,
                    ambientColor = Color.Black.copy(alpha = 0.35f),
                    spotColor = StudioRimGlow.copy(alpha = if (isSpeakingTts) 0.45f else 0.16f),
                )
                .clip(stageShape)
                .background(StudioBackdrop)
                .border(
                    width = if (isSpeakingTts) 1.5.dp else 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            StudioRimGlow.copy(alpha = if (isSpeakingTts) 0.85f else 0.42f),
                            StudioRimGlow.copy(alpha = 0.14f),
                        ),
                    ),
                    shape = stageShape,
                ),
        ) {
            // Subtle #2FD6A1 radial studio rim glow behind portrait
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width * 0.52f, size.height * 0.46f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            StudioRimGlow.copy(alpha = if (isSpeakingTts) 0.28f * pulse else 0.18f),
                            StudioRimGlow.copy(alpha = 0.06f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = size.maxDimension * 0.56f,
                    ),
                )
                if (isSpeakingTts) {
                    drawCircle(
                        color = StudioRimGlow.copy(alpha = 0.32f * pulse),
                        radius = size.minDimension * (0.38f + pulse * 0.08f),
                        center = center,
                        style = Stroke(width = 1.6.dp.toPx()),
                    )
                }
            }

            if (drawableResId != 0) {
                Image(
                    painter = painterResource(id = drawableResId),
                    contentDescription = character.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                // Sleek 3D monogram fallback when drawable absent
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        StudioRimGlow.copy(alpha = 0.28f),
                                        Color(0xFF132427),
                                    ),
                                ),
                            )
                            .border(1.5.dp, StudioRimGlow.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = initialsFor(character),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = IbmPlexMono,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = Color.White,
                        )
                    }
                }
            }

            // Bottom gradient scrim keeping Character Name & Role crisp white over portrait
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                StudioBackdrop.copy(alpha = 0.88f),
                                StudioBackdrop.copy(alpha = 0.96f),
                            ),
                        ),
                    ),
            )

            // Optional compact headline badge (top-left) when CoachingResultScreen or Lesson passes one
            if (!headlineBadge.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(StudioBackdrop.copy(alpha = 0.82f))
                        .border(1.dp, StudioRimGlow.copy(alpha = 0.42f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = headlineBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = StudioRimGlow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Top-right Chirp 3 HD · en-IN micro-pill + Replay tap action
            val pillClickableModifier = if (onToggleSpeak != null) {
                Modifier.clickable(
                    role = Role.Button,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleSpeak()
                    },
                )
            } else {
                Modifier
            }
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(StudioBackdrop.copy(alpha = 0.86f))
                    .border(
                        width = 1.dp,
                        color = StudioRimGlow.copy(alpha = if (isSpeakingTts) 0.9f else 0.42f),
                        shape = RoundedCornerShape(999.dp),
                    )
                    .then(pillClickableModifier)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("stage_speak_toggle_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSpeakingTts) StudioRimGlow.copy(alpha = pulse) else StudioRimGlow,
                        ),
                )
                Text(
                    text = "Chirp 3 HD \u00b7 en-IN",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = IbmPlexMono,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = Color.White,
                    maxLines = 1,
                )
                if (isSpeakingTts) {
                    MicroEqualizerBadge(accentColor = StudioRimGlow)
                }
                if (onToggleSpeak != null) {
                    Icon(
                        imageVector = if (isSpeakingTts) Icons.Filled.Stop else Icons.Filled.Replay,
                        contentDescription = if (isSpeakingTts) "Stop voice" else "Replay voice",
                        tint = StudioRimGlow,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }

            // Bottom-left Character Name + Role subtitle in crisp white
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = character.displayName,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    maxLines = 1,
                )
                Text(
                    text = roleLabel,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Sleek horizontal row of circular 3D portrait selector chips directly below stage
        if (!selectorCharacters.isNullOrEmpty() && onSelectCharacter != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("persona_selector_strip"),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                selectorCharacters.forEach { candidate ->
                    val isSelected = candidate == character
                    PersonaCircularChipItem(
                        character = candidate,
                        selected = isSelected,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSelectCharacter(candidate)
                        },
                    )
                }
            }
        }

        // Optional speech bubble caption (used by Skill Lesson, Drill Recorder, and Debrief screens)
        if (dialogueText.isNotBlank()) {
            SpatialGlassCard(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = dialogueText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = spatial.textPrimary,
                )
            }
        }
    }
}

@Composable
private fun MicroEqualizerBadge(accentColor: Color) {
    val infinite = rememberInfiniteTransition(label = "persona_eq_bars")
    val barScales = listOf(220, 310, 180, 270).mapIndexed { index, duration ->
        infinite.animateFloat(
            initialValue = 0.28f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = duration, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "eq_bar_$index",
        )
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        barScales.forEach { state ->
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height((10f * state.value).dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(accentColor),
            )
        }
    }
}

@SuppressLint("DiscouragedApi")
@Composable
fun PersonaPortraitCircle(
    character: CoachCharacter,
    size: Dp,
    modifier: Modifier = Modifier,
    borderWidth: Dp = 1.5.dp,
    borderColor: Color = SpeakStreakTheme.spatial.borderTop,
) {
    val context = LocalContext.current
    val personaId = character.name.lowercase(Locale.ROOT)
    val drawableResId = remember(personaId) {
        context.resources.getIdentifier("persona_$personaId", "drawable", context.packageName)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(StudioBackdrop)
            .border(width = borderWidth, color = borderColor, shape = CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (drawableResId != 0) {
            Image(
                painter = painterResource(id = drawableResId),
                contentDescription = character.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = initialsFor(character),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = IbmPlexMono,
                    fontWeight = FontWeight.ExtraBold,
                ),
                color = Color.White,
            )
        }
    }
}

/**
 * Compact Mentor & Challenger overlapping circular 3D portrait duo badge for a CareerTrack.
 */
@Composable
fun PersonaDuoBadge(
    mentor: CoachCharacter,
    challenger: CoachCharacter,
    modifier: Modifier = Modifier,
    avatarSize: Dp = 36.dp,
) {
    val spatial = SpeakStreakTheme.spatial
    val step = avatarSize * 0.62f

    Box(
        modifier = modifier
            .width(avatarSize + step)
            .height(avatarSize),
    ) {
        PersonaPortraitCircle(
            character = mentor,
            size = avatarSize,
            borderWidth = 1.5.dp,
            borderColor = spatial.emerald.copy(alpha = 0.72f),
            modifier = Modifier.align(Alignment.CenterStart),
        )
        PersonaPortraitCircle(
            character = challenger,
            size = avatarSize,
            borderWidth = 2.dp,
            borderColor = spatial.glassCard,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = step),
        )
    }
}

@Composable
private fun PersonaCircularChipItem(
    character: CoachCharacter,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val spatial = SpeakStreakTheme.spatial
    val personaId = character.name.lowercase(Locale.ROOT)

    Column(
        modifier = Modifier
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 2.dp)
            .testTag("persona_chip_$personaId"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        PersonaPortraitCircle(
            character = character,
            size = 50.dp,
            borderWidth = if (selected) 2.dp else 1.dp,
            borderColor = if (selected) spatial.emerald else spatial.borderTop,
        )

        Text(
            text = character.displayName,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
            ),
            color = if (selected) spatial.emerald else spatial.textSecondary,
            maxLines = 1,
        )
    }
}

private fun initialsFor(character: CoachCharacter): String = when (character) {
    CoachCharacter.KABIR -> "KB"
    CoachCharacter.NAINA -> "NN"
    CoachCharacter.ANANYA -> "AN"
    CoachCharacter.ROHAN -> "RH"
    CoachCharacter.ARJUN -> "AR"
    CoachCharacter.TARA -> "TR"
}
