/*
 * Feature: Duolingo Celebration, Character Score Reaction & Gemini 4 Result Screen (CoachingResultScreen)
 *
 * Detailed Overview:
 * Renders the gamified post-drill evaluation for Lesson 3 (Character Voice Drill) and Lesson 4
 * (Boss Roleplay) in SpeakStreak's Light & Dark Duolingo UI:
 * 1. XP & Unit Crown Celebration Banner: Displays earned XP (+35 / +50 XP), updated daily streak,
 *    and a Crown Gold celebration card when Lesson 4's Unit Crown unlocks.
 * 2. Dynamic Character Reaction + en-IN Voice: Uses CoachCharacter.reactionForScore(clarityScore)
 *    (<65 SKEPTICAL nudge, 65-79 HAPPY push, 80+ CHEERING praise) inside CharacterDialogueBubble
 *    with a speaker button for Indian English playback.
 * 3. Grounded Gemini 4 & Local Telemetry Cards: Clarity Score ring (0-100), PREP/STAR framework
 *    badge, one_line_verdict, Top Fix card, 3 local telemetry tiles (WPM, Fillers + per-word chips,
 *    Max Pause), Before (highlighted fillers) vs. After (grounded rewrite), and 4-step breakdown.
 *
 * Primary Use Cases:
 * 1. Immediate Executive Feedback: Pairs gamified Duolingo delight with rigorous speaking coaching.
 * 2. Resilient Loading & Retry: Shows local telemetry immediately while Gemini 4 runs and offers
 *    one-tap retry on network/timeout snags.
 */
package com.speakstreak.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.R
import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.model.CharacterMood
import com.speakstreak.app.model.CoachCharacter
import com.speakstreak.app.model.CoachingResult
import com.speakstreak.app.model.FillerOccurrence
import com.speakstreak.app.model.FrameworkStepFeedback
import com.speakstreak.app.model.PaceStatus
import com.speakstreak.app.model.SpeechTelemetry
import com.speakstreak.app.ui.components.CharacterAvatar
import com.speakstreak.app.ui.components.CharacterDialogueBubble
import com.speakstreak.app.ui.components.Duo3DButton
import com.speakstreak.app.ui.components.Duo3DCard
import com.speakstreak.app.ui.components.DuoButtonStyle
import com.speakstreak.app.ui.state.CoachingUiState
import com.speakstreak.app.ui.theme.SpeakStreakTheme
import java.util.Locale

/**
 * Renders CoachingResultScreen across Loading, Error, and Success states.
 *
 * @param streakDays Current persisted calendar-day speaking streak.
 * @param coachingState Sealed CoachingUiState from SpeakStreakViewModel.
 * @param isCharacterSpeaking True while CharacterVoicePlayer ("en-IN") is speaking.
 * @param onBack Callback returning to DrillRecorderScreen.
 * @param onContinuePath Callback popping back to HomePathScreen.
 * @param onRetryDrill Callback resetting for a fresh 60s speaking rep.
 * @param onRetryCoaching Callback retrying Gemini 4 coaching on network/timeout errors.
 * @param onSpeakReaction Callback playing/stopping the character's score reaction line.
 */
