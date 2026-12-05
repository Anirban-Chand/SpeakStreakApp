/*
 * Feature: Duolingo Celebration, Interactive Gesture Reactions & Gemini 4 Result Screen (CoachingResultScreen)
 *
 * Detailed Overview:
 * Renders the gamified post-drill evaluation for Lesson 3 (Character Voice Drill) and Lesson 4
 * (Boss Roleplay) with InteractiveCharacterStage body & hand gestures:
 * 1. ANALYZING State (Gemini 4 Loading): Displays InteractiveCharacterStage in ANALYZING mode
 *    (hand-on-chin thinking pose + head tilt) alongside immediate local telemetry badges.
 * 2. RESULT REACTION Gestures + en-IN Voice: Maps Clarity Score via stageModeForClarityScore(...):
 *    - 80+ Clarity -> RESULT_CELEBRATE (double-hand celebration bounce!)
 *    - 65-79 Clarity -> RESULT_ENCOURAGE (encouraging applause & nod!)
 *    - <65 Clarity -> RESULT_NUDGE (supportive open-hand coaching nudge with raised eyebrow)
 *    Switches smoothly to SPEAKING lip-sync + presenting palm whenever the user plays TTS!
 * 3. Grounded Gemini 4 & Local Telemetry Cards: XP & Unit Crown celebration strip, Clarity Score
 *    ring, Top Fix card, 3 telemetry tiles + filler chips, Before/After rewrite, and PREP/STAR steps.
 *
 * Primary Use Cases:
 * 1. Expressive Post-Drill Coaching: Connects Clarity Score tiers to lively upper-body gestures.
 * 2. Resilient Loading & Retry: Preserves local telemetry and offers one-tap retry on network snags.
 */
package com.speakstreak.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.R
import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.model.CoachCharacter
import com.speakstreak.app.model.CoachingResult
import com.speakstreak.app.model.ExecutiveVocabUpgrade
import com.speakstreak.app.model.FillerOccurrence
import com.speakstreak.app.model.FrameworkStepFeedback
import com.speakstreak.app.model.GrammarCorrection
import com.speakstreak.app.model.Lesson
import com.speakstreak.app.model.PaceStatus
import com.speakstreak.app.model.SpeechTelemetry
import com.speakstreak.app.ui.components.PersonaStageCard
import com.speakstreak.app.ui.state.CoachingUiState
import com.speakstreak.app.ui.theme.BentoMetricTile
import com.speakstreak.app.ui.theme.IbmPlexMono
import com.speakstreak.app.ui.theme.SpatialButtonVariant
import com.speakstreak.app.ui.theme.SpatialGlassCard
import com.speakstreak.app.ui.theme.SpeakStreakTheme
import com.speakstreak.app.ui.theme.Tactile3DButton
import java.util.Locale

/**
 * Renders CoachingResultScreen across Loading, Error, and Success states with InteractiveCharacterStage.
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
        containerColor = SpeakStreakTheme.spatial.canvas,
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
                            lesson = coachingState.lesson,
                            telemetry = coachingState.telemetry,
                        )
                    }

                    is CoachingUiState.Error -> {
                        CoachingErrorSection(
                            lesson = coachingState.lesson,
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
    val spatial = SpeakStreakTheme.spatial
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(spatial.canvas)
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
                color = spatial.textPrimary,
            )
        }

        StreakBadgePill(
            streakDays = streakDays,
            highlighted = streakHighlighted,
        )
    }
}

/**
 * Analyzing stage + progress card + local telemetry while Gemini evaluates the transcript.
 */
