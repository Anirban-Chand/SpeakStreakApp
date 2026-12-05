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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.speakstreak.app.data.ThemePreference
import com.speakstreak.app.model.CareerTrack
import com.speakstreak.app.model.DomainUnitMeta
import com.speakstreak.app.model.OpsTrack
import com.speakstreak.app.model.SpeakingScreenMode
import com.speakstreak.app.ui.theme.SpeakStreakTheme

/**
 * Duolingo-style top bar featuring the left Domain Switcher pill + ModalBottomSheet and right
 * Streak, XP, Sound Mute/Unmute, and Light/Dark theme controls.
 *
 * @param selectedTrack Currently active CareerTrack.
 * @param streakDays Persisted daily speaking streak count.
 * @param totalXp Cumulative earned XP.
 * @param completedLessonIds Set of completed lesson IDs across all 6 tracks.
 * @param isDarkTheme True when Dark theme (#131F24) is active; false for Light (#FFFFFF).
 * @param isSoundEnabled True when Duolingo UI sound effects are unmuted; false when muted.
 * @param onSelectTrack Callback invoked when the user chooses a CareerTrack in the switcher sheet.
 * @param onToggleSound Callback invoked when the user taps the speaker mute/unmute button.
 * @param onToggleTheme Callback invoked when the user taps the ☀️ / 🌙 button.
 * @param modifier Optional Compose Modifier.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DomainTopBar(
    selectedTrack: CareerTrack,
    streakDays: Int,
    totalXp: Int,
    completedLessonIds: Set<String>,
    isDarkTheme: Boolean,
    isSoundEnabled: Boolean,
    onSelectTrack: (CareerTrack) -> Unit,
    onToggleSound: () -> Unit,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier,
    speakerId: String = "android_demo",
    defaultOpsTrack: OpsTrack = OpsTrack.LOGISTICS,
    defaultLandingMode: SpeakingScreenMode = SpeakingScreenMode.PRACTICE,
    themePreference: ThemePreference = ThemePreference.DARK,
    onSaveProfileSettings: (String, OpsTrack, SpeakingScreenMode, ThemePreference) -> Unit = { _, _, _, _ -> },
) {
    val ext = SpeakStreakTheme.extendedColors
    val activeMeta = LessonCatalog.getUnitMeta(selectedTrack)
    var isSheetOpen by rememberSaveable { mutableStateOf(false) }
    var isProfileSheetOpen by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Left: Active Domain Flag/Badge Pill (opens ModalBottomSheet)
            Row(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ext.cardFace)
                    .border(width = 2.dp, color = ext.cardLip, shape = RoundedCornerShape(14.dp))
                    .clickable(
                        role = Role.Button,
                        onClick = { isSheetOpen = true },
                    )
                    .padding(horizontal = 11.dp, vertical = 8.dp)
                    .testTag("domain_switcher_pill"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = activeMeta.flagEmoji,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = selectedTrack.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = Icons.Filled.ExpandMore,
                    contentDescription = stringResource(
                        R.string.cd_domain_switcher_button,
                        selectedTrack.title,
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Right: Streak Flame + XP Bolt + Sound On/Off Toggle + Instant Light/Dark Toggle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(ext.streakOrange.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 7.dp)
                        .testTag("topbar_streak_pill"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalFireDepartment,
                        contentDescription = stringResource(R.string.cd_streak_flame),
                        tint = ext.streakOrange,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.streak_count_short_format, streakDays),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ext.streakOrange,
                        maxLines = 1,
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(ext.crownGold.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 7.dp)
                        .testTag("topbar_xp_pill"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = stringResource(R.string.cd_xp_bolt),
                        tint = if (isDarkTheme) ext.crownGold else ext.streakOrange,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.xp_count_short_format, totalXp),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isDarkTheme) ext.crownGold else ext.streakOrange,
                        maxLines = 1,
                    )
                }

                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("sound_toggle_button"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(ext.cardFace)
                            .border(width = 2.dp, color = ext.cardLip, shape = CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isSoundEnabled) {
                                Icons.AutoMirrored.Filled.VolumeUp
                            } else {
                                Icons.AutoMirrored.Filled.VolumeOff
                            },
                            contentDescription = if (isSoundEnabled) {
                                stringResource(R.string.cd_mute_sound_effects)
                            } else {
                                stringResource(R.string.cd_unmute_sound_effects)
                            },
                            tint = if (isSoundEnabled) {
                                ext.featherGreen
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier
                        .size(42.dp)
                        .testTag("theme_toggle_button"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(ext.cardFace)
                            .border(width = 2.dp, color = ext.cardLip, shape = CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = if (isDarkTheme) {
                                stringResource(R.string.cd_toggle_theme_to_light)
                            } else {
                                stringResource(R.string.cd_toggle_theme_to_dark)
                            },
                            tint = if (isDarkTheme) ext.crownGold else ext.skyBlue,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                IconButton(
                    onClick = { isProfileSheetOpen = true },
                    modifier = Modifier
                        .size(42.dp)
                        .testTag("profile_settings_button"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(ext.cardFace)
                            .border(width = 2.dp, color = ext.cardLip, shape = CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountCircle,
                            contentDescription = "Profile & Settings",
                            tint = ext.skyBlue,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        HorizontalDivider(thickness = 2.dp, color = ext.cardLip)
    }

    if (isSheetOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { isSheetOpen = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ) {
            DomainSwitcherSheetContent(
                selectedTrack = selectedTrack,
                completedLessonIds = completedLessonIds,
                onChooseTrack = { chosen ->
                    onSelectTrack(chosen)
                    isSheetOpen = false
                },
            )
        }
    }

    if (isProfileSheetOpen) {
        val profileSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { isProfileSheetOpen = false },
            sheetState = profileSheetState,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ) {
            ProfileSettingsSheetContent(
                initialSpeakerId = speakerId,
                initialOpsTrack = defaultOpsTrack,
                initialLandingMode = defaultLandingMode,
                initialThemePreference = themePreference,
                onSave = { newSpeakerId, newTrack, newMode, newTheme ->
                    onSaveProfileSettings(newSpeakerId, newTrack, newMode, newTheme)
                    isProfileSheetOpen = false
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileSettingsSheetContent(
    initialSpeakerId: String,
    initialOpsTrack: OpsTrack,
    initialLandingMode: SpeakingScreenMode,
    initialThemePreference: ThemePreference,
    onSave: (String, OpsTrack, SpeakingScreenMode, ThemePreference) -> Unit,
) {
    val ext = SpeakStreakTheme.extendedColors
    var draftSpeakerId by remember(initialSpeakerId) { mutableStateOf(initialSpeakerId) }
    var draftOpsTrack by remember(initialOpsTrack) { mutableStateOf(initialOpsTrack) }
    var draftLandingMode by remember(initialLandingMode) { mutableStateOf(initialLandingMode) }
    var draftTheme by remember(initialThemePreference) { mutableStateOf(initialThemePreference) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "Profile & Settings",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = "Operator identity and defaults persisted on-device",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
            value = draftSpeakerId,
            onValueChange = { draftSpeakerId = it },
            label = { Text("Display Name (speaker_id)") },
            supportingText = { Text("Sent to Action Ops & Firestore audit dashboard") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ext.skyBlue,
                unfocusedBorderColor = ext.cardLip,
                focusedContainerColor = ext.surfaceElevated,
                unfocusedContainerColor = ext.surfaceElevated,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_speaker_id_input"),
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Default Role Track",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OpsTrack.entries.forEach { track ->
                    val selected = track == draftOpsTrack
                    FilterChip(
                        selected = selected,
                        onClick = { draftOpsTrack = track },
                        label = {
                            Text(
                                text = track.chipTitle,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ext.skyBlue.copy(alpha = 0.2f),
                            selectedLabelColor = ext.skyBlue,
                            containerColor = ext.surfaceElevated,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = ext.cardLip,
                            selectedBorderColor = ext.skyBlue,
                        ),
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Default Landing Mode",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            val modes = SpeakingScreenMode.entries
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                modes.forEachIndexed { idx, mode ->
                    SegmentedButton(
                        selected = draftLandingMode == mode,
                        onClick = { draftLandingMode = mode },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = modes.size),
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Theme",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            val themes = ThemePreference.entries
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                themes.forEachIndexed { idx, pref ->
                    SegmentedButton(
                        selected = draftTheme == pref,
                        onClick = { draftTheme = pref },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = themes.size),
                    ) {
                        Text(
                            text = pref.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Duo3DButton(
            onClick = {
                onSave(
                    draftSpeakerId.trim().ifEmpty { "android_demo" },
                    draftOpsTrack,
                    draftLandingMode,
                    draftTheme,
                )
            },
            style = DuoButtonStyle.GREEN,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_save_button"),
        ) {
            Text(text = "Save Preferences")
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

/**
 * Interior list rendered inside the top-bar Domain Switcher ModalBottomSheet showing all 6 domains
 * with Mentor & Challenger pairs, animated X/4 progress bars, and Unit Crown indicators.
 *
 * @param selectedTrack Currently active CareerTrack.
 * @param completedLessonIds Completed lesson IDs across all tracks.
 * @param onChooseTrack Callback invoked when a domain row is tapped.
 */
