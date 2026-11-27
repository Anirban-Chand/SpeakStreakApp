/*
 * Feature: Gemini Coaching Result Bento Screen (CoachingResultScreen)
 *
 * Detailed Overview:
 * Faithfully reproduces SpeakStreak's Coaching Result Stitch design as a scrollable dark-mode
 * Bento dashboard uniting deterministic on-device SpeechTelemetry with GeminiCoachClient's
 * structured CoachingResult. Enforces strict transparent states:
 * - Loading: Displays animated evaluation indicator alongside immediately visible local telemetry.
 * - Error: Surfaces genuine timeout/network/App Check error messages with a "Retry Coaching" button.
 * - Success: Renders all five signature Bento sections:
 *   1. Hero Split Card: Animated 96dp Clarity Score Canvas ring, PREP/STAR pill, green strength
 *      tag, and single-line executive verdict.
 *   2. Top Fix Callout Card: Elevated surface with #FF8AAF left vertical accent bar.
 *   3. 3-Column Speech Telemetry Row + Per-Word Filler Breakdown: Local WPM (125-155 target,
 *      >=170 Rushing), Fillers count + top filler + per-word breakdown chips, and Longest Pause.
 *   4. Before vs. After Rewrite Card: Raw transcript with detected filler spans highlighted in
 *      bold #FF8AAF above Gemini's grounded executive rewrite.
 *   5. PREP / STAR Step Breakdown: 4 cards with circular #6366F1 step letter badges.
 *
 * Primary Use Cases:
 * 1. Immediate Post-Drill Coaching: Gives crisp executive clarity feedback and rewritten phrasing.
 * 2. Fast Practice Loop: Sticky 2-column footer offers "Pick Track" and "Retry Drill".
 */
package com.speakstreak.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.model.CoachingResult
import com.speakstreak.app.model.FillerOccurrence
import com.speakstreak.app.model.FrameworkStepFeedback
import com.speakstreak.app.model.PaceStatus
import com.speakstreak.app.model.SpeechTelemetry
import com.speakstreak.app.ui.state.CoachingUiState
import com.speakstreak.app.ui.theme.SpeakStreakTheme
import java.util.Locale

/**
 * Post-drill coaching dashboard rendering Clarity Score, Top Fix, Telemetry, Rewrite, and PREP/STAR steps.
 *
 * @param streakDays Persisted daily speaking streak count.
 * @param coachingState Sealed CoachingUiState driving Loading, Success, and Error rendering.
 * @param onBack Callback returning to DrillRecorderScreen.
 * @param onPickTrack Callback returning to TrackSelectionScreen.
 * @param onRetryDrill Callback resetting the active drill and navigating back to DrillRecorderScreen.
 * @param onRetryCoaching Callback re-invoking a failed Gemini coaching request.
 */