@Composable
private fun CoachingLoadingSection(
    lesson: Lesson,
    telemetry: SpeechTelemetry,
) {
    val spatial = SpeakStreakTheme.spatial

    PersonaStageCard(
        character = lesson.character,
        roleLabel = lesson.characterRoleLabel,
        dialogueText = stringResource(R.string.coaching_loading_subtitle),
        isSpeakingTts = false,
        headlineBadge = stringResource(R.string.coaching_loading_title),
        onToggleSpeak = null,
        modifier = Modifier.testTag("coaching_loading_card"),
    )

    SpatialGlassCard(
        accentBorderTint = spatial.emerald,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            CircularProgressIndicator(
                color = spatial.emerald,
                strokeWidth = 3.5.dp,
                modifier = Modifier.size(26.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Scoring executive structure & rewrite...",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = spatial.textPrimary,
            )
        }
    }

    TelemetryBadgesSection(telemetry = telemetry)
}

/**
 * Actionable retry section surfaced on network/API snags while preserving local telemetry.
 */
@Composable
private fun CoachingErrorSection(
    lesson: Lesson,
    message: String,
    telemetry: SpeechTelemetry,
    onRetryCoaching: () -> Unit,
) {
    PersonaStageCard(
        character = lesson.character,
        roleLabel = lesson.characterRoleLabel,
        dialogueText = message,
        isSpeakingTts = false,
        headlineBadge = stringResource(R.string.coaching_error_title),
        onToggleSpeak = null,
        modifier = Modifier.testTag("coaching_error_card"),
    )

    Tactile3DButton(
        onClick = onRetryCoaching,
        variant = SpatialButtonVariant.DANGER,
        cornerRadius = 18.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("retry_coaching_button"),
    ) {
        Icon(imageVector = Icons.Filled.Refresh, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = stringResource(R.string.cta_retry_coaching))
    }

    Spacer(modifier = Modifier.height(4.dp))
    TelemetryBadgesSection(telemetry = telemetry)
}

/**
 * Option 2 Practice Debrief layout:
 * 1. Header row: Rep summary title + warm marigold +XP pill
 * 2. Hero 3D Persona Stage + en-IN Voice Reaction
 * 3. 2x2 Bento Metric Grid (WPM, Clarity highlighted in Primary, Fillers, Long pauses)
 * 4. "Say this instead" card + Top Fix + Grammar Check + Before/After + PREP/STAR steps
 * (MetricsTrendCard stays exclusively on ProfilePreferencesScreen)
 */
@Composable
private fun CoachingSuccessContent(
    state: CoachingUiState.Success,
    isCharacterSpeaking: Boolean,
    onSpeakReaction: (String, CoachCharacter) -> Unit,
) {
    val character = state.lesson.character
    val reaction = character.reactionForScore(state.result.clarityScore)

    // 1. Rep Summary Header Row + Warm Marigold +XP Pill (or 0 XP Sample Preview Pill)
    DebriefSummaryHeaderRow(
        lessonTitle = state.lesson.title,
        frameworkName = state.result.frameworkName,
        xpEarned = state.xpEarned,
        unlockedCrown = state.unlockedCrownNow || state.lesson.awardsCrown,
        isSamplePreview = state.isSamplePreview,
    )

    // 2. Hero 3D Persona Command Stage + en-IN Voice Reaction
    PersonaStageCard(
        character = character,
        roleLabel = state.lesson.characterRoleLabel,
        dialogueText = reaction.spokenLine,
        isSpeakingTts = isCharacterSpeaking,
        headlineBadge = reaction.headline,
        onToggleSpeak = { onSpeakReaction(reaction.spokenLine, character) },
    )

    // 3. Crisp 2x2 Bento Telemetry Grid (WPM, Clarity highlighted, Fillers, Long pauses)
    TelemetryBadgesSection(
        telemetry = state.telemetry,
        clarityScore = state.result.clarityScore,
        clarityTag = state.result.strengthTag,
    )

    // 4. Clarity Score Ring + Framework Pill + One-Line Verdict
    ClarityScoreHeroCard(result = state.result)

    // 5. Domain Executive Vocabulary Upgrades ("Say this instead")
    if (state.result.executiveVocabUpgrades.isNotEmpty()) {
        VocabularyUpgradesCard(upgrades = state.result.executiveVocabUpgrades)
    }

    // 6. Top Fix Callout Card
    TopFixCard(topFix = state.result.topFix)

    // 7. Structured Workplace Grammar Check Card
    GrammarCheckCard(
        grammarSummary = state.result.grammarSummary,
        grammarCorrections = state.result.grammarCorrections,
    )

    // 8. Before (Filler Highlights) vs. After (Grounded Rewrite)
    BeforeVsAfterCard(
        originalTranscript = state.originalTranscript,
        fillerOccurrences = state.telemetry.fillerOccurrences,
        rewrittenTranscript = state.result.rewrittenTranscript,
    )

    // 9. 4-Step PREP / STAR Breakdown
    FrameworkBreakdownSection(
        frameworkName = state.result.frameworkName,
        steps = state.result.frameworkSteps,
    )
}

