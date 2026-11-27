/*
 * Feature: SpeakStreak Stitch Color Palette Tokens (Color)
 *
 * Detailed Overview:
 * Centralizes all dark-mode Bento color tokens exported from SpeakStreak's Stitch design
 * specifications (#0C0524 canvas, #1C113B cards, #26184F elevated surfaces, #A683FB primary,
 * #FF8AAF secondary, #6366F1 tertiary, and semantic telemetry hues). Keeping every color value
 * strictly in this theme file guarantees zero hardcoded hex strings inside Composables.
 *
 * Primary Use Cases:
 * 1. Material 3 ColorScheme Mapping: Feeds SpeakStreakTheme's darkColorScheme.
 * 2. Semantic Telemetry Indicators: Supplies Success (#34D399), Warning (#FBBF24), and Error
 *    (#FB7185) colors for WPM pace, filler detection, pause steadiness, and error cards.
 */
package com.speakstreak.app.ui.theme

import androidx.compose.ui.graphics.Color

/** Primary lavender accent used for CTAs, Clarity Score ring, and active icons. */
val SpeakPrimary = Color(0xFFA683FB)
val SpeakOnPrimary = Color(0xFF0C0524)

/** Coral pink secondary accent used for streak flame, active mic FAB, Top Fix bar, and filler highlights. */
val SpeakSecondary = Color(0xFFFF8AAF)
val SpeakOnSecondary = Color(0xFF0C0524)

/** Electric indigo tertiary accent used for selected track borders and PREP/STAR step badges. */
val SpeakTertiary = Color(0xFF6366F1)
val SpeakOnTertiary = Color(0xFF070707)

/** Deep midnight violet application canvas background. */
val SpeakNeutral = Color(0xFF0C0524)

/** Standard dark Bento card surface color. */
val SpeakSurface = Color(0xFF1C113B)

/** Elevated tile, transcript box, and telemetry sub-card surface color. */
val SpeakSurfaceElevated = Color(0xFF26184F)

/** High-contrast primary foreground text color. */
val SpeakOnSurface = Color(0xFFF8F7FC)

/** Muted lavender-gray secondary text color for captions and metadata. */
val SpeakOnSurfaceMuted = Color(0xFFB8B0D0)

/** Subtle 1dp structural card border stroke. */
val SpeakBorderSubtle = Color(0xFF342466)

/** Semantic green for target WPM (125-155), steady pauses, and rewritten transcript headers. */
val SpeakSuccess = Color(0xFF34D399)

/** Semantic amber for filler warnings and out-of-range speaking pace cues. */
val SpeakWarning = Color(0xFFFBBF24)

/** Semantic coral-red for rushing warnings, denied permissions, and genuine AI error states. */
val SpeakError = Color(0xFFFB7185)
