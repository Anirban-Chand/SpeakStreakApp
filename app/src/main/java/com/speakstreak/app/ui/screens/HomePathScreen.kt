/*
 * Feature: Duolingo Winding 4-Lesson Home Path Screen (HomePathScreen)
 *
 * Detailed Overview:
 * Replaces the old landing-page domain grid with an authentic Duolingo home path experience:
 * 1. Top-Bar HUD (DomainTopBar): Left Domain Flag/Badge pill ("💼 Sales ▾") opening a full
 *    ModalBottomSheet course switcher; Right Daily Streak (🔥), XP bolt (⚡), and Light/Dark
 *    theme toggle (☀️/🌙).
 * 2. Colored 3D Unit Header Banner: Displays the domain's UNIT number, framework pill, bold unit
 *    title, tagline, X/4 completion bar, and Unit Crown badge when mastered.
 * 3. Winding S-Curve Vertical Path: 4 circular 3D lesson nodes connected by a custom Canvas dashed
 *    trail, flanked by standing CharacterAvatars (Kabir, Dr. Ananya, Vikram, Meera) with pep-talk
 *    speech pills, a bouncing "START" badge above the active node, and tap-any-node demo freedom.
 *
 * Primary Use Cases:
 * 1. Gamified Course Navigation: Guides learners smoothly from Sharp Opener -> Cut the Fluff ->
 *    Character Voice Drill -> Boss Roleplay.
 * 2. Instant Demo Access: Tapping any of the 4 nodes opens that lesson immediately.
 */
package com.speakstreak.app.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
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
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.model.CareerTrack
import com.speakstreak.app.model.CharacterMood
import com.speakstreak.app.model.CoachCharacter
import com.speakstreak.app.model.DomainUnitMeta
import com.speakstreak.app.model.Lesson
import com.speakstreak.app.ui.components.CharacterAvatar
import com.speakstreak.app.ui.components.DomainTopBar
import com.speakstreak.app.ui.components.DuoLessonNode
import com.speakstreak.app.ui.state.SpeakStreakUiState
import com.speakstreak.app.ui.theme.SpeakStreakTheme

/**
 * Renders SpeakStreak's Duolingo-style home screen with top-bar Domain Switcher, colored Unit
 * Header banner, and winding 4-lesson S-curve path.
 *
 * @param uiState Immutable SpeakStreakUiState snapshot.
 * @param onSelectTrack Callback invoked when switching domains in the top-bar bottom sheet.
 * @param onToggleTheme Callback invoked when tapping the ☀️ / 🌙 theme toggle.
 * @param onSelectLesson Callback invoked when tapping any of the 4 circular lesson nodes.
 * @param onSpeakPepTalk Callback invoked when tapping a standing mascot character on the path.
 */
