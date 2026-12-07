package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AccuracyTrendPoint
import com.example.domain.PocketColor
import com.example.domain.PocketStat
import com.example.domain.RouletteConstants
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.RouletteBlack
import com.example.ui.theme.RouletteRed
import com.example.ui.theme.RouletteZeroGreen
import com.example.ui.theme.TealPrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun pocketColorFor(number: Int): Color = when (RouletteConstants.colorOf(number)) {
    PocketColor.ZERO -> RouletteZeroGreen
    PocketColor.RED -> RouletteRed
    PocketColor.BLACK -> RouletteBlack
}

@Composable
fun PocketBadge(
    number: Int,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    goldRing: Boolean = false
) {
    val bg = pocketColorFor(number)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .then(
                if (goldRing) Modifier.border(2.dp, GoldAccent, CircleShape)
                else Modifier.border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
            )
    ) {
        Text(
            text = number.toString(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = (size.value * 0.36f).sp,
                fontWeight = FontWeight.Bold
            ),
            color = Color.White
        )
    }
}

/**
 * 0-36 Frequency Bar Chart with theoretical 2.7027% reference line.
 */
@Composable
fun FrequencyBarChart(
    pocketStats: List<PocketStat>,
    modifier: Modifier = Modifier,
    height: Dp = 180.dp
) {
    val theoPct = RouletteConstants.SINGLE_POCKET_PROB * 100.0
    val maxVal = (pocketStats.maxOfOrNull { it.observedPct } ?: theoPct).coerceAtLeast(theoPct * 1.6)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        ) {
            val count = pocketStats.size.coerceAtLeast(1)
            val slotW = size.width / count
            val barW = (slotW * 0.72f).coerceAtLeast(2f)
            val usableH = size.height - 16f

            // Theoretical reference line
            val theoY = usableH - ((theoPct / maxVal).toFloat() * usableH)
            drawLine(
                color = GoldAccent,
                start = Offset(0f, theoY),
                end = Offset(size.width, theoY),
                strokeWidth = 2.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )

            pocketStats.forEachIndexed { idx, stat ->
                val ratio = (stat.observedPct / maxVal).toFloat().coerceIn(0f, 1f)
                val barH = ratio * usableH
                val left = idx * slotW + (slotW - barW) / 2f
                val top = usableH - barH
                drawRoundRect(
                    color = pocketColorFor(stat.number),
                    topLeft = Offset(left, top),
                    size = Size(barW, barH.coerceAtLeast(2f)),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("0", style = MaterialTheme.typography.labelSmall, color = labelColor)
            Text("Theoretical 1/37 = 2.70%", style = MaterialTheme.typography.labelSmall, color = GoldAccent)
            Text("36", style = MaterialTheme.typography.labelSmall, color = labelColor)
        }
    }
}

/**
 * Dual Bar Chart comparing Observed % (Teal) vs. Theoretical % (Gold).
 */
