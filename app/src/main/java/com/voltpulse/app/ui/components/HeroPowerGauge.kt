package com.voltpulse.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voltpulse.app.model.AppLanguage
import com.voltpulse.app.model.CurrentUnit
import com.voltpulse.app.model.HeroGaugeStyle
import com.voltpulse.app.model.PowerMetrics
import com.voltpulse.app.model.TempUnit
import com.voltpulse.app.ui.theme.LocalVoltStrings
import com.voltpulse.app.ui.theme.LocalVoltStyle
import com.voltpulse.app.ui.theme.SpanishStrings
import com.voltpulse.app.ui.theme.VoltIcons
import com.voltpulse.app.ui.util.formatCurrent
import com.voltpulse.app.ui.util.formatEta
import com.voltpulse.app.ui.util.formatTemp
import com.voltpulse.app.ui.util.formatVoltage
import com.voltpulse.app.ui.util.formatWatts
import com.voltpulse.app.ui.util.tabularStyle
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HeroPowerGauge(
    power: PowerMetrics,
    tempUnit: TempUnit,
    currentUnit: CurrentUnit,
    etaTargetPct: Int,
    language: AppLanguage? = null,
    modifier: Modifier = Modifier,
) {
    val style = LocalVoltStyle.current
    val colors = style.colors
    val strings = LocalVoltStrings.current
    val resolvedLanguage = language ?: if (strings === SpanishStrings) AppLanguage.SPANISH else AppLanguage.ENGLISH

    val watts = if (abs(power.wattsSmoothed) >= 0.05) power.wattsSmoothed else power.wattsInstant
    val currentMa = if (abs(power.currentMaSmoothed) >= 0.5) power.currentMaSmoothed else power.currentMaInstant
    val levelFraction = (power.levelPct / 100f).coerceIn(0f, 1f)

    val animatedProgress by animateFloatAsState(
        targetValue = levelFraction,
        animationSpec = if (style.reducedAnimations) tween(0) else tween(550, easing = FastOutSlowInEasing),
        label = "hero_level_progress",
    )

    val pulseGlow = if (power.isCharging && !power.isFull && !style.reducedAnimations) {
        val transition = rememberInfiniteTransition(label = "hero_tip_glow")
        val value by transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.9f,
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "glow_alpha",
        )
        value
    } else {
        0.55f
    }

    val targetPct = if (power.etaTargetPct > 0) power.etaTargetPct else etaTargetPct
    val etaText = formatEta(
        etaSeconds = power.etaSeconds,
        isCharging = power.isCharging,
        isFull = power.isFull,
        targetPct = targetPct,
        language = resolvedLanguage,
    )

    VoltCard(modifier = modifier) {
        when (style.heroGaugeStyle) {
            HeroGaugeStyle.RADIAL_RING -> {
                RadialRingHero(
                    levelPct = power.levelPct,
                    progress = animatedProgress,
                    wattsText = formatWatts(watts),
                    tierLabel = strings.chargeTier(power.chargeTier),
                    isCharging = power.isCharging,
                    glowAlpha = pulseGlow,
                )
            }

            HeroGaugeStyle.SPEEDOMETER_ARC -> {
                SpeedometerHero(
                    levelPct = power.levelPct,
                    progress = animatedProgress,
                    wattsText = formatWatts(watts),
                    tierLabel = strings.chargeTier(power.chargeTier),
                    isCharging = power.isCharging,
                    glowAlpha = pulseGlow,
                )
            }

            HeroGaugeStyle.MINIMAL_BAR -> {
                MinimalBarHero(
                    levelPct = power.levelPct,
                    progress = animatedProgress,
                    wattsText = formatWatts(watts),
                    tierLabel = strings.chargeTier(power.chargeTier),
                    isCharging = power.isCharging,
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.border.copy(alpha = 0.7f)),
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 3-column stat strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HeroStatColumn(
                label = strings.labelCurrent,
                value = formatCurrent(currentMa, currentUnit, showSign = true),
                valueColor = if (power.isCharging) colors.accent else colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(32.dp)
                    .background(colors.border.copy(alpha = 0.7f)),
            )
            HeroStatColumn(
                label = strings.labelVoltage,
                value = formatVoltage(power.voltageVolts),
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(32.dp)
                    .background(colors.border.copy(alpha = 0.7f)),
            )
            HeroStatColumn(
                label = strings.labelTemp,
                value = formatTemp(power.temperatureC, tempUnit),
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // ETA footer pill
        val footerShape = RoundedCornerShape(14.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(footerShape)
                .background(colors.surfaceAlt.copy(alpha = if (colors.isDark) 0.75f else 0.9f))
                .border(0.75.dp, colors.border.copy(alpha = 0.75f), footerShape)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = if (power.isCharging) VoltIcons.Bolt else VoltIcons.Battery,
                    contentDescription = null,
                    tint = if (power.isCharging) colors.accent else colors.textSecondary,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = etaText,
                    style = tabularStyle(
                        TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textPrimary,
                        ),
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = strings.plugSource(power.plugSource),
                style = TextStyle(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textTertiary,
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun RadialRingHero(
    levelPct: Int,
    progress: Float,
    wattsText: String,
    tierLabel: String,
    isCharging: Boolean,
    glowAlpha: Float,
) {
    val colors = LocalVoltStyle.current.colors
    val accent = colors.accent

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.size(214.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 12.dp.toPx()
                val pad = strokeWidth / 2f + 10.dp.toPx()
                val diameter = size.minDimension - pad * 2f
                val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                val arcSize = Size(diameter, diameter)
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = diameter / 2f

                // Outer subtle hairline ring
                drawCircle(
                    color = colors.border.copy(alpha = 0.45f),
                    radius = radius + strokeWidth / 2f + 6.dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )

                // Base track
                drawArc(
                    color = colors.surfaceAlt,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )

                // Subtle 4 cardinal ticks on track
                for (deg in listOf(0f, 90f, 180f, 270f)) {
                    val rad = Math.toRadians(deg.toDouble())
                    val dotPos = Offset(
                        x = center.x + (radius + strokeWidth / 2f + 6.dp.toPx()) * cos(rad).toFloat(),
                        y = center.y + (radius + strokeWidth / 2f + 6.dp.toPx()) * sin(rad).toFloat(),
                    )
                    drawCircle(
                        color = colors.textTertiary.copy(alpha = 0.45f),
                        radius = 1.8.dp.toPx(),
                        center = dotPos,
                    )
                }

                // Active sweep arc
                val sweep = (progress * 360f).coerceIn(0f, 360f)
                if (sweep > 0.5f) {
                    val arcBrush = Brush.sweepGradient(
                        0.0f to accent.copy(alpha = 0.72f),
                        0.5f to accent,
                        1.0f to accent.copy(alpha = 0.85f),
                        center = center,
                    )
                    drawArc(
                        brush = arcBrush,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )

                    val tipRad = Math.toRadians((-90f + sweep).toDouble())
                    val tip = Offset(
                        x = center.x + radius * cos(tipRad).toFloat(),
                        y = center.y + radius * sin(tipRad).toFloat(),
                    )
                    if (isCharging) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accent.copy(alpha = glowAlpha * 0.65f),
                                    Color.Transparent,
                                ),
                                center = tip,
                                radius = 16.dp.toPx(),
                            ),
                            radius = 16.dp.toPx(),
                            center = tip,
                        )
                    }
                    drawCircle(
                        color = Color.White.copy(alpha = if (colors.isDark) 0.92f else 0.98f),
                        radius = 3.2.dp.toPx(),
                        center = tip,
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "$levelPct%",
                    style = tabularStyle(
                        TextStyle(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textSecondary,
                        ),
                    ),
                )
                Text(
                    text = wattsText,
                    style = tabularStyle(
                        TextStyle(
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1.0).sp,
                            color = colors.textPrimary,
                        ),
                    ),
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (isCharging) colors.accentSoft else colors.surfaceAlt)
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (isCharging) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(accent),
                        )
                    }
                    Text(
                        text = tierLabel,
                        style = TextStyle(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isCharging) accent else colors.textSecondary,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun SpeedometerHero(
    levelPct: Int,
    progress: Float,
    wattsText: String,
    tierLabel: String,
    isCharging: Boolean,
    glowAlpha: Float,
) {
    val colors = LocalVoltStyle.current.colors
    val accent = colors.accent

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(240.dp)
                .height(188.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val startAngle = 150f
                val totalSweep = 240f
                val strokeWidth = 11.dp.toPx()
                val arcDiameter = size.minDimension * 1.04f
                val radius = arcDiameter / 2f
                val center = Offset(size.width / 2f, size.height * 0.56f)
                val topLeft = Offset(center.x - radius, center.y - radius)
                val arcSize = Size(arcDiameter, arcDiameter)

                // Precision ticks around outer perimeter
                val tickCount = 24
                val outerR = radius + 12.dp.toPx()
                for (i in 0..tickCount) {
                    val fraction = i / tickCount.toFloat()
                    val angle = startAngle + totalSweep * fraction
                    val rad = Math.toRadians(angle.toDouble())
                    val isMajor = i % 6 == 0
                    val innerR = outerR - if (isMajor) 7.dp.toPx() else 3.5.dp.toPx()
                    val active = fraction <= progress
                    drawLine(
                        color = if (active) accent.copy(alpha = 0.85f) else colors.textTertiary.copy(alpha = 0.35f),
                        start = Offset(center.x + innerR * cos(rad).toFloat(), center.y + innerR * sin(rad).toFloat()),
                        end = Offset(center.x + outerR * cos(rad).toFloat(), center.y + outerR * sin(rad).toFloat()),
                        strokeWidth = if (isMajor) 2.dp.toPx() else 1.2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }

                // Track
                drawArc(
                    color = colors.surfaceAlt,
                    startAngle = startAngle,
                    sweepAngle = totalSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )

                // Value sweep
                val sweep = (progress * totalSweep).coerceIn(0f, totalSweep)
                if (sweep > 0.5f) {
                    drawArc(
                        color = accent,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                    val tipRad = Math.toRadians((startAngle + sweep).toDouble())
                    val tip = Offset(center.x + radius * cos(tipRad).toFloat(), center.y + radius * sin(tipRad).toFloat())
                    if (isCharging) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(accent.copy(alpha = glowAlpha * 0.6f), Color.Transparent),
                                center = tip,
                                radius = 15.dp.toPx(),
                            ),
                            radius = 15.dp.toPx(),
                            center = tip,
                        )
                    }
                    drawCircle(
                        color = Color.White,
                        radius = 3.dp.toPx(),
                        center = tip,
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.padding(top = 18.dp),
            ) {
                Text(
                    text = wattsText,
                    style = tabularStyle(
                        TextStyle(
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1.0).sp,
                            color = colors.textPrimary,
                        ),
                    ),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    InfoPill(text = "$levelPct%", color = accent)
                    Text(
                        text = tierLabel,
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textSecondary,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun MinimalBarHero(
    levelPct: Int,
    progress: Float,
    wattsText: String,
    tierLabel: String,
    isCharging: Boolean,
) {
    val colors = LocalVoltStyle.current.colors
    val strings = LocalVoltStrings.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                InfoPill(
                    text = tierLabel,
                    color = if (isCharging) colors.accent else null,
                )
                Text(
                    text = wattsText,
                    style = tabularStyle(
                        TextStyle(
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1.3).sp,
                            color = colors.textPrimary,
                        ),
                    ),
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = strings.labelBattery,
                    style = TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textTertiary,
                    ),
                )
                Text(
                    text = "$levelPct%",
                    style = tabularStyle(
                        TextStyle(
                            fontSize = 28.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accent,
                        ),
                    ),
                )
            }
        }
        SegmentedProgressBar(
            progress = progress,
            color = colors.accent,
            height = 10.dp,
            segments = 20,
        )
    }
}

@Composable
private fun HeroStatColumn(
    label: String,
    value: String,
    valueColor: Color? = null,
    modifier: Modifier = Modifier,
) {
    val colors = LocalVoltStyle.current.colors
    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textTertiary,
            ),
            maxLines = 1,
        )
        Text(
            text = value,
            style = tabularStyle(
                TextStyle(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = valueColor ?: colors.textPrimary,
                ),
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
