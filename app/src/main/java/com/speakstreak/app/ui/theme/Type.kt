/*
 * Feature: SpeakStreak Typography Scale (Type)
 *
 * Detailed Overview:
 * Configures Material 3 Typography backed by locally bundled Google Fonts (Plus Jakarta Sans
 * for geometric headlines and tabular readouts; Inter for crisp workplace body copy and pill
 * labels) stored in app/src/main/res/font/. Font sizes, line heights, letter spacing, and
 * weights reproduce SpeakStreak's Stitch Tailwind typography tokens faithfully.
 *
 * Primary Use Cases:
 * 1. Tabular Numeric Metrics: Powers the 60s timer display (32sp) and Clarity/Telemetry figures (24sp).
 * 2. Workplace Copy & Badges: Styles scenario prompts, transcripts, rewrites, and pill badges.
 */
package com.speakstreak.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

/** Bundled Plus Jakarta Sans family for SpeakStreak headlines and numeric metrics. */
val PlusJakartaSansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans),
)

/** Bundled Inter family for SpeakStreak readable body copy and label pills. */
val InterFontFamily = FontFamily(
    Font(R.font.inter),
)

/**
 * Material 3 Typography calibrated to SpeakStreak's Stitch font scale.
 */
val SpeakStreakTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 37.sp,
        letterSpacing = (-0.64).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.36).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 23.sp,
        letterSpacing = (-0.18).sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.12.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.14.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.36.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.55.sp,
    ),
)
