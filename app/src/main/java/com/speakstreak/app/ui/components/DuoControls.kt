/*
 * Feature: Authentic Duolingo 3D Tactile Controls & Path Nodes (DuoControls)
 *
 * Detailed Overview:
 * Implements Duolingo's signature tactile geometry across both Dark (#131F24) and Light (#FFFFFF)
 * themes:
 * 1. Duo3DButton: Rounded 16.dp button with a 4.dp solid darker bottom lip (AppConfig.DUO_BUTTON_LIP_DP)
 *    that smoothly compresses downward on touch press via MutableInteractionSource + animateDpAsState,
 *    giving every CTA ("START", "CHECK", "CONTINUE", "GET GEMINI COACHING") genuine physical snap.
 * 2. Duo3DCard: Rounded 18.dp card container with a 2.dp outline border and 3.dp structural bottom lip.
 * 3. DuoLessonNode: Circular 78.dp 3D path node with a 6.dp bottom lip, animated floating "START"
 *    callout pill on the current active lesson, Crown/Checkmark/Icon badges, and accessible touch targets.
 *
 * Primary Use Cases:
 * 1. Primary & Secondary CTAs: Green, Sky Blue, Streak Orange, Coral Red, Crown Gold, Purple, and Outline buttons.
 * 2. Winding 4-Lesson Path: Circular 3D nodes rendered along HomePathScreen's S-curve path.
 * 3. Tactile Bento & Option Cards: Clean Duolingo-bordered cards across all screens.
 */
package com.speakstreak.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
 * Signature Duolingo tactile 3D button with a 4.dp darker bottom lip that compresses smoothly on press.
 *
 * @param onClick Callback invoked when the button is tapped.
 * @param modifier Compose Modifier (include testTag and width rules).
 * @param style Color variant from DuoButtonStyle.
 * @param enabled Whether the button accepts taps; renders flat muted disabled styling when false.
 * @param contentPadding Inner padding around button label/icon content.
 * @param content RowScope composable content (icons + bold uppercase label).
 */
@Composable
fun Duo3DButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: DuoButtonStyle = DuoButtonStyle.GREEN,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 13.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val ext = SpeakStreakTheme.extendedColors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val maxLip = AppConfig.DUO_BUTTON_LIP_DP.dp
    val currentPressOffset by animateDpAsState(
        targetValue = if (!enabled) maxLip else if (isPressed) maxLip else 0.dp,
        animationSpec = spring(stiffness = 900f),
        label = "duo_btn_press_offset",
    )

    val palette = resolveButtonPalette(style = style, enabled = enabled)
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        // Bottom 3D lip base
        if (enabled) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(top = maxLip)
                    .clip(shape)
                    .background(palette.lip),
            )
        }

        // Top movable button face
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
            androidx.compose.material3.ProvideTextStyle(
                value = MaterialTheme.typography.titleMedium.copy(
                    color = palette.text,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp,
                ),
            ) {
                content()
            }
        }

        // Disabled flat border overlay so disabled CTA still looks crisp like Duolingo's grey "CHECK"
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
                androidx.compose.material3.ProvideTextStyle(
                    value = MaterialTheme.typography.titleMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp,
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
 * @param cornerRadius Rounded corner radius (defaults to 18.dp).
 * @param contentPadding Inner padding around card children.
 * @param content ColumnScope children inside the card.
 */
@Composable
fun Duo3DCard(
    modifier: Modifier = Modifier,
    containerColor: Color = SpeakStreakTheme.extendedColors.cardFace,
    borderColor: Color = SpeakStreakTheme.extendedColors.cardLip,
    cornerRadius: Dp = 18.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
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
 * Features a 6.dp darker bottom lip that compresses on press, an animated bouncing "START" callout
 * pill above the active node, gold stars/checkmarks on completed nodes, and tap-any-node support.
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
        animationSpec = spring(stiffness = 850f),
        label = "lesson_node_press",
    )

    val (faceColor, lipColor, iconTint) = resolveNodeColors(
        lesson = lesson,
        isCompleted = isCompleted,
        isCurrentActive = isCurrentActive,
    )

    val infiniteTransition = rememberInfiniteTransition(label = "start_pill_bounce")
    val bounceOffsetY by infiniteTransition.animateFloat(
        initialValue = -4f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "start_pill_offset_y",
    )

    Column(
        modifier = modifier.testTag("lesson_node_${lesson.stepNumber}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (isCurrentActive) {
            Box(
                modifier = Modifier
                    .offset(y = bounceOffsetY.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ext.cardFace)
                    .border(width = 2.dp, color = ext.cardLip, shape = RoundedCornerShape(12.dp))
                    .clickable(onClick = onClick)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Text(
                    text = startBadgeLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp,
                    ),
                    color = faceColor,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        // Outer glowing halo ring on the active node
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(if (isCurrentActive) 94.dp else 82.dp)
                .then(
                    if (isCurrentActive) {
                        Modifier
                            .border(
                                width = 4.dp,
                                color = faceColor.copy(alpha = 0.38f),
                                shape = CircleShape,
                            )
                            .padding(6.dp)
                    } else {
                        Modifier
                    },
                ),
        ) {
            // 3D circular button with 6dp bottom lip
            Box(
                modifier = Modifier
                    .size(width = 76.dp, height = 82.dp)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = onClick,
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .offset(y = lipDp)
                        .clip(CircleShape)
                        .background(lipColor),
                )
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .offset(y = pressOffset)
                        .clip(CircleShape)
                        .background(faceColor)
                        .then(
                            if (!isCompleted && !isCurrentActive) {
                                Modifier.border(2.dp, ext.cardLip, CircleShape)
                            } else {
                                Modifier
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    // Subtle glossy highlight arc at top of colored nodes
                    if (isCompleted || isCurrentActive) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 8.dp)
                                .size(width = 36.dp, height = 10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.24f)),
                        )
                    }

                    Icon(
                        imageVector = resolveLessonIcon(lesson = lesson, isCompleted = isCompleted),
                        contentDescription = "${lesson.title}, +${lesson.xpReward} XP",
                        tint = iconTint,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = lesson.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (isCompleted) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = ext.crownGold,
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
            ext.crownGold,
            ext.crownGoldLip,
            Color(0xFF2B1D00),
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
 * Picks the Crisp Material Symbol icon representing a LessonType or completed trophy/check state.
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
