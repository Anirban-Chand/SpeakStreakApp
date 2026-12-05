package com.speakstreak.app.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Two Rooms palette tokens aligned across Sage Daylight (Light) and Obsidian Command (Dark),
 * including room-reactive cardCornerRadius (18.dp in Practice/Profile, 12.dp in Action Ops).
 */
@Immutable
data class SpatialPalette(
    val isDark: Boolean,
    val isActionOpsRoom: Boolean = false,
    val cardCornerRadius: Dp = 18.dp,
    val canvas: Color,
    val elevatedSurface: Color,
    val glassCard: Color,
    val glassCardTopSheen: Color,
    val borderTop: Color,
    val borderBottom: Color,
    val recessedTrack: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val emerald: Color,
    val emeraldHighlight: Color,
    val emeraldLip: Color,
    val onEmerald: Color,
    val xpAccent: Color = Color(0xFFF0A02E),
    val xpPillBg: Color,
    val xpPillText: Color,
    val riskHigh: Color,
    val riskHighHighlight: Color,
    val riskHighLip: Color,
    val riskMedium: Color,
    val riskMediumHighlight: Color,
    val neutralFace: Color,
    val neutralLip: Color,
)

/** Obsidian Command Dark Palette. */
val SpatialDarkPalette = SpatialPalette(
    isDark = true,
    canvas = Color(0xFF0A1214),
    elevatedSurface = Color(0xFF18262A),
    glassCard = Color(0xFF121D20),
    glassCardTopSheen = Color(0xFF172529),
    borderTop = Color(0xFF223539),
    borderBottom = Color(0xFF1A2A2E),
    recessedTrack = Color(0xFF060B0D),
    textPrimary = Color(0xFFECF4F2),
    textSecondary = Color(0xFF8CA39D),
    emerald = Color(0xFF2FD6A1),
    emeraldHighlight = Color(0xFF54E3B6),
    emeraldLip = Color(0xFF1CA87C),
    onEmerald = Color(0xFF062018),
    xpAccent = Color(0xFFF0A02E),
    xpPillBg = Color(0xFF2A2212),
    xpPillText = Color(0xFFF0A02E),
    riskHigh = Color(0xFFFF6B5E),
    riskHighHighlight = Color(0xFFFF8A80),
    riskHighLip = Color(0xFFC94439),
    riskMedium = Color(0xFFF0B24A),
    riskMediumHighlight = Color(0xFFF6C672),
    neutralFace = Color(0xFF1A282C),
    neutralLip = Color(0xFF0E171A),
)

/** Sage Daylight Light Palette. */
val SpatialLightPalette = SpatialPalette(
    isDark = false,
    canvas = Color(0xFFE3EEE6),
    elevatedSurface = Color(0xFFEDF5EF),
    glassCard = Color(0xFFF6FBF7),
    glassCardTopSheen = Color(0xFFFAFDFA),
    borderTop = Color(0xFFC6D9CB),
    borderBottom = Color(0xFFD6E5DA),
    recessedTrack = Color(0xFFD5E4D9),
    textPrimary = Color(0xFF0F1F1B),
    textSecondary = Color(0xFF4A635B),
    emerald = Color(0xFF0B6B4F),
    emeraldHighlight = Color(0xFF0E8260),
    emeraldLip = Color(0xFF074E39),
    onEmerald = Color(0xFFFFFFFF),
    xpAccent = Color(0xFFF0A02E),
    xpPillBg = Color(0xFFFEF3DC),
    xpPillText = Color(0xFF9A5B06),
    riskHigh = Color(0xFFC8372D),
    riskHighHighlight = Color(0xFFD94A40),
    riskHighLip = Color(0xFF96261E),
    riskMedium = Color(0xFFB8730F),
    riskMediumHighlight = Color(0xFFD08619),
    neutralFace = Color(0xFFDCE9DF),
    neutralLip = Color(0xFFC0D4C5),
)

internal val LocalSpatialPalette = staticCompositionLocalOf { SpatialLightPalette }

enum class SpatialButtonVariant {
    PRIMARY,
    DANGER,
    NEUTRAL,
}

/**
 * Rounded 20.dp Spatial Command surface with subtle vertical light gradient, 1.dp top-lit hairline
 * border, and soft ambient shadow.
 */
@Composable
fun SpatialGlassCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    accentBorderTint: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = SpeakStreakTheme.spatial
    val shape = RoundedCornerShape(palette.cardCornerRadius)
    val topBorder = accentBorderTint?.copy(alpha = 0.55f) ?: palette.borderTop
    val bottomBorder = accentBorderTint?.copy(alpha = 0.25f) ?: palette.borderBottom
    val shadowColor = if (palette.isDark) Color.Black.copy(alpha = 0.48f) else Color(0xFF0F1F1B).copy(alpha = 0.10f)

    Box(
        modifier = modifier
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = shadowColor,
                spotColor = shadowColor,
            )
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(palette.glassCardTopSheen, palette.glassCard),
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(colors = listOf(topBorder, bottomBorder)),
                shape = shape,
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content,
        )
    }
}

/**
 * Physical 3D push-button with a 4.dp darker extrusion layer, top specular inner-highlight line,
 * animateDpAsState compression (4.dp -> 0.dp) on press, and haptic click feedback.
 */
