/*
 * Feature: SpeakStreak "Workday Path" Practice Home (HomePathScreen)
 *
 * Detailed Overview:
 * Renders the single-path Workday Timeline Practice Home supporting Light and Dark themes:
 * 1. Minimal Top Bar (DomainTopBar): Brand mark + Streak/active-path XP pill + Profile button.
 * 2. Top Segmented Switcher (Practice | Action Ops) via SpatialSegmentedToggle.
 * 3. Active Path Summary Header: 44.dp circular mastery ring, Level & X/4 caption,
 *    "{Path}: a day at work" headline, and Switch / Enroll CTA opening DomainSwitcherModalSheet.
 * 4. 4-Slot Workday Timeline (09:00 Stand-up, 11:30 Stakeholder Sync, 14:30 Voice Drill,
 *    17:00 Final BOSS Obsidian Milestone Card) mapped directly to the active track's 4 lessons.
 * 5. Pinned Bottom Keycap Dock ("Start: {currentLessonTitle}") over a canvas gradient fade.
 */
package com.speakstreak.app.ui.screens

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.data.LessonCatalog
import com.speakstreak.app.data.ProgressStore
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.model.CareerTrack
import com.speakstreak.app.model.Lesson
import com.speakstreak.app.model.LessonType
import com.speakstreak.app.model.SpeakingScreenMode
import com.speakstreak.app.ui.components.DomainSwitcherModalSheet
import com.speakstreak.app.ui.components.DomainTopBar
import com.speakstreak.app.ui.state.SpeakStreakUiState
import com.speakstreak.app.ui.theme.IbmPlexMono
import com.speakstreak.app.ui.theme.SpatialSegmentedToggle
import com.speakstreak.app.ui.theme.SpeakStreakTheme
import kotlinx.coroutines.launch

private enum class PracticePathView(val label: String) {
    WORKDAY("Workday"),
    ROOMS("Room scale"),
}

private data class WorkdaySlotMeta(
    val timeLabel: String,
    val meetingTag: String,
)

private data class RoomTierMeta(
    val roomName: String,
    val audienceCaption: String,
    val topRowTotalDots: Int,
    val bottomRowEmeraldDots: Int = 0,
)

private val WORKDAY_SLOTS = listOf(
    WorkdaySlotMeta("09:00", "Stand-up"),
    WorkdaySlotMeta("11:30", "Stakeholder Sync"),
    WorkdaySlotMeta("14:30", "Voice Drill"),
    WorkdaySlotMeta("17:00", "Final BOSS"),
)

private val ROOM_TIERS = listOf(
    RoomTierMeta(roomName = "Desk", audienceCaption = "You and one person", topRowTotalDots = 2),
    RoomTierMeta(roomName = "Huddle", audienceCaption = "A team of five", topRowTotalDots = 6),
    RoomTierMeta(
        roomName = "Meeting room",
        audienceCaption = "A room of fifteen",
        topRowTotalDots = 9,
        bottomRowEmeraldDots = 6,
    ),
    RoomTierMeta(roomName = "Boardroom", audienceCaption = "Senior leadership", topRowTotalDots = 9),
)

private val MarigoldNowBg = Color(0xFFF0A02E)
private val MarigoldNowText = Color(0xFF1A1200)
private val ObsidianBossTop = Color(0xFF14282C)
private val ObsidianBossBottom = Color(0xFF0A1213)
private val ObsidianBossLip = Color(0xFF05090A)
private val BoardroomTitleLight = Color(0xFFECF4F2)
private val BoardroomMintAccent = Color(0xFF2FD6A1)
private val ActiveCardLightFace = Color(0xFF0B6B4F)
private val ActiveCardLightLip = Color(0xFF074E39)
private val ActiveCardDarkFace = Color(0xFF175945)
private val ActiveCardDarkLip = Color(0xFF0D3A2C)

