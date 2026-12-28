package com.voltpulse.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voltpulse.app.model.ChartStyle
import com.voltpulse.app.ui.theme.LocalVoltStrings
import com.voltpulse.app.ui.theme.LocalVoltStyle
import com.voltpulse.app.ui.util.tabularStyle
import kotlin.math.abs

@Composable
fun SparklineChart(
    values: List<Float>,
    color: Color,
    formatValue: (Double) -> String,
    modifier: Modifier = Modifier,
    minOverride: Double? = null,
    maxOverride: Double? = null,
    height: Dp = 132.dp,
    showHeader: Boolean = true,
) {
    val style = LocalVoltStyle.current
    val colors = style.colors
    val strings = LocalVoltStrings.current
    val cleanValues = values.filter { !it.isNaN() && !it.isInfinite() }

    val latest = cleanValues.lastOrNull()?.toDouble() ?: 0.0
    val rawMin = cleanValues.minOrNull()?.toDouble() ?: 0.0
    val rawMax = cleanValues.maxOrNull()?.toDouble() ?: 0.0
    val displayMin = minOverride ?: rawMin
    val displayMax = maxOverride ?: rawMax

    val pulseRadius = if (!style.reducedAnimations && cleanValues.size >= 2) {
        val transition = rememberInfiniteTransition(label = "spark_dot")
        val r by transition.animateFloat(
            initialValue = 5.5f,
            targetValue = 11f,
            animationSpec = infiniteRepeatable(
                animation = tween(1100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "dot_halo",
        )
        r
    } else {
        6f
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (showHeader) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                ChartStatChip(label = strings.chartStatMin, value = if (cleanValues.isEmpty()) "—" else formatValue(displayMin), color = colors.textSecondary)
                ChartStatChip(label = strings.chartStatNow, value = if (cleanValues.isEmpty()) "—" else formatValue(latest), color = color)
                ChartStatChip(label = strings.chartStatMax, value = if (cleanValues.isEmpty()) "—" else formatValue(displayMax), color = colors.textSecondary)
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height),
            contentAlignment = Alignment.Center,
        ) {
            if (cleanValues.size < 2) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val yMid = size.height / 2f
                    drawLine(
                        color = colors.border.copy(alpha = 0.8f),
                        start = Offset(0f, yMid),
                        end = Offset(size.width, yMid),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)),
                    )
                }
                Text(
                    text = strings.chartCollectingSamples,
                    style = TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textTertiary,
                    ),
                )
            } else {
                val range = (rawMax - rawMin).let {
                    if (abs(it) < 0.0001) {
                        val fallbackPad = if (abs(rawMax) > 0.001) abs(rawMax) * 0.25 else 1.0
                        fallbackPad * 2.0
                    } else it
                }
                val plotMin = if (abs(rawMax - rawMin) < 0.0001) rawMin - range / 2.0 else rawMin - range * 0.10
                val plotMax = if (abs(rawMax - rawMin) < 0.0001) rawMax + range / 2.0 else rawMax + range * 0.12
                val span = (plotMax - plotMin).coerceAtLeast(0.0001)
                val avg = cleanValues.average()

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val padTop = 8.dp.toPx()
                    val padBottom = 8.dp.toPx()
                    val padEnd = 6.dp.toPx()
                    val chartW = (size.width - padEnd).coerceAtLeast(1f)
                    val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)

                    // Subtle horizontal gridlines
                    val gridColor = colors.border.copy(alpha = 0.5f)
                    for (step in listOf(0.25f, 0.5f, 0.75f)) {
                        val gy = padTop + chartH * step
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, gy),
                            end = Offset(size.width, gy),
                            strokeWidth = 0.75.dp.toPx(),
                        )
                    }

                    fun yFor(value: Double): Float {
                        val norm = ((value - plotMin) / span).toFloat().coerceIn(0f, 1f)
                        return padTop + chartH * (1f - norm)
                    }

                    when (style.chartStyle) {
                        ChartStyle.GRADIENT_LINE -> {
                            val points = cleanValues.mapIndexed { idx, v ->
                                val x = (idx.toFloat() / (cleanValues.size - 1).toFloat()) * chartW
                                Offset(x, yFor(v.toDouble()))
                            }
                            val linePath = buildSmoothPath(points)
                            val fillPath = Path().apply {
                                addPath(linePath)
                                lineTo(points.last().x, size.height)
                                lineTo(points.first().x, size.height)
                                close()
                            }
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        color.copy(alpha = if (colors.isDark) 0.30f else 0.22f),
                                        color.copy(alpha = 0.0f),
                                    ),
                                    startY = padTop,
                                    endY = size.height,
                                ),
                            )
                            drawPath(
                                path = linePath,
                                color = color,
                                style = Stroke(
                                    width = 2.2.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round,
                                ),
                            )
                            val last = points.last()
                            drawCircle(
                                color = color.copy(alpha = 0.26f),
                                radius = pulseRadius.dp.toPx(),
                                center = last,
                            )
                            drawCircle(
                                color = color,
                                radius = 3.8.dp.toPx(),
                                center = last,
                            )
                            drawCircle(
                                color = colors.surface,
                                radius = 1.6.dp.toPx(),
                                center = last,
                            )
                        }

                        ChartStyle.THIN_LINE -> {
                            val avgY = yFor(avg)
                            drawLine(
                                color = color.copy(alpha = 0.38f),
                                start = Offset(0f, avgY),
                                end = Offset(chartW, avgY),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
                            )
                            val points = cleanValues.mapIndexed { idx, v ->
                                val x = (idx.toFloat() / (cleanValues.size - 1).toFloat()) * chartW
                                Offset(x, yFor(v.toDouble()))
                            }
                            val path = Path().apply {
                                moveTo(points.first().x, points.first().y)
                                for (i in 1 until points.size) {
                                    lineTo(points[i].x, points[i].y)
                                }
                            }
                            drawPath(
                                path = path,
                                color = color,
                                style = Stroke(
                                    width = 1.4.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round,
                                ),
                            )
                            val last = points.last()
                            drawCircle(
                                color = color.copy(alpha = 0.24f),
                                radius = pulseRadius.dp.toPx() * 0.85f,
                                center = last,
                            )
                            drawCircle(
                                color = color,
                                radius = 3.2.dp.toPx(),
                                center = last,
                            )
                        }

                        ChartStyle.BARS -> {
                            val count = cleanValues.size
                            val slotW = size.width / count.toFloat()
                            val barW = (slotW * 0.66f).coerceIn(2.dp.toPx(), 10.dp.toPx())
                            val baseLine = size.height - padBottom
                            cleanValues.forEachIndexed { idx, v ->
                                val top = yFor(v.toDouble()).coerceAtMost(baseLine - 2.dp.toPx())
                                val ageFraction = (idx + 1).toFloat() / count.toFloat()
                                val barAlpha = 0.30f + 0.70f * ageFraction
                                val x = idx * slotW + (slotW - barW) / 2f
                                drawRoundRect(
                                    color = color.copy(alpha = barAlpha),
                                    topLeft = Offset(x, top),
                                    size = Size(barW, (baseLine - top).coerceAtLeast(2.dp.toPx())),
                                    cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun buildSmoothPath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, points.first().y)
    for (i in 0 until points.size - 1) {
        val p0 = points[i]
        val p1 = points[i + 1]
        val midX = (p0.x + p1.x) / 2f
        path.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
    }
    return path
}

@Composable
private fun ChartStatChip(
    label: String,
    value: String,
    color: Color,
) {
    val colors = LocalVoltStyle.current.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp,
                color = colors.textTertiary,
            ),
        )
        Text(
            text = value,
            style = tabularStyle(
                TextStyle(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = color,
                ),
            ),
        )
    }
}