@Composable
fun DualComparisonBarChart(
    labels: List<String>,
    observedValues: List<Double>,
    theoreticalValues: List<Double>,
    modifier: Modifier = Modifier,
    height: Dp = 170.dp
) {
    val maxVal = (observedValues + theoreticalValues).maxOrNull()?.coerceAtLeast(5.0) ?: 50.0
    val secondaryColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(bottom = 6.dp)
        ) {
            LegendDot(TealPrimary, "Observed")
            LegendDot(GoldAccent, "Theoretical")
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        ) {
            val n = labels.size.coerceAtLeast(1)
            val groupW = size.width / n
            val barW = (groupW * 0.30f).coerceAtLeast(4f)
            val usableH = size.height - 12f

            for (i in 0 until n) {
                val obs = observedValues.getOrNull(i) ?: 0.0
                val theo = theoreticalValues.getOrNull(i) ?: 0.0
                val obsH = ((obs / maxVal).toFloat().coerceIn(0f, 1f)) * usableH
                val theoH = ((theo / maxVal).toFloat().coerceIn(0f, 1f)) * usableH

                val centerX = i * groupW + groupW / 2f
                drawRoundRect(
                    color = TealPrimary,
                    topLeft = Offset(centerX - barW - 2f, usableH - obsH),
                    size = Size(barW, obsH.coerceAtLeast(2f)),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = GoldAccent.copy(alpha = 0.85f),
                    topLeft = Offset(centerX + 2f, usableH - theoH),
                    size = Size(barW, theoH.coerceAtLeast(2f)),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            labels.take(8).forEach { lbl ->
                Text(
                    text = lbl.take(6),
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryColor,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * European Wheel Distribution Ring Chart using exact 37-pocket wheel order.
 */
@Composable
fun EuropeanWheelChart(
    pocketStats: List<PocketStat>,
    highlightedNumbers: Set<Int>,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 220.dp
) {
    val statMap = pocketStats.associateBy { it.number }
    val maxCount = (pocketStats.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    val trackBg = MaterialTheme.colorScheme.surfaceContainerHigh

    Box(contentAlignment = Alignment.Center, modifier = modifier.size(sizeDp)) {
        Canvas(modifier = Modifier.size(sizeDp)) {
            val radius = (size.minDimension / 2f) * 0.84f
            val center = Offset(size.width / 2f, size.height / 2f)
            val sweepDeg = 360f / 37f

            RouletteConstants.WHEEL_ORDER.forEachIndexed { idx, pocket ->
                val angleDeg = -90f + idx * sweepDeg
                val count = statMap[pocket]?.count ?: 0
                val intensity = (count.toFloat() / maxCount.toFloat()).coerceIn(0.15f, 1f)
                val baseColor = pocketColorFor(pocket)

                drawArc(
                    color = baseColor.copy(alpha = 0.35f + 0.65f * intensity),
                    startAngle = angleDeg,
                    sweepAngle = sweepDeg - 1.2f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = 24f)
                )

                if (pocket in highlightedNumbers) {
                    val rad = (angleDeg + sweepDeg / 2f) * (PI / 180.0)
                    val dotR = radius + 18f
                    drawCircle(
                        color = GoldAccent,
                        radius = 4.5f,
                        center = Offset(
                            center.x + (dotR * cos(rad)).toFloat(),
                            center.y + (dotR * sin(rad)).toFloat()
                        )
                    )
                }
            }

            drawCircle(
                color = trackBg,
                radius = radius - 18f,
                center = center,
                style = Stroke(width = 2f)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "37 POCKETS",
                style = MaterialTheme.typography.labelMedium,
                color = GoldAccent
            )
            Text(
                text = "European Wheel",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Line Chart for Accuracy Over Time or Historical Trend.
 */
@Composable
fun AccuracyTrendLineChart(
    points: List<AccuracyTrendPoint>,
    modifier: Modifier = Modifier,
    height: Dp = 150.dp
) {
    if (points.isEmpty()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Text(
                text = "Complete tests to plot accuracy over time",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val baseline = points.last().baselinePct.toFloat().coerceIn(1f, 99f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .padding(vertical = 8.dp)
    ) {
        val w = size.width
        val h = size.height
        val baseY = h - (baseline / 100f) * h
        drawLine(
            color = GoldAccent,
            start = Offset(0f, baseY),
            end = Offset(w, baseY),
            strokeWidth = 2.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
        )

        val path = Path()
        val denom = (points.size - 1).coerceAtLeast(1)
        points.forEachIndexed { idx, pt ->
            val x = (idx.toFloat() / denom) * w
            val y = h - (pt.cumulativeAccuracyPct.toFloat().coerceIn(0f, 100f) / 100f) * h
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = TealPrimary,
            style = Stroke(width = 4f, cap = StrokeCap.Round)
        )
        points.forEachIndexed { idx, pt ->
            val x = (idx.toFloat() / denom) * w
            val y = h - (pt.cumulativeAccuracyPct.toFloat().coerceIn(0f, 100f) / 100f) * h
            drawCircle(color = TealPrimary, radius = 6f, center = Offset(x, y))
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
