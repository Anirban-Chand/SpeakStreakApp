/*
 * Feature: Authentic Duolingo 3D Tactile Controls, Spring Physics & Path Nodes (DuoControls)
 *
 * Detailed Overview:
 * Implements Duolingo's signature tactile geometry and bouncy spring motion across both Dark
 * (#131F24) and Light (#FFFFFF) themes:
 * 1. Duo3DButton: Rounded 16.dp button with a 4.dp solid darker bottom lip that compresses smoothly
 *    using spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow).
 * 2. Duo3DCard: Crisp bordered 18.dp card with structural 3.dp bottom lip and generous padding.
 * 3. DuoLessonNode: Circular 78.dp 3D path node with bouncy spring press physics, a gentle
 *    continuous vertical float animation on the active "START" callout pill, and a soft pulsing
 *    halo ring behind the active lesson node.
 *
 * Primary Use Cases:
 * 1. Tactile CTAs: Green, Sky Blue, Streak Orange, Coral Red, Crown Gold, Purple, and Outline buttons.
 * 2. Winding S-Curve Path Nodes: Renders interactive lesson nodes with zero title/connector overlap.
 * 3. Consistent Card Depth: Shared across HomePathScreen, Skill Lessons, Recorder, and Coaching Result.
 */
package com.speakstreak.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.speakstreak.app.audio.LocalSoundEffectsPlayer
import com.speakstreak.app.audio.SoundEffect
import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.model.Lesson
import com.speakstreak.app.model.LessonType
import com.speakstreak.app.ui.theme.SpeakStreakTheme

/**
 * Semantic color variants supported by Duo3DButton.
 */
enum class DuoButtonStyle {
    /** Signature Feather Green (#58CC02) primary action button. */
    GREEN,

    /** Sky Blue (#1CB0F6) secondary action button. */
    BLUE,

    /** Streak Orange (#FF9600) energetic action button. */
    ORANGE,

    /** Coral Red (#FF4B4B) error/retry check button. */
    RED,

    /** Crown Gold (#FFC800) boss/mastery celebration button. */
    GOLD,

    /** Mastery Purple (#CE82FF) boss roleplay button. */
    PURPLE,

    /** Neutral card-face button with 2.dp border and 4.dp structural lip. */
    OUTLINE,
}

/**
 * Resolved face, 3D bottom lip, border, and foreground colors for a Duo3DButton.
 */
private data class DuoButtonPalette(
    val face: Color,
    val lip: Color,
    val text: Color,
    val border: Color? = null,
)

/**
 * Signature Duolingo tactile 3D button with a 4.dp darker bottom lip using bouncy spring physics.
 *
 * @param onClick Callback invoked when the button is tapped.
 * @param modifier Compose Modifier (include testTag and width rules).
 * @param style Color variant from DuoButtonStyle.
 * @param enabled Whether the button accepts taps; renders flat muted disabled styling when false.
 * @param playTapSound True to play SoundEffect.BUTTON_TAP automatically; false when the caller plays a dedicated chime.
 * @param contentPadding Inner padding around button label/icon content.
 * @param content RowScope composable content (icons + bold uppercase label).
 */
@Composable
fun Duo3DButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: DuoButtonStyle = DuoButtonStyle.GREEN,
    enabled: Boolean = true,
    playTapSound: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val ext = SpeakStreakTheme.extendedColors
    val playSoundEffect = LocalSoundEffectsPlayer.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val maxLip = AppConfig.DUO_BUTTON_LIP_DP.dp
    val currentPressOffset by animateDpAsState(
        targetValue = if (!enabled) maxLip else if (isPressed) maxLip else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "duo_btn_spring_press",
    )

    val palette = resolveButtonPalette(style = style, enabled = enabled)
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 54.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    if (playTapSound) {
                        playSoundEffect(SoundEffect.BUTTON_TAP)
                    }
                    onClick()
                },
            ),
    ) {
        if (enabled) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(top = maxLip)
                    .clip(shape)
                    .background(palette.lip),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = maxLip)
                .offset(y = if (enabled) currentPressOffset else 0.dp)
                .clip(shape)
                .background(palette.face)
                .then(
                    if (palette.border != null) {
                        Modifier.border(width = 2.dp, color = palette.border, shape = shape)
                    } else {
                        Modifier
                    },
                )
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProvideTextStyle(
                value = MaterialTheme.typography.titleMedium.copy(
                    color = palette.text,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.7.sp,
                ),
            ) {
                content()
            }
        }

        if (!enabled) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 2.dp)
                    .clip(shape)
                    .background(ext.surfaceElevated)
                    .border(width = 2.dp, color = ext.cardLip, shape = shape)
                    .padding(contentPadding),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ProvideTextStyle(
                    value = MaterialTheme.typography.titleMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.7.sp,
                    ),
                ) {
                    content()
                }
            }
        }
    }
}