@Composable
fun HomePathScreen(
    uiState: SpeakStreakUiState,
    onSelectTrack: (CareerTrack) -> Unit,
    onSelectLesson: (Lesson) -> Unit,
    onOpenActionOps: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
) {
    val spatial = SpeakStreakTheme.spatial
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val reduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }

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
    var selectedPathView by rememberSaveable { mutableStateOf(PracticePathView.WORKDAY) }

    val activeTrack = uiState.selectedTrack
    val activeLessons = LessonCatalog.getLessonsForTrack(activeTrack)
    val completedIndicesForActive = uiState.completedLessonsByPath[activeTrack] ?: emptySet()
    val resolvedCompletedSet = activeLessons.indices.filter { idx ->
        (idx in completedIndicesForActive) || (activeLessons[idx].id in uiState.completedLessonIds)
    }.toSet()
    val activeCurrentIndex = (activeLessons.indices.firstOrNull { it !in resolvedCompletedSet }
        ?: activeLessons.lastIndex.coerceAtLeast(0))
    val currentLesson = activeLessons.getOrElse(activeCurrentIndex) { uiState.activeLesson }

    Scaffold(
        containerColor = spatial.canvas,
        topBar = {
            DomainTopBar(
                streakDays = uiState.streakDays,
                totalXp = uiState.activePathXp,
                speakerId = uiState.speakerId,
                onOpenProfile = onOpenProfile,
            )
        },
        modifier = Modifier.testTag("home_path_screen"),
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 580.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                ) {
                    SpatialSegmentedToggle(
                        options = SpeakingScreenMode.entries,
                        selected = SpeakingScreenMode.PRACTICE,
                        onSelect = { mode ->
                            if (mode == SpeakingScreenMode.ACTION_OPS) {
                                onOpenActionOps()
                            }
                        },
                        labelProvider = { it.label },
                        modifier = Modifier.testTag("speaking_mode_segmented_toggle"),
                    )
                }

                AnimatedContent(
                    targetState = activeTrack,
                    transitionSpec = {
                        fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                    },
                    label = "workday_path_track_content",
                    modifier = Modifier.weight(1f),
                ) { track ->
                    val lessons = LessonCatalog.getLessonsForTrack(track)
                    val pathCompletedIndices = uiState.completedLessonsByPath[track] ?: emptySet()
                    val completedSet = lessons.indices.filter { idx ->
                        (idx in pathCompletedIndices) || (lessons[idx].id in uiState.completedLessonIds)
                    }.toSet()
                    val completedCount = completedSet.size
                    val currentIndex = lessons.indices.firstOrNull { it !in completedSet }
                        ?: lessons.lastIndex.coerceAtLeast(0)

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 580.dp)
                            .testTag("workday_timeline_list"),
                        contentPadding = PaddingValues(
                            start = 18.dp,
                            end = 18.dp,
                            top = 10.dp,
                            bottom = 112.dp,
                        ),
                    ) {
                        item(key = "workday_summary_${track.name}") {
                            WorkdayPathSummaryHeader(
                                track = track,
                                completedCount = completedCount,
                                totalLessons = AppConfig.LESSONS_PER_DOMAIN,
                                selectedView = selectedPathView,
                                onSelectView = { selectedPathView = it },
                                onOpenSwitchSheet = { isDomainSheetOpen = true },
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                        }

                        if (selectedPathView == PracticePathView.WORKDAY) {
                            itemsIndexed(
                                items = lessons,
                                key = { _, lesson -> lesson.id },
                            ) { index, lesson ->
                                val slot = WORKDAY_SLOTS.getOrElse(index) {
                                    WorkdaySlotMeta("17:00", "Session")
                                }
                                val isDone = index in completedSet
                                val isCurrent = index == currentIndex
                                val isUnlocked = ProgressStore.isLessonUnlocked(
                                    pathId = track,
                                    lessonIndex = index,
                                    completedLessonsByPath = uiState.completedLessonsByPath,
                                )

                                WorkdayTimelineRow(
                                    index = index,
                                    isLast = index == lessons.lastIndex,
                                    slot = slot,
                                    lesson = lesson,
                                    isDone = isDone,
                                    isCurrent = isCurrent,
                                    currentIndex = currentIndex,
                                    isUnlocked = isUnlocked,
                                    reduceMotion = reduceMotion,
                                    onClick = {
                                        if (isUnlocked) {
                                            onSelectLesson(lesson)
                                        } else {
                                            val prevTitle = lessons.getOrNull(index - 1)?.title
                                                ?: "the previous lesson"
                                            coroutineScope.launch {
                                                snackbarHostState.currentSnackbarData?.dismiss()
                                                snackbarHostState.showSnackbar("Unlocks after $prevTitle")
                                            }
                                        }
                                    },
                                )
                            }
                        } else {
                            item(key = "room_size_path_${track.name}") {
                                RoomSizePathList(
                                    track = track,
                                    lessons = lessons,
                                    completedSet = completedSet,
                                    currentIndex = currentIndex,
                                    completedLessonsByPath = uiState.completedLessonsByPath,
                                    reduceMotion = reduceMotion,
                                    onSelectLesson = onSelectLesson,
                                    onLockedTap = { prevTitle ->
                                        coroutineScope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            snackbarHostState.showSnackbar("Unlocks after $prevTitle")
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Snackbar positioned cleanly above the pinned Start dock
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 580.dp)
                    .padding(start = 18.dp, end = 18.dp, bottom = 80.dp),
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = ObsidianBossTop,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(12.dp),
                )
            }

            // Pinned bottom Start dock with Canvas gradient fade
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                spatial.canvas.copy(alpha = 0.88f),
                                spatial.canvas,
                            ),
                        ),
                    )
                    .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                WorkdayStartKeycapButton(
                    label = "Start: ${currentLesson.title}",
                    onClick = { onSelectLesson(currentLesson) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp)
                        .testTag("workday_start_dock_button"),
                )
            }
        }
    }

    if (isDomainSheetOpen) {
        DomainSwitcherModalSheet(
            selectedTrack = uiState.selectedTrack,
            enrolledPaths = uiState.enrolledPaths,
            xpByPath = uiState.xpByPath,
            completedLessonIds = uiState.completedLessonIds,
            onSelectTrack = onSelectTrack,
            onDismiss = { isDomainSheetOpen = false },
        )
    }
}

