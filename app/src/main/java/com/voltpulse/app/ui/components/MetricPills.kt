package com.voltpulse.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voltpulse.app.model.ThermalLevel
import com.voltpulse.app.ui.theme.LocalVoltStrings
import com.voltpulse.app.ui.theme.LocalVoltStyle
import com.voltpulse.app.ui.util.tabularStyle

@Composable
fun SegmentedProgressBar(
    progress: Float,
    color: Color,
    secondaryProgress: Float = 0f,
    secondaryColor: Color = Color.Transparent,
    height: Dp = 8.dp,
    segments: Int = 20,
    modifier: Modifier = Modifier,
) {
    val style = LocalVoltStyle.current
    val colors = style.colors
    val targetPrimary = progress.coerceIn(0f, 1f)
    val targetSecondary = secondaryProgress.coerceIn(0f, 1f)

    val animPrimary by animateFloatAsState(
        targetValue = targetPrimary,
        animationSpec = if (style.reducedAnimations) tween(0) else tween(360, easing = FastOutSlowInEasing),
        label = "seg_primary",
    )
    val animSecondary by animateFloatAsState(
        targetValue = targetSecondary,
        animationSpec = if (style.reducedAnimations) tween(0) else tween(360, easing = FastOutSlowInEasing),
        label = "seg_secondary",
    )

    val trackColor = colors.surfaceAlt
    val dividerColor = colors.surface

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2)),
    ) {
        val corner = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(color = trackColor, cornerRadius = corner)

        if (animSecondary > 0.005f && secondaryColor.alpha > 0f) {
            drawRoundRect(
                color = secondaryColor,
                size = Size(size.width * animSecondary, size.height),
                cornerRadius = corner,
            )
        }
        if (animPrimary > 0.005f) {
            drawRoundRect(
                color = color,
                size = Size(size.width * animPrimary, size.height),
                cornerRadius = corner,
            )
        }
        if (segments > 1) {
            val step = size.width / segments.toFloat()
            val gapStroke = 1.5.dp.toPx()
            for (i in 1 until segments) {
                val x = step * i
                drawLine(
                    color = dividerColor.copy(alpha = 0.65f),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = gapStroke,
                )
            }
        }
    }
}

@Composable
fun ThermalBadge(
    level: ThermalLevel,
    isOverheating: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalVoltStyle.current.colors
    val strings = LocalVoltStrings.current
    val tint = when {
        isOverheating || level.severity >= ThermalLevel.SEVERE.severity -> colors.danger
        level == ThermalLevel.MODERATE || level == ThermalLevel.LIGHT -> colors.warn
        else -> colors.good
    }
    val label = if (isOverheating) strings.thermalAlertBadge else strings.thermalLevel(level)
    val shape = RoundedCornerShape(50)

    Row(
        modifier = modifier
            .clip(shape)
            .background(tint.copy(alpha = if (colors.isDark) 0.16f else 0.12f))
            .border(1.dp, tint.copy(alpha = 0.35f), shape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(tint),
        )
        Text(
            text = label,
            style = TextStyle(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = tint,
            ),
            maxLines = 1,
        )
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    subtitle: String? = null,
    accent: Color? = null,
    modifier: Modifier = Modifier,
) {
    val style = LocalVoltStyle.current
    val colors = style.colors
    val innerRadius = (style.cornerRadius - 6.dp).coerceAtLeast(10.dp)
    val shape = RoundedCornerShape(innerRadius)

    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.surfaceAlt.copy(alpha = if (colors.isDark) 0.72f else 0.85f))
            .border(0.75.dp, colors.border.copy(alpha = 0.7f), shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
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
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = tabularStyle(
                TextStyle(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accent ?: colors.textPrimary,
                ),
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = tabularStyle(
                    TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                        color = colors.textSecondary,
                    ),
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun InfoPill(
    text: String,
    color: Color? = null,
    modifier: Modifier = Modifier,
) {
    val colors = LocalVoltStyle.current.colors
    val fg = color ?: colors.textSecondary
    val bg = if (color != null) {
        color.copy(alpha = if (colors.isDark) 0.14f else 0.10f)
    } else {
        colors.surfaceAlt
    }
    val border = if (color != null) color.copy(alpha = 0.28f) else colors.border
    val shape = RoundedCornerShape(50)

    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(0.75.dp, border, shape)
            .padding(horizontal = 9.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = tabularStyle(
                TextStyle(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = fg,
                ),
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