@Composable
fun CoachingResultScreen(
    streakDays: Int,
    coachingState: CoachingUiState,
    onBack: () -> Unit,
    onPickTrack: () -> Unit,
    onRetryDrill: () -> Unit,
    onRetryCoaching: () -> Unit,
) {
    LaunchedEffect(coachingState::class.simpleName) {
        SpeakStreakLogger.logFunctionCall(
            fn = "CoachingResultScreen",
            params = mapOf(
                "streakDays" to streakDays,
                "state" to coachingState::class.simpleName,
            ),
        )
    }

    val showIncrementedBadge = (coachingState as? CoachingUiState.Success)
        ?.streakIncrementedThisDrill == true

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            CoachingBottomCtaRow(
                onPickTrack = {
                    SpeakStreakLogger.logFunctionCall(fn = "CoachingResultScreen.onPickTrackClick")
                    onPickTrack()
                },
                onRetryDrill = {
                    SpeakStreakLogger.logFunctionCall(fn = "CoachingResultScreen.onRetryDrillClick")
                    onRetryDrill()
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
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CircularBackButton(
                            contentDesc = stringResource(R.string.cd_back_to_recorder),
                            testTag = "coaching_back_button",
                            onClick = onBack,
                        )
                        Text(
                            text = stringResource(R.string.coaching_screen_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    StreakBadgePill(
                        streakDays = streakDays,
                        showIncrementedSuffix = showIncrementedBadge,
                    )
                }

                when (coachingState) {
                    is CoachingUiState.Idle -> {
                        CoachingLoadingCard()
                    }

                    is CoachingUiState.Loading -> {
                        CoachingLoadingCard()
                        TelemetryBentoSection(telemetry = coachingState.telemetry)
                    }

                    is CoachingUiState.Error -> {
                        CoachingErrorCard(
                            errorMessage = coachingState.message,
                            onRetry = {
                                SpeakStreakLogger.logFunctionCall(fn = "CoachingResultScreen.onRetryCoachingClick")
                                onRetryCoaching()
                            },
                        )
                        TelemetryBentoSection(telemetry = coachingState.telemetry)
                    }

                    is CoachingUiState.Success -> {
                        ClarityHeroCard(result = coachingState.result)
                        TopFixCalloutCard(topFix = coachingState.result.topFix)
                        TelemetryBentoSection(telemetry = coachingState.telemetry)
                        BeforeAfterRewriteCard(
                            originalTranscript = coachingState.originalTranscript,
                            fillerOccurrences = coachingState.telemetry.fillerOccurrences,
                            rewrittenTranscript = coachingState.result.rewrittenTranscript,
                        )
                        FrameworkBreakdownSection(
                            frameworkName = coachingState.result.frameworkName,
                            steps = coachingState.result.frameworkSteps,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}

/**
 * Animated Bento loading card rendered while Gemini evaluates the transcript.
 */
@Composable
private fun CoachingLoadingCard() {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("coaching_loading_card"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(44.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeWidth = 4.dp,
            )
            Text(
                text = stringResource(R.string.coaching_loading_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.coaching_loading_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Transparent error card displaying authentic Gemini/timeout/App Check errors with a Retry CTA.
 *
 * @param errorMessage Authentic error string propagated from SpeakStreakViewModel.
 * @param onRetry Callback re-triggering GeminiCoachClient.
 */
@Composable
private fun CoachingErrorCard(
    errorMessage: String,
    onRetry: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("coaching_error_card"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = stringResource(R.string.coaching_error_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("retry_coaching_button"),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Text(
                    text = stringResource(R.string.cta_retry_coaching),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

/**
 * Hero split card showing the animated 96dp Clarity Score Canvas ring, framework badge, and verdict.
 *
 * @param result Parsed CoachingResult returned by GeminiCoachClient.
 */
@Composable
private fun ClarityHeroCard(
    result: CoachingResult,
) {
    val targetFraction = (result.clarityScore / 100f).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "clarity_ring_sweep",
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("clarity_hero_card"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .testTag("clarity_score_ring"),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 8.dp.toPx()
                    val diameter = size.minDimension - strokePx
                    val topLeft = Offset(
                        x = (size.width - diameter) / 2f,
                        y = (size.height - diameter) / 2f,
                    )
                    val arcSize = Size(diameter, diameter)

                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = primaryColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedFraction,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = result.clarityScore.toString(),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("clarity_score_value"),
                    )
                    Text(
                        text = stringResource(R.string.clarity_ring_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FrameworkBadgePill(frameworkName = result.frameworkName)
                    Text(
                        text = result.strengthTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = SpeakStreakTheme.extendedColors.success,
                    )
                }
                Text(
                    text = result.oneLineVerdict,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/**
 * Elevated callout card accented with a 4dp vertical coral-pink (#FF8AAF) bar for the Top Fix.
 *
 * @param topFix Single highest-leverage improvement from CoachingResult.
 */
@Composable
private fun TopFixCalloutCard(
    topFix: String,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("top_fix_card"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(
                        color = MaterialTheme.colorScheme.secondary,
                        shape = CircleShape,
                    ),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.top_fix_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
                Text(
                    text = topFix,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/**
 * Renders the 3-column Bento telemetry row (WPM, Fillers, Pause) plus a scrollable per-word
 * filler breakdown pill bar whenever filler words were detected on-device.
 *
 * @param telemetry On-device SpeechTelemetry computed by TelemetryEngine.
 */
@Composable
private fun TelemetryBentoSection(
    telemetry: SpeechTelemetry,
) {
    val wpmStatusText = when (telemetry.paceStatus) {
        PaceStatus.ON_TARGET -> stringResource(R.string.telemetry_wpm_target)
        PaceStatus.TOO_SLOW -> stringResource(R.string.telemetry_wpm_slow)
        PaceStatus.SLIGHTLY_FAST -> stringResource(R.string.telemetry_wpm_fast)
        PaceStatus.RUSHING -> stringResource(R.string.telemetry_wpm_rushing)
    }
    val wpmStatusColor = when (telemetry.paceStatus) {
        PaceStatus.ON_TARGET -> SpeakStreakTheme.extendedColors.success
        PaceStatus.RUSHING -> MaterialTheme.colorScheme.error
        else -> SpeakStreakTheme.extendedColors.warning
    }

    val fillerStatusText = telemetry.topFillerWord?.let { "\"$it\"" }
        ?: stringResource(R.string.telemetry_fillers_clean)
    val fillerStatusColor = if (telemetry.fillerCount == 0) {
        SpeakStreakTheme.extendedColors.success
    } else {
        SpeakStreakTheme.extendedColors.warning
    }

    val pauseFormatted = String.format(Locale.US, "%.1fs", telemetry.longestPauseSeconds)
    val pauseStatusText = if (telemetry.isPauseSteady) {
        stringResource(R.string.telemetry_pause_steady)
    } else {
        stringResource(R.string.telemetry_pause_long)
    }
    val pauseStatusColor = if (telemetry.isPauseSteady) {
        SpeakStreakTheme.extendedColors.success
    } else {
        SpeakStreakTheme.extendedColors.warning
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max)
                .testTag("telemetry_bento_row"),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TelemetryMetricTile(
                label = stringResource(R.string.telemetry_wpm_label),
                value = telemetry.wordsPerMinute.toString(),
                statusText = wpmStatusText,
                statusColor = wpmStatusColor,
                testTag = "telemetry_wpm_tile",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            TelemetryMetricTile(
                label = stringResource(R.string.telemetry_fillers_label),
                value = telemetry.fillerCount.toString(),
                statusText = fillerStatusText,
                statusColor = fillerStatusColor,
                testTag = "telemetry_fillers_tile",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            TelemetryMetricTile(
                label = stringResource(R.string.telemetry_pause_label),
                value = pauseFormatted,
                statusText = pauseStatusText,
                statusColor = pauseStatusColor,
                testTag = "telemetry_pause_tile",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }

        if (telemetry.fillerCountsByWord.isNotEmpty()) {
            FillerBreakdownRow(fillerCountsByWord = telemetry.fillerCountsByWord)
        }
    }
}

/**
 * Horizontally scrollable pill strip displaying the exact per-word filler count breakdown.
 *
 * @param fillerCountsByWord Ordered map of detected filler phrase to occurrence count.
 */
@Composable
private fun FillerBreakdownRow(
    fillerCountsByWord: Map<String, Int>,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("filler_breakdown_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        fillerCountsByWord.forEach { (word, count) ->
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Text(
                    text = stringResource(R.string.filler_breakdown_chip_format, word, count),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
    }
}

/**
 * Single telemetry Bento tile showing metric caption, tabular value, and status indicator.
 *
 * @param label Short metric heading ("WPM", "Fillers", "Pause").
 * @param value Formatted tabular metric value.
 * @param statusText Short semantic interpretation label.
 * @param statusColor Semantic accent tint for statusText.
 * @param testTag Compose UI test tag.
 * @param modifier Column weight and height modifier.
 */
@Composable
private fun TelemetryMetricTile(
    label: String,
    value: String,
    statusText: String,
    statusColor: Color,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                color = statusColor,
                maxLines = 1,
            )
        }
    }
}

/**
 * Stacked Before vs. After card highlighting detected fillers in #FF8AAF above Gemini's rewrite.
 *
 * @param originalTranscript Verbatim user transcript.
 * @param fillerOccurrences Exact FillerOccurrence spans from TelemetryEngine.
 * @param rewrittenTranscript Grounded executive rewrite returned by Gemini.
 */
@Composable
private fun BeforeAfterRewriteCard(
    originalTranscript: String,
    fillerOccurrences: List<FillerOccurrence>,
    rewrittenTranscript: String,
) {
    val highlightColor = MaterialTheme.colorScheme.secondary
    val highlightedBefore = buildHighlightedTranscript(
        transcript = originalTranscript,
        fillerOccurrences = fillerOccurrences,
        highlightColor = highlightColor,
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("before_after_card"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.before_after_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.executive_polish_badge),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.before_take_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = highlightedBefore,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.after_rewritten_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = SpeakStreakTheme.extendedColors.success,
                    )
                    Text(
                        text = "\"$rewrittenTranscript\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

/**
 * Renders the 4 ordered PREP or STAR executive coaching breakdown cards.
 *
 * @param frameworkName Framework title ("PREP" or "STAR").
 * @param steps Ordered FrameworkStepFeedback items from CoachingResult.
 */
@Composable
private fun FrameworkBreakdownSection(
    frameworkName: String,
    steps: List<FrameworkStepFeedback>,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("framework_breakdown_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.breakdown_title_format, frameworkName),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )

        steps.forEachIndexed { index, step ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("framework_step_card_$index"),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(
                                color = MaterialTheme.colorScheme.tertiary,
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = step.badge,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onTertiary,
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = step.guidance,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Sticky 2-column bottom footer offering "Pick Track" and "Retry Drill" pill buttons.
 *
 * @param onPickTrack Callback returning to TrackSelectionScreen.
 * @param onRetryDrill Callback resetting and restarting the active drill.
 */
@Composable
private fun CoachingBottomCtaRow(
    onPickTrack: () -> Unit,
    onRetryDrill: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = onPickTrack,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("pick_track_button"),
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text(
                    text = stringResource(R.string.cta_pick_track),
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            Button(
                onClick = onRetryDrill,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("retry_drill_button"),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Replay,
                    contentDescription = stringResource(R.string.cd_retry_drill),
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.cta_retry_drill),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

/**
 * Wraps the user's original transcript in quotes and highlights exact filler spans in bold #FF8AAF.
 *
 * @param transcript Verbatim user transcript.
 * @param fillerOccurrences Non-overlapping filler spans from TelemetryEngine.
 * @param highlightColor Secondary coral accent applied to filler words.
 * @return Styled AnnotatedString for the Before card.
 */
private fun buildHighlightedTranscript(
    transcript: String,
    fillerOccurrences: List<FillerOccurrence>,
    highlightColor: Color,
): AnnotatedString {
    return buildAnnotatedString {
        append("\"")
        val offset = 1
        append(transcript)
        fillerOccurrences.forEach { span ->
            val start = (span.startIndex + offset).coerceIn(offset, offset + transcript.length)
            val end = (span.endIndex + offset).coerceIn(start, offset + transcript.length)
            if (end > start) {
                addStyle(
                    style = SpanStyle(
                        color = highlightColor,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    start = start,
                    end = end,
                )
            }
        }
        append("\"")
    }
}