@Composable
private fun WorkdayPathSummaryHeader(
    track: CareerTrack,
    completedCount: Int,
    totalLessons: Int,
    selectedView: PracticePathView,
    onSelectView: (PracticePathView) -> Unit,
    onOpenSwitchSheet: () -> Unit,
) {
    val spatial = SpeakStreakTheme.spatial
    val haptic = LocalHapticFeedback.current
    val masteryFraction = (completedCount.toFloat() / totalLessons.toFloat()).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = masteryFraction,
        animationSpec = tween(
            durationMillis = AppConfig.PROGRESS_ANIM_DURATION_MS,
            easing = FastOutSlowInEasing,
        ),
        label = "workday_mastery_ring_${track.name}",
    )
    val masteryPercent = (masteryFraction * 100f).toInt()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_path_header_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Compact 44.dp circular mastery ring
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .semantics {
                            contentDescription = "$masteryPercent percent mastery on ${track.title}"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 4.dp.toPx()
                        drawCircle(
                            color = spatial.recessedTrack,
                            style = Stroke(width = strokePx),
                        )
                        drawArc(
                            color = spatial.emerald,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedFraction,
                            useCenter = false,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round),
                        )
                    }
                    Text(
                        text = "$masteryPercent%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = IbmPlexMono,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = spatial.textPrimary,
                        maxLines = 1,
                    )
                }

                Text(
                    text = "Level ${1 + completedCount} \u00b7 $completedCount of $totalLessons lessons done",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = IbmPlexMono,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = spatial.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(spatial.glassCard)
                    .border(1.dp, spatial.emerald.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                    .clickable(role = Role.Button) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onOpenSwitchSheet()
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("switch_enroll_path_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.SwapHoriz,
                    contentDescription = null,
                    tint = spatial.emerald,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = "Switch / Enroll",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = spatial.emerald,
                    maxLines = 1,
                )
            }
        }

        Text(
            text = "${track.title}: a day at work",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 22.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.4).sp,
            ),
            color = spatial.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        PracticeViewPillSwitcher(
            selected = selectedView,
            onSelect = onSelectView,
        )
    }
}

