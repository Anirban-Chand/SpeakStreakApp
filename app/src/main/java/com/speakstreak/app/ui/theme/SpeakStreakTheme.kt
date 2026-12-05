/*
 * Feature: Duolingo Dual Light & Dark Material 3 Theme (SpeakStreakTheme)
 *
 * Detailed Overview:
 * Implements SpeakStreak's reactive Light & Dark Duolingo theme system driven strictly by Compose
 * StateFlow state—never calling AppCompatDelegate.setDefaultNightMode or Activity.recreate()—so
 * toggling between Dark (#131F24 canvas / #1B2B32 card) and Light (#FFFFFF canvas / #F7F7F7 card)
 * happens instantaneously with zero Activity, Firebase AI Logic, or SpeechRecognizer disruption.
 * Also synchronizes Android status/navigation bar icon contrast dynamically via WindowInsetsController.
 *
 * Primary Use Cases:
 * 1. Instant Top-Bar Theme Switching: Re-colors every screen, 3D button lip, speech bubble, and
 *    feedback banner in a single frame when the user taps ☀️ / 🌙.
 * 2. Extended Brand Tokens: Exposes Feather Green, Sky Blue, Streak Orange, Coral Red, Crown Gold,
 *    Mastery Purple, and their 4dp 3D bottom lip pairs via SpeakStreakTheme.extendedColors.
 */
package com.speakstreak.app.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.speakstreak.app.logging.SpeakStreakLogger

/**
 * Extended Duolingo brand and 3D lip color tokens supplementing Material 3's ColorScheme.
 *
 * @property isDark True when Dark mode (#131F24) is active; false for Light mode (#FFFFFF).
 * @property featherGreen Primary Duolingo Feather Green (#58CC02).
 * @property featherGreenLip Darker 3D bottom lip for Feather Green (#46A302 dark / #58A700 light).
 * @property skyBlue Duolingo Sky Blue (#1CB0F6).
 * @property skyBlueLip Darker 3D bottom lip for Sky Blue (#1899D6).
 * @property streakOrange Duolingo Streak Flame Orange (#FF9600).
 * @property streakOrangeLip Darker 3D bottom lip for Streak Orange (#D67E00).
 * @property coralRed Duolingo Coral Red (#FF4B4B).
 * @property coralRedLip Darker 3D bottom lip for Coral Red (#EA2B2B).
 * @property crownGold Duolingo Crown & XP Gold (#FFC800).
 * @property crownGoldLip Darker 3D bottom lip for Crown Gold (#D9A600).
 * @property masteryPurple Duolingo Boss/Mastery Purple (#CE82FF).
 * @property masteryPurpleLip Darker 3D bottom lip for Mastery Purple (#A559D9).
 * @property cardFace Standard card fill (#1B2B32 dark / #F7F7F7 light).
 * @property cardLip Structural border and 3D neutral card lip (#2B3E47 dark / #E5E5E5 light).
 * @property surfaceElevated Nested tile fill (#223640 dark / #EFEFEF light).
 * @property correctBannerBg Slide-up check banner fill for correct answers.
 * @property wrongBannerBg Slide-up check banner fill for incorrect answers.
 * @property success Alias to Feather Green for telemetry compatibility.
 * @property warning Alias to Streak Orange / Gold for caution telemetry badges.
 */
@Immutable
data class SpeakStreakExtendedColors(
    val isDark: Boolean = true,
    val featherGreen: Color = DuoFeatherGreen,
    val featherGreenLip: Color = DuoFeatherGreenLipDark,
    val skyBlue: Color = DuoSkyBlue,
    val skyBlueLip: Color = DuoSkyBlueLip,
    val streakOrange: Color = DuoStreakOrange,
    val streakOrangeLip: Color = DuoStreakOrangeLip,
    val coralRed: Color = DuoCoralRed,
    val coralRedLip: Color = DuoCoralRedLip,
    val crownGold: Color = DuoCrownGold,
    val crownGoldLip: Color = DuoCrownGoldLip,
    val masteryPurple: Color = DuoMasteryPurple,
    val masteryPurpleLip: Color = DuoMasteryPurpleLip,
    val cardFace: Color = DuoDarkCard,
    val cardLip: Color = DuoDarkBorder,
    val surfaceElevated: Color = DuoDarkElevated,
    val correctBannerBg: Color = DuoCorrectBannerDark,
    val wrongBannerBg: Color = DuoWrongBannerDark,
    val success: Color = DuoFeatherGreen,
    val warning: Color = DuoStreakOrange,
)

