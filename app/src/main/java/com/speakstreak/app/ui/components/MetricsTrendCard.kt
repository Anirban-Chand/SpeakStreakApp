package com.speakstreak.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.speakstreak.app.model.SessionMetricPoint
import com.speakstreak.app.ui.theme.IbmPlexMono
import com.speakstreak.app.ui.theme.SpatialGlassCard
import com.speakstreak.app.ui.theme.SpeakStreakTheme
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

enum class TrendMetric(val label: String) {
    WPM("WPM"),
    FILLERS("Fillers"),
    PAUSES("Long Pauses"),
    CLARITY("Clarity"),
}

/**
 * Compact Compose Canvas progress chart visualizing the last 10 voice reps across WPM
 * (with 120-150 WPM target band), Fillers Count, Long Pauses, and Clarity Score.
 */
@Composable
fun MetricsTrendCard(
    history: List<SessionMetricPoint>,
    modifier: Modifier = Modifier,
) {
    val spatial = SpeakStreakTheme.spatial
    val ext = SpeakStreakTheme.extendedColors
    var selectedMetric by rememberSaveable { mutableStateOf(TrendMetric.CLARITY) }
    val recentPoints = history.takeLast(10)

    SpatialGlassCard(
        contentPadding = PaddingValues(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("metrics_trend_card"),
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
                    imageVector = Icons.Filled.ShowChart,
                    contentDescription = null,
                    tint = ext.featherGreen,
                    modifier = Modifier.size(20.dp),
                )
                Column {
                    Text(
                        text = "Progress",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (recentPoints.size < 2) {
                            "${recentPoints.size}/2 reps recorded"
                        } else {
                            "Last ${recentPoints.size} reps"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (recentPoints.size >= 2) {
                DeltaPill(
                    metric = selectedMetric,
                    previous = recentPoints[recentPoints.lastIndex - 1],
                    current = recentPoints.last(),
                )
            }
        }

        if (recentPoints.size < 2) {
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ext.surfaceElevated)
                    .padding(14.dp),
            ) {
                Text(
                    text = if (recentPoints.isEmpty()) {
                        "Complete your first 60s Voice Drill to start tracking WPM, fillers, pauses, and clarity trends."
                    } else {
                        "1 rep logged! Complete one more Voice Drill to unlock your interactive trend graph."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@SpatialGlassCard
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            TrendMetric.entries.forEach { metric ->
                val selected = metric == selectedMetric
                FilterChip(
                    selected = selected,
                    onClick = { selectedMetric = metric },
                    label = {
                        Text(
                            text = metric.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ext.featherGreen.copy(alpha = 0.18f),
                        selectedLabelColor = ext.featherGreen,
                        containerColor = ext.surfaceElevated,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = ext.cardLip,
                        selectedBorderColor = ext.featherGreen,
                    ),
                    modifier = Modifier.testTag("trend_chip_${metric.name}"),
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        val values = recentPoints.map { pointValue(it, selectedMetric) }
        val (axisMin, axisMax) = resolveAxisBounds(selectedMetric, values)
        val lineColor = when (selectedMetric) {
            TrendMetric.WPM -> spatial.emeraldHighlight
            TrendMetric.FILLERS -> ext.streakOrange
            TrendMetric.PAUSES -> ext.masteryPurple
            TrendMetric.CLARITY -> spatial.emerald
        }
        val gridColor = spatial.borderTop
        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .width(40.dp)
                    .fillMaxHeight()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    text = formatAxisTick(selectedMetric, axisMax),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = IbmPlexMono,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = formatAxisTick(selectedMetric, (axisMin + axisMax) / 2f),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = IbmPlexMono,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = formatAxisTick(selectedMetric, axisMin),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = IbmPlexMono,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(vertical = 10.dp, horizontal = 6.dp)
                    .testTag("metrics_trend_canvas"),
            ) {
                val width = size.width
                val height = size.height
                val span = (axisMax - axisMin).coerceAtLeast(1f)

                fun yFor(value: Float): Float {
                    val fraction = ((value - axisMin) / span).coerceIn(0f, 1f)
                    return height - (fraction * height)
                }

                // Target 120-150 WPM shaded band
                if (selectedMetric == TrendMetric.WPM) {
                    val topY = yFor(150f)
                    val bottomY = yFor(120f)
                    drawRect(
                        color = ext.featherGreen.copy(alpha = 0.14f),
                        topLeft = Offset(0f, topY),
                        size = Size(width, (bottomY - topY).coerceAtLeast(2f)),
                    )
                }

                // Soft dashed horizontal reference gridlines
                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val y = height * frac
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(width, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dashEffect,
                    )
                }

                val coords = values.mapIndexed { index, value ->
                    val x = if (values.size == 1) {
                        width / 2f
                    } else {
                        (index.toFloat() / (values.size - 1).toFloat()) * width
                    }
                    Offset(x, yFor(value))
                }

                val linePath = Path().apply {
                    coords.forEachIndexed { idx, pt ->
                        if (idx == 0) {
                            moveTo(pt.x, pt.y)
                        } else {
                            val prev = coords[idx - 1]
                            val midX = (prev.x + pt.x) / 2f
                            cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                        }
                    }
                }

                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, height)
                    lineTo(coords.first().x, height)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            spatial.emerald.copy(alpha = 0.30f),
                            lineColor.copy(alpha = 0.12f),
                            Color.Transparent,
                        ),
                        startY = 0f,
                        endY = height,
                    ),
                )

                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(
                        width = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )

                coords.forEachIndexed { idx, pt ->
                    val isLatest = idx == coords.lastIndex
                    // Subtle glowing node halo
                    drawCircle(
                        color = lineColor.copy(alpha = if (isLatest) 0.36f else 0.20f),
                        radius = if (isLatest) 11.dp.toPx() else 7.5.dp.toPx(),
                        center = pt,
                    )
                    drawCircle(
                        color = spatial.canvas,
                        radius = if (isLatest) 6.dp.toPx() else 4.5.dp.toPx(),
                        center = pt,
                    )
                    drawCircle(
                        color = lineColor,
                        radius = if (isLatest) 4.2.dp.toPx() else 3.dp.toPx(),
                        center = pt,
                    )
                }
            }
        }

        // X-axis rep labels + WPM target caption
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 48.dp, end = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Rep 1",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = IbmPlexMono),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (selectedMetric == TrendMetric.WPM) {
                Text(
                    text = "Green band: 120\u2013150 WPM",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = ext.featherGreen,
                )
            }
            Text(
                text = "Rep ${recentPoints.size}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = IbmPlexMono),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DeltaPill(
    metric: TrendMetric,
    previous: SessionMetricPoint,
    current: SessionMetricPoint,
) {
    val ext = SpeakStreakTheme.extendedColors

    val (label, tint) = when (metric) {
        TrendMetric.FILLERS -> {
            val deltaInt = current.fillerCount - previous.fillerCount
            val text = "${if (deltaInt > 0) "+" else ""}$deltaInt fillers"
            val color = when {
                deltaInt < 0 -> ext.featherGreen
                deltaInt > 0 -> ext.coralRed
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            text to color
        }

        TrendMetric.PAUSES -> {
            val deltaSec = current.longestPauseSeconds - previous.longestPauseSeconds
            val sign = if (deltaSec > 0.05) "+" else if (deltaSec < -0.05) "-" else ""
            val text = String.format(Locale.US, "%s%.1fs pause", sign, abs(deltaSec))
            val color = when {
                deltaSec < -0.05 -> ext.featherGreen
                deltaSec > 0.05 -> ext.coralRed
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            text to color
        }

        TrendMetric.CLARITY -> {
            val deltaInt = current.clarityScore - previous.clarityScore
            val text = "${if (deltaInt > 0) "+" else ""}$deltaInt clarity"
            val color = when {
                deltaInt > 0 -> ext.featherGreen
                deltaInt < 0 -> ext.coralRed
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            text to color
        }

        TrendMetric.WPM -> {
            val deltaInt = current.wpm - previous.wpm
            val text = "${if (deltaInt > 0) "+" else ""}$deltaInt WPM"
            val inBand = current.wpm in 120..150
            val color = if (inBand) ext.featherGreen else ext.skyBlue
            text to color
        }
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(tint.copy(alpha = 0.16f))
            .border(1.dp, tint.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag("trend_delta_pill"),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = IbmPlexMono,
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum",
            ),
            color = tint,
        )
    }
}

private fun pointValue(point: SessionMetricPoint, metric: TrendMetric): Float = when (metric) {
    TrendMetric.WPM -> point.wpm.toFloat()
    TrendMetric.FILLERS -> point.fillerCount.toFloat()
    TrendMetric.PAUSES -> point.longestPauseSeconds.toFloat()
    TrendMetric.CLARITY -> point.clarityScore.toFloat()
}

private fun resolveAxisBounds(metric: TrendMetric, values: List<Float>): Pair<Float, Float> {
    val rawMin = values.minOrNull() ?: 0f
    val rawMax = values.maxOrNull() ?: 10f
    return when (metric) {
        TrendMetric.CLARITY -> 0f to 100f
        TrendMetric.WPM -> {
            val low = min(100f, (rawMin - 15f).coerceAtLeast(0f))
            val high = max(170f, rawMax + 15f)
            low to high
        }
        TrendMetric.FILLERS -> {
            val high = max(5f, rawMax + 1f)
            0f to high
        }
        TrendMetric.PAUSES -> {
            val high = max(3f, rawMax + 0.5f)
            0f to high
        }
    }
}

private fun formatAxisTick(metric: TrendMetric, value: Float): String = when (metric) {
    TrendMetric.PAUSES -> String.format(Locale.US, "%.1fs", value)
    else -> value.toInt().toString()
}
