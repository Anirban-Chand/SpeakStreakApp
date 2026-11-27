/*
 * Feature: Duolingo Rounded Bold Typography Scale (Type)
 *
 * Detailed Overview:
 * Configures SpeakStreak's Material 3 Typography using locally bundled Nunito (rounded geometric
 * sans-serif matching Duolingo's DIN Next Rounded / Feather Bold character), Plus Jakarta Sans,
 * and Inter fonts in app/src/main/res/font/. Uses FontWeight.ExtraBold and FontWeight.Bold across
 * display readouts, lesson unit headers, 3D button labels, and speech bubbles for an unmistakable
 * tactile Duolingo feel.
 *
 * Primary Use Cases:
 * 1. Tabular Numeric Readouts: Powers the 60s timer display (34sp ExtraBold) and Clarity/XP stats.
 * 2. Tactile Buttons & Speech Bubbles: Crisp rounded bold copy across Light and Dark modes.
 */
package com.speakstreak.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

/** Bundled Nunito rounded geometric font family delivering Duolingo's playful bold aesthetic. */
val NunitoFontFamily = FontFamily(
    Font(R.font.nunito, FontWeight.Normal),
    Font(R.font.nunito, FontWeight.SemiBold),
    Font(R.font.nunito, FontWeight.Bold),
    Font(R.font.nunito, FontWeight.ExtraBold),
)

/** Bundled Plus Jakarta Sans family retained for sharp numeric tabular accents. */
val PlusJakartaSansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans),
)

/** Bundled Inter family for crisp auxiliary metadata. */
val InterFontFamily = FontFamily(
    Font(R.font.inter),
)

/**
 * Material 3 Typography calibrated to Duolingo's bold rounded hierarchy.
 */
val SpeakStreakTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = NunitoFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = NunitoFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.2).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = NunitoFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = NunitoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 23.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = NunitoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = NunitoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 23.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = NunitoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = NunitoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = NunitoFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 15.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.4.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = NunitoFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.35.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = NunitoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp,
    ),
)
