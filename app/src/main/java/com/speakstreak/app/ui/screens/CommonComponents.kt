/*
 * Feature: Shared SpeakStreak Chrome & Badge Components (CommonComponents)
 *
 * Detailed Overview:
 * Reusable Material 3 Compose primitives shared across TrackSelectionScreen, DrillRecorderScreen,
 * and CoachingResultScreen. Centralizes SpeakStreak's brand logo mark, accessible 48dp circular
 * back button, tabular daily streak pill, and PREP/STAR indigo framework pill so visual spacing,
 * border weights, and accessibility semantics stay identical across every screen.
 *
 * Primary Use Cases:
 * 1. BrandMarkHeader: Equalizer emblem + "SpeakStreak" title on Track Selection.
 * 2. CircularBackButton: Accessible 48dp touch-target back icon on Drill Recorder & Coaching Result.
 * 3. StreakBadgePill: Flame icon + "5-Day Streak" (or "6-Day Streak +1") on all screens.
 * 4. FrameworkBadgePill: Crisp indigo (#6366F1) PREP or STAR badge with #070707 high-contrast text.
 */
package com.speakstreak.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.speakstreak.app.logging.SpeakStreakLogger

/**
 * Renders SpeakStreak's equalizer emblem container beside the main app title.
 *
 * @param modifier Optional layout modifier.
 */
@Composable
fun BrandMarkHeader(
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(Unit) {
        SpeakStreakLogger.logFunctionCall(fn = "BrandMarkHeader")
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            modifier = Modifier.size(36.dp),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.GraphicEq,
                    contentDescription = stringResource(R.string.cd_brand_logo),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/**
 * Renders an accessible 48dp touch-target circular back button matching the Stitch chrome design.
 *
 * @param contentDesc Screen-reader description for the back navigation action.
 * @param testTag Compose UI test tag for automated verification.
 * @param onClick Callback executed when tapped.
 */
@Composable
fun CircularBackButton(
    contentDesc: String,
    testTag: String,
    onClick: () -> Unit,
) {
    LaunchedEffect(testTag) {
        SpeakStreakLogger.logFunctionCall(
            fn = "CircularBackButton",
            params = mapOf("testTag" to testTag),
        )
    }
    Box(
        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            onClick = onClick,
            modifier = Modifier
                .size(40.dp)
                .testTag(testTag),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = contentDesc,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/**
 * Renders the top-bar daily speaking streak pill with coral flame icon and tabular numerals.
 *
 * @param streakDays Current persisted streak day count.
 * @param showIncrementedSuffix True on CoachingResultScreen immediately after earning +1 day.
 * @param modifier Optional layout modifier.
 */
@Composable
fun StreakBadgePill(
    streakDays: Int,
    showIncrementedSuffix: Boolean = false,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(streakDays, showIncrementedSuffix) {
        SpeakStreakLogger.logFunctionCall(
            fn = "StreakBadgePill",
            params = mapOf(
                "streakDays" to streakDays,
                "showIncrementedSuffix" to showIncrementedSuffix,
            ),
        )
    }
    val labelText = if (showIncrementedSuffix) {
        stringResource(R.string.streak_badge_incremented_format, streakDays)
    } else {
        stringResource(R.string.streak_badge_format, streakDays)
    }

    Surface(
        modifier = modifier
            .testTag("streak_badge_pill")
            .semantics(mergeDescendants = true) {
                contentDescription = labelText
            },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.LocalFireDepartment,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = labelText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/**
 * Renders a crisp indigo (#6366F1) framework badge pill ("PREP" or "STAR").
 *
 * @param frameworkName Display name of the framework.
 * @param modifier Optional layout modifier.
 */
@Composable
fun FrameworkBadgePill(
    frameworkName: String,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(frameworkName) {
        SpeakStreakLogger.logFunctionCall(
            fn = "FrameworkBadgePill",
            params = mapOf("frameworkName" to frameworkName),
        )
    }
    Surface(
        modifier = modifier.testTag("framework_badge_${frameworkName.lowercase()}"),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.tertiary,
    ) {
        Text(
            text = frameworkName,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onTertiary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        )
    }
}
