/*
 * Feature: Authentic Duolingo Light & Dark Color Tokens (Color)
 *
 * Detailed Overview:
 * Maps centralized Duolingo color hex constants from AppConfig into Compose Color instances for
 * both Dark Mode (#131F24 canvas, #1B2B32 card, #2B3E47 border, #FFFFFF text, #8CA0AB muted) and
 * Light Mode (#FFFFFF canvas, #F7F7F7 card, #E5E5E5 border, #3C3C3C text, #777777 muted), alongside
 * Duolingo's signature brand accents and 3D bottom lip shades:
 * - Feather Green (#58CC02, lip #46A302 dark / #58A700 light)
 * - Sky Blue (#1CB0F6, lip #1899D6)
 * - Streak Orange (#FF9600, lip #D67E00)
 * - Coral Red (#FF4B4B, lip #EA2B2B)
 * - Crown Gold (#FFC800, lip #D9A600)
 * - Mastery Purple (#CE82FF, lip #A559D9)
 *
 * Primary Use Cases:
 * 1. Dual Theme ColorSchemes: Powers SpeakStreakTheme's reactive Dark and Light Material 3 palettes.
 * 2. Tactile 3D Controls: Supplies matching face + 4dp darker bottom lip colors for Duo3DButton
 *    and DuoLessonNode without hardcoding hex literals inside UI composables.
 */
package com.speakstreak.app.ui.theme

import androidx.compose.ui.graphics.Color
import com.speakstreak.app.config.AppConfig

// Dark Mode Surfaces & Text
val DuoDarkCanvas = Color(AppConfig.DUO_DARK_CANVAS_HEX)
val DuoDarkCard = Color(AppConfig.DUO_DARK_CARD_HEX)
val DuoDarkElevated = Color(AppConfig.DUO_DARK_ELEVATED_HEX)
val DuoDarkBorder = Color(AppConfig.DUO_DARK_BORDER_HEX)
val DuoDarkText = Color(AppConfig.DUO_DARK_TEXT_HEX)
val DuoDarkMuted = Color(AppConfig.DUO_DARK_MUTED_HEX)

// Light Mode Surfaces & Text
val DuoLightCanvas = Color(AppConfig.DUO_LIGHT_CANVAS_HEX)
val DuoLightCard = Color(AppConfig.DUO_LIGHT_CARD_HEX)
val DuoLightElevated = Color(AppConfig.DUO_LIGHT_ELEVATED_HEX)
val DuoLightBorder = Color(AppConfig.DUO_LIGHT_BORDER_HEX)
val DuoLightText = Color(AppConfig.DUO_LIGHT_TEXT_HEX)
val DuoLightMuted = Color(AppConfig.DUO_LIGHT_MUTED_HEX)

// Brand Accents & 3D Lips (Shared Across Dark & Light Modes)
val DuoFeatherGreen = Color(AppConfig.DUO_FEATHER_GREEN_HEX)
val DuoFeatherGreenLipDark = Color(AppConfig.DUO_GREEN_LIP_DARK_HEX)
val DuoFeatherGreenLipLight = Color(AppConfig.DUO_GREEN_LIP_LIGHT_HEX)

val DuoSkyBlue = Color(AppConfig.DUO_SKY_BLUE_HEX)
val DuoSkyBlueLip = Color(AppConfig.DUO_SKY_BLUE_LIP_HEX)

val DuoStreakOrange = Color(AppConfig.DUO_STREAK_ORANGE_HEX)
val DuoStreakOrangeLip = Color(AppConfig.DUO_STREAK_ORANGE_LIP_HEX)

val DuoCoralRed = Color(AppConfig.DUO_CORAL_RED_HEX)
val DuoCoralRedLip = Color(AppConfig.DUO_CORAL_RED_LIP_HEX)

val DuoCrownGold = Color(AppConfig.DUO_CROWN_GOLD_HEX)
val DuoCrownGoldLip = Color(AppConfig.DUO_CROWN_GOLD_LIP_HEX)

val DuoMasteryPurple = Color(AppConfig.DUO_MASTERY_PURPLE_HEX)
val DuoMasteryPurpleLip = Color(AppConfig.DUO_MASTERY_PURPLE_LIP_HEX)

// Subtle Tinted Feedback Banner Surfaces
val DuoCorrectBannerDark = Color(0xFF173518)
val DuoCorrectBannerLight = Color(0xFFD7FFB8)
val DuoWrongBannerDark = Color(0xFF38191E)
val DuoWrongBannerLight = Color(0xFFFFDFE0)