@Composable
private fun WorkdayTimelineRow(
    index: Int,
    isLast: Boolean,
    slot: WorkdaySlotMeta,
    lesson: Lesson,
    isDone: Boolean,
    isCurrent: Boolean,
    currentIndex: Int,
    isUnlocked: Boolean,
    reduceMotion: Boolean,
    onClick: () -> Unit,
) {
    val spatial = SpeakStreakTheme.spatial
    val haptic = LocalHapticFeedback.current
    val isVoiceSlot = index == 2
    val isBossSlot = index == 3 || lesson.type == LessonType.BOSS_ROLEPLAY
    val isLockedVisual = !isUnlocked

    val topRailColor = when {
        index == 0 -> Color.Transparent
        index <= currentIndex -> spatial.emerald
        else -> spatial.borderTop
    }
    val bottomRailColor = when {
        isLast -> Color.Transparent
        index < currentIndex -> spatial.emerald
        else -> spatial.borderTop
    }

    val nodeStatusText = when {
        isDone -> "completed"
        isCurrent -> "current session"
        !isUnlocked -> "locked"
        else -> "upcoming"
    }
    val nodeContentDescription = "${slot.timeLabel} ${slot.meetingTag}: ${lesson.title}, $nodeStatusText"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .alpha(if (isLockedVisual) 0.72f else 1f),
        verticalAlignment = Alignment.Top,
    ) {
        // Column 1: Right-aligned 46.dp time column + marigold NOW badge beneath timestamp
        Column(
            modifier = Modifier
                .width(46.dp)
                .padding(top = 18.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = slot.timeLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = IbmPlexMono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    fontFeatureSettings = "tnum",
                ),
                color = when {
                    isCurrent -> spatial.emerald
                    isBossSlot && isUnlocked -> spatial.textPrimary
                    else -> spatial.textSecondary
                },
                textAlign = TextAlign.End,
                maxLines = 1,
            )

            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MarigoldNowBg)
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                        .testTag("workday_now_badge"),
                ) {
                    Text(
                        text = "NOW",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = IbmPlexMono,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 9.sp,
                            letterSpacing = 0.4.sp,
                        ),
                        color = MarigoldNowText,
                        maxLines = 1,
                    )
                }
            }
        }

        // Column 2: 4.dp vertical rail + 32.dp node inside 48.dp minimum touch area
        Column(
            modifier = Modifier
                .width(48.dp)
                .fillMaxHeight()
                .semantics(mergeDescendants = true) {
                    contentDescription = nodeContentDescription
                }
                .clickable(role = Role.Button) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(14.dp)
                    .background(topRailColor),
            )

            WorkdayTimelineNode(
                stepNumber = lesson.stepNumber,
                isDone = isDone,
                isCurrent = isCurrent,
                isVoiceSlot = isVoiceSlot,
                isBossSlot = isBossSlot,
                isUnlocked = isUnlocked,
                reduceMotion = reduceMotion,
            )

            Box(
                modifier = Modifier
                    .width(4.dp)
                    .weight(1f)
                    .background(bottomRailColor),
            )
        }

        // Column 3: 14.dp-radius event card
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 0.dp else 14.dp),
        ) {
            WorkdayTimelineCard(
                slot = slot,
                lesson = lesson,
                isDone = isDone,
                isCurrent = isCurrent,
                isVoiceSlot = isVoiceSlot,
                isBossSlot = isBossSlot,
                isUnlocked = isUnlocked,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                },
            )
        }
    }
}

