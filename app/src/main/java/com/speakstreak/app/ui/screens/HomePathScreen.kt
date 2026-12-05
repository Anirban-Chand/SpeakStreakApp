/*
 * Feature: Duolingo Winding 4-Lesson Home Path Screen with Smooth Bezier Curves & Staggered Motion (HomePathScreen)
 *
 * Detailed Overview:
 * Renders SpeakStreak's modern, lively Duolingo home path experience:
 * 1. Top-Bar HUD (DomainTopBar): Left Domain Flag/Badge pill ("💼 Sales ▾") opening a full
 *    ModalBottomSheet course switcher; Right Daily Streak (🔥), XP bolt (⚡), and Light/Dark
 *    theme toggle (☀️/🌙).
 * 2. Colored 3D Unit Header Banner: Displays UNIT badge, framework pill, unit title, tagline,
 *    smoothly animated progress bar (animateFloatAsState, tween 600ms), and Unit Crown badge.
 * 3. Smooth Cubic Bezier Winding Path: Connects 4 circular 3D lesson nodes via LessonPathConnector
 *    with generous vertical clearance (~76.dp total gap between node rows), staggered fade + slide
 *    entrance when switching domains, and two DISTINCT upper-body character mascots (Mentor on
 *    right of Node 2, Challenger on left of Node 3—never repeating the same character twice!).
 *
 * Primary Use Cases:
 * 1. Gamified Course Navigation: Sharp Opener -> Cut the Fluff -> Voice Drill -> Boss Roleplay.
 * 2. Expressive Mascot Pep Talks: Tapping either standing character speaks their en-IN pep talk.
 */
package com.speakstreak.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.data.LessonCatalog
import com.speakstreak.app.data.ProgressStore
import com.speakstreak.app.data.ThemePreference
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.model.CareerTrack
import com.speakstreak.app.model.CharacterMood
import com.speakstreak.app.model.CoachCharacter
import com.speakstreak.app.model.DomainUnitMeta
import com.speakstreak.app.model.Lesson
import com.speakstreak.app.model.OpsTrack
import com.speakstreak.app.model.SpeakingScreenMode
import com.speakstreak.app.ui.components.CharacterArmPose
import com.speakstreak.app.ui.components.CharacterAvatar
import com.speakstreak.app.ui.components.DomainTopBar
import com.speakstreak.app.ui.components.Duo3DCard
import com.speakstreak.app.ui.components.DuoLessonNode
import com.speakstreak.app.ui.components.LessonPathConnector
import com.speakstreak.app.ui.components.MetricsTrendCard
import com.speakstreak.app.ui.state.SpeakStreakUiState
import com.speakstreak.app.ui.theme.SpeakStreakTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Renders SpeakStreak's Duolingo-style home screen with top-bar Domain Switcher, colored Unit
 * Header banner, smooth cubic Bezier S-curve 4-lesson path, and distinct Mentor + Challenger mascots.
 *
 * @param uiState Immutable SpeakStreakUiState snapshot.
 * @param onSelectTrack Callback invoked when switching domains in the top-bar bottom sheet.
 * @param onToggleSound Callback invoked when tapping the top-bar speaker mute/unmute button.
 * @param onToggleTheme Callback invoked when tapping the ☀️ / 🌙 theme toggle.
 * @param onSelectLesson Callback invoked when tapping any of the 4 circular lesson nodes.
 * @param onSpeakPepTalk Callback invoked when tapping a standing mascot character on the path.
 */
