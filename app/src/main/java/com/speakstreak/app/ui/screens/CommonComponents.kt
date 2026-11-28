/*
 * Feature: Shared Duolingo UI Badges & Navigation Buttons (CommonComponents)
 *
 * Detailed Overview:
 * Reusable sub-screen pills and navigation controls styled with SpeakStreak's Light & Dark Duolingo
 * design tokens:
 * - StreakBadgePill: Compact Streak Orange flame badge with "+1" celebration support.
 * - XpBadgePill: Crown Gold / Streak Orange XP bolt badge.
 * - FrameworkBadgePill: Crisp PREP / STAR framework tag.
 * - CircularBackButton: Accessible 48.dp x 48.dp bordered circular close/back button.
 *
 * Primary Use Cases:
 * 1. Sub-Screen Headers: Consistent back button, progress bar, and streak/XP pills across
 *    InteractiveSkillLessonScreen, DrillRecorderScreen, and CoachingResultScreen.
 * 2. Framework Tagging: Highlights PREP or STAR framing on scenario cards and result breakdowns.
 */
package com.speakstreak.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.speakstreak.app.audio.LocalSoundEffectsPlayer
import com.speakstreak.app.audio.SoundEffect
import com.speakstreak.app.ui.theme.SpeakStreakTheme

/**
 * Renders the Streak Orange daily flame pill, highlighting "+1" when today's first drill completed.
 *
 * @param streakDays Current persisted daily streak count.
 * @param highlighted True when today's streak was newly incremented on this lesson.
 * @param modifier Optional Compose Modifier.
 */
@Composable
fun StreakBadgePill(
    streakDays: Int,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val ext = SpeakStreakTheme.extendedColors
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(ext.streakOrange.copy(alpha = if (highlighted) 0.24f else 0.14f))
            .border(
                width = 1.5.dp,
                color = ext.streakOrange.copy(alpha = if (highlighted) 0.85f else 0.40f),
                shape = shape,
            )
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("streak_badge_pill"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.LocalFireDepartment,
            contentDescription = stringResource(R.string.cd_streak_flame),
            tint = ext.streakOrange,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = if (highlighted) {
                stringResource(R.string.streak_badge_incremented_format, streakDays)
            } else {
                stringResource(R.string.streak_count_short_format, streakDays)
            },
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = ext.streakOrange,
        )
    }
}

/**
 * Renders a compact Duolingo XP bolt badge.
 *
 * @param xpText Formatted XP string (e.g., "+35 XP" or "120 XP").
 * @param modifier Optional Compose Modifier.
 */
@Composable
fun XpBadgePill(
    xpText: String,
    modifier: Modifier = Modifier,
) {
    val ext = SpeakStreakTheme.extendedColors
    val tint = if (ext.isDark) ext.crownGold else ext.streakOrange
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(ext.crownGold.copy(alpha = 0.18f))
            .border(width = 1.5.dp, color = tint.copy(alpha = 0.45f), shape = shape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.Bolt,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = xpText,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = tint,
        )
    }
}

/**
 * Renders a Sky Blue executive speaking framework badge ("PREP" or "STAR").
 *
 * @param frameworkLabel Display string ("PREP" or "STAR").
 * @param modifier Optional Compose Modifier.
 */
@Composable
fun FrameworkBadgePill(
    frameworkLabel: String,
    modifier: Modifier = Modifier,
) {
    val ext = SpeakStreakTheme.extendedColors
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(ext.skyBlue.copy(alpha = 0.16f))
            .border(width = 1.5.dp, color = ext.skyBlue.copy(alpha = 0.55f), shape = shape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = frameworkLabel,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = ext.skyBlue,
        )
    }
}

/**
 * Accessible 48.dp circular bordered back button shared across lesson and coaching screens.
 *
 * @param contentDescription Screen-reader description for TalkBack.
 * @param testTag Deterministic Compose UI testTag.
 * @param playTapSound True to trigger SoundEffect.BUTTON_TAP before navigating back.
 * @param onClick Callback invoked when pressed.
 */
@Composable
fun CircularBackButton(
    contentDescription: String,
    testTag: String,
    playTapSound: Boolean = true,
    onClick: () -> Unit,
) {
    val ext = SpeakStreakTheme.extendedColors
    val playSoundEffect = LocalSoundEffectsPlayer.current
    IconButton(
        onClick = {
            if (playTapSound) {
                playSoundEffect(SoundEffect.BUTTON_TAP)
            }
            onClick()
        },
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(ext.cardFace)
            .border(width = 2.dp, color = ext.cardLip, shape = CircleShape)
            .testTag(testTag),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(22.dp),
        )
    }
}