@Composable
private fun DebriefSummaryHeaderRow(
    lessonTitle: String,
    frameworkName: String,
    xpEarned: Int,
    unlockedCrown: Boolean,
    isSamplePreview: Boolean = false,
) {
    val spatial = SpeakStreakTheme.spatial

    SpatialGlassCard(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (unlockedCrown && !isSamplePreview) "Unit Mastery Complete" else "Rep Summary",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = spatial.textPrimary,
                )
                Text(
                    text = "$lessonTitle \u00b7 $frameworkName",
                    style = MaterialTheme.typography.bodySmall,
                    color = spatial.textSecondary,
                )
            }

            if (!isSamplePreview) {
                Spacer(modifier = Modifier.width(10.dp))

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(spatial.xpPillBg)
                        .border(1.dp, spatial.xpAccent.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = if (unlockedCrown) Icons.Filled.EmojiEvents else Icons.Filled.Bolt,
                        contentDescription = null,
                        tint = spatial.xpAccent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "+$xpEarned XP",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = IbmPlexMono,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = spatial.xpPillText,
                    )
                }
            }
        }

        if (isSamplePreview) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(spatial.xpPillBg)
                    .border(1.dp, spatial.xpAccent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("debrief_sample_zero_xp_pill"),
            ) {
                Text(
                    text = "0 XP \u00b7 Sample preview \u2014 record your own voice to earn XP",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = IbmPlexMono,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = spatial.xpPillText,
                )
            }
        }
    }
}

/**
 * Hero card displaying smoothly animated Clarity Score ring (0..100), framework pill, and verdict.
 */
@Composable
private fun ClarityScoreHeroCard(result: CoachingResult) {
    val spatial = SpeakStreakTheme.spatial
    val scoreColor = when {
        result.clarityScore >= AppConfig.CLARITY_TIER_CHEERING_MIN -> spatial.emerald
        result.clarityScore >= AppConfig.CLARITY_TIER_ENCOURAGING_MIN -> spatial.xpAccent
        else -> spatial.riskMedium
    }

    val animatedArcFraction by animateFloatAsState(
        targetValue = (result.clarityScore / 100f).coerceIn(0f, 1f),
        animationSpec = tween(
            durationMillis = AppConfig.PROGRESS_ANIM_DURATION_MS,
            easing = FastOutSlowInEasing,
        ),
        label = "clarity_ring_sweep",
    )

    SpatialGlassCard(
        modifier = Modifier.testTag("clarity_score_card"),
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier.size(90.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 8.dp.toPx()
                    drawCircle(color = spatial.recessedTrack, style = Stroke(width = stroke))
                    drawArc(
                        color = scoreColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedArcFraction,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = result.clarityScore.toString(),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = IbmPlexMono,
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = scoreColor,
                    )
                    Text(
                        text = stringResource(R.string.clarity_ring_label),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = spatial.textSecondary,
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
                    color = spatial.textPrimary,
                )
            }
        }
    }
}

/**
 * Highlighted callout card surfacing single highest-impact delivery fix.
 */