private val DuoDarkExtendedColors = SpeakStreakExtendedColors(
    isDark = true,
    featherGreen = Color(0xFF2FD6A1),
    featherGreenLip = Color(0xFF1CA87C),
    streakOrange = Color(0xFFF0A02E),
    streakOrangeLip = Color(0xFFC47D18),
    coralRed = Color(0xFFFF6B5E),
    coralRedLip = Color(0xFFC94439),
    crownGold = Color(0xFFF0A02E),
    crownGoldLip = Color(0xFFC47D18),
    cardFace = Color(0xFF121D20),
    cardLip = Color(0xFF223539),
    surfaceElevated = Color(0xFF18262A),
    correctBannerBg = DuoCorrectBannerDark,
    wrongBannerBg = DuoWrongBannerDark,
)

private val DuoLightExtendedColors = SpeakStreakExtendedColors(
    isDark = false,
    featherGreen = Color(0xFF0B6B4F),
    featherGreenLip = Color(0xFF074E39),
    streakOrange = Color(0xFFB8730F),
    streakOrangeLip = Color(0xFF8C5608),
    coralRed = Color(0xFFC8372D),
    coralRedLip = Color(0xFF96261E),
    crownGold = Color(0xFFF0A02E),
    crownGoldLip = Color(0xFF9A5B06),
    cardFace = Color(0xFFF6FBF7),
    cardLip = Color(0xFFC6D9CB),
    surfaceElevated = Color(0xFFEDF5EF),
    correctBannerBg = DuoCorrectBannerLight,
    wrongBannerBg = DuoWrongBannerLight,
)

private val LocalSpeakStreakExtendedColors = staticCompositionLocalOf {
    DuoLightExtendedColors
}

private fun buildDarkColorScheme(
    background: Color,
    surface: Color,
    primary: Color,
    onPrimary: Color,
    textPrimary: Color,
    textSecondary: Color,
    border: Color,
    error: Color,
) = darkColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    secondary = DuoSkyBlue,
    onSecondary = Color(0xFF041C29),
    tertiary = DuoMasteryPurple,
    onTertiary = Color(0xFF1F0933),
    background = background,
    onBackground = textPrimary,
    surface = surface,
    onSurface = textPrimary,
    surfaceVariant = Color(0xFF18262A),
    onSurfaceVariant = textSecondary,
    outline = border,
    outlineVariant = border,
    error = error,
    onError = Color.White,
)

private fun buildLightColorScheme(
    background: Color,
    surface: Color,
    primary: Color,
    onPrimary: Color,
    textPrimary: Color,
    textSecondary: Color,
    border: Color,
    error: Color,
) = lightColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    secondary = DuoSkyBlue,
    onSecondary = Color.White,
    tertiary = DuoMasteryPurple,
    onTertiary = Color.White,
    background = background,
    onBackground = textPrimary,
    surface = surface,
    onSurface = textPrimary,
    surfaceVariant = Color(0xFFEDF5EF),
    onSurfaceVariant = textSecondary,
    outline = border,
    outlineVariant = border,
    error = error,
    onError = Color.White,
)

/**
 * Rounded Duolingo shape scale (12dp/16dp/20dp/24dp).
 */
val SpeakStreakShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

/**
 * Accessor exposing SpeakStreak's extended Duolingo palette tokens inside any Composable scope.
 */
object SpeakStreakTheme {
    val extendedColors: SpeakStreakExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSpeakStreakExtendedColors.current

    val spatial: SpatialPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalSpatialPalette.current
}

/**
 * Root Compose theme applying SpeakStreak's reactive Light or Dark Duolingo palette, shapes, and
 * Nunito typography without recreating the hosting Activity.
 *
 * @param isDarkTheme Reactive boolean from SpeakStreakUiState controlling Dark vs. Light palette.
 * @param content Composable UI tree rendered within SpeakStreakTheme.
 */