@Composable
private fun DomainSwitcherSheetContent(
    selectedTrack: CareerTrack,
    completedLessonIds: Set<String>,
    onChooseTrack: (CareerTrack) -> Unit,
) {
    val allMetas = LessonCatalog.getAllUnitMetas()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.domain_switcher_sheet_title),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = stringResource(R.string.domain_switcher_sheet_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(4.dp))

        allMetas.forEach { meta ->
            DomainCourseOptionRow(
                meta = meta,
                isSelected = meta.track == selectedTrack,
                completedCount = ProgressStore.completedCountForTrack(meta.track, completedLessonIds),
                hasCrown = ProgressStore.isUnitCrownUnlocked(meta.track, completedLessonIds),
                onClick = { onChooseTrack(meta.track) },
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

/**
 * Single 3D course row inside the Domain Switcher bottom sheet.
 *
 * @param meta DomainUnitMeta styling & non-repeating character pair.
 * @param isSelected True when this row is the currently active course.
 * @param completedCount Completed lessons count (0..4).
 * @param hasCrown True when Lesson 4's Unit Crown is unlocked.
 * @param onClick Callback invoked on row tap.
 */
@Composable
private fun DomainCourseOptionRow(
    meta: DomainUnitMeta,
    isSelected: Boolean,
    completedCount: Int,
    hasCrown: Boolean,
    onClick: () -> Unit,
) {
    val ext = SpeakStreakTheme.extendedColors
    val accent = Color(meta.bannerColorHex)
    val borderColor = if (isSelected) ext.skyBlue else ext.cardLip
    val containerColor = if (isSelected) {
        ext.skyBlue.copy(alpha = if (ext.isDark) 0.16f else 0.10f)
    } else {
        ext.cardFace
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
            .border(width = 2.dp, color = borderColor, shape = shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("domain_option_${meta.track.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.20f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = meta.flagEmoji, style = MaterialTheme.typography.titleLarge)
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = meta.track.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "· ${meta.leadCharacter.displayName} & ${meta.challengerCharacter.displayName}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                )
                if (hasCrown) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = stringResource(R.string.domain_crown_unlocked),
                        tint = ext.crownGold,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Text(
                text = meta.unitTitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = ext.featherGreen,
                    trackColor = ext.cardLip,
                )
                Text(
                    text = stringResource(
                        R.string.domain_progress_format,
                        completedCount,
                        AppConfig.LESSONS_PER_DOMAIN,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (isSelected) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = ext.skyBlue,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
