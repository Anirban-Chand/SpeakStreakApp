/*
 * Feature: SpeakStreak Material 3 Dark Bento Theme (Theme)
 *
 * Detailed Overview:
 * Combines SpeakStreak's dark Bento ColorScheme, custom corner-radius Shapes (8/12/16/24dp),
 * bundled Plus Jakarta Sans / Inter Typography, and extended semantic colors (success, warning,
 * surfaceElevated) into a single root MaterialTheme composable.
 *
 * Primary Use Cases:
 * 1. Root App Styling: Wraps SpeakStreakNavHost in MainActivity with exact dark surface contrast.
 * 2. Semantic Telemetry Colors: Exposes SpeakStreakTheme.extendedColors to screens without
 *    hardcoding hex codes in UI files.
 */
package com.speakstreak.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.speakstreak.app.logging.SpeakStreakLogger

/**
 * Extended semantic color tokens supplementing Material 3's ColorScheme.
 *
 * @property success Positive telemetry and rewritten-copy highlight color (#34D399).
 * @property warning Caution highlight for fillers or fast/slow pace (#FBBF24).
 * @property surfaceElevated Elevated nested Bento card container color (#26184F).
 */
@Immutable
data class SpeakStreakExtendedColors(
    val success: Color = SpeakSuccess,
    val warning: Color = SpeakWarning,
    val surfaceElevated: Color = SpeakSurfaceElevated,
)

private val LocalSpeakStreakExtendedColors = staticCompositionLocalOf {
    SpeakStreakExtendedColors()
}

private val SpeakStreakDarkColorScheme = darkColorScheme(
    primary = SpeakPrimary,
    onPrimary = SpeakOnPrimary,
    secondary = SpeakSecondary,
    onSecondary = SpeakOnSecondary,
    tertiary = SpeakTertiary,
    onTertiary = SpeakOnTertiary,
    background = SpeakNeutral,
    onBackground = SpeakOnSurface,
    surface = SpeakSurface,
    onSurface = SpeakOnSurface,
    surfaceVariant = SpeakSurfaceElevated,
    onSurfaceVariant = SpeakOnSurfaceMuted,
    outline = SpeakBorderSubtle,
    outlineVariant = SpeakBorderSubtle,
    error = SpeakError,
    onError = SpeakOnPrimary,
)

/**
 * Material 3 shape scale matching SpeakStreak's Stitch Tailwind borderRadius tokens.
 */
val SpeakStreakShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/**
 * Accessor exposing SpeakStreak's extended semantic colors inside any Composable scope.
 */
object SpeakStreakTheme {
    val extendedColors: SpeakStreakExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSpeakStreakExtendedColors.current
}

/**
 * Root Compose theme applying SpeakStreak's dark Bento palette, shapes, and typography.
 *
 * @param content Composable UI tree rendered within SpeakStreakTheme.
 */
@Composable
fun SpeakStreakTheme(
    content: @Composable () -> Unit,
) {
    LaunchedEffect(Unit) {
        SpeakStreakLogger.logFunctionCall(fn = "SpeakStreakTheme")
    }
    CompositionLocalProvider(
        LocalSpeakStreakExtendedColors provides SpeakStreakExtendedColors(),
    ) {
        MaterialTheme(
            colorScheme = SpeakStreakDarkColorScheme,
            typography = SpeakStreakTypography,
            shapes = SpeakStreakShapes,
            content = content,
        )
    }
}
