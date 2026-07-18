package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

data class ChartSlice(
    val label: String,
    val value: Double,
    val color: Color
)

@Composable
fun BeautifulPieChart(
    slices: List<ChartSlice>,
    modifier: Modifier = Modifier
) {
    val total = slices.sumOf { it.value }.toFloat()
    val animatedProgress = remember { Animatable(0f) }

    LaunchedEffect(slices) {
        animatedProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 800)
        )
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(160.dp)
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (total == 0f) {
                    drawArc(
                        color = Color.LightGray.copy(alpha = 0.3f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 24.dp.toPx(), cap = StrokeCap.Round)
                    )
                    return@Canvas
                }

                var startAngle = -90f
                slices.forEach { slice ->
                    val sweepAngle = (slice.value.toFloat() / total) * 360f * animatedProgress.value
                    drawArc(
                        color = slice.color,
                        startAngle = startAngle,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        style = Stroke(width = 22.dp.toPx(), cap = StrokeCap.Round)
                    )
                    startAngle += (slice.value.toFloat() / total) * 360f
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Total",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (total > 100000) "${(total / 1000).toInt()}k" else total.toInt().toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            slices.take(5).forEach { slice ->
                Row(
                    modifier = Modifier.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .background(slice.color, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = slice.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${slice.value.toInt()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (slices.size > 5) {
                Text(
                    text = "+ ${slices.size - 5} other categories",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(start = 20.dp, top = 2.dp)
                )
            }
        }
    }
}

@Composable
fun BeautifulBarChart(
    data: List<Pair<String, Double>>,
    modifier: Modifier = Modifier,
    barColor: Color = MaterialTheme.colorScheme.primary
) {
    val maxVal = (data.maxOfOrNull { it.second } ?: 1.0).toFloat().coerceAtLeast(1f)
    val animatedProgress = remember { Animatable(0f) }

    LaunchedEffect(data) {
        animatedProgress.animateTo(1f, tween(1000))
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            val canvasWidth = size.width
            val canvasHeight = size.height
            val barSpacing = 24.dp.toPx()
            val totalBars = data.size
            if (totalBars == 0) return@Canvas

            val availableWidth = canvasWidth - (barSpacing * (totalBars + 1))
            val barWidth = availableWidth / totalBars

            // Draw baseline
            drawLine(
                color = barColor.copy(alpha = 0.2f),
                start = Offset(0f, canvasHeight),
                end = Offset(canvasWidth, canvasHeight),
                strokeWidth = 2f
            )

            data.forEachIndexed { index, pair ->
                val x = barSpacing + index * (barWidth + barSpacing)
                val barHeight = (pair.second.toFloat() / maxVal) * (canvasHeight - 40.dp.toPx()) * animatedProgress.value
                val y = canvasHeight - barHeight

                // Draw rounded bar
                drawRect(
                    color = barColor.copy(alpha = 0.15f),
                    topLeft = Offset(x, 0f),
                    size = Size(barWidth, canvasHeight),
                )

                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(barColor, barColor.copy(alpha = 0.7f))
                    ),
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            data.forEach { pair ->
                Text(
                    text = pair.first,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
            }
        }
    }
}

@Composable
fun BeautifulLineChart(
    points: List<Double>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.primary
) {
    val maxVal = (points.maxOfOrNull { it } ?: 1.0).toFloat().coerceAtLeast(1f)
    val animatedProgress = remember { Animatable(0f) }

    LaunchedEffect(points) {
        animatedProgress.animateTo(1f, tween(1200))
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            val canvasWidth = size.width
            val canvasHeight = size.height
            val totalPoints = points.size
            if (totalPoints < 2) return@Canvas

            val stepX = canvasWidth / (totalPoints - 1)
            val path = Path()
            val fillPath = Path()

            val initialX = 0f
            val initialY = canvasHeight - ((points[0].toFloat() / maxVal) * (canvasHeight - 40.dp.toPx()) * animatedProgress.value)
            path.moveTo(initialX, initialY)
            fillPath.moveTo(initialX, canvasHeight)
            fillPath.lineTo(initialX, initialY)

            for (i in 1 until totalPoints) {
                val currentX = i * stepX
                val currentY = canvasHeight - ((points[i].toFloat() / maxVal) * (canvasHeight - 40.dp.toPx()) * animatedProgress.value)

                // Smooth cubic bezier connection
                val prevX = (i - 1) * stepX
                val prevY = canvasHeight - ((points[i - 1].toFloat() / maxVal) * (canvasHeight - 40.dp.toPx()) * animatedProgress.value)

                val controlX1 = prevX + (stepX / 2f)
                val controlY1 = prevY
                val controlX2 = prevX + (stepX / 2f)
                val controlY2 = currentY

                path.cubicTo(controlX1, controlY1, controlX2, controlY2, currentX, currentY)
                fillPath.cubicTo(controlX1, controlY1, controlX2, controlY2, currentX, currentY)
            }

            val lastX = canvasWidth
            fillPath.lineTo(lastX, canvasHeight)
            fillPath.close()

            // Draw line gradient fill
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.25f), Color.Transparent),
                    startY = 0f,
                    endY = canvasHeight
                )
            )

            // Draw line
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // Draw dots at each interval
            for (i in 0 until totalPoints) {
                val currentX = i * stepX
                val currentY = canvasHeight - ((points[i].toFloat() / maxVal) * (canvasHeight - 40.dp.toPx()) * animatedProgress.value)
                drawCircle(
                    color = Color.White,
                    radius = 4.dp.toPx(),
                    center = Offset(currentX, currentY)
                )
                drawCircle(
                    color = lineColor,
                    radius = 2.5.dp.toPx(),
                    center = Offset(currentX, currentY)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            labels.forEachIndexed { index, label ->
                if (index % (labels.size / 4).coerceAtLeast(1) == 0 || index == labels.size - 1) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