@Composable
private fun TopFixCard(topFix: String) {
    val spatial = SpeakStreakTheme.spatial
    SpatialGlassCard(
        accentBorderTint = spatial.riskMedium,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.TrackChanges,
                contentDescription = null,
                tint = spatial.riskMedium,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = stringResource(R.string.top_fix_label),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = spatial.riskMedium,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = topFix,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = spatial.textPrimary,
        )
    }
}

/**
 * Renders the 2x2 BentoMetricTile grid (WPM, Clarity highlighted, Fillers, Long pauses)
 * plus per-word filler chips.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TelemetryBadgesSection(
    telemetry: SpeechTelemetry,
    clarityScore: Int? = null,
    clarityTag: String? = null,
) {
    val spatial = SpeakStreakTheme.spatial

    val (wpmStatusText, wpmColor) = when (telemetry.paceStatus) {
        PaceStatus.ON_TARGET -> stringResource(R.string.telemetry_wpm_target) to spatial.emerald
        PaceStatus.TOO_SLOW -> stringResource(R.string.telemetry_wpm_slow) to spatial.riskMedium
        PaceStatus.SLIGHTLY_FAST -> stringResource(R.string.telemetry_wpm_fast) to spatial.riskMedium
        PaceStatus.RUSHING -> stringResource(R.string.telemetry_wpm_rushing) to spatial.riskHigh
    }

    val fillerColor = if (telemetry.fillerCount == 0) spatial.emerald else spatial.riskHigh
    val topDetectedFillers = telemetry.fillerCountsByWord.keys
        .take(2)
        .joinToString(", ")
        .ifBlank { telemetry.topFillerWord.orEmpty() }
    val fillerSub = if (telemetry.fillerCount == 0) {
        stringResource(R.string.telemetry_fillers_clean)
    } else if (topDetectedFillers.isNotBlank()) {
        topDetectedFillers
    } else if (telemetry.fillerCount == 1) {
        stringResource(R.string.telemetry_fillers_single_format)
    } else {
        stringResource(R.string.telemetry_fillers_plural_format, telemetry.fillerCount)
    }

    val pauseColor = if (telemetry.isPauseSteady) spatial.emerald else spatial.riskMedium
    val pauseSub = if (telemetry.isPauseSteady) {
        stringResource(R.string.telemetry_pause_steady)
    } else {
        stringResource(R.string.telemetry_pause_long)
    }

    val clarityColor = when {
        clarityScore == null -> spatial.textSecondary
        clarityScore >= AppConfig.CLARITY_TIER_CHEERING_MIN -> spatial.emerald
        clarityScore >= AppConfig.CLARITY_TIER_ENCOURAGING_MIN -> spatial.riskMedium
        else -> spatial.riskHigh
    }
    val claritySub = when {
        !clarityTag.isNullOrBlank() -> clarityTag
        clarityScore == null -> "Scoring..."
        clarityScore >= AppConfig.CLARITY_TIER_CHEERING_MIN -> "Executive"
        clarityScore >= AppConfig.CLARITY_TIER_ENCOURAGING_MIN -> "Strong"
        else -> "Focus Area"
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Row 1: WPM + Clarity (Clarity highlighted in solid Primary color when scored)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BentoMetricTile(
                label = stringResource(R.string.telemetry_wpm_label),
                value = telemetry.wordsPerMinute.toString(),
                statusColor = wpmColor,
                subLabel = wpmStatusText,
                modifier = Modifier.weight(1f),
            )
            BentoMetricTile(
                label = "Clarity",
                value = clarityScore?.let { "$it/100" } ?: "\u2014",
                statusColor = clarityColor,
                subLabel = claritySub,
                isHighlighted = clarityScore != null,
                modifier = Modifier
                    .weight(1f)
                    .testTag("telemetry_clarity_tile"),
            )
        }

        // Row 2: Fillers + Long pauses
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BentoMetricTile(
                label = stringResource(R.string.telemetry_fillers_label),
                value = telemetry.fillerCount.toString(),
                statusColor = fillerColor,
                subLabel = fillerSub,
                modifier = Modifier
                    .weight(1f)
                    .testTag("telemetry_fillers_tile"),
            )
            BentoMetricTile(
                label = "Long pauses",
                value = String.format(Locale.US, "%.1fs", telemetry.longestPauseSeconds),
                statusColor = pauseColor,
                subLabel = pauseSub,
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
                            .background(spatial.riskHigh.copy(alpha = 0.14f))
                            .border(
                                width = 1.dp,
                                color = spatial.riskHigh.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(10.dp),
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.filler_breakdown_chip_format, word, count),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = IbmPlexMono,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = spatial.riskHigh,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GrammarCheckCard(
    grammarSummary: String,
    grammarCorrections: List<GrammarCorrection>,
) {
    val spatial = SpeakStreakTheme.spatial
    val isClean = grammarCorrections.isEmpty()
    val badgeColor = if (isClean) spatial.emerald else spatial.riskMedium
    val badgeLabel = when {
        isClean -> stringResource(R.string.grammar_badge_clean)
        grammarCorrections.size == 1 -> stringResource(R.string.grammar_badge_single_fix)
        else -> stringResource(R.string.grammar_badge_plural_fixes_format, grammarCorrections.size)
    }

    SpatialGlassCard(
        modifier = Modifier.testTag("grammar_check_card"),
        contentPadding = PaddingValues(16.dp),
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
                    imageVector = Icons.Filled.Spellcheck,
                    contentDescription = null,
                    tint = badgeColor,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = stringResource(R.string.grammar_check_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = spatial.textPrimary,
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(badgeColor.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = badgeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = badgeColor,
                )
            }
        }

        if (grammarSummary.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = grammarSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = spatial.textPrimary,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (isClean) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(spatial.emerald.copy(alpha = 0.12f))
                    .border(
                        width = 1.dp,
                        color = spatial.emerald.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = spatial.emerald,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(R.string.grammar_clean_pill_text),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = spatial.emerald,
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                grammarCorrections.forEach { correction ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(spatial.elevatedSurface)
                            .border(1.dp, spatial.borderBottom, RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(
                                    SpanStyle(
                                        color = spatial.riskHigh,
                                        fontWeight = FontWeight.SemiBold,
                                        textDecoration = TextDecoration.LineThrough,
                                    ),
                                ) {
                                    append(correction.original)
                                }
                                withStyle(
                                    SpanStyle(
                                        color = spatial.textSecondary,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                ) {
                                    append("  \u2192  ")
                                }
                                withStyle(
                                    SpanStyle(
                                        color = spatial.emerald,
                                        fontWeight = FontWeight.ExtraBold,
                                    ),
                                ) {
                                    append(correction.corrected)
                                }
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (correction.reason.isNotBlank()) {
                            Text(
                                text = correction.reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = spatial.textSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean "Say this instead" executive vocab upgrade card:
 * muted strikethrough weak phrase -> primary emerald arrow -> bold executive replacement.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VocabularyUpgradesCard(upgrades: List<ExecutiveVocabUpgrade>) {
    val spatial = SpeakStreakTheme.spatial

    SpatialGlassCard(
        accentBorderTint = spatial.emerald,
        modifier = Modifier.testTag("vocab_upgrades_card"),
        contentPadding = PaddingValues(16.dp),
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
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = spatial.emerald,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "Say this instead",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = spatial.textPrimary,
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(spatial.emerald.copy(alpha = 0.14f))
                    .border(1.dp, spatial.emerald.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "${upgrades.size} Upgrades",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = IbmPlexMono,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = spatial.emerald,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            upgrades.forEach { upgrade ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(spatial.elevatedSurface)
                        .border(1.dp, spatial.borderBottom, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(spatial.recessedTrack)
                                .border(1.dp, spatial.borderBottom, RoundedCornerShape(8.dp))
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = "\"${upgrade.weakPhrase}\"",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    textDecoration = TextDecoration.LineThrough,
                                ),
                                color = spatial.textSecondary,
                            )
                        }

                        Text(
                            text = "\u2192",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = spatial.emerald,
                            modifier = Modifier.align(Alignment.CenterVertically),
                        )

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(spatial.emerald.copy(alpha = 0.14f))
                                .border(1.dp, spatial.emerald.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = "\"${upgrade.executiveUpgrade}\"",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = spatial.emerald,
                            )
                        }
                    }

                    if (upgrade.domainContext.isNotBlank()) {
                        Text(
                            text = upgrade.domainContext.uppercase(),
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
}

@Composable
private fun BeforeVsAfterCard(
    originalTranscript: String,
    fillerOccurrences: List<FillerOccurrence>,
    rewrittenTranscript: String,
) {
    val spatial = SpeakStreakTheme.spatial

    SpatialGlassCard(contentPadding = PaddingValues(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.before_after_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = spatial.textPrimary,
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(spatial.emerald.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = stringResource(R.string.executive_polish_badge),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = spatial.emerald,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(spatial.elevatedSurface)
                .border(1.dp, spatial.borderBottom, RoundedCornerShape(14.dp))
                .padding(12.dp),
        ) {
            Text(
                text = stringResource(R.string.before_take_label),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = spatial.textSecondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = buildHighlightedTranscript(
                    raw = originalTranscript,
                    occurrences = fillerOccurrences,
                    highlightColor = spatial.riskHigh,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = spatial.textPrimary,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(spatial.emerald.copy(alpha = 0.10f))
                .border(
                    width = 1.dp,
                    color = spatial.emerald.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                )
                .padding(12.dp),
        ) {
            Text(
                text = stringResource(R.string.after_rewritten_label),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = spatial.emerald,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = rewrittenTranscript,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                color = spatial.textPrimary,
            )
        }
    }
}

/**
 * Builds an AnnotatedString highlighting detected filler spans in Risk High bold styling.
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
 */
