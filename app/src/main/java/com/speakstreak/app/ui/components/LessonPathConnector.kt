/*
 * Feature: Smooth Cubic Bezier Winding Lesson Path Connector (LessonPathConnector)
 *
 * Detailed Overview:
 * Draws continuous, fluid S-curve paths between consecutive lesson nodes on HomePathScreen using
 * Jetpack Compose Canvas cubic Bezier geometry (Path.cubicTo) with rounded stroke caps
 * (Stroke(width = 6.dp, cap = StrokeCap.Round)). Replaces cramped dashed lines with generous
 * vertical breathing room so each curve originates cleanly below node N's subtitle and arrives
 * vertically centered above node N+1 without ever colliding with labels or floating pills:
 * - Upcoming segments render in soft muted structural track color (#2B3E47 dark / #E5E5E5 light).
 * - Completed segments animate a smooth progressive fill in signature Feather Green (#58CC02) via
 *   animateFloatAsState(tween(600, FastOutSlowInEasing)) and PathMeasure.getSegment(...), topped
 *   with a subtle inner specular highlight stroke.
 *
 * Primary Use Cases:
 * 1. Winding 4-Node Path Flow: Connects Center -> Left -> Right -> Center nodes gracefully.
 * 2. Animated Completion Feedback: Fills segment N -> N+1 in Feather Green when Lesson N finishes.
 */
package com.speakstreak.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.ui.theme.SpeakStreakTheme

/**
 * Renders a smooth vertical-tangent cubic Bezier S-curve connector between two winding path nodes,
 * padded with generous clear vertical spacing above and below the stroke.
 *
 * @param segmentIndex Zero-based connector index (0..2) for deterministic logging and testTags.
 * @param fromOffsetDp Horizontal center offset (dp) of upper node N.
 * @param toOffsetDp Horizontal center offset (dp) of lower node N+1.
 * @param isCompleted True when upper node N is completed, animating Feather Green (#58CC02) fill.
 * @param modifier Optional outer Modifier.
 */
@Composable
fun LessonPathConnector(
    segmentIndex: Int,
    fromOffsetDp: Dp,
    toOffsetDp: Dp,
    isCompleted: Boolean,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(segmentIndex, isCompleted) {
        SpeakStreakLogger.logFunctionCall(
            fn = "LessonPathConnector",
            params = mapOf(
                "segmentIndex" to segmentIndex,
                "isCompleted" to isCompleted,
            ),
        )
    }

    val ext = SpeakStreakTheme.extendedColors
    val fillFraction by animateFloatAsState(
        targetValue = if (isCompleted) 1f else 0f,
        animationSpec = tween(
            durationMillis = AppConfig.PROGRESS_ANIM_DURATION_MS,
            easing = FastOutSlowInEasing,
        ),
        label = "bezier_segment_fill_$segmentIndex",
    )

    val trackColor: Color = ext.cardLip
    val activeGreen: Color = ext.featherGreen

    Spacer(modifier = Modifier.height(10.dp))

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(AppConfig.PATH_CONNECTOR_HEIGHT_DP.dp)
            .testTag("lesson_path_connector_$segmentIndex"),
    ) {
        val strokePx = AppConfig.PATH_CONNECTOR_STROKE_DP.dp.toPx()
        val verticalInset = strokePx * 0.65f
        val centerX = size.width * 0.5f
        val startX = centerX + fromOffsetDp.toPx()
        val endX = centerX + toOffsetDp.toPx()
        val startY = verticalInset
        val endY = size.height - verticalInset
        val midY = (startY + endY) * 0.5f

        val fullCurve = Path().apply {
            moveTo(startX, startY)
            cubicTo(
                startX,
                midY + (endY - startY) * 0.08f,
                endX,
                midY - (endY - startY) * 0.08f,
                endX,
                endY,
            )
        }

        // 1. Base muted upcoming track (#2B3E47 dark / #E5E5E5 light)
        drawPath(
            path = fullCurve,
            color = trackColor,
            style = Stroke(width = strokePx, cap = StrokeCap.Round),
        )

        // 2. Animated Feather Green (#58CC02) progress fill along exact Bezier arc length
        if (fillFraction > 0.01f) {
            val pathMeasure = PathMeasure()
            pathMeasure.setPath(fullCurve, false)
            val activeSegment = Path()
            pathMeasure.getSegment(
                startDistance = 0f,
                stopDistance = pathMeasure.length * fillFraction,
                destination = activeSegment,
                startWithMoveTo = true,
            )
            drawPath(
                path = activeSegment,
                color = activeGreen,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            // Subtle glossy top sheen inside active green trail
            drawPath(
                path = activeSegment,
                color = Color.White.copy(alpha = 0.25f),
                style = Stroke(width = strokePx * 0.30f, cap = StrokeCap.Round),
            )
        }
    }

    Spacer(modifier = Modifier.height(12.dp))
}