@Composable
fun CoachingResultScreen(
    streakDays: Int,
    coachingState: CoachingUiState,
    isCharacterSpeaking: Boolean,
    onBack: () -> Unit,
    onContinuePath: () -> Unit,
    onRetryDrill: () -> Unit,
    onRetryCoaching: () -> Unit,
    onSpeakReaction: (String, CoachCharacter) -> Unit,
) {
    LaunchedEffect(coachingState) {
        SpeakStreakLogger.logFunctionCall(
            fn = "CoachingResultScreen",
            params = mapOf("stateType" to coachingState::class.simpleName),
        )
    }

    val isSuccess = coachingState is CoachingUiState.Success
    val streakIncremented = (coachingState as? CoachingUiState.Success)?.streakIncrementedThisDrill == true

    Scaffold(
        topBar = {
            ResultTopBar(
                title = if (isSuccess) {
                    stringResource(R.string.coaching_screen_title)
                } else {
                    stringResource(R.string.coaching_screen_loading_title)
                },
                streakDays = streakDays,
                streakHighlighted = streakIncremented,
                onBack = onBack,
            )
        },
        bottomBar = {
            if (isSuccess) {
                ResultBottomActionRow(
                    onRetryDrill = onRetryDrill,
                    onContinuePath = onContinuePath,
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 580.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                when (coachingState) {
                    CoachingUiState.Idle -> Unit

                    is CoachingUiState.Loading -> {
                        CoachingLoadingSection(
                            character = coachingState.lesson.character,
                            telemetry = coachingState.telemetry,
                        )
                    }

                    is CoachingUiState.Error -> {
                        CoachingErrorSection(
                            character = coachingState.lesson.character,
                            message = coachingState.message,
                            telemetry = coachingState.telemetry,
                            onRetryCoaching = onRetryCoaching,
                        )
                    }

                    is CoachingUiState.Success -> {
                        CoachingSuccessContent(
                            state = coachingState,
                            isCharacterSpeaking = isCharacterSpeaking,
                            onSpeakReaction = onSpeakReaction,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

/**
 * Top bar displaying back button, screen title, and daily streak flame badge.
 *
 * @param title Header title string.
 * @param streakDays Current daily streak count.
 * @param streakHighlighted True when today's streak incremented on this completion.
 * @param onBack Callback navigating back.
 */
@Composable
private fun ResultTopBar(
    title: String,
    streakDays: Int,
    streakHighlighted: Boolean,
    onBack: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularBackButton(
                contentDescription = stringResource(R.string.cd_back_to_recorder),
                testTag = "result_back_button",
                onClick = onBack,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        StreakBadgePill(
            streakDays = streakDays,
            highlighted = streakHighlighted,
        )
    }
}

/**
 * Crisp Duolingo loading card showing the mentor character reviewing delivery + instant local telemetry.
 *
 * @param character Active lesson CoachCharacter.
 * @param telemetry Deterministically computed local SpeechTelemetry.
 */
@Composable
private fun CoachingLoadingSection(
    character: CoachCharacter,
    telemetry: SpeechTelemetry,
) {
    val ext = SpeakStreakTheme.extendedColors
    Duo3DCard(
        containerColor = ext.cardFace,
        borderColor = ext.skyBlue,
        contentPadding = PaddingValues(20.dp),
        modifier = Modifier.testTag("coaching_loading_card"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CharacterAvatar(
                character = character,
                mood = CharacterMood.NEUTRAL,
                size = 76.dp,
            )
            CircularProgressIndicator(
                color = ext.featherGreen,
                strokeWidth = 4.dp,
                modifier = Modifier.size(34.dp),
            )
            Text(
                text = stringResource(R.string.coaching_loading_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.coaching_loading_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }

    TelemetryBadgesSection(telemetry = telemetry)
}

/**
 * Actionable Duolingo retry banner surfaced on network/API snags while preserving local telemetry.
 *
 * @param character Active lesson CoachCharacter.
 * @param message Error message explanation.
 * @param telemetry Preserved local SpeechTelemetry.
 * @param onRetryCoaching Callback retrying GeminiCoachClient.coach(...).
 */
@Composable
private fun CoachingErrorSection(
    character: CoachCharacter,
    message: String,
    telemetry: SpeechTelemetry,
    onRetryCoaching: () -> Unit,
) {
    val ext = SpeakStreakTheme.extendedColors
    Duo3DCard(
        containerColor = ext.wrongBannerBg,
        borderColor = ext.coralRed,
        contentPadding = PaddingValues(18.dp),
        modifier = Modifier.testTag("coaching_error_card"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CharacterAvatar(
                character = character,
                mood = CharacterMood.SKEPTICAL,
                size = 60.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.coaching_error_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = ext.coralRed,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Duo3DButton(
            onClick = onRetryCoaching,
            style = DuoButtonStyle.RED,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("retry_coaching_button"),
        ) {
            Icon(imageVector = Icons.Filled.Refresh, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(R.string.cta_retry_coaching))
        }
    }

    TelemetryBadgesSection(telemetry = telemetry)
}

/**
 * Full gamified coaching result layout rendered on CoachingUiState.Success.
 *
 * @param state Populated CoachingUiState.Success.
 * @param isCharacterSpeaking True while en-IN TTS is playing.
 * @param onSpeakReaction Callback speaking or stopping the character's score reaction.
 */
@Composable
private fun CoachingSuccessContent(
    state: CoachingUiState.Success,
    isCharacterSpeaking: Boolean,
    onSpeakReaction: (String, CoachCharacter) -> Unit,
) {
    val character = state.lesson.character
    val reaction = character.reactionForScore(state.result.clarityScore)

    // 1. XP + Optional Unit Crown Celebration Strip
    CelebrationRewardBanner(
        xpEarned = state.xpEarned,
        unlockedCrown = state.unlockedCrownNow || state.lesson.awardsCrown,
    )

    // 2. Dynamic Character Score Reaction Bubble + en-IN Voice Button
    CharacterDialogueBubble(
        character = character,
        mood = reaction.mood,
        dialogueText = reaction.spokenLine,
        isSpeakingTts = isCharacterSpeaking,
        onToggleSpeak = { onSpeakReaction(reaction.spokenLine, character) },
        headlineBadge = reaction.headline,
    )

    // 3. Clarity Score Ring + Framework Pill + One-Line Verdict
    ClarityScoreHeroCard(result = state.result)

    // 4. Top Fix Callout Card
    TopFixCard(topFix = state.result.topFix)

    // 5. Local Speech Telemetry Row + Per-Word Filler Chips
    TelemetryBadgesSection(telemetry = state.telemetry)

    // 6. Before (Filler Highlights) vs. After (Grounded Rewrite)
    BeforeVsAfterCard(
        originalTranscript = state.originalTranscript,
        fillerOccurrences = state.telemetry.fillerOccurrences,
        rewrittenTranscript = state.result.rewrittenTranscript,
    )

    // 7. 4-Step PREP / STAR Breakdown
    FrameworkBreakdownSection(
        frameworkName = state.result.frameworkName,
        steps = state.result.frameworkSteps,
    )
}

/**
 * Crown Gold / Feather Green reward strip celebrating earned XP and Boss Roleplay Unit Crowns.
 *
 * @param xpEarned XP awarded for this completion.
 * @param unlockedCrown True when this lesson awards/holds the domain's Unit Crown.
 */
@Composable
private fun CelebrationRewardBanner(
    xpEarned: Int,
    unlockedCrown: Boolean,
) {
    val ext = SpeakStreakTheme.extendedColors
    val border = if (unlockedCrown) ext.crownGold else ext.featherGreen
    val bg = if (unlockedCrown) {
        ext.crownGold.copy(alpha = 0.16f)
    } else {
        ext.featherGreen.copy(alpha = 0.14f)
    }

    Duo3DCard(
        containerColor = bg,
        borderColor = border,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = if (unlockedCrown) Icons.Filled.EmojiEvents else Icons.Filled.Bolt,
                    contentDescription = null,
                    tint = if (unlockedCrown) ext.crownGold else ext.featherGreen,
                    modifier = Modifier.size(24.dp),
                )
                Text(
                    text = if (unlockedCrown) {
                        stringResource(R.string.crown_unlocked_banner)
                    } else {
                        stringResource(R.string.xp_celebration_format, xpEarned)
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            if (unlockedCrown) {
                XpBadgePill(
                    xpText = stringResource(R.string.banner_xp_earned_format, xpEarned),
                )
            }
        }
    }
}

/**
 * Hero card displaying the circular Clarity Score ring (0..100), PREP/STAR pill, and one_line_verdict.
 *
 * @param result Parsed CoachingResult from Gemini 4.
 */
@Composable
private fun ClarityScoreHeroCard(result: CoachingResult) {
    val ext = SpeakStreakTheme.extendedColors
    val scoreColor = when {
        result.clarityScore >= AppConfig.CLARITY_TIER_CHEERING_MIN -> ext.featherGreen
        result.clarityScore >= AppConfig.CLARITY_TIER_ENCOURAGING_MIN -> ext.crownGold
        else -> ext.streakOrange
    }

    Duo3DCard(
        containerColor = ext.cardFace,
        borderColor = ext.cardLip,
        modifier = Modifier.testTag("clarity_score_card"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier.size(94.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 9.dp.toPx()
                    drawCircle(color = ext.cardLip, style = Stroke(width = stroke))
                    drawArc(
                        color = scoreColor,
                        startAngle = -90f,
                        sweepAngle = 360f * (result.clarityScore / 100f).coerceIn(0f, 1f),
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = result.clarityScore.toString(),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = scoreColor,
                    )
                    Text(
                        text = stringResource(R.string.clarity_ring_label),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FrameworkBadgePill(frameworkLabel = result.frameworkName)
                    Text(
                        text = result.strengthTag,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = scoreColor,
                    )
                }
                Text(
                    text = result.oneLineVerdict,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/**
 * Highlighted callout card surfacing Gemini 4's single highest-impact delivery fix.
 *
 * @param topFix Behavioral coaching instruction.
 */
@Composable
private fun TopFixCard(topFix: String) {
    val ext = SpeakStreakTheme.extendedColors
    Duo3DCard(
        containerColor = ext.streakOrange.copy(alpha = 0.12f),
        borderColor = ext.streakOrange,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.TrackChanges,
                contentDescription = null,
                tint = ext.streakOrange,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = stringResource(R.string.top_fix_label),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = ext.streakOrange,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = topFix,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/**
 * Renders the 3 on-device telemetry tiles (WPM, Fillers, Max Pause) plus per-word filler chips.
 *
 * @param telemetry Verified local SpeechTelemetry snapshot.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TelemetryBadgesSection(telemetry: SpeechTelemetry) {
    val ext = SpeakStreakTheme.extendedColors

    val (wpmStatusText, wpmColor) = when (telemetry.paceStatus) {
        PaceStatus.ON_TARGET -> stringResource(R.string.telemetry_wpm_target) to ext.featherGreen
        PaceStatus.TOO_SLOW -> stringResource(R.string.telemetry_wpm_slow) to ext.streakOrange
        PaceStatus.SLIGHTLY_FAST -> stringResource(R.string.telemetry_wpm_fast) to ext.streakOrange
        PaceStatus.RUSHING -> stringResource(R.string.telemetry_wpm_rushing) to ext.coralRed
    }

    val fillerColor = if (telemetry.fillerCount == 0) ext.featherGreen else ext.coralRed
    val fillerSub = if (telemetry.fillerCount == 0) {
        stringResource(R.string.telemetry_fillers_clean)
    } else {
        "\"${telemetry.topFillerWord}\""
    }

    val pauseColor = if (telemetry.isPauseSteady) ext.featherGreen else ext.streakOrange
    val pauseSub = if (telemetry.isPauseSteady) {
        stringResource(R.string.telemetry_pause_steady)
    } else {
        stringResource(R.string.telemetry_pause_long)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TelemetryStatTile(
                label = stringResource(R.string.telemetry_wpm_label),
                value = telemetry.wordsPerMinute.toString(),
                subLabel = wpmStatusText,
                accentColor = wpmColor,
                modifier = Modifier.weight(1f),
            )
            TelemetryStatTile(
                label = stringResource(R.string.telemetry_fillers_label),
                value = telemetry.fillerCount.toString(),
                subLabel = fillerSub,
                accentColor = fillerColor,
                modifier = Modifier.weight(1f),
            )
            TelemetryStatTile(
                label = stringResource(R.string.telemetry_pause_label),
                value = String.format(Locale.US, "%.1fs", telemetry.longestPauseSeconds),
                subLabel = pauseSub,
                accentColor = pauseColor,
                modifier = Modifier.weight(1f),
            )
        }

        if (telemetry.fillerCountsByWord.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                telemetry.fillerCountsByWord.forEach { (word, count) ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(ext.coralRed.copy(alpha = 0.14f))
                            .border(
                                width = 1.5.dp,
                                color = ext.coralRed.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(10.dp),
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.filler_breakdown_chip_format, word, count),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ext.coralRed,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Single compact Duolingo 3D stat tile inside the 3-column telemetry row.
 *
 * @param label Metric name.
 * @param value Large tabular numeric reading.
 * @param subLabel Status tag below the reading.
 * @param accentColor Semantic status color.
 * @param modifier Weight modifier.
 */
@Composable
private fun TelemetryStatTile(
    label: String,
    value: String,
    subLabel: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Duo3DCard(
        modifier = modifier,
        contentPadding = PaddingValues(12.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum",
                ),
                color = accentColor,
            )
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accentColor,
                maxLines = 1,
            )
        }
    }
}

/**
 * Contrasts the user's raw spoken transcript (with Coral Red filler highlights) against Gemini 4's
 * grounded, filler-free executive rewrite.
 *
 * @param originalTranscript Verbatim spoken or sample text.
 * @param fillerOccurrences Non-overlapping filler spans from TelemetryEngine.
 * @param rewrittenTranscript Grounded 2-3 sentence executive rewrite from Gemini 4.
 */
@Composable
private fun BeforeVsAfterCard(
    originalTranscript: String,
    fillerOccurrences: List<FillerOccurrence>,
    rewrittenTranscript: String,
) {
    val ext = SpeakStreakTheme.extendedColors

    Duo3DCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.before_after_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(ext.featherGreen.copy(alpha = 0.16f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = stringResource(R.string.executive_polish_badge),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = ext.featherGreen,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // BEFORE box
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ext.surfaceElevated)
                .padding(12.dp),
        ) {
            Text(
                text = stringResource(R.string.before_take_label),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = buildHighlightedTranscript(
                    raw = originalTranscript,
                    occurrences = fillerOccurrences,
                    highlightColor = ext.coralRed,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // AFTER box
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ext.featherGreen.copy(alpha = 0.12f))
                .border(
                    width = 1.5.dp,
                    color = ext.featherGreen.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                )
                .padding(12.dp),
        ) {
            Text(
                text = stringResource(R.string.after_rewritten_label),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = ext.featherGreen,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = rewrittenTranscript,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/**
 * Builds an AnnotatedString highlighting detected filler spans in Coral Red bold styling.
 *
 * @param raw Original spoken transcript.
 * @param occurrences Sorted non-overlapping FillerOccurrences.
 * @param highlightColor Accent color applied to filler spans.
 * @return Styled AnnotatedString.
 */
private fun buildHighlightedTranscript(
    raw: String,
    occurrences: List<FillerOccurrence>,
    highlightColor: Color,
): AnnotatedString {
    if (occurrences.isEmpty() || raw.isEmpty()) return AnnotatedString(raw)
    return buildAnnotatedString {
        var cursor = 0
        for (occ in occurrences) {
            val safeStart = occ.startIndex.coerceIn(0, raw.length)
            val safeEnd = occ.endIndex.coerceIn(safeStart, raw.length)
            if (safeStart > cursor) {
                append(raw.substring(cursor, safeStart))
            }
            if (safeEnd > safeStart) {
                withStyle(
                    SpanStyle(
                        color = highlightColor,
                        fontWeight = FontWeight.ExtraBold,
                        background = highlightColor.copy(alpha = 0.16f),
                    ),
                ) {
                    append(raw.substring(safeStart, safeEnd))
                }
            }
            cursor = safeEnd
        }
        if (cursor < raw.length) {
            append(raw.substring(cursor))
        }
    }
}

/**
 * Renders the 4 ordered PREP or STAR framework coaching step cards.
 *
 * @param frameworkName Evaluated framework label ("PREP" or "STAR").
 * @param steps Four ordered FrameworkStepFeedback items.
 */
@Composable
private fun FrameworkBreakdownSection(
    frameworkName: String,
    steps: List<FrameworkStepFeedback>,
) {
    val ext = SpeakStreakTheme.extendedColors

    Duo3DCard {
        Text(
            text = stringResource(R.string.breakdown_title_format, frameworkName),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            steps.forEach { step ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ext.surfaceElevated)
                        .padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(ext.skyBlue.copy(alpha = 0.20f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = step.badge,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = ext.skyBlue,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = step.guidance,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Sticky bottom bar with Outline "PRACTICE AGAIN" and Feather Green "CONTINUE PATH" 3D buttons.
 *
 * @param onRetryDrill Callback resetting for another 60s speaking rep.
 * @param onContinuePath Callback returning to the winding 4-lesson HomePathScreen.
 */
@Composable
private fun ResultBottomActionRow(
    onRetryDrill: () -> Unit,
    onContinuePath: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Duo3DButton(
            onClick = onRetryDrill,
            style = DuoButtonStyle.OUTLINE,
            modifier = Modifier
                .weight(1f)
                .testTag("retry_drill_button"),
        ) {
            Text(text = stringResource(R.string.cta_retry_drill))
        }

        Duo3DButton(
            onClick = onContinuePath,
            style = DuoButtonStyle.GREEN,
            modifier = Modifier
                .weight(1f)
                .testTag("continue_path_button"),
        ) {
            Text(text = stringResource(R.string.cta_back_to_path))
        }
    }
}