/**
 * Resolves the face, lip, border, and foreground colors for a DuoButtonStyle in Light/Dark mode.
 *
 * @param style Selected DuoButtonStyle.
 * @param enabled Whether the button is enabled.
 * @return Resolved DuoButtonPalette.
 */
@Composable
private fun resolveButtonPalette(style: DuoButtonStyle, enabled: Boolean): DuoButtonPalette {
    val ext = SpeakStreakTheme.extendedColors
    if (!enabled) {
        return DuoButtonPalette(
            face = ext.surfaceElevated,
            lip = ext.cardLip,
            text = MaterialTheme.colorScheme.onSurfaceVariant,
            border = ext.cardLip,
        )
    }
    return when (style) {
        DuoButtonStyle.GREEN -> DuoButtonPalette(
            face = ext.featherGreen,
            lip = ext.featherGreenLip,
            text = if (ext.isDark) Color(0xFF0A1F00) else Color.White,
        )
        DuoButtonStyle.BLUE -> DuoButtonPalette(
            face = ext.skyBlue,
            lip = ext.skyBlueLip,
            text = if (ext.isDark) Color(0xFF041E2B) else Color.White,
        )
        DuoButtonStyle.ORANGE -> DuoButtonPalette(
            face = ext.streakOrange,
            lip = ext.streakOrangeLip,
            text = if (ext.isDark) Color(0xFF241200) else Color.White,
        )
        DuoButtonStyle.RED -> DuoButtonPalette(
            face = ext.coralRed,
            lip = ext.coralRedLip,
            text = Color.White,
        )
        DuoButtonStyle.GOLD -> DuoButtonPalette(
            face = ext.crownGold,
            lip = ext.crownGoldLip,
            text = Color(0xFF2B1D00),
        )
        DuoButtonStyle.PURPLE -> DuoButtonPalette(
            face = ext.masteryPurple,
            lip = ext.masteryPurpleLip,
            text = if (ext.isDark) Color(0xFF1F0833) else Color.White,
        )
        DuoButtonStyle.OUTLINE -> DuoButtonPalette(
            face = ext.cardFace,
            lip = ext.cardLip,
            text = MaterialTheme.colorScheme.onSurface,
            border = ext.cardLip,
        )
    }
}

/**
 * Rounded Duolingo card with a 2.dp perimeter border and subtle 3.dp 3D bottom lip.
 *
 * @param modifier Compose Modifier applied to the outer container.
 * @param containerColor Interior fill color (defaults to SpeakStreakTheme.extendedColors.cardFace).
 * @param borderColor Perimeter and bottom-lip color (defaults to SpeakStreakTheme.extendedColors.cardLip).
 * @param cornerRadius Rounded corner radius (defaults to 20.dp).
 * @param contentPadding Inner padding around card children.
 * @param content ColumnScope children inside the card.
 */
@Composable
fun Duo3DCard(
    modifier: Modifier = Modifier,
    containerColor: Color = SpeakStreakTheme.extendedColors.cardFace,
    borderColor: Color = SpeakStreakTheme.extendedColors.cardLip,
    cornerRadius: Dp = 20.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val lipHeight = 3.dp

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = lipHeight)
                .clip(shape)
                .background(borderColor),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = lipHeight)
                .clip(shape)
                .background(containerColor)
                .border(width = 2.dp, color = borderColor, shape = shape)
                .padding(contentPadding),
            content = content,
        )
    }
}

/**
 * Circular 3D Duolingo lesson node rendered on HomePathScreen's winding S-curve vertical path.
 * Features MediumBouncy spring push-down physics, a continuous gentle float on the active "START"
 * pill, and a soft pulsing halo ring behind the active lesson node.
 *
 * @param lesson Lesson model represented by this path node.
 * @param isCompleted True when lesson.id is in ProgressStore's completed set.
 * @param isCurrentActive True when this node is the next uncompleted lesson in the domain path.
 * @param startBadgeLabel Uppercase callout pill text ("START" or "PRACTICE").
 * @param onClick Callback invoked when the circular node or floating pill is tapped.
 * @param modifier Compose Modifier positioning the node horizontally along the winding path.
 */