@Composable
fun SpeakStreakTheme(
    isDarkTheme: Boolean = false,
    isActionOpsRoom: Boolean = false,
    content: @Composable () -> Unit,
) {
    LaunchedEffect(isDarkTheme, isActionOpsRoom) {
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeakStreakTheme",
            params = mapOf(
                "isDarkTheme" to isDarkTheme,
                "isActionOpsRoom" to isActionOpsRoom,
            ),
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !isDarkTheme
            insetsController.isAppearanceLightNavigationBars = !isDarkTheme
        }
    }

    val target = if (isDarkTheme) SpatialDarkPalette else SpatialLightPalette
    val animSpec = tween<Color>(durationMillis = 320)

    val canvas by animateColorAsState(target.canvas, animSpec, label = "theme_canvas")
    val elevatedSurface by animateColorAsState(target.elevatedSurface, animSpec, label = "theme_elevated")
    val glassCard by animateColorAsState(target.glassCard, animSpec, label = "theme_glass")
    val glassTop by animateColorAsState(target.glassCardTopSheen, animSpec, label = "theme_glass_top")
    val borderTop by animateColorAsState(target.borderTop, animSpec, label = "theme_border_top")
    val borderBottom by animateColorAsState(target.borderBottom, animSpec, label = "theme_border_bottom")
    val recessedTrack by animateColorAsState(target.recessedTrack, animSpec, label = "theme_recessed")
    val textPrimary by animateColorAsState(target.textPrimary, animSpec, label = "theme_text_primary")
    val textSecondary by animateColorAsState(target.textSecondary, animSpec, label = "theme_text_secondary")
    val emerald by animateColorAsState(target.emerald, animSpec, label = "theme_emerald")
    val emeraldHighlight by animateColorAsState(target.emeraldHighlight, animSpec, label = "theme_emerald_hi")
    val emeraldLip by animateColorAsState(target.emeraldLip, animSpec, label = "theme_emerald_lip")
    val onEmerald by animateColorAsState(target.onEmerald, animSpec, label = "theme_on_emerald")
    val xpPillBg by animateColorAsState(target.xpPillBg, animSpec, label = "theme_xp_bg")
    val xpPillText by animateColorAsState(target.xpPillText, animSpec, label = "theme_xp_text")
    val riskHigh by animateColorAsState(target.riskHigh, animSpec, label = "theme_risk_high")
    val riskHighHighlight by animateColorAsState(target.riskHighHighlight, animSpec, label = "theme_risk_high_hi")
    val riskHighLip by animateColorAsState(target.riskHighLip, animSpec, label = "theme_risk_high_lip")
    val riskMedium by animateColorAsState(target.riskMedium, animSpec, label = "theme_risk_med")
    val riskMediumHighlight by animateColorAsState(target.riskMediumHighlight, animSpec, label = "theme_risk_med_hi")
    val neutralFace by animateColorAsState(target.neutralFace, animSpec, label = "theme_neutral_face")
    val neutralLip by animateColorAsState(target.neutralLip, animSpec, label = "theme_neutral_lip")
    val cardRadius by animateDpAsState(
        targetValue = if (isActionOpsRoom) 12.dp else 18.dp,
        animationSpec = tween(durationMillis = 260),
        label = "theme_card_radius",
    )

    val spatialPalette = SpatialPalette(
        isDark = isDarkTheme,
        isActionOpsRoom = isActionOpsRoom,
        cardCornerRadius = cardRadius,
        canvas = canvas,
        elevatedSurface = elevatedSurface,
        glassCard = glassCard,
        glassCardTopSheen = glassTop,
        borderTop = borderTop,
        borderBottom = borderBottom,
        recessedTrack = recessedTrack,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        emerald = emerald,
        emeraldHighlight = emeraldHighlight,
        emeraldLip = emeraldLip,
        onEmerald = onEmerald,
        xpAccent = target.xpAccent,
        xpPillBg = xpPillBg,
        xpPillText = xpPillText,
        riskHigh = riskHigh,
        riskHighHighlight = riskHighHighlight,
        riskHighLip = riskHighLip,
        riskMedium = riskMedium,
        riskMediumHighlight = riskMediumHighlight,
        neutralFace = neutralFace,
        neutralLip = neutralLip,
    )

    val colorScheme = if (isDarkTheme) {
        buildDarkColorScheme(
            background = canvas,
            surface = glassCard,
            primary = emerald,
            onPrimary = onEmerald,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            border = borderTop,
            error = riskHigh,
        )
    } else {
        buildLightColorScheme(
            background = canvas,
            surface = glassCard,
            primary = emerald,
            onPrimary = onEmerald,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            border = borderTop,
            error = riskHigh,
        )
    }
    val extendedColors = if (isDarkTheme) DuoDarkExtendedColors else DuoLightExtendedColors

    CompositionLocalProvider(
        LocalSpeakStreakExtendedColors provides extendedColors,
        LocalSpatialPalette provides spatialPalette,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SpeakStreakTypography,
            shapes = SpeakStreakShapes,
            content = content,
        )
    }
}