@Composable
private fun WorkdayTimelineNode(
    stepNumber: Int,
    isDone: Boolean,
    isCurrent: Boolean,
    isVoiceSlot: Boolean,
    isBossSlot: Boolean,
    isUnlocked: Boolean,
    reduceMotion: Boolean,
) {
    val spatial = SpeakStreakTheme.spatial
    val isCheckpoint = isVoiceSlot || isBossSlot
    val nodeShape = if (isCheckpoint) RoundedCornerShape(11.dp) else CircleShape
    val haloShape = if (isCheckpoint) RoundedCornerShape(14.dp) else CircleShape

    val pulseAlpha = if (isCurrent && !reduceMotion) {
        val infinite = rememberInfiniteTransition(label = "workday_node_halo")
        val animated by infinite.animateFloat(
            initialValue = 0.14f,
            targetValue = 0.36f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "halo_alpha",
        )
        animated
    } else if (isCurrent) {
        0.20f
    } else {
        0f
    }

    Box(
        modifier = Modifier.size(48.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (isCurrent) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(haloShape)
                    .background(
                        (if (isBossSlot) MarigoldNowBg else spatial.emerald).copy(alpha = pulseAlpha),
                    ),
            )
        }

        when {
            isDone && !isCurrent -> {
                // Solid primary node with 3.dp darker bottom lip and crisp white check
                Box(modifier = Modifier.size(width = 32.dp, height = 35.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 3.dp)
                            .clip(nodeShape)
                            .background(spatial.emeraldLip),
                    )
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(nodeShape)
                            .background(spatial.emerald),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Completed",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            isCurrent -> {
                val ringColor = if (isBossSlot) MarigoldNowBg else spatial.emerald
                val centerBg = if (isBossSlot) ObsidianBossBottom else Color(0xFFF6FBF7)
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(nodeShape)
                        .background(centerBg)
                        .border(width = 3.dp, color = ringColor, shape = nodeShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "Active session",
                        tint = ringColor,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }

            !isUnlocked -> {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(nodeShape)
                        .background(spatial.elevatedSurface)
                        .border(1.5.dp, spatial.borderTop, nodeShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Locked",
                        tint = spatial.textSecondary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }

            isBossSlot -> {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(nodeShape)
                        .background(ObsidianBossBottom)
                        .border(1.5.dp, MarigoldNowBg, nodeShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = "Final Boss checkpoint",
                        tint = MarigoldNowBg,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }

            isVoiceSlot -> {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(nodeShape)
                        .background(spatial.elevatedSurface)
                        .border(1.5.dp, spatial.emerald, nodeShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Voice drill checkpoint",
                        tint = spatial.emerald,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }

            else -> {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(nodeShape)
                        .background(spatial.elevatedSurface)
                        .border(1.5.dp, spatial.borderTop, nodeShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "$stepNumber",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = IbmPlexMono,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = spatial.textSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkdayTimelineCard(
    slot: WorkdaySlotMeta,
    lesson: Lesson,
    isDone: Boolean,
    isCurrent: Boolean,
    isVoiceSlot: Boolean,
    isBossSlot: Boolean,
    isUnlocked: Boolean,
    onClick: () -> Unit,
) {
    val spatial = SpeakStreakTheme.spatial
    val cardShape = RoundedCornerShape(14.dp)

    if (isBossSlot) {
        // Index 3: Obsidian Milestone Card in both Light and Dark themes
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 68.dp)
                .clickable(role = Role.Button, onClick = onClick)
                .testTag("mastery_lesson_card_${lesson.id}"),
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(top = 3.dp)
                    .clip(cardShape)
                    .background(ObsidianBossLip),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 3.dp)
                    .clip(cardShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(ObsidianBossTop, ObsidianBossBottom),
                        ),
                    )
                    .border(1.5.dp, MarigoldNowBg, cardShape)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${slot.meetingTag.uppercase()} \u00b7 ${lesson.character.displayName.uppercase()}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = IbmPlexMono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                        ),
                        color = MarigoldNowBg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            isDone -> "done \u00b7 +${lesson.xpReward} XP"
                            !isUnlocked -> "locked"
                            else -> "final boss \u00b7 +${lesson.xpReward} XP"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = IbmPlexMono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                        ),
                        color = if (isDone) Color(0xFF54E3B6) else MarigoldNowBg,
                        maxLines = 1,
                    )
                }

                Text(
                    text = lesson.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = lesson.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFB7CCC6),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        return
    }

    if (isCurrent) {
        // Current active session: solid primary emerald card with 3.dp darker bottom lip
        val activeFace = if (spatial.isDark) ActiveCardDarkFace else ActiveCardLightFace
        val activeLip = if (spatial.isDark) ActiveCardDarkLip else ActiveCardLightLip

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 68.dp)
                .clickable(role = Role.Button, onClick = onClick)
                .testTag("mastery_lesson_card_${lesson.id}"),
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(top = 3.dp)
                    .clip(cardShape)
                    .background(activeLip),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 3.dp)
                    .clip(cardShape)
                    .background(activeFace)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = slot.meetingTag.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = IbmPlexMono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                        ),
                        color = Color(0xFFCFF7E8),
                        maxLines = 1,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = 0.18f))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "+${lesson.xpReward} XP",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = IbmPlexMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                            ),
                            color = Color.White,
                            maxLines = 1,
                        )
                    }
                }

                Text(
                    text = lesson.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = lesson.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        return
    }

    // Done / Upcoming surface card (with optional emerald rim highlight for Voice Drill checkpoint)
    val borderColor = when {
        isVoiceSlot && isUnlocked -> spatial.emerald.copy(alpha = 0.55f)
        isDone -> spatial.emerald.copy(alpha = 0.35f)
        else -> spatial.borderTop
    }
    val statusLabel = when {
        isDone -> "done"
        !isUnlocked -> "locked"
        isVoiceSlot -> "audio drill"
        else -> "upcoming"
    }
    val statusColor = when {
        isDone || (isVoiceSlot && isUnlocked) -> spatial.emerald
        else -> spatial.textSecondary
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 68.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("mastery_lesson_card_${lesson.id}"),
    ) {
        if (isDone) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(top = 3.dp)
                    .clip(cardShape)
                    .background(spatial.borderTop),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = if (isDone) 3.dp else 0.dp)
                .clip(cardShape)
                .background(if (isUnlocked) spatial.glassCard else spatial.elevatedSurface)
                .border(
                    width = if (isVoiceSlot && isUnlocked) 1.5.dp else 1.dp,
                    color = borderColor,
                    shape = cardShape,
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = slot.meetingTag.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = IbmPlexMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                    ),
                    color = if (isVoiceSlot && isUnlocked) spatial.emerald else spatial.textSecondary,
                    maxLines = 1,
                )
                Text(
                    text = "$statusLabel \u00b7 +${lesson.xpReward} XP",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = IbmPlexMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                    ),
                    color = statusColor,
                    maxLines = 1,
                )
            }

            Text(
                text = lesson.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = if (isUnlocked) spatial.textPrimary else spatial.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = lesson.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = spatial.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun WorkdayStartKeycapButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spatial = SpeakStreakTheme.spatial
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressOffset by animateDpAsState(
        targetValue = if (isPressed) 3.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "workday_start_keycap_press",
    )

    val shape = RoundedCornerShape(16.dp)
    val lipHeight = 4.dp

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                },
            ),
    ) {
        // 4.dp darker bottom keycap lip
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = lipHeight)
                .clip(shape)
                .background(spatial.emeraldLip),
        )

        // Elevated push face translating down 3.dp on press
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = lipHeight)
                .offset(y = pressOffset)
                .clip(shape)
                .background(spatial.emerald),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(spatial.emeraldHighlight.copy(alpha = 0.55f))
                    .align(Alignment.TopCenter),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = spatial.onEmerald,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.3.sp,
                    ),
                    color = spatial.onEmerald,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PracticeViewPillSwitcher(
    selected: PracticePathView,
    onSelect: (PracticePathView) -> Unit,
) {
    val spatial = SpeakStreakTheme.spatial
    val haptic = LocalHapticFeedback.current

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(spatial.elevatedSurface)
            .border(1.dp, spatial.borderTop, RoundedCornerShape(999.dp))
            .padding(3.dp)
            .testTag("practice_view_switcher"),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PracticePathView.entries.forEach { view ->
            val isSelected = view == selected
            Box(
                modifier = Modifier
                    .defaultMinSize(minHeight = 32.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (isSelected) spatial.emerald else Color.Transparent)
                    .clickable(role = Role.Tab) {
                        if (!isSelected) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(view)
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("practice_view_tab_${view.name.lowercase()}"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = view.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = IbmPlexMono,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (isSelected) spatial.onEmerald else spatial.textSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * View B — RoomSizePathList: 4 escalating workplace rooms (Desk -> Huddle -> Meeting room -> Boardroom)
 * with audience dot clusters linked by a centered vertical dotted spine.
 */
@Composable
private fun RoomSizePathList(
    track: CareerTrack,
    lessons: List<Lesson>,
    completedSet: Set<Int>,
    currentIndex: Int,
    completedLessonsByPath: Map<CareerTrack, Set<Int>>,
    reduceMotion: Boolean,
    onSelectLesson: (Lesson) -> Unit,
    onLockedTap: (previousLessonTitle: String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("room_size_path_list"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        lessons.forEachIndexed { index, lesson ->
            val room = ROOM_TIERS.getOrElse(index) { ROOM_TIERS.last() }
            val isDone = index in completedSet
            val isCurrent = index == currentIndex
            val isUnlocked = ProgressStore.isLessonUnlocked(
                pathId = track,
                lessonIndex = index,
                completedLessonsByPath = completedLessonsByPath,
            )

            RoomSizeCard(
                index = index,
                room = room,
                lesson = lesson,
                isDone = isDone,
                isCurrent = isCurrent,
                isUnlocked = isUnlocked,
                reduceMotion = reduceMotion,
                onClick = {
                    if (isUnlocked) {
                        onSelectLesson(lesson)
                    } else {
                        val prevTitle = lessons.getOrNull(index - 1)?.title ?: "the previous lesson"
                        onLockedTap(prevTitle)
                    }
                },
            )

            if (index < lessons.lastIndex) {
                DottedSpineConnector()
            }
        }
    }
}

@Composable
private fun DottedSpineConnector() {
    val spatial = SpeakStreakTheme.spatial
    val dotColor = if (spatial.isDark) {
        spatial.textSecondary.copy(alpha = 0.45f)
    } else {
        spatial.textSecondary.copy(alpha = 0.35f)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .size(2.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                )
            }
        }
    }
}

@Composable
private fun RoomSizeCard(
    index: Int,
    room: RoomTierMeta,
    lesson: Lesson,
    isDone: Boolean,
    isCurrent: Boolean,
    isUnlocked: Boolean,
    reduceMotion: Boolean,
    onClick: () -> Unit,
) {
    val spatial = SpeakStreakTheme.spatial
    val haptic = LocalHapticFeedback.current
    val isMeetingCheckpoint = index == 2
    val isBoardroomBoss = index == 3 || lesson.type == LessonType.BOSS_ROLEPLAY
    val cardShape = RoundedCornerShape(18.dp)

    val statusText = when {
        isBoardroomBoss -> "Final BOSS"
        isCurrent -> "Next"
        isDone -> "Done"
        !isUnlocked -> "Locked"
        else -> "+${lesson.xpReward} XP"
    }

    val nodeDescription = "${room.roomName} (${room.audienceCaption}), ${lesson.title}, $statusText"

    if (isBoardroomBoss) {
        val boardroomBorderColor = MarigoldNowBg.copy(alpha = 0.75f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 84.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = cardShape,
                    ambientColor = Color.Black.copy(alpha = 0.45f),
                    spotColor = MarigoldNowBg.copy(alpha = 0.25f),
                )
                .clip(cardShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(ObsidianBossTop, ObsidianBossBottom),
                    ),
                )
                .border(1.2.dp, boardroomBorderColor, cardShape)
                .clickable(role = Role.Button) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                }
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .testTag("room_card_${lesson.id}"),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RoomSizeNode(
                        isDone = isDone,
                        isCurrent = isCurrent,
                        isCheckpoint = true,
                        isBoardroom = true,
                        isUnlocked = isUnlocked,
                        reduceMotion = reduceMotion,
                        contentDescription = nodeDescription,
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = room.roomName.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = IbmPlexMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                            ),
                            color = BoardroomMintAccent,
                            maxLines = 1,
                        )
                        Text(
                            text = lesson.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = BoardroomTitleLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = room.audienceCaption,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MarigoldNowBg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Text(
                        text = if (isDone && !isCurrent) "Done \u00b7 Final BOSS" else "Final BOSS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = IbmPlexMono,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = BoardroomMintAccent,
                        maxLines = 1,
                    )
                }

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    AudienceDotsCluster(
                        topRowTotalDots = room.topRowTotalDots,
                        bottomRowEmeraldDots = room.bottomRowEmeraldDots,
                        emeraldDotColor = BoardroomMintAccent,
                    )
                }
            }
        }
        return
    }

    val shadowElevation = if (isCurrent) 10.dp else 4.dp
    val glowColor = if (isCurrent) {
        spatial.emerald.copy(alpha = 0.35f)
    } else if (spatial.isDark) {
        Color.Black.copy(alpha = 0.35f)
    } else {
        Color(0xFF0F1F1B).copy(alpha = 0.08f)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 82.dp)
            .shadow(
                elevation = shadowElevation,
                shape = cardShape,
                ambientColor = glowColor,
                spotColor = glowColor,
            )
            .clip(cardShape)
            .background(if (isUnlocked) spatial.glassCard else spatial.elevatedSurface)
            .border(
                width = if (isCurrent) 1.5.dp else 1.dp,
                color = when {
                    isCurrent -> spatial.emerald
                    isMeetingCheckpoint && isUnlocked -> spatial.emerald.copy(alpha = 0.40f)
                    else -> spatial.borderTop
                },
                shape = cardShape,
            )
            .clickable(role = Role.Button) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .alpha(if (isUnlocked) 1f else 0.72f)
            .testTag("room_card_${lesson.id}"),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RoomSizeNode(
                    isDone = isDone,
                    isCurrent = isCurrent,
                    isCheckpoint = isMeetingCheckpoint,
                    isBoardroom = false,
                    isUnlocked = isUnlocked,
                    reduceMotion = reduceMotion,
                    contentDescription = nodeDescription,
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = room.roomName.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = IbmPlexMono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                        ),
                        color = if (isCurrent || isMeetingCheckpoint) spatial.emerald else spatial.textSecondary,
                        maxLines = 1,
                    )
                    Text(
                        text = lesson.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = when {
                            isCurrent -> spatial.emerald
                            isUnlocked -> spatial.textPrimary
                            else -> spatial.textSecondary
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = room.audienceCaption,
                        style = MaterialTheme.typography.bodySmall,
                        color = spatial.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = IbmPlexMono,
                        fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Bold,
                    ),
                    color = if (isCurrent) spatial.emerald else spatial.textSecondary,
                    maxLines = 1,
                )
            }

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.CenterEnd,
            ) {
                AudienceDotsCluster(
                    topRowTotalDots = room.topRowTotalDots,
                    bottomRowEmeraldDots = room.bottomRowEmeraldDots,
                    emeraldDotColor = spatial.emerald,
                )
            }
        }
    }
}