@Composable
fun Tactile3DButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: SpatialButtonVariant = SpatialButtonVariant.PRIMARY,
    enabled: Boolean = true,
    cornerRadius: Dp = 16.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val palette = SpeakStreakTheme.spatial
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val maxExtrusion = 4.dp
    val pressOffset by animateDpAsState(
        targetValue = if (!enabled) maxExtrusion else if (isPressed) maxExtrusion else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "tactile_3d_press",
    )

    val (faceColor, lipColor, textColor, specularColor) = when {
        !enabled -> QuadColor(
            face = palette.neutralFace.copy(alpha = 0.55f),
            lip = palette.neutralLip.copy(alpha = 0.65f),
            text = palette.textSecondary,
            specular = Color.Transparent,
        )

        variant == SpatialButtonVariant.PRIMARY -> QuadColor(
            face = palette.emerald,
            lip = palette.emeraldLip,
            text = palette.onEmerald,
            specular = palette.emeraldHighlight.copy(alpha = 0.55f),
        )

        variant == SpatialButtonVariant.DANGER -> QuadColor(
            face = palette.riskHigh,
            lip = palette.riskHighLip,
            text = Color.White,
            specular = palette.riskHighHighlight.copy(alpha = 0.65f),
        )

        else -> QuadColor(
            face = palette.neutralFace,
            lip = palette.neutralLip,
            text = palette.textPrimary,
            specular = palette.borderTop,
        )
    }

    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                },
            ),
    ) {
        // Darker 4.dp bottom extrusion layer
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = maxExtrusion)
                .clip(shape)
                .background(lipColor),
        )

        // Elevated push face with top specular highlight line
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = maxExtrusion)
                .offset(y = pressOffset)
                .clip(shape)
                .background(faceColor),
        ) {
            if (specularColor != Color.Transparent) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(specularColor)
                        .align(Alignment.TopCenter),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ProvideTextStyle(
                    value = MaterialTheme.typography.labelLarge.copy(
                        color = textColor,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                ) {
                    content()
                }
            }
        }
    }
}

private data class QuadColor(
    val face: Color,
    val lip: Color,
    val text: Color,
    val specular: Color,
)

/**
 * Recessed obsidian pill track with a raised, glowing 3D sliding thumb for switching modes.
 */
@Composable
fun <T> SpatialSegmentedToggle(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    labelProvider: (T) -> String,
    modifier: Modifier = Modifier,
) {
    val palette = SpeakStreakTheme.spatial
    val haptic = LocalHapticFeedback.current
    val selectedIndex = options.indexOf(selected).coerceAtLeast(0)
    val trackShape = RoundedCornerShape(16.dp)
    val thumbShape = RoundedCornerShape(12.dp)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(trackShape)
            .background(palette.recessedTrack)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(colors = listOf(palette.borderBottom, palette.borderTop)),
                shape = trackShape,
            )
            .padding(4.dp),
    ) {
        val count = options.size.coerceAtLeast(1)
        val segmentWidth = maxWidth / count
        val thumbOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium,
            ),
            label = "spatial_segment_thumb_offset",
        )

        // Raised glowing 3D sliding thumb
        Box(
            modifier = Modifier
                .width(segmentWidth)
                .fillMaxHeight()
                .offset(x = thumbOffset)
                .shadow(
                    elevation = 6.dp,
                    shape = thumbShape,
                    ambientColor = palette.emerald.copy(alpha = 0.45f),
                    spotColor = palette.emerald.copy(alpha = 0.45f),
                )
                .clip(thumbShape)
                .background(palette.emeraldLip),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 2.dp)
                    .clip(thumbShape)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(palette.emeraldHighlight, palette.emerald),
                        ),
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.28f), thumbShape),
            )
        }

        // Interactive labels above the sliding thumb
        Row(modifier = Modifier.fillMaxSize()) {
            options.forEach { option ->
                val isSelected = option == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(thumbShape)
                        .clickable(
                            role = Role.Tab,
                            onClick = {
                                if (!isSelected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSelect(option)
                                }
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = labelProvider(option),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isSelected) palette.onEmerald else palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Compact elevated stat tile with monospace tabular value, micro-label, and subtle status dot.
 */
@Composable
fun BentoMetricTile(
    label: String,
    value: String,
    statusColor: Color,
    modifier: Modifier = Modifier,
    subLabel: String? = null,
    isHighlighted: Boolean = false,
) {
    val palette = SpeakStreakTheme.spatial
    val shape = RoundedCornerShape(palette.cardCornerRadius)
    val bgColor = if (isHighlighted) palette.emerald else palette.elevatedSurface
    val borderBrush = if (isHighlighted) {
        Brush.verticalGradient(colors = listOf(palette.emeraldHighlight, palette.emeraldLip))
    } else {
        Brush.verticalGradient(colors = listOf(palette.borderTop, palette.borderBottom))
    }
    val dotColor = if (isHighlighted) palette.onEmerald else statusColor
    val labelColor = if (isHighlighted) palette.onEmerald.copy(alpha = 0.85f) else palette.textSecondary
    val valueColor = if (isHighlighted) palette.onEmerald else palette.textPrimary
    val subColor = if (isHighlighted) palette.onEmerald.copy(alpha = 0.92f) else statusColor

    Column(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .border(
                width = 1.dp,
                brush = borderBrush,
                shape = shape,
            )
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum",
            ),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        if (!subLabel.isNullOrBlank()) {
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = subColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
