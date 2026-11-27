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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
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
    featherGreenLip = DuoFeatherGreenLipDark,
    cardFace = DuoDarkCard,
    cardLip = DuoDarkBorder,
    surfaceElevated = DuoDarkElevated,
    correctBannerBg = DuoCorrectBannerDark,
    wrongBannerBg = DuoWrongBannerDark,
)

private val DuoLightExtendedColors = SpeakStreakExtendedColors(
    isDark = false,
    featherGreenLip = DuoFeatherGreenLipLight,
    cardFace = DuoLightCard,
    cardLip = DuoLightBorder,
    surfaceElevated = DuoLightElevated,
    correctBannerBg = DuoCorrectBannerLight,
    wrongBannerBg = DuoWrongBannerLight,
)

private val LocalSpeakStreakExtendedColors = staticCompositionLocalOf {
    DuoDarkExtendedColors
}

private val SpeakStreakDarkColorScheme = darkColorScheme(
    primary = DuoFeatherGreen,
    onPrimary = Color(0xFF0A1A00),
    secondary = DuoSkyBlue,
    onSecondary = Color(0xFF041C29),
    tertiary = DuoMasteryPurple,
    onTertiary = Color(0xFF1F0933),
    background = DuoDarkCanvas,
    onBackground = DuoDarkText,
    surface = DuoDarkCard,
    onSurface = DuoDarkText,
    surfaceVariant = DuoDarkElevated,
    onSurfaceVariant = DuoDarkMuted,
    outline = DuoDarkBorder,
    outlineVariant = DuoDarkBorder,
    error = DuoCoralRed,
    onError = Color.White,
)

private val SpeakStreakLightColorScheme = lightColorScheme(
    primary = DuoFeatherGreen,
    onPrimary = Color.White,
    secondary = DuoSkyBlue,
    onSecondary = Color.White,
    tertiary = DuoMasteryPurple,
    onTertiary = Color.White,
    background = DuoLightCanvas,
    onBackground = DuoLightText,
    surface = DuoLightCard,
    onSurface = DuoLightText,
    surfaceVariant = DuoLightElevated,
    onSurfaceVariant = DuoLightMuted,
    outline = DuoLightBorder,
    outlineVariant = DuoLightBorder,
    error = DuoCoralRed,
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
    isDarkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    LaunchedEffect(isDarkTheme) {
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeakStreakTheme",
            params = mapOf("isDarkTheme" to isDarkTheme),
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

    val colorScheme = if (isDarkTheme) SpeakStreakDarkColorScheme else SpeakStreakLightColorScheme
    val extendedColors = if (isDarkTheme) DuoDarkExtendedColors else DuoLightExtendedColors

    CompositionLocalProvider(
        LocalSpeakStreakExtendedColors provides extendedColors,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SpeakStreakTypography,
            shapes = SpeakStreakShapes,
            content = content,
        )
    }
}