@Composable
fun HomePathScreen(
    uiState: SpeakStreakUiState,
    onSelectTrack: (CareerTrack) -> Unit,
    onToggleSound: () -> Unit,
    onToggleTheme: () -> Unit,
    onSelectLesson: (Lesson) -> Unit,
    onSpeakPepTalk: (String, CoachCharacter) -> Unit,
    onOpenActionOps: () -> Unit = {},
    onSaveProfileSettings: (String, OpsTrack, SpeakingScreenMode, ThemePreference) -> Unit = { _, _, _, _ -> },
) {
    LaunchedEffect(uiState.selectedTrack) {
        SpeakStreakLogger.logFunctionCall(
            fn = "HomePathScreen",
            params = mapOf(
                "track" to uiState.selectedTrack.name,
                "isDarkTheme" to uiState.isDarkTheme,
            ),
        )
    }

    Scaffold(
        topBar = {
            DomainTopBar(
                selectedTrack = uiState.selectedTrack,
                streakDays = uiState.streakDays,
                totalXp = uiState.totalXp,
                completedLessonIds = uiState.completedLessonIds,
                isDarkTheme = uiState.isDarkTheme,
                isSoundEnabled = uiState.isSoundEnabled,
                onSelectTrack = onSelectTrack,
                onToggleSound = onToggleSound,
                onToggleTheme = onToggleTheme,
                speakerId = uiState.speakerId,
                defaultOpsTrack = uiState.defaultOpsTrack,
                defaultLandingMode = uiState.defaultLandingMode,
                themePreference = uiState.themePreference,
                onSaveProfileSettings = onSaveProfileSettings,
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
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
                label = "domain_path_crossfade",
            ) { activeTrack ->
                val unitMeta = LessonCatalog.getUnitMeta(activeTrack)
                val lessons = LessonCatalog.getLessonsForTrack(activeTrack)
                val completedCount = ProgressStore.completedCountForTrack(
                    track = activeTrack,
                    completedIds = uiState.completedLessonIds,
                )
                val hasCrown = ProgressStore.isUnitCrownUnlocked(
                    track = activeTrack,
                    completedIds = uiState.completedLessonIds,
                )
                val activeNodeId = lessons.firstOrNull { it.id !in uiState.completedLessonIds }?.id
                    ?: lessons.last().id
                val allCompleted = completedCount >= lessons.size

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 580.dp)
                        .testTag("home_path_scroll"),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 18.dp,
                        bottom = 48.dp,
                    ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    item(key = "action_ops_shortcut_${activeTrack.name}") {
                        ActionOpsShortcutBanner(onClick = onOpenActionOps)
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    item(key = "header_${activeTrack.name}") {
                        StaggeredPathEntrance(staggerIndex = 0, trackKey = activeTrack) {
                            UnitHeaderBanner(
                                meta = unitMeta,
                                completedCount = completedCount,
                                hasCrown = hasCrown,
                            )
                        }
                        Spacer(modifier = Modifier.height(30.dp))
                    }

                    item(key = "winding_path_${activeTrack.name}") {
                        WindingFourNodePath(
                            unitMeta = unitMeta,
                            lessons = lessons,
                            completedIds = uiState.completedLessonIds,
                            activeNodeId = activeNodeId,
                            allCompleted = allCompleted,
                            onSelectLesson = onSelectLesson,
                            onSpeakPepTalk = onSpeakPepTalk,
                        )
                    }

                    item(key = "progress_trend_${activeTrack.name}") {
                        Spacer(modifier = Modifier.height(22.dp))
                        MetricsTrendCard(history = uiState.sessionHistory)
                    }

                    item(key = "footer_${activeTrack.name}") {
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            text = stringResource(R.string.path_demo_hint),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionOpsShortcutBanner(onClick: () -> Unit) {
    val ext = SpeakStreakTheme.extendedColors
    Duo3DCard(
        containerColor = ext.cardFace,
        borderColor = ext.skyBlue,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("home_action_ops_shortcut"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ext.skyBlue.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = null,
                    tint = ext.skyBlue,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.action_ops_entry_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.action_ops_entry_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = ext.skyBlue,
            )
        }
    }
}

/**
 * Applies a staggered fade + gentle upward slide entrance when switching workplace domains.
 *
 * @param staggerIndex Sequential index controlling stagger delay.
 * @param trackKey Active CareerTrack triggering fresh entrance animation on switch.
 * @param content Child composable to animate in.
 */
@Composable
private fun StaggeredPathEntrance(
    staggerIndex: Int,
    trackKey: CareerTrack,
    content: @Composable () -> Unit,
) {
    val alphaAnim = remember(trackKey, staggerIndex) { Animatable(0f) }
    val offsetYAnim = remember(trackKey, staggerIndex) { Animatable(22f) }

    LaunchedEffect(trackKey, staggerIndex) {
        delay((staggerIndex * AppConfig.STAGGER_ITEM_DELAY_MS).toLong())
        launch {
            alphaAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
            )
        }
        launch {
            offsetYAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            )
        }
    }

    Box(
        modifier = Modifier.graphicsLayer {
            alpha = alphaAnim.value
            translationY = offsetYAnim.value.dp.toPx()
        },
    ) {
        content()
    }
}

/**
 * Bold colored Duolingo Unit Header card with 5.dp darker 3D bottom lip, smooth animated progress
 * bar, and Unit Crown badge.
 *
 * @param meta DomainUnitMeta styling and titles.
 * @param completedCount Completed lesson count in 0..4.
 * @param hasCrown True when the domain's Boss Roleplay Unit Crown is unlocked.
 */
@Composable
private fun UnitHeaderBanner(
    meta: DomainUnitMeta,
    completedCount: Int,
    hasCrown: Boolean,
) {
    val ext = SpeakStreakTheme.extendedColors
    val bannerFace = Color(meta.bannerColorHex)
    val bannerLip = Color(meta.bannerLipHex)
    val shape = RoundedCornerShape(22.dp)
    val lipHeight = 5.dp

    val animatedProgress by animateFloatAsState(
        targetValue = (completedCount.toFloat() / AppConfig.LESSONS_PER_DOMAIN.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(
            durationMillis = AppConfig.PROGRESS_ANIM_DURATION_MS,
            easing = FastOutSlowInEasing,
        ),
        label = "unit_header_progress",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("unit_header_banner"),
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = lipHeight)
                .clip(shape)
                .background(bannerLip),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = lipHeight)
                .clip(shape)
                .background(bannerFace)
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        R.string.unit_header_badge_format,
                        meta.unitNumber,
                        meta.track.defaultFramework.displayName,
                    ),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.9.sp,
                    ),
                    color = Color.White.copy(alpha = 0.92f),
                )

                if (hasCrown) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ext.crownGold)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = Color(0xFF2B1D00),
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = stringResource(R.string.path_crown_badge),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color(0xFF2B1D00),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = meta.unitTitle,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White,
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = meta.tagline,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.94f),
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(50)),
                    color = ext.crownGold,
                    trackColor = Color.Black.copy(alpha = 0.24f),
                )
                Text(
                    text = stringResource(
                        R.string.unit_progress_format,
                        completedCount,
                        AppConfig.LESSONS_PER_DOMAIN,
                    ),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                )
            }
        }
    }
}

