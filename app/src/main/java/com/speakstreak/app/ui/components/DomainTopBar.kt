/*
 * Feature: Duolingo Top-Bar Domain Switcher, Streak/XP Counters & Theme Toggle (DomainTopBar)
 *
 * Detailed Overview:
 * Renders Duolingo's iconic top HUD bar and ModalBottomSheet course switcher:
 * - Left: Active Workplace Domain Flag/Badge pill ("💼 Sales ▾") opening a full Material 3
 *   ModalBottomSheet (skipPartiallyExpanded = true) listing all 6 workplace domains (Sales, HR,
 *   Finance, Healthcare, Ops, Tech) with animated X/4 completion bars, Mentor & Challenger cast
 *   pairings (e.g., "Kabir & Naina"), and Unit Crown badges.
 * - Right: Daily Streak flame pill (🔥), cumulative XP bolt counter (⚡), compact 48.dp Sound
 *   On/Off speaker mute/unmute toggle (🔊 / 🔇), and an instant 48.dp Light/Dark Theme toggle
 *   button (☀️ / 🌙) driven purely by Compose StateFlow state.
 *
 * Primary Use Cases:
 * 1. One-Tap Course Switching: Switch between all 6 career tracks cleanly from the top bar.
 * 2. Persistent Motivation & Audio HUD: Keeps Streak, XP, Sound Mute, and Theme toggle visible above the path.
 */
package com.speakstreak.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.data.LessonCatalog
import com.speakstreak.app.data.ProgressStore
import com.speakstreak.app.model.CareerTrack
import com.speakstreak.app.model.DomainUnitMeta
import com.speakstreak.app.ui.theme.IbmPlexMono
import com.speakstreak.app.ui.theme.SpeakStreakTheme

/**
 * Minimal top app bar showing the SpeakStreak brand mark & title on the left, and the compact
 * marigold Streak & XP pill + circular Profile initials avatar button on the right.
 */