@Composable
fun HomePathScreen(
    uiState: SpeakStreakUiState,
    onSelectTrack: (CareerTrack) -> Unit,
    onToggleTheme: () -> Unit,
    onSelectLesson: (Lesson) -> Unit,
    onSpeakPepTalk: (String, CoachCharacter) -> Unit,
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

    val unitMeta = LessonCatalog.getUnitMeta(uiState.selectedTrack)
    val lessons = LessonCatalog.getLessonsForTrack(uiState.selectedTrack)
    val completedCount = ProgressStore.completedCountForTrack(
        track = uiState.selectedTrack,
        completedIds = uiState.completedLessonIds,
    )
    val hasCrown = ProgressStore.isUnitCrownUnlocked(
        track = uiState.selectedTrack,
        completedIds = uiState.completedLessonIds,
    )

    // First uncompleted node gets the bouncing "START" pill; if all 4 completed, highlight Lesson 4 Boss for replay
    val activeNodeId = lessons.firstOrNull { it.id !in uiState.completedLessonIds }?.id
        ?: lessons.last().id
    val allCompleted = completedCount >= lessons.size

    Scaffold(
        topBar = {
            DomainTopBar(
                selectedTrack = uiState.selectedTrack,
                streakDays = uiState.streakDays,
                totalXp = uiState.totalXp,
                completedLessonIds = uiState.completedLessonIds,
                isDarkTheme = uiState.isDarkTheme,
                onSelectTrack = onSelectTrack,
                onToggleTheme = onToggleTheme,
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .testTag("home_path_scroll"),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 16.dp,
                    bottom = 40.dp,
                ),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item {
                    UnitHeaderBanner(
                        meta = unitMeta,
                        completedCount = completedCount,
                        hasCrown = hasCrown,
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                }

                item {
                    WindingFourNodePath(
                        lessons = lessons,
                        completedIds = uiState.completedLessonIds,
                        activeNodeId = activeNodeId,
                        allCompleted = allCompleted,
                        onSelectLesson = onSelectLesson,
                        onSpeakPepTalk = onSpeakPepTalk,
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(18.dp))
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

/**
 * Bold colored Duolingo Unit Header card with 4.dp darker 3D bottom lip, unit progress bar, and
 * Unit Crown badge.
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
    val shape = RoundedCornerShape(20.dp)
    val lipHeight = 5.dp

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
                .padding(horizontal = 18.dp, vertical = 16.dp),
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
                        letterSpacing = 0.8.sp,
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

            Spacer(modifier = Modifier.height(4.dp))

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
                    progress = {
                        (completedCount.toFloat() / AppConfig.LESSONS_PER_DOMAIN.toFloat()).coerceIn(0f, 1f)
                    },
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
 * Renders the 4-node S-curve vertical path with dashed connector segments and flanking mascot characters.
 *
 * @param lessons Ordered 4 lessons for the active CareerTrack.
 * @param completedIds Set of completed lesson IDs.
 * @param activeNodeId ID of the node displaying the bouncing "START"/"PRACTICE" pill.
 * @param allCompleted True when all 4 nodes in this unit have been completed.
 * @param onSelectLesson Callback invoked when any node is tapped.
 * @param onSpeakPepTalk Callback invoked when a flanking mascot avatar is tapped.
 */
@Composable
private fun WindingFourNodePath(
    lessons: List<Lesson>,
    completedIds: Set<String>,
    activeNodeId: String,
    allCompleted: Boolean,
    onSelectLesson: (Lesson) -> Unit,
    onSpeakPepTalk: (String, CoachCharacter) -> Unit,
) {
    val ext = SpeakStreakTheme.extendedColors
    // S-curve horizontal offsets (Center -> Left -> Right -> Center)
    val horizontalOffsets: List<Dp> = listOf(0.dp, (-54).dp, 54.dp, 0.dp)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        lessons.forEachIndexed { index, lesson ->
            val nodeOffset = horizontalOffsets.getOrElse(index) { 0.dp }
            val isCompleted = lesson.id in completedIds
            val isCurrentActive = lesson.id == activeNodeId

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

                // Standing character mascots beside Lesson 2 (right side) and Lesson 3 (left side)
                if (index == 1) {
                    PathMascotCallout(
                        character = lesson.character,
                        mood = CharacterMood.HAPPY,
                        alignRight = true,
                        onClick = {
                            onSpeakPepTalk(lesson.character.pathPepTalk, lesson.character)
                        },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 4.dp),
                    )
                } else if (index == 2) {
                    val bossChar = lessons.lastOrNull()?.character ?: lesson.character
                    PathMascotCallout(
                        character = bossChar,
                        mood = if (allCompleted) CharacterMood.CHEERING else CharacterMood.SKEPTICAL,
                        alignRight = false,
                        onClick = {
                            onSpeakPepTalk(bossChar.pathPepTalk, bossChar)
                        },
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 4.dp),
                    )
                }
            }

            if (index < lessons.lastIndex) {
                val nextOffset = horizontalOffsets.getOrElse(index + 1) { 0.dp }
                val segmentCompleted = isCompleted
                PathConnectorSegment(
                    fromOffsetDp = nodeOffset,
                    toOffsetDp = nextOffset,
                    color = if (segmentCompleted) ext.crownGold else ext.cardLip,
                )
            }
        }
    }
}

/**
 * Draws a diagonal dashed Duolingo trail segment connecting two S-curve path nodes.
 *
 * @param fromOffsetDp Horizontal center offset of upper node.
 * @param toOffsetDp Horizontal center offset of lower node.
 * @param color Trail stroke color (Crown Gold when completed, border lip otherwise).
 */
@Composable
private fun PathConnectorSegment(
    fromOffsetDp: Dp,
    toOffsetDp: Dp,
    color: Color,
) {
    Canvas(
        modifier = Modifier
            .width(220.dp)
            .height(38.dp),
    ) {
        val centerX = size.width / 2f
        val startX = centerX + fromOffsetDp.toPx()
        val endX = centerX + toOffsetDp.toPx()
        drawLine(
            color = color,
            start = Offset(startX, 4.dp.toPx()),
            end = Offset(endX, size.height - 4.dp.toPx()),
            strokeWidth = 6.dp.toPx(),
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f),
        )
    }
}

/**
 * Standing character mascot + mini quip pill beside the winding lesson path; tapping speaks their
 * signature Indian English pep talk.
 *
 * @param character Mascot CoachCharacter to render.
 * @param mood Facial mood on the avatar.
 * @param alignRight True when positioned on the right margin of the path.
 * @param onClick Callback speaking the character's pep talk.
 * @param modifier Positioning Modifier.
 */
@Composable
private fun PathMascotCallout(
    character: CoachCharacter,
    mood: CharacterMood,
    alignRight: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = SpeakStreakTheme.extendedColors
    Column(
        modifier = modifier
            .widthIn(max = 108.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
            .testTag("path_mascot_${character.name.lowercase()}"),
        horizontalAlignment = if (alignRight) Alignment.End else Alignment.Start,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(ext.cardFace)
                .border(width = 1.5.dp, color = ext.cardLip, shape = RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                text = "🔊 ${character.displayName}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = Color(character.accentHex),
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        CharacterAvatar(
            character = character,
            mood = mood,
            size = 60.dp,
        )
    }
}