/**
 * Renders the 4-node S-curve vertical path connected by smooth cubic Bezier curves and flanked by
 * the domain's two distinct Mentor + Challenger upper-body character mascots.
 *
 * @param unitMeta DomainUnitMeta supplying non-repeating leadCharacter & challengerCharacter.
 * @param lessons Ordered 4 lessons for the active CareerTrack.
 * @param completedIds Set of completed lesson IDs.
 * @param activeNodeId ID of the node displaying the floating "START"/"PRACTICE" pill.
 * @param allCompleted True when all 4 nodes in this unit have been completed.
 * @param onSelectLesson Callback invoked when any node is tapped.
 * @param onSpeakPepTalk Callback invoked when a flanking mascot avatar is tapped.
 */
@Composable
private fun WindingFourNodePath(
    unitMeta: DomainUnitMeta,
    lessons: List<Lesson>,
    completedIds: Set<String>,
    activeNodeId: String,
    allCompleted: Boolean,
    onSelectLesson: (Lesson) -> Unit,
    onSpeakPepTalk: (String, CoachCharacter) -> Unit,
) {
    // Graceful S-curve horizontal offsets (Center -> Left -> Right -> Center) giving 1.3x mascots wide clearance
    val horizontalOffsets: List<Dp> = listOf(0.dp, (-60).dp, 60.dp, 0.dp)

    val infiniteWave = rememberInfiniteTransition(label = "path_mascot_wave")
    val mascotWave by infiniteWave.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "mascot_wave_oscillation",
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        lessons.forEachIndexed { index, lesson ->
            val nodeOffset = horizontalOffsets.getOrElse(index) { 0.dp }
            val isCompleted = lesson.id in completedIds
            val isCurrentActive = lesson.id == activeNodeId

            StaggeredPathEntrance(
                staggerIndex = index + 1,
                trackKey = unitMeta.track,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        DuoLessonNode(
                            lesson = lesson,
                            isCompleted = isCompleted,
                            isCurrentActive = isCurrentActive,
                            startBadgeLabel = if (allCompleted && isCompleted) {
                                stringResource(R.string.path_replay_pill)
                            } else {
                                stringResource(R.string.path_start_pill)
                            },
                            onClick = { onSelectLesson(lesson) },
                            modifier = Modifier.offset(x = nodeOffset),
                        )

                        // Distinct Mentor mascot stands borderless on the open right side of Node 2 (-60dp)
                        if (index == 1) {
                            val mentor = unitMeta.leadCharacter
                            PathMascotCallout(
                                character = mentor,
                                roleLabel = mentor.roleForTrack(unitMeta.track),
                                mood = CharacterMood.HAPPY,
                                armPose = CharacterArmPose.WAVE,
                                gestureWave = mascotWave,
                                alignRight = true,
                                onClick = {
                                    onSpeakPepTalk(mentor.pathPepTalk, mentor)
                                },
                                modifier = Modifier.align(Alignment.CenterEnd),
                            )
                        }

                        // Distinct Challenger mascot stands borderless on the open left side of Node 3 (+60dp)
                        if (index == 2) {
                            val challenger = unitMeta.challengerCharacter
                            PathMascotCallout(
                                character = challenger,
                                roleLabel = challenger.roleForTrack(unitMeta.track),
                                mood = if (allCompleted) CharacterMood.CHEERING else CharacterMood.SKEPTICAL,
                                armPose = if (allCompleted) {
                                    CharacterArmPose.CELEBRATE_DOUBLE_UP
                                } else {
                                    CharacterArmPose.COACHING_NUDGE
                                },
                                gestureWave = mascotWave,
                                alignRight = false,
                                onClick = {
                                    onSpeakPepTalk(challenger.pathPepTalk, challenger)
                                },
                                modifier = Modifier.align(Alignment.CenterStart),
                            )
                        }
                    }

                    if (index < lessons.lastIndex) {
                        val nextOffset = horizontalOffsets.getOrElse(index + 1) { 0.dp }
                        LessonPathConnector(
                            segmentIndex = index,
                            fromOffsetDp = nodeOffset,
                            toOffsetDp = nextOffset,
                            isCompleted = isCompleted,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Standing borderless 1.3x corporate character mascot + compact aligned name/role label beside the
 * winding lesson path; tapping speaks their Indian English pep talk.
 *
 * @param character Mascot CoachCharacter to render borderless.
 * @param roleLabel Domain-contextual role subtitle.
 * @param mood Facial mood on the avatar.
 * @param armPose Articulated gesture pose (WAVE, COACHING_NUDGE, CELEBRATE_DOUBLE_UP).
 * @param gestureWave Continuous [-1f..1f] wave phase.
 * @param alignRight True when positioned on the right margin of the path.
 * @param onClick Callback speaking the character's pep talk.
 * @param modifier Positioning Modifier.
 */
@Composable
private fun PathMascotCallout(
    character: CoachCharacter,
    roleLabel: String,
    mood: CharacterMood,
    armPose: CharacterArmPose,
    gestureWave: Float,
    alignRight: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = SpeakStreakTheme.extendedColors
    val accent = Color(character.accentHex)

    Column(
        modifier = modifier
            .widthIn(max = 122.dp)
            .clickable(onClick = onClick)
            .testTag("path_mascot_${character.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CharacterAvatar(
            character = character,
            mood = mood,
            size = AppConfig.AVATAR_PATH_SIZE_DP.dp,
            armPose = armPose,
            gestureWave = gestureWave,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(ext.cardFace.copy(alpha = 0.92f))
                .border(width = 1.dp, color = ext.cardLip, shape = RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp)
                .align(if (alignRight) Alignment.End else Alignment.Start),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "🔊 ${character.displayName}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = accent,
                maxLines = 1,
            )
            Text(
                text = roleLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
