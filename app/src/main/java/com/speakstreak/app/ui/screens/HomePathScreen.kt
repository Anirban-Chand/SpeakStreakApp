/*
 * Feature: SpeakStreak Option 2 "Two Rooms" Practice Home (HomePathScreen)
 *
 * Detailed Overview:
 * Renders the calm, Sage Daylight Practice Home:
 * 1. Minimal Top Bar (DomainTopBar): Brand mark + Streak/XP marigold pill + Profile initials.
 * 2. Top Segmented Mode Switcher (Practice | Action Ops) via SpatialSegmentedToggle.
 * 3. Horizontal Learning Path Card connecting Sales, HR, Finance, Care, Ops, and Tech nodes.
 * 4. Studio-Matted 3D Persona Stage (PersonaStageCard) + circular 3D portrait selector chips.
 * 5. Today's Rep Prompt Card + Tactile Voice Orb + compact Coaching CTA & skill module strip.
 */
package com.speakstreak.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.data.LessonCatalog
import com.speakstreak.app.data.ProgressStore
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.model.CareerTrack
import com.speakstreak.app.model.CoachCharacter
import com.speakstreak.app.model.Lesson
import com.speakstreak.app.model.SpeakingScreenMode
import com.speakstreak.app.ui.components.DomainSwitcherModalSheet
import com.speakstreak.app.ui.components.DomainTopBar
import com.speakstreak.app.ui.components.PersonaStageCard
import com.speakstreak.app.ui.components.TactileVoiceOrbCard
import com.speakstreak.app.ui.state.SpeakStreakUiState
import com.speakstreak.app.ui.theme.SpatialButtonVariant
import com.speakstreak.app.ui.theme.SpatialGlassCard
import com.speakstreak.app.ui.theme.SpatialSegmentedToggle
import com.speakstreak.app.ui.theme.SpeakStreakTheme
import com.speakstreak.app.ui.theme.Tactile3DButton