@Composable
private fun FrameworkBreakdownSection(
    frameworkName: String,
    steps: List<FrameworkStepFeedback>,
) {
    val spatial = SpeakStreakTheme.spatial

    SpatialGlassCard(contentPadding = PaddingValues(16.dp)) {
        Text(
            text = stringResource(R.string.breakdown_title_format, frameworkName),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = spatial.textPrimary,
        )
        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            steps.forEach { step ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(spatial.elevatedSurface)
                        .border(1.dp, spatial.borderBottom, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(spatial.emerald.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = step.badge,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = IbmPlexMono,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = spatial.emerald,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = spatial.textPrimary,
                        )
                        Text(
                            text = step.guidance,
                            style = MaterialTheme.typography.bodyMedium,
                            color = spatial.textSecondary,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Sticky bottom bar with Retry outline button and 4dp-lip Tactile Primary "Start next rep" button.
 */
@Composable
private fun ResultBottomActionRow(
    onRetryDrill: () -> Unit,
    onContinuePath: () -> Unit,
) {
    val spatial = SpeakStreakTheme.spatial

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(spatial.canvas)
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedButton(
            onClick = onRetryDrill,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, spatial.borderTop),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = spatial.textPrimary),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
            modifier = Modifier
                .weight(0.36f)
                .height(54.dp)
                .testTag("retry_drill_button"),
        ) {
            Text(
                text = "Retry",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            )
        }

        Tactile3DButton(
            onClick = onContinuePath,
            variant = SpatialButtonVariant.PRIMARY,
            cornerRadius = 18.dp,
            modifier = Modifier
                .weight(0.64f)
                .testTag("continue_path_button"),
        ) {
            Text(text = "Start next rep")
        }
    }
}