@Composable
private fun RoomSizeNode(
    isDone: Boolean,
    isCurrent: Boolean,
    isCheckpoint: Boolean,
    isBoardroom: Boolean,
    isUnlocked: Boolean,
    reduceMotion: Boolean,
    contentDescription: String,
) {
    val spatial = SpeakStreakTheme.spatial
    val nodeShape = if (isCheckpoint || isBoardroom) RoundedCornerShape(10.dp) else CircleShape
    val haloShape = if (isCheckpoint || isBoardroom) RoundedCornerShape(14.dp) else CircleShape
    val lipHeight = 2.5.dp

    val pulseAlpha = if (isCurrent && !reduceMotion) {
        val infinite = rememberInfiniteTransition(label = "room_node_halo")
        val animated by infinite.animateFloat(
            initialValue = 0.14f,
            targetValue = 0.30f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "room_halo_alpha",
        )
        animated
    } else {
        0.18f
    }

    val showSoftHalo = isCurrent || isCheckpoint
    val haloColor = when {
        isBoardroom && isCurrent -> MarigoldNowBg.copy(alpha = pulseAlpha)
        isCurrent -> spatial.emerald.copy(alpha = pulseAlpha)
        else -> spatial.emerald.copy(alpha = if (spatial.isDark) 0.14f else 0.12f)
    }

    Box(
        modifier = Modifier
            .size(44.dp)
            .semantics(mergeDescendants = true) {
                this.contentDescription = contentDescription
            },
        contentAlignment = Alignment.Center,
    ) {
        if (showSoftHalo) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(haloShape)
                    .background(haloColor),
            )
        }

        when {
            isCurrent -> {
                val rimColor = if (isBoardroom) MarigoldNowBg else spatial.emerald
                val lipColor = if (isBoardroom) Color(0xFF9A5B06) else spatial.emeraldLip
                val centerBg = if (isBoardroom) ObsidianBossBottom else Color(0xFFF6FBF7)
                Box(modifier = Modifier.size(width = 34.dp, height = 34.dp + lipHeight)) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = lipHeight)
                            .clip(nodeShape)
                            .background(lipColor),
                    )
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(nodeShape)
                            .background(centerBg)
                            .border(2.5.dp, rimColor, nodeShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = null,
                            tint = rimColor,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            isDone -> {
                Box(modifier = Modifier.size(width = 32.dp, height = 32.dp + lipHeight)) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = lipHeight)
                            .clip(nodeShape)
                            .background(spatial.emeraldLip),
                    )
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(nodeShape)
                            .background(spatial.emerald),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            !isUnlocked -> {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(nodeShape)
                        .background(if (isBoardroom) ObsidianBossBottom else spatial.recessedTrack)
                        .border(
                            width = 1.5.dp,
                            color = if (isBoardroom) MarigoldNowBg.copy(alpha = 0.75f) else spatial.borderTop,
                            shape = nodeShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = if (isBoardroom) MarigoldNowBg else spatial.textSecondary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }

            isBoardroom -> {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(nodeShape)
                        .background(ObsidianBossBottom)
                        .border(1.5.dp, MarigoldNowBg, nodeShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = MarigoldNowBg,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            isCheckpoint -> {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(nodeShape)
                        .background(spatial.glassCard)
                        .border(1.5.dp, spatial.emerald, nodeShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        tint = spatial.emerald,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }

            else -> {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(nodeShape)
                        .background(spatial.elevatedSurface)
                        .border(1.5.dp, spatial.borderTop, nodeShape),
                )
            }
        }
    }
}

@Composable
private fun AudienceDotsCluster(
    topRowTotalDots: Int,
    bottomRowEmeraldDots: Int,
    emeraldDotColor: Color,
) {
    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(topRowTotalDots) { dotIndex ->
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (dotIndex == 0) MarigoldNowBg else emeraldDotColor),
                )
            }
        }
        if (bottomRowEmeraldDots > 0) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(bottomRowEmeraldDots) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(emeraldDotColor),
                    )
                }
            }
        }
    }
}