@Composable
fun DuoLessonNode(
    lesson: Lesson,
    isCompleted: Boolean,
    isCurrentActive: Boolean,
    startBadgeLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = SpeakStreakTheme.extendedColors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val lipDp = 6.dp
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed) lipDp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "lesson_node_spring_press",
    )

    val (faceColor, lipColor, iconTint) = resolveNodeColors(
        lesson = lesson,
        isCompleted = isCompleted,
        isCurrentActive = isCurrentActive,
    )

    val infiniteTransition = rememberInfiniteTransition(label = "active_node_motion")
    val pillFloatY by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = AppConfig.START_PILL_FLOAT_MS,
                easing = FastOutSlowInEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "start_pill_float_y",
    )
    val haloScale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = AppConfig.NODE_HALO_PULSE_MS,
                easing = FastOutSlowInEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "active_halo_scale",
    )
    val haloAlpha by infiniteTransition.animateFloat(
        initialValue = 0.50f,
        targetValue = 0.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = AppConfig.NODE_HALO_PULSE_MS,
                easing = FastOutSlowInEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "active_halo_alpha",
    )

    Column(
        modifier = modifier
            .widthIn(max = 200.dp)
            .testTag("lesson_node_${lesson.stepNumber}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (isCurrentActive) {
            Box(
                modifier = Modifier
                    .offset(y = pillFloatY.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ext.cardFace)
                    .border(width = 2.dp, color = faceColor, shape = RoundedCornerShape(14.dp))
                    .clickable(onClick = onClick)
                    .padding(horizontal = 16.dp, vertical = 7.dp),
            ) {
                Text(
                    text = startBadgeLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.0.sp,
                    ),
                    color = faceColor,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Soft pulsing halo ring + 3D circular button
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(if (isCurrentActive) 104.dp else 86.dp),
        ) {
            if (isCurrentActive) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val baseRadius = (size.minDimension * 0.45f) * haloScale
                    drawCircle(
                        color = faceColor.copy(alpha = haloAlpha * 0.35f),
                        radius = baseRadius,
                    )
                    drawCircle(
                        color = faceColor.copy(alpha = haloAlpha),
                        radius = baseRadius,
                        style = Stroke(width = 4.5.dp.toPx()),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(width = 78.dp, height = 84.dp)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = onClick,
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .size(78.dp)
                        .offset(y = lipDp)
                        .clip(CircleShape)
                        .background(lipColor),
                )
                Box(
                    modifier = Modifier
                        .size(78.dp)
                        .offset(y = pressOffset)
                        .clip(CircleShape)
                        .background(faceColor)
                        .then(
                            if (!isCompleted && !isCurrentActive) {
                                Modifier.border(2.5.dp, ext.cardLip, CircleShape)
                            } else {
                                Modifier
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isCompleted || isCurrentActive) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 9.dp)
                                .size(width = 38.dp, height = 10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.26f)),
                        )
                    }

                    Icon(
                        imageVector = resolveLessonIcon(lesson = lesson, isCompleted = isCompleted),
                        contentDescription = "${lesson.title}, +${lesson.xpReward} XP",
                        tint = iconTint,
                        modifier = Modifier.size(33.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = lesson.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(2.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (isCompleted) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = ext.featherGreen,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = "${lesson.subtitle} · +${lesson.xpReward} XP",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * Resolves node face, 3D lip, and icon colors based on completion, active pointer, and LessonType.
 *
 * @param lesson Target Lesson.
 * @param isCompleted True if already completed.
 * @param isCurrentActive True if next active step in path.
 * @return Triple of (faceColor, lipColor, iconTint).
 */
@Composable
private fun resolveNodeColors(
    lesson: Lesson,
    isCompleted: Boolean,
    isCurrentActive: Boolean,
): Triple<Color, Color, Color> {
    val ext = SpeakStreakTheme.extendedColors
    return when {
        isCompleted && lesson.awardsCrown -> Triple(
            ext.crownGold,
            ext.crownGoldLip,
            Color(0xFF2B1D00),
        )
        isCompleted -> Triple(
            ext.featherGreen,
            ext.featherGreenLip,
            Color.White,
        )
        isCurrentActive && lesson.type == LessonType.BOSS_ROLEPLAY -> Triple(
            ext.masteryPurple,
            ext.masteryPurpleLip,
            Color.White,
        )
        isCurrentActive -> Triple(
            ext.featherGreen,
            ext.featherGreenLip,
            Color.White,
        )
        lesson.type == LessonType.BOSS_ROLEPLAY -> Triple(
            ext.surfaceElevated,
            ext.cardLip,
            ext.masteryPurple,
        )
        else -> Triple(
            ext.surfaceElevated,
            ext.cardLip,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Picks the Material Symbol icon representing a LessonType or completed trophy/check state.
 *
 * @param lesson Target Lesson.
 * @param isCompleted True if already completed.
 * @return Representative ImageVector.
 */
private fun resolveLessonIcon(lesson: Lesson, isCompleted: Boolean): ImageVector {
    if (isCompleted && lesson.awardsCrown) return Icons.Filled.EmojiEvents
    if (isCompleted) return Icons.Filled.Check
    return when (lesson.type) {
        LessonType.SHARP_OPENER -> Icons.Filled.Bolt
        LessonType.CUT_THE_FLUFF -> Icons.Filled.ContentCut
        LessonType.VOICE_DRILL -> Icons.Filled.Mic
        LessonType.BOSS_ROLEPLAY -> Icons.Filled.EmojiEvents
    }
}
