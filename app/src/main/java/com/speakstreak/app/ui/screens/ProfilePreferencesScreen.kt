/*
 * Feature: SpeakStreak Full-Screen Operator Profile & Preferences (ProfilePreferencesScreen)
 *
 * Detailed Overview:
 * Dedicated full-screen navigation destination replacing the legacy ModalBottomSheet:
 * 1. Top Bar: CircularBackButton + "Profile & Preferences" header + Android system back support.
 * 2. Operator Profile Header Card: Initials medallion, read-only Display Name with "Edit" toggle
 *    (expanding to focused OutlinedTextField + Done/Cancel), active Role Track badge, and
 *    compact Streak / Total XP / Reps BentoMetricTile summary.
 * 3. Speaking Progress & Metrics Graph: Full-width MetricsTrendCard moved out of HomePathScreen.
 * 4. Preferences Card: Buffered draft controls for Appearance (Light | Dark), Character Voice
 *    Audio Switch, Default Role Track (LOGISTICS | SALES | SRE_OPS), Default Landing Mode
 *    (Practice | Action Ops), and an explicit tactile "Save Preferences" button with Snackbar feedback.
 */
package com.speakstreak.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.data.ProgressStore
import com.speakstreak.app.data.ThemePreference
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.model.CareerTrack
import com.speakstreak.app.model.OpsTrack
import com.speakstreak.app.model.SpeakingScreenMode
import com.speakstreak.app.ui.components.MetricsTrendCard
import com.speakstreak.app.ui.state.SpeakStreakUiState
import com.speakstreak.app.ui.theme.BentoMetricTile
import com.speakstreak.app.ui.theme.IbmPlexMono
import com.speakstreak.app.ui.theme.SpatialButtonVariant
import com.speakstreak.app.ui.theme.SpatialGlassCard
import com.speakstreak.app.ui.theme.SpatialSegmentedToggle
import com.speakstreak.app.ui.theme.SpeakStreakTheme
import com.speakstreak.app.ui.theme.Tactile3DButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfilePreferencesScreen(
    uiState: SpeakStreakUiState,
    onBack: () -> Unit,
    onSavePreferences: (
        speakerId: String,
        defaultOpsTrack: OpsTrack,
        defaultLandingMode: SpeakingScreenMode,
        themePreference: ThemePreference,
        isSoundEnabled: Boolean,
    ) -> Unit,
    onSelectActivePath: (CareerTrack) -> Unit = {},
) {
    val spatial = SpeakStreakTheme.spatial
    val focusManager = LocalFocusManager.current
    val nameFocusRequester = remember { FocusRequester() }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    // Buffered local draft state persisted explicitly only when Save Preferences is tapped
    var draftSpeakerId by rememberSaveable(uiState.speakerId) { mutableStateOf(uiState.speakerId) }
    var nameSnapshotBeforeEdit by rememberSaveable { mutableStateOf(uiState.speakerId) }
    var isEditingName by rememberSaveable { mutableStateOf(false) }
    var draftTheme by rememberSaveable(uiState.themePreference) { mutableStateOf(uiState.themePreference) }
    var draftSoundEnabled by rememberSaveable(uiState.isSoundEnabled) { mutableStateOf(uiState.isSoundEnabled) }
    var draftOpsTrack by rememberSaveable(uiState.defaultOpsTrack) { mutableStateOf(uiState.defaultOpsTrack) }
    var draftLandingMode by rememberSaveable(uiState.defaultLandingMode) { mutableStateOf(uiState.defaultLandingMode) }

    val hasUnsavedChanges = draftSpeakerId.trim().ifEmpty { AppConfig.DEFAULT_SPEAKER_ID } != uiState.speakerId ||
        draftTheme != uiState.themePreference ||
        draftSoundEnabled != uiState.isSoundEnabled ||
        draftOpsTrack != uiState.defaultOpsTrack ||
        draftLandingMode != uiState.defaultLandingMode

    LaunchedEffect(isEditingName) {
        if (isEditingName) {
            runCatching { nameFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(Unit) {
        SpeakStreakLogger.logFunctionCall(
            fn = "ProfilePreferencesScreen",
            params = mapOf(
                "speakerId" to uiState.speakerId,
                "themePreference" to uiState.themePreference.name,
            ),
        )
    }

    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(spatial.canvas)
                    .statusBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularBackButton(
                        contentDescription = "Back",
                        testTag = "profile_back_button",
                        onClick = onBack,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Profile & Preferences",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = spatial.textPrimary,
                        )
                        Text(
                            text = "Operator identity, progress & app defaults",
                            style = MaterialTheme.typography.labelSmall,
                            color = spatial.textSecondary,
                        )
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = spatial.borderBottom)
            }
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = spatial.emerald,
                    contentColor = spatial.onEmerald,
                    shape = RoundedCornerShape(12.dp),
                )
            }
        },
        containerColor = spatial.canvas,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 580.dp)
                    .testTag("profile_preferences_scroll"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Section 1: Operator Profile Header Card
                item(key = "operator_profile_header") {
                    val displayedName = draftSpeakerId.trim().ifEmpty { uiState.speakerId }
                    val initials = remember(displayedName) { initialsForSpeaker(displayedName) }

                    SpatialGlassCard(
                        contentPadding = PaddingValues(18.dp),
                        accentBorderTint = spatial.emerald,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(spatial.emerald.copy(alpha = 0.16f))
                                    .border(1.5.dp, spatial.emerald, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = IbmPlexMono,
                                        fontWeight = FontWeight.ExtraBold,
                                    ),
                                    color = spatial.emerald,
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "OPERATOR IDENTITY",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = spatial.textSecondary,
                                )

                                if (!isEditingName) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = displayedName,
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                            ),
                                            color = spatial.textPrimary,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("profile_display_name_text"),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(spatial.elevatedSurface)
                                                .border(
                                                    1.dp,
                                                    spatial.borderTop,
                                                    RoundedCornerShape(999.dp),
                                                )
                                                .clickable(
                                                    role = Role.Button,
                                                    onClick = {
                                                        nameSnapshotBeforeEdit = draftSpeakerId
                                                        isEditingName = true
                                                    },
                                                )
                                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                                .testTag("profile_edit_name_button"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Edit,
                                                contentDescription = "Edit display name",
                                                tint = spatial.emerald,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = "Edit",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = spatial.emerald,
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(spatial.emerald.copy(alpha = 0.14f))
                                        .border(
                                            1.dp,
                                            spatial.emerald.copy(alpha = 0.4f),
                                            RoundedCornerShape(999.dp),
                                        )
                                        .padding(horizontal = 10.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = "${draftOpsTrack.chipTitle} \u00b7 ${uiState.selectedTrack.title}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = IbmPlexMono,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = spatial.emerald,
                                    )
                                }
                            }
                        }

                        if (isEditingName) {
                            Spacer(modifier = Modifier.height(14.dp))
                            OutlinedTextField(
                                value = draftSpeakerId,
                                onValueChange = { draftSpeakerId = it },
                                label = { Text("Display Name (speaker_id)") },
                                supportingText = { Text("Sent to /ops/propose & audit log on Save") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        draftSpeakerId = draftSpeakerId.trim().ifEmpty { AppConfig.DEFAULT_SPEAKER_ID }
                                        isEditingName = false
                                        focusManager.clearFocus()
                                    },
                                ),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = spatial.emerald,
                                    unfocusedBorderColor = spatial.borderBottom,
                                    focusedContainerColor = spatial.elevatedSurface,
                                    unfocusedContainerColor = spatial.elevatedSurface,
                                    focusedTextColor = spatial.textPrimary,
                                    unfocusedTextColor = spatial.textPrimary,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(nameFocusRequester)
                                    .testTag("profile_speaker_id_input"),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        draftSpeakerId = nameSnapshotBeforeEdit
                                        isEditingName = false
                                        focusManager.clearFocus()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, spatial.borderTop),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = spatial.textSecondary,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("profile_cancel_name_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Cancel",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        draftSpeakerId = draftSpeakerId.trim().ifEmpty { AppConfig.DEFAULT_SPEAKER_ID }
                                        isEditingName = false
                                        focusManager.clearFocus()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, spatial.emerald),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = spatial.emerald.copy(alpha = 0.14f),
                                        contentColor = spatial.emerald,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("profile_done_name_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Done",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                        ),
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            BentoMetricTile(
                                label = "STREAK",
                                value = "${uiState.streakDays}d",
                                statusColor = spatial.xpAccent,
                                subLabel = "daily",
                                modifier = Modifier.weight(1f),
                            )
                            BentoMetricTile(
                                label = "PATH XP",
                                value = "${uiState.activePathXp}",
                                statusColor = spatial.xpAccent,
                                subLabel = uiState.selectedTrack.title.lowercase(),
                                modifier = Modifier.weight(1f),
                            )
                            BentoMetricTile(
                                label = "REPS",
                                value = "${uiState.sessionHistory.size}",
                                statusColor = spatial.emerald,
                                subLabel = "${uiState.completedLessonIds.size} modules",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Section 2: Enrolled Learning Paths Card (Per-Path XP & Active Switch)
                item(key = "enrolled_learning_paths_card") {
                    EnrolledLearningPathsCard(
                        enrolledPaths = uiState.enrolledPaths,
                        activePath = uiState.selectedTrack,
                        xpByPath = uiState.xpByPath,
                        completedLessonIds = uiState.completedLessonIds,
                        onSelectPath = onSelectActivePath,
                    )
                }

                // Section 3: Speaking Progress & Metrics Graph
                item(key = "speaking_progress_metrics_graph") {
                    MetricsTrendCard(history = uiState.sessionHistory)
                }

                // Section 3: Preferences Card (Buffered drafts + explicit Save Preferences button)
                item(key = "preferences_card") {
                    SpatialGlassCard(
                        contentPadding = PaddingValues(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "PREFERENCES",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = spatial.textSecondary,
                            )
                            if (hasUnsavedChanges) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(spatial.xpPillBg)
                                        .border(
                                            1.dp,
                                            spatial.xpAccent.copy(alpha = 0.45f),
                                            RoundedCornerShape(999.dp),
                                        )
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = "Unsaved edits",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = spatial.xpPillText,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Appearance: 2 themes only (Light | Dark)
                        Text(
                            text = "Appearance",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = spatial.textPrimary,
                        )
                        Text(
                            text = "Applies Light or Dark palette consistently across Practice, Profile, and Action Ops.",
                            style = MaterialTheme.typography.bodySmall,
                            color = spatial.textSecondary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SpatialSegmentedToggle(
                            options = ThemePreference.entries,
                            selected = draftTheme,
                            onSelect = { draftTheme = it },
                            labelProvider = { it.label },
                            modifier = Modifier.testTag("profile_theme_segmented_toggle"),
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Character Voice Audio Switch
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(spatial.elevatedSurface)
                                .border(1.dp, spatial.borderBottom, RoundedCornerShape(12.dp))
                                .clickable(
                                    role = Role.Switch,
                                    onClick = { draftSoundEnabled = !draftSoundEnabled },
                                )
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = if (draftSoundEnabled) {
                                    Icons.AutoMirrored.Filled.VolumeUp
                                } else {
                                    Icons.AutoMirrored.Filled.VolumeOff
                                },
                                contentDescription = null,
                                tint = if (draftSoundEnabled) spatial.emerald else spatial.textSecondary,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Character Voice Audio",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = spatial.textPrimary,
                                )
                                Text(
                                    text = "Chirp 3 HD en-IN persona voices",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = spatial.textSecondary,
                                )
                            }
                            Switch(
                                checked = draftSoundEnabled,
                                onCheckedChange = { checked -> draftSoundEnabled = checked },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = spatial.onEmerald,
                                    checkedTrackColor = spatial.emerald,
                                ),
                                modifier = Modifier.testTag("profile_sound_switch"),
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Default Role Track: LOGISTICS, SALES, SRE_OPS
                        Text(
                            text = "Default Role Track",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = spatial.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OpsTrack.entries.forEach { track ->
                                val selected = track == draftOpsTrack
                                FilterChip(
                                    selected = selected,
                                    onClick = { draftOpsTrack = track },
                                    label = {
                                        Text(
                                            text = track.name,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = IbmPlexMono,
                                                fontWeight = FontWeight.ExtraBold,
                                            ),
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = spatial.emerald.copy(alpha = 0.16f),
                                        selectedLabelColor = spatial.emerald,
                                        containerColor = spatial.elevatedSurface,
                                        labelColor = spatial.textSecondary,
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = spatial.borderBottom,
                                        selectedBorderColor = spatial.emerald,
                                    ),
                                    modifier = Modifier.testTag("profile_track_${track.name.lowercase()}"),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Default Landing Mode: Practice vs Action Ops
                        Text(
                            text = "Default Landing Mode",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = spatial.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SpatialSegmentedToggle(
                            options = SpeakingScreenMode.entries,
                            selected = draftLandingMode,
                            onSelect = { draftLandingMode = it },
                            labelProvider = { it.label },
                            modifier = Modifier.testTag("profile_landing_mode_toggle"),
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        // Explicit tactile Save Preferences CTA
                        Tactile3DButton(
                            onClick = {
                                val cleanedName = draftSpeakerId.trim().ifEmpty { AppConfig.DEFAULT_SPEAKER_ID }
                                draftSpeakerId = cleanedName
                                nameSnapshotBeforeEdit = cleanedName
                                isEditingName = false
                                focusManager.clearFocus()
                                onSavePreferences(
                                    cleanedName,
                                    draftOpsTrack,
                                    draftLandingMode,
                                    draftTheme,
                                    draftSoundEnabled,
                                )
                                coroutineScope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    snackbarHostState.showSnackbar(
                                        message = "Preferences saved",
                                        duration = SnackbarDuration.Short,
                                    )
                                }
                            },
                            variant = SpatialButtonVariant.PRIMARY,
                            cornerRadius = 18.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_save_preferences_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "Save Preferences")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EnrolledLearningPathsCard(
    enrolledPaths: Set<CareerTrack>,
    activePath: CareerTrack,
    xpByPath: Map<CareerTrack, Int>,
    completedLessonIds: Set<String>,
    onSelectPath: (CareerTrack) -> Unit,
) {
    val spatial = SpeakStreakTheme.spatial
    val orderedPaths = remember(enrolledPaths, activePath) {
        (enrolledPaths + activePath).toList().sortedBy { it != activePath }
    }

    SpatialGlassCard(
        contentPadding = PaddingValues(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("enrolled_paths_card"),
    ) {
        Text(
            text = "ENROLLED LEARNING PATHS",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = spatial.textSecondary,
        )
        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            orderedPaths.forEach { track ->
                val isSelected = track == activePath
                val doneCount = ProgressStore.completedCountForTrack(track, completedLessonIds)
                val pathXp = xpByPath[track] ?: 0
                val rowShape = RoundedCornerShape(14.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape)
                        .background(
                            if (isSelected) spatial.emerald.copy(alpha = 0.12f) else spatial.elevatedSurface,
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSelected) spatial.emerald.copy(alpha = 0.55f) else spatial.borderBottom,
                            shape = rowShape,
                        )
                        .clickable(role = Role.Button, onClick = { onSelectPath(track) })
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                        .testTag("profile_enrolled_path_${track.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) spatial.emerald else spatial.recessedTrack,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = track.title.take(2).uppercase(),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = IbmPlexMono,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = if (isSelected) spatial.onEmerald else spatial.textPrimary,
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = spatial.textPrimary,
                            )
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(spatial.emerald)
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = "Active",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = spatial.onEmerald,
                                    )
                                }
                            }
                        }
                        Text(
                            text = "$doneCount/${AppConfig.LESSONS_PER_DOMAIN} lessons \u00b7 ${track.defaultFramework.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = spatial.textSecondary,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(spatial.xpPillBg)
                            .border(1.dp, spatial.xpAccent.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = spatial.xpAccent,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "$pathXp XP",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = IbmPlexMono,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = spatial.xpPillText,
                        )
                    }
                }
            }
        }
    }
}

private fun initialsForSpeaker(speakerId: String): String {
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
