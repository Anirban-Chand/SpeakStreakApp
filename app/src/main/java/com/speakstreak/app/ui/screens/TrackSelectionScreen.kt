/*
 * Feature: Track Selection Bento Screen (TrackSelectionScreen)
 *
 * Detailed Overview:
 * Faithfully reproduces SpeakStreak's Track Selection Stitch specification in dark-mode
 * Material 3 Jetpack Compose. Presents the SpeakStreak brand mark, persisted daily streak pill,
 * 60-second on-device audio overview card, 2-column Bento grid of six workplace career tracks
 * (Sales, HR, Finance, Healthcare, Ops, Tech), live DrillPrompt preview card with PREP/STAR pill,
 * and a sticky thumb-zone "Start 60s Drill" primary CTA.
 *
 * Primary Use Cases:
 * 1. Track Selection: Tapping any Bento tile activates its 2dp #6366F1 border, #A683FB icon tint,
 *    and indicator dot while updating the Selected Drill Preview Card.
 * 2. Drill Launch: Tapping "Start 60s Drill" prepares a clean 60-second session and navigates to
 *    DrillRecorderScreen.
 * 3. Responsive Adaptive Layout: Constrains content to 600dp centered width for foldables/tablets
 *    and respects edge-to-edge WindowInsets.safeDrawing.
 */
package com.speakstreak.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.speakstreak.app.data.PromptCatalog
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.model.CareerTrack
import com.speakstreak.app.model.DrillPrompt
import com.speakstreak.app.ui.state.SpeakStreakUiState

/**
 * Primary landing screen rendering SpeakStreak's 6-track Bento picker and scenario preview.
 *
 * @param uiState Immutable SpeakStreakUiState containing selectedTrack, activePrompt, and streakDays.
 * @param onSelectTrack Callback invoked when the user taps a career track tile.
 * @param onStartDrill Callback invoked when the user taps "Start 60s Drill".
 */
@Composable
fun TrackSelectionScreen(
    uiState: SpeakStreakUiState,
    onSelectTrack: (CareerTrack) -> Unit,
    onStartDrill: () -> Unit,
) {
    val orderedTracks = remember { PromptCatalog.getOrderedTracks() }

    LaunchedEffect(Unit) {
        SpeakStreakLogger.logFunctionCall(
            fn = "TrackSelectionScreen",
            params = mapOf(
                "selectedTrack" to uiState.selectedTrack.name,
                "streakDays" to uiState.streakDays,
            ),
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            TrackSelectionBottomBar(
                onStartDrill = {
                    SpeakStreakLogger.logFunctionCall(
                        fn = "TrackSelectionScreen.onStartDrillClick",
                        params = mapOf("selectedTrack" to uiState.selectedTrack.name),
                    )
                    onStartDrill()
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BrandMarkHeader()
                    StreakBadgePill(streakDays = uiState.streakDays)
                }

                DailyOverviewHeroCard()

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.section_choose_track),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.tracks_count_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    CareerTrackBentoGrid(
                        tracks = orderedTracks,
                        selectedTrack = uiState.selectedTrack,
                        onSelectTrack = { track ->
                            SpeakStreakLogger.logFunctionCall(
                                fn = "TrackSelectionScreen.onSelectTrackClick",
                                params = mapOf("track" to track.name),
                            )
                            onSelectTrack(track)
                        },
                    )
                }

                SelectedDrillPreviewCard(drillPrompt = uiState.activePrompt)

                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}

/**
 * Compact hero card highlighting SpeakStreak's 60-second drill format and zero-burn on-device audio.
 */
@Composable
private fun DailyOverviewHeroCard() {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_hero_card"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.hero_card_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = stringResource(R.string.cd_mic_badge),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(R.string.hero_badge_on_device_audio),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            Text(
                text = stringResource(R.string.hero_card_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Two-column Bento grid laying out all six career tracks with equal-height rows.
 *
 * @param tracks Ordered list of CareerTrack entries.
 * @param selectedTrack Currently active CareerTrack.
 * @param onSelectTrack Callback triggered when a track tile is tapped.
 */
@Composable
private fun CareerTrackBentoGrid(
    tracks: List<CareerTrack>,
    selectedTrack: CareerTrack,
    onSelectTrack: (CareerTrack) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        tracks.chunked(2).forEach { rowTracks ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                rowTracks.forEach { track ->
                    CareerTrackTile(
                        track = track,
                        isSelected = track == selectedTrack,
                        onClick = { onSelectTrack(track) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
                if (rowTracks.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * Interactive Bento tile displaying a single CareerTrack's icon, selection dot, title, and subtitle.
 *
 * @param track CareerTrack represented by this tile.
 * @param isSelected True when this track is currently active.
 * @param onClick Callback executed when the tile is tapped.
 * @param modifier Column weight and height modifier supplied by the parent row.
 */
@Composable
private fun CareerTrackTile(
    track: CareerTrack,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.surfaceVariant
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(durationMillis = 150),
        label = "track_tile_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.tertiary
        } else {
            MaterialTheme.colorScheme.outline
        },
        animationSpec = tween(durationMillis = 150),
        label = "track_tile_border",
    )
    val iconTint by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 150),
        label = "track_tile_icon",
    )

    Surface(
        onClick = onClick,
        modifier = modifier
            .testTag("track_tile_${track.name.lowercase()}")
            .semantics { selected = isSelected },
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = borderColor,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = iconForTrack(track),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp),
                )
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(
                                color = MaterialTheme.colorScheme.tertiary,
                                shape = CircleShape,
                            ),
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = track.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Preview card displaying today's scenario prompt and PREP/STAR badge for the active track.
 *
 * @param drillPrompt Active DrillPrompt resolved from PromptCatalog.
 */
@Composable
private fun SelectedDrillPreviewCard(
    drillPrompt: DrillPrompt,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("selected_drill_preview_card"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.prompt_track_label_format, drillPrompt.track.title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                FrameworkBadgePill(frameworkName = drillPrompt.framework.displayName)
            }
            Text(
                text = drillPrompt.scenarioText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/**
 * Sticky bottom thumb-zone primary CTA launching DrillRecorderScreen.
 *
 * @param onStartDrill Callback executed when tapped.
 */
@Composable
private fun TrackSelectionBottomBar(
    onStartDrill: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Button(
            onClick = onStartDrill,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .height(52.dp)
                .testTag("start_drill_button"),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = stringResource(R.string.cd_play_arrow),
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.cta_start_drill),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

/**
 * Maps each CareerTrack enum value to its Stitch Material Symbol vector icon.
 *
 * @param track CareerTrack to resolve an icon for.
 * @return Corresponding Material ImageVector.
 */
private fun iconForTrack(track: CareerTrack): ImageVector {
    return when (track) {
        CareerTrack.SALES -> Icons.AutoMirrored.Filled.TrendingUp
        CareerTrack.HR -> Icons.Filled.Groups
        CareerTrack.FINANCE -> Icons.Filled.AccountBalance
        CareerTrack.HEALTHCARE -> Icons.Filled.MedicalServices
        CareerTrack.OPS -> Icons.Filled.LocalShipping
        CareerTrack.TECH -> Icons.Filled.Terminal
    }
}