@Composable
fun DomainTopBar(
    streakDays: Int,
    totalXp: Int,
    speakerId: String,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spatial = SpeakStreakTheme.spatial
    val initials = remember(speakerId) { operatorInitials(speakerId) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(spatial.canvas)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Left: App Icon Badge + SpeakStreak Title
            Row(
                modifier = Modifier.weight(1f, fill = false),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(spatial.emerald.copy(alpha = 0.16f))
                        .border(1.dp, spatial.emerald.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = null,
                        tint = spatial.emeraldHighlight,
                        modifier = Modifier.size(19.dp),
                    )
                }

                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = spatial.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Right: Marigold Streak & XP Pill + Profile Initials Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(spatial.xpPillBg)
                        .border(
                            width = 1.dp,
                            color = spatial.xpAccent.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(999.dp),
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("top_bar_streak_xp_pill"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "\uD83D\uDD25 $streakDays",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = IbmPlexMono,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = spatial.xpPillText,
                        maxLines = 1,
                    )
                    Text(
                        text = "\u26A1 $totalXp XP",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = IbmPlexMono,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = spatial.xpPillText,
                        maxLines = 1,
                    )
                }

                IconButton(
                    onClick = onOpenProfile,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("profile_settings_button"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(spatial.emerald.copy(alpha = 0.16f))
                            .border(width = 1.dp, color = spatial.emerald.copy(alpha = 0.50f), shape = CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = IbmPlexMono,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = spatial.emerald,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        HorizontalDivider(thickness = 1.dp, color = spatial.borderBottom)
    }
}

private fun operatorInitials(speakerId: String): String {
    val parts = speakerId
        .trim()
        .split(' ', '_', '-', '.')
        .filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "OP"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts[0].first()}${parts[1].first()}".uppercase()
    }
}

/**
 * Reusable Material 3 ModalBottomSheet allowing users to switch enrolled paths or enroll in new ones.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DomainSwitcherModalSheet(
    selectedTrack: CareerTrack,
    completedLessonIds: Set<String>,
    onSelectTrack: (CareerTrack) -> Unit,
    onDismiss: () -> Unit,
    enrolledPaths: Set<CareerTrack> = setOf(selectedTrack),
    xpByPath: Map<CareerTrack, Int> = emptyMap(),
) {
    val spatial = SpeakStreakTheme.spatial
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = spatial.canvas,
        contentColor = spatial.textPrimary,
    ) {
        DomainSwitcherSheetContent(
            selectedTrack = selectedTrack,
            enrolledPaths = enrolledPaths,
            xpByPath = xpByPath,
            completedLessonIds = completedLessonIds,
            onChooseTrack = { chosen ->
                onSelectTrack(chosen)
                onDismiss()
            },
        )
    }
}

/**
 * Interior list rendered inside the Switch / Enroll ModalBottomSheet showing all 6 learning paths
 * with Mentor & Challenger 3D portrait pairs, per-path XP, progress bars, and Switch / Enroll CTAs.
 */
@Composable
private fun DomainSwitcherSheetContent(
    selectedTrack: CareerTrack,
    enrolledPaths: Set<CareerTrack>,
    xpByPath: Map<CareerTrack, Int>,
    completedLessonIds: Set<String>,
    onChooseTrack: (CareerTrack) -> Unit,
) {
    val spatial = SpeakStreakTheme.spatial
    val allMetas = LessonCatalog.getAllUnitMetas()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Switch or enroll learning path",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = spatial.textPrimary,
        )
        Text(
            text = "Focus on one active role path at a time. Enrolled paths keep their own XP and lesson progress.",
            style = MaterialTheme.typography.bodySmall,
            color = spatial.textSecondary,
        )
        Spacer(modifier = Modifier.height(4.dp))

        allMetas.forEach { meta ->
            val isEnrolled = meta.track in enrolledPaths || meta.track == selectedTrack
            DomainCourseOptionRow(
                meta = meta,
                isSelected = meta.track == selectedTrack,
                isEnrolled = isEnrolled,
                pathXp = xpByPath[meta.track] ?: 0,
                completedCount = ProgressStore.completedCountForTrack(meta.track, completedLessonIds),
                hasCrown = ProgressStore.isUnitCrownUnlocked(meta.track, completedLessonIds),
                onClick = { onChooseTrack(meta.track) },
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
    }
}

/**
 * Single learning-path row inside the Switch / Enroll bottom sheet using spatial tokens.
 */
@Composable
private fun DomainCourseOptionRow(
    meta: DomainUnitMeta,
    isSelected: Boolean,
    isEnrolled: Boolean,
    pathXp: Int,
    completedCount: Int,
    hasCrown: Boolean,
    onClick: () -> Unit,
) {
    val spatial = SpeakStreakTheme.spatial
    val borderColor = if (isSelected) spatial.emerald else spatial.borderTop
    val containerColor = if (isSelected) {
        spatial.emerald.copy(alpha = if (spatial.isDark) 0.16f else 0.10f)
    } else {
        spatial.glassCard
    }
    val shape = RoundedCornerShape(16.dp)

    val animatedProgress by animateFloatAsState(
        targetValue = (completedCount.toFloat() / AppConfig.LESSONS_PER_DOMAIN.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(
            durationMillis = AppConfig.PROGRESS_ANIM_DURATION_MS,
            easing = FastOutSlowInEasing,
        ),
        label = "sheet_domain_progress_${meta.track.name}",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 68.dp)
            .clip(shape)
            .background(containerColor)
            .border(width = if (isSelected) 2.dp else 1.dp, color = borderColor, shape = shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("domain_option_${meta.track.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PersonaDuoBadge(
            mentor = meta.leadCharacter,
            challenger = meta.challengerCharacter,
            avatarSize = 32.dp,
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = meta.track.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = spatial.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (hasCrown) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = stringResource(R.string.domain_crown_unlocked),
                        tint = spatial.xpAccent,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Text(
                text = "${meta.leadCharacter.displayName} & ${meta.challengerCharacter.displayName} \u00b7 ${meta.unitTitle}",
                style = MaterialTheme.typography.bodySmall,
                color = spatial.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (isEnrolled) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .weight(1f)
                            .height(7.dp)
                            .clip(RoundedCornerShape(50)),
                        color = spatial.emerald,
                        trackColor = spatial.recessedTrack,
                    )
                    Text(
                        text = "$completedCount/${AppConfig.LESSONS_PER_DOMAIN} \u00b7 $pathXp XP",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = IbmPlexMono,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = spatial.textSecondary,
                        maxLines = 1,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        when {
            isSelected -> {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(spatial.emerald.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "Active",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = spatial.emerald,
                        maxLines = 1,
                    )
                }
            }

            isEnrolled -> {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(spatial.elevatedSurface)
                        .border(1.dp, spatial.emerald.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "Switch",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = spatial.emerald,
                        maxLines = 1,
                    )
                }
            }

            else -> {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(spatial.emerald)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "Enroll",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = spatial.onEmerald,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