@Composable
fun HomePathScreen(
    uiState: SpeakStreakUiState,
    onSelectTrack: (CareerTrack) -> Unit,
    onSelectLesson: (Lesson) -> Unit,
    onSpeakPepTalk: (String, CoachCharacter) -> Unit,
    onOpenActionOps: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onStartRecording: () -> Unit = {},
    onStopRecording: () -> Unit = {},
    onPermissionDenied: () -> Unit = {},
    onToggleSampleSpeech: (Boolean) -> Unit = {},
    onGetCoaching: () -> Unit = {},
) {
    val spatial = SpeakStreakTheme.spatial
    val context = LocalContext.current

    LaunchedEffect(uiState.selectedTrack) {
        SpeakStreakLogger.logFunctionCall(
            fn = "HomePathScreen",
            params = mapOf(
                "track" to uiState.selectedTrack.name,
                "isDarkTheme" to uiState.isDarkTheme,
            ),
        )
    }

    var isDomainSheetOpen by rememberSaveable { mutableStateOf(false) }
    var focusedPersona by remember(uiState.selectedTrack) {
        mutableStateOf(LessonCatalog.getUnitMeta(uiState.selectedTrack).leadCharacter)
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onStartRecording()
        } else {
            onPermissionDenied()
        }
    }

    val handleMicToggle: () -> Unit = {
        if (uiState.isRecording) {
            onStopRecording()
        } else {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPermission) {
                onStartRecording()
            } else {
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val liveSpeechEnergy = if (uiState.isRecording) {
        val partialMod = (uiState.partialTranscript.length % 10) / 10f
        (0.35f + partialMod * 0.65f).coerceIn(0f, 1f)
    } else {
        0f
    }

    Scaffold(
        topBar = {
            DomainTopBar(
                streakDays = uiState.streakDays,
                totalXp = uiState.totalXp,
                speakerId = uiState.speakerId,
                onOpenProfile = onOpenProfile,
            )
        },
        containerColor = spatial.canvas,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            AnimatedContent(
                targetState = uiState.selectedTrack,
                transitionSpec = {
                    fadeIn(tween(240)) togetherWith fadeOut(tween(180))
                },
                label = "domain_hub_crossfade",
            ) { activeTrack ->
                val lessons = LessonCatalog.getLessonsForTrack(activeTrack)
                val completedCount = ProgressStore.completedCountForTrack(
                    track = activeTrack,
                    completedIds = uiState.completedLessonIds,
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 580.dp)
                        .testTag("home_path_scroll"),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 14.dp,
                        bottom = 44.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // 1. Top Segmented Mode Switcher (Practice | Action Ops)
                    item(key = "mode_switcher_${activeTrack.name}") {
                        SpatialSegmentedToggle(
                            options = SpeakingScreenMode.entries,
                            selected = SpeakingScreenMode.PRACTICE,
                            onSelect = { chosen ->
                                if (chosen == SpeakingScreenMode.ACTION_OPS) {
                                    onOpenActionOps()
                                }
                            },
                            labelProvider = { it.label },
                            modifier = Modifier.testTag("home_mode_segmented_toggle"),
                        )
                    }

                    // 2. Horizontal Learning Path Card (Sales -> HR -> Finance -> Care -> Ops -> Tech)
                    item(key = "learning_path_${activeTrack.name}") {
                        HorizontalLearningPathCard(
                            activeTrack = activeTrack,
                            completedLessonIds = uiState.completedLessonIds,
                            completedInActiveTrack = completedCount,
                            onSelectTrack = onSelectTrack,
                        )
                    }

                    // 3. Studio-Matted 3D Persona Stage + Circular Portrait Selector Chips
                    item(key = "persona_command_stage_${activeTrack.name}") {
                        PersonaStageCard(
                            character = focusedPersona,
                            roleLabel = focusedPersona.roleForTrack(activeTrack),
                            dialogueText = "",
                            isSpeakingTts = uiState.isCharacterSpeaking,
                            onToggleSpeak = {
                                onSpeakPepTalk(focusedPersona.pathPepTalk, focusedPersona)
                            },
                            selectorCharacters = CoachCharacter.entries,
                            onSelectCharacter = { chosen ->
                                focusedPersona = chosen
                                val targetTrack = defaultTrackForPersona(chosen)
                                if (targetTrack != activeTrack) {
                                    onSelectTrack(targetTrack)
                                }
                            },
                        )
                    }

                    // 4. Today's Rep Prompt Card + Inline Drill Module Quick-Pills
                    item(key = "todays_rep_prompt_${activeTrack.name}") {
                        TodaysRepPromptCard(
                            track = activeTrack,
                            scenarioText = uiState.activePrompt.scenarioText,
                            lessons = lessons,
                            completedLessonIds = uiState.completedLessonIds,
                            onSelectLesson = onSelectLesson,
                            onOpenAllTracks = { isDomainSheetOpen = true },
                        )
                    }

                    // 5. Tactile Voice Orb + Capture Status + Optional Coaching CTA
                    item(key = "tactile_voice_orb_${activeTrack.name}") {
                        TactileVoiceOrbCard(
                            isRecording = uiState.isRecording,
                            remainingSeconds = uiState.remainingSeconds,
                            captureState = uiState.captureState,
                            speechModelState = uiState.speechModelState,
                            liveSpeechEnergy = liveSpeechEnergy,
                            liveTranscript = uiState.displayTranscript,
                            isSampleLoaded = uiState.isSampleSpeechEnabled,
                            samplePillLabel = stringResource(R.string.sample_toggle_title),
                            onToggleMic = handleMicToggle,
                            onTriggerSample = { onToggleSampleSpeech(!uiState.isSampleSpeechEnabled) },
                        )
                    }

                    if (uiState.canRequestCoaching) {
                        item(key = "get_coaching_home_cta_${activeTrack.name}") {
                            Tactile3DButton(
                                onClick = onGetCoaching,
                                variant = SpatialButtonVariant.PRIMARY,
                                cornerRadius = 18.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home_get_coaching_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.cta_get_coaching),
                                    letterSpacing = 0.5.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (isDomainSheetOpen) {
        DomainSwitcherModalSheet(
            selectedTrack = uiState.selectedTrack,
            completedLessonIds = uiState.completedLessonIds,
            onSelectTrack = onSelectTrack,
            onDismiss = { isDomainSheetOpen = false },
        )
    }
}

@Composable
private fun HorizontalLearningPathCard(
    activeTrack: CareerTrack,
    completedLessonIds: Set<String>,
    completedInActiveTrack: Int,
    onSelectTrack: (CareerTrack) -> Unit,
) {
    val spatial = SpeakStreakTheme.spatial
    val haptic = LocalHapticFeedback.current
    val tracks = CareerTrack.entries
    val activeIndex = tracks.indexOf(activeTrack).coerceAtLeast(0)
    val level = (completedInActiveTrack + 1).coerceAtLeast(1)

    SpatialGlassCard(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("learning_path_card"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Learning path",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = spatial.textPrimary,
            )
            Text(
                text = "${shortTrackLabel(activeTrack)} \u00b7 Level $level",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                ),
                color = spatial.emerald,
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Box(modifier = Modifier.fillMaxWidth()) {
            // Connecting horizontal track line behind the 6 domain nodes
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .height(40.dp),
            ) {
                val y = size.height / 2f
                val totalSegments = (tracks.size - 1).coerceAtLeast(1)
                val completedFraction = activeIndex.toFloat() / totalSegments.toFloat()
                drawLine(
                    color = spatial.recessedTrack,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                if (completedFraction > 0f) {
                    drawLine(
                        color = spatial.emerald,
                        start = Offset(0f, y),
                        end = Offset(size.width * completedFraction, y),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                tracks.forEach { track ->
                    val count = ProgressStore.completedCountForTrack(track, completedLessonIds)
                    val isCompleted = count >= AppConfig.LESSONS_PER_DOMAIN
                    val isSelected = track == activeTrack
                    val masteryPct = (count * 100 / AppConfig.LESSONS_PER_DOMAIN).coerceIn(0, 100)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(
                                role = Role.Tab,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSelectTrack(track)
                                },
                            )
                            .padding(vertical = 2.dp)
                            .testTag("path_node_${track.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                isCompleted -> {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(spatial.emerald),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "${track.title} completed",
                                            tint = spatial.onEmerald,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }

                                isSelected -> {
                                    val arcFraction = if (count == 0) 0.25f else (count.toFloat() / AppConfig.LESSONS_PER_DOMAIN.toFloat())
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(spatial.glassCard),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val stroke = 3.dp.toPx()
                                            drawCircle(
                                                color = spatial.recessedTrack,
                                                style = Stroke(width = stroke),
                                            )
                                            drawArc(
                                                color = spatial.emerald,
                                                startAngle = -90f,
                                                sweepAngle = 360f * arcFraction,
                                                useCenter = false,
                                                style = Stroke(width = stroke, cap = StrokeCap.Round),
                                            )
                                        }
                                        Text(
                                            text = if (masteryPct > 0) "$masteryPct" else "L$level",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.ExtraBold,
                                            ),
                                            color = spatial.emerald,
                                        )
                                    }
                                }

                                else -> {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(spatial.elevatedSurface)
                                            .border(1.5.dp, spatial.borderTop, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(spatial.textSecondary.copy(alpha = 0.45f)),
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = shortTrackLabel(track),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                            ),
                            color = if (isSelected) spatial.emerald else spatial.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TodaysRepPromptCard(
    track: CareerTrack,
    scenarioText: String,
    lessons: List<Lesson>,
    completedLessonIds: Set<String>,
    onSelectLesson: (Lesson) -> Unit,
    onOpenAllTracks: () -> Unit,
) {
    val spatial = SpeakStreakTheme.spatial

    SpatialGlassCard(
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("todays_rep_prompt_card"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "TODAY'S REP \u00b7 ${shortTrackLabel(track).uppercase()}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                ),
                color = spatial.emerald,
            )

            Text(
                text = "${track.defaultFramework.displayName} \u00b7 Switch",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = spatial.textSecondary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = onOpenAllTracks)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .testTag("domain_switcher_pill"),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = scenarioText,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = spatial.textPrimary,
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Compact module selector row for skill drills (Sharp Opener / Cut the Fluff / Roleplay)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            lessons.forEach { lesson ->
                val done = lesson.id in completedLessonIds
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (done) spatial.emerald.copy(alpha = 0.12f) else spatial.elevatedSurface,
                        )
                        .border(
                            width = 1.dp,
                            color = if (done) spatial.emerald.copy(alpha = 0.45f) else spatial.borderTop,
                            shape = RoundedCornerShape(10.dp),
                        )
                        .clickable(role = Role.Button, onClick = { onSelectLesson(lesson) })
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("lesson_node_${lesson.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (done) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = spatial.emerald,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                    Text(
                        text = lesson.title,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (done) spatial.emerald else spatial.textPrimary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun shortTrackLabel(track: CareerTrack): String = when (track) {
    CareerTrack.HEALTHCARE -> "Care"
    else -> track.title
}

private fun defaultTrackForPersona(character: CoachCharacter): CareerTrack = when (character) {
    CoachCharacter.KABIR -> CareerTrack.SALES
    CoachCharacter.ANANYA -> CareerTrack.HR
    CoachCharacter.ROHAN -> CareerTrack.FINANCE
    CoachCharacter.NAINA -> CareerTrack.SALES
    CoachCharacter.ARJUN -> CareerTrack.OPS
    CoachCharacter.TARA -> CareerTrack.TECH
}
