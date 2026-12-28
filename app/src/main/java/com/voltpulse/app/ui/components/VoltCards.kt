package com.voltpulse.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voltpulse.app.model.CardStyle
import com.voltpulse.app.ui.theme.LocalVoltStrings
import com.voltpulse.app.ui.theme.LocalVoltStyle
import com.voltpulse.app.ui.util.formatSampleInterval
import com.voltpulse.app.ui.util.tabularStyle

@Composable
fun VoltCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp? = null,
    contentPadding: Dp? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val style = LocalVoltStyle.current
    val colors = style.colors
    val radius = cornerRadius ?: style.cornerRadius
    val padding = contentPadding ?: style.cardPadding
    val shape = RoundedCornerShape(radius)
    val haptics = LocalHapticFeedback.current

    val clickModifier = if (onClick != null) {
        Modifier.clickable {
            if (style.hapticsEnabled) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onClick()
        }
    } else {
        Modifier
    }

    when (style.cardStyle) {
        CardStyle.HAIRLINE -> {
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .then(clickModifier),
                shape = shape,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
                shadowElevation = 0.dp,
            ) {
                Column(modifier = Modifier.padding(padding), content = content)
            }
        }

        CardStyle.ELEVATED -> {
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = if (colors.isDark) 8.dp else 6.dp,
                        shape = shape,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.45f else 0.08f),
                        spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.55f else 0.12f),
                    )
                    .clip(shape)
                    .then(clickModifier),
                shape = shape,
                color = colors.surface,
                border = BorderStroke(0.5.dp, colors.border.copy(alpha = 0.85f)),
                shadowElevation = 0.dp,
            ) {
                Column(modifier = Modifier.padding(padding), content = content)
            }
        }

        CardStyle.GLASS -> {
            val glassBorder = Brush.verticalGradient(
                colors = listOf(
                    if (colors.isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.90f),
                    colors.border.copy(alpha = 0.45f),
                ),
            )
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                colors.surfaceGlass,
                                colors.surface.copy(alpha = if (colors.isDark) 0.68f else 0.82f),
                            ),
                        ),
                    )
                    .border(width = 1.dp, brush = glassBorder, shape = shape)
                    .then(clickModifier),
            ) {
                Column(modifier = Modifier.padding(padding), content = content)
            }
        }

        CardStyle.PURE_AMOLED -> {
            val bg = if (colors.isDark) Color.Black else colors.surface
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .then(clickModifier),
                shape = shape,
                color = bg,
                border = BorderStroke(1.dp, colors.border),
                shadowElevation = 0.dp,
            ) {
                Column(modifier = Modifier.padding(padding), content = content)
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = LocalVoltStyle.current.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = TextStyle(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.15).sp,
                    color = colors.textPrimary,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        color = colors.textTertiary,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun KeyValueRow(
    label: String,
    value: String,
    valueColor: Color? = null,
    tabular: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val colors = LocalVoltStyle.current.colors
    val baseValueStyle = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = valueColor ?: colors.textPrimary,
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                color = colors.textSecondary,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = value,
            style = if (tabular) tabularStyle(baseValueStyle) else baseValueStyle,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
fun HairlineDivider(
    modifier: Modifier = Modifier,
    color: Color? = null,
) {
    val resolved = color ?: LocalVoltStyle.current.colors.border
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .height(1.dp)
            .background(resolved.copy(alpha = 0.7f)),
    )
}

@Composable
fun LivePulseBadge(
    isPaused: Boolean,
    intervalMs: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalVoltStyle.current
    val colors = style.colors
    val strings = LocalVoltStrings.current
    val haptics = LocalHapticFeedback.current
    val dotColor = if (isPaused) colors.warn else colors.accent

    val pulseAlpha = if (!isPaused && !style.reducedAnimations) {
        val transition = rememberInfiniteTransition(label = "live_pulse")
        val alpha by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.28f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "live_alpha",
        )
        alpha
    } else {
        1f
    }

    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .clip(shape)
            .background(if (isPaused) colors.warn.copy(alpha = 0.14f) else colors.accentSoft)
            .border(
                width = 1.dp,
                color = if (isPaused) colors.warn.copy(alpha = 0.35f) else colors.accent.copy(alpha = 0.30f),
                shape = shape,
            )
            .clickable {
                if (style.hapticsEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            }
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .alpha(pulseAlpha)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = if (isPaused) strings.badgePaused else "${strings.badgeLive} · ${formatSampleInterval(intervalMs)}",
            style = tabularStyle(
                TextStyle(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.4.sp,
                    color = dotColor,
                ),
            ),
            maxLines = 1,
        )
    }
}
