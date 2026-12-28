package com.voltpulse.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voltpulse.app.model.CurrentUnit
import com.voltpulse.app.model.DashboardModule
import com.voltpulse.app.model.TempUnit
import com.voltpulse.app.model.UserPreferences
import com.voltpulse.app.model.VoltSnapshot
import com.voltpulse.app.ui.components.HairlineDivider
import com.voltpulse.app.ui.components.HeroPowerGauge
import com.voltpulse.app.ui.components.InfoPill
import com.voltpulse.app.ui.components.KeyValueRow
import com.voltpulse.app.ui.components.SectionHeader
import com.voltpulse.app.ui.components.SegmentedProgressBar
import com.voltpulse.app.ui.components.SparklineChart
import com.voltpulse.app.ui.components.StatTile
import com.voltpulse.app.ui.components.ThermalBadge
import com.voltpulse.app.ui.components.VoltCard
import com.voltpulse.app.ui.theme.LocalVoltStrings
import com.voltpulse.app.ui.theme.LocalVoltStyle
import com.voltpulse.app.ui.theme.VoltIcons
import com.voltpulse.app.ui.util.formatCurrent
import com.voltpulse.app.ui.util.formatDuration
import com.voltpulse.app.ui.util.formatTemp
import com.voltpulse.app.ui.util.formatVoltage
import com.voltpulse.app.ui.util.formatWatts
import com.voltpulse.app.ui.util.tabularStyle
import java.util.Locale
import kotlin.math.abs

private enum class EnergyChartMetric {
    WATTS,
    CURRENT,
    TEMP,
}

@Composable
fun EnergyScreen(
    snapshot: VoltSnapshot,
    prefs: UserPreferences,
    onResetSession: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalVoltStyle.current
    val visibleModules = prefs.energyModuleOrder
        .distinct()
        .filter { it !in prefs.hiddenModules }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(style.sectionGap),
    ) {
        item(key = "hero_gauge") {
            HeroPowerGauge(
                power = snapshot.power,
                tempUnit = prefs.tempUnit,
                currentUnit = prefs.currentUnit,
                etaTargetPct = prefs.etaTargetPercent,
                language = prefs.language,
            )
        }

        items(items = visibleModules, key = { it.id }) { module ->
            when (module) {
                DashboardModule.POWER_SPARKLINE -> PowerSparklineCard(
                    snapshot = snapshot,
                    tempUnit = prefs.tempUnit,
                    currentUnit = prefs.currentUnit,
                )

                DashboardModule.THERMAL_CARD -> ThermalCard(
                    snapshot = snapshot,
                    tempUnit = prefs.tempUnit,
                    alertThresholdC = prefs.tempAlertThresholdC,
                )

                DashboardModule.CHARGER_SPECS -> ChargerSpecsCard(
                    snapshot = snapshot,
                )

                DashboardModule.SESSION_SUMMARY -> SessionSummaryCard(
                    snapshot = snapshot,
                    tempUnit = prefs.tempUnit,
                    onResetSession = onResetSession,
                )

                else -> Unit
            }
        }
    }
}

@Composable
private fun PowerSparklineCard(
    snapshot: VoltSnapshot,
    tempUnit: TempUnit,
    currentUnit: CurrentUnit,
) {
    val style = LocalVoltStyle.current
    val colors = style.colors
    val strings = LocalVoltStrings.current
    val haptics = LocalHapticFeedback.current
    var selected by rememberSaveable { mutableStateOf(EnergyChartMetric.WATTS) }

    VoltCard {
        SectionHeader(
            title = strings.energyTrendTitle,
            subtitle = strings.energyTrendSubtitle,
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surfaceAlt)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            EnergyChartMetric.entries.forEach { metric ->
                val isSelected = selected == metric
                val metricLabel = when (metric) {
                    EnergyChartMetric.WATTS -> strings.energyTabWatts
                    EnergyChartMetric.CURRENT -> strings.energyTabCurrent
                    EnergyChartMetric.TEMP -> strings.energyTabTemp
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (isSelected) colors.surface else Color.Transparent)
                        .border(
                            width = if (isSelected) 0.75.dp else 0.dp,
                            color = if (isSelected) colors.border else Color.Transparent,
                            shape = RoundedCornerShape(9.dp),
                        )
                        .clickable {
                            if (style.hapticsEnabled && !isSelected) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            selected = metric
                        }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = metricLabel,
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) colors.accent else colors.textSecondary,
                        ),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (selected) {
            EnergyChartMetric.WATTS -> SparklineChart(
                values = snapshot.history.watts,
                color = colors.accent,
                minOverride = if (snapshot.history.watts.isNotEmpty()) snapshot.history.wattsMin else null,
                maxOverride = if (snapshot.history.watts.isNotEmpty()) snapshot.history.wattsMax else null,
                formatValue = { formatWatts(it) },
            )

            EnergyChartMetric.CURRENT -> SparklineChart(
                values = snapshot.history.currentMa,
                color = colors.accent,
                formatValue = { formatCurrent(it, currentUnit, showSign = false) },
            )

            EnergyChartMetric.TEMP -> {
                val tempColor = if (snapshot.thermal.isOverheatingAlert) colors.danger else colors.warn
                SparklineChart(
                    values = snapshot.history.tempC,
                    color = tempColor,
                    minOverride = if (snapshot.history.tempC.isNotEmpty()) snapshot.history.tempMin else null,
                    maxOverride = if (snapshot.history.tempC.isNotEmpty()) snapshot.history.tempMax else null,
                    formatValue = { formatTemp(it, tempUnit) },
                )
            }
        }
    }
}

@Composable
private fun ThermalCard(
    snapshot: VoltSnapshot,
    tempUnit: TempUnit,
    alertThresholdC: Int,
) {
    val colors = LocalVoltStyle.current.colors
    val strings = LocalVoltStrings.current
    val thermal = snapshot.thermal
    val tempC = if (thermal.batteryTempC > 0.0) thermal.batteryTempC else snapshot.power.temperatureC
    val tempTint = when {
        thermal.isOverheatingAlert || tempC >= alertThresholdC -> colors.danger
        tempC >= alertThresholdC - 4 -> colors.warn
        else -> colors.good
    }

    VoltCard {
        SectionHeader(
            title = strings.thermalTitle,
            trailing = {
                ThermalBadge(
                    level = thermal.thermalLevel,
                    isOverheating = thermal.isOverheatingAlert,
                )
            },
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = VoltIcons.Thermometer,
                    contentDescription = null,
                    tint = tempTint,
                    modifier = Modifier.size(24.dp),
                )
                Text(
                    text = formatTemp(tempC, tempUnit),
                    style = tabularStyle(
                        TextStyle(
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.8).sp,
                            color = colors.textPrimary,
                        ),
                    ),
                )
            }
            Text(
                text = "${strings.thermalAlertPrefix} ${formatTemp(alertThresholdC.toDouble(), tempUnit)}",
                style = tabularStyle(
                    TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textTertiary,
                    ),
                ),
            )
        }

        if (thermal.isOverheatingAlert) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.danger.copy(alpha = 0.14f))
                    .border(1.dp, colors.danger.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(colors.danger),
                )
                Text(
                    text = strings.thermalOverheatBanner,
                    style = TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.danger,
                    ),
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Temperature band bar (20°C - 50°C)
        val normTemp = ((tempC - 20.0) / 30.0).toFloat().coerceIn(0f, 1f)
        val thresholdNorm = ((alertThresholdC - 20.0) / 30.0).toFloat().coerceIn(0f, 1f)
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp),
            ) {
                val trackH = 7.dp.toPx()
                val top = (size.height - trackH) / 2f
                val corner = CornerRadius(trackH / 2f, trackH / 2f)
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(colors.good, colors.warn, colors.danger),
                    ),
                    topLeft = Offset(0f, top),
                    size = Size(size.width, trackH),
                    cornerRadius = corner,
                    alpha = if (colors.isDark) 0.78f else 0.85f,
                )
                // Threshold marker tick
                val tx = size.width * thresholdNorm
                drawLine(
                    color = colors.textPrimary.copy(alpha = 0.45f),
                    start = Offset(tx, 0f),
                    end = Offset(tx, size.height),
                    strokeWidth = 1.5.dp.toPx(),
                )
                // Current temperature knob
                val cx = (size.width * normTemp).coerceIn(5.dp.toPx(), size.width - 5.dp.toPx())
                drawCircle(color = colors.surface, radius = 6.dp.toPx(), center = Offset(cx, size.height / 2f))
                drawCircle(color = tempTint, radius = 4.dp.toPx(), center = Offset(cx, size.height / 2f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(text = formatTemp(20.0, tempUnit), style = tabularStyle(TextStyle(fontSize = 10.sp, color = colors.textTertiary)))
                Text(text = formatTemp(35.0, tempUnit), style = tabularStyle(TextStyle(fontSize = 10.sp, color = colors.textTertiary)))
                Text(text = formatTemp(50.0, tempUnit), style = tabularStyle(TextStyle(fontSize = 10.sp, color = colors.textTertiary)))
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HairlineDivider()
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = strings.thermalHeadroomLabel,
                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.textSecondary),
            )
            if (thermal.thermalHeadroom >= 0f) {
                Text(
                    text = String.format(Locale.US, "%.0f%%", (thermal.thermalHeadroom * 100f).coerceIn(0f, 150f)),
                    style = tabularStyle(
                        TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (thermal.thermalHeadroom >= 0.85f) colors.danger else colors.textPrimary,
                        ),
                    ),
                )
            } else {
                Text(
                    text = strings.thermalHeadroomUnavailable,
                    style = TextStyle(fontSize = 11.sp, color = colors.textTertiary),
                )
            }
        }
        if (thermal.thermalHeadroom >= 0f) {
            Spacer(modifier = Modifier.height(6.dp))
            SegmentedProgressBar(
                progress = thermal.thermalHeadroom.coerceIn(0f, 1f),
                color = when {
                    thermal.thermalHeadroom >= 0.85f -> colors.danger
                    thermal.thermalHeadroom >= 0.65f -> colors.warn
                    else -> colors.good
                },
                height = 7.dp,
                segments = 16,
            )
        }
    }
}

@Composable
private fun ChargerSpecsCard(snapshot: VoltSnapshot) {
    val colors = LocalVoltStyle.current.colors
    val strings = LocalVoltStrings.current
    val power = snapshot.power
    val localizedHealth = strings.localizeBatteryHealth(power.batteryHealthLabel)

    val negotiatedWatts = if (power.maxChargerWatts > 0.1) formatWatts(power.maxChargerWatts) else strings.chargerNotDetected
    val negotiatedVA = if (power.maxChargerVoltageV > 0.0 && power.maxChargerCurrentA > 0.0) {
        String.format(Locale.US, "%.1f V / %.2f A", power.maxChargerVoltageV, power.maxChargerCurrentA)
    } else {
        "—"
    }
    val healthText = if (power.healthPercent >= 0) {
        "$localizedHealth (${power.healthPercent}%)"
    } else {
        localizedHealth
    }

    VoltCard {
        SectionHeader(
            title = strings.chargerTitle,
            trailing = {
                InfoPill(
                    text = strings.plugSource(power.plugSource),
                    color = if (power.isCharging) colors.accent else null,
                )
            },
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatTile(
                label = strings.chargerNegotiatedCap,
                value = negotiatedWatts,
                subtitle = negotiatedVA,
                accent = if (power.maxChargerWatts > 0.1) colors.accent else null,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = strings.chargerBatteryHealth,
                value = if (power.healthPercent >= 0) "${power.healthPercent}%" else localizedHealth,
                subtitle = if (power.healthPercent >= 0) localizedHealth else power.technology,
                accent = if (power.healthPercent in 0..79) colors.warn else colors.good,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        HairlineDivider()
        Spacer(modifier = Modifier.height(6.dp))

        KeyValueRow(label = strings.chargerProfile, value = strings.chargeTier(power.chargeTier))
        KeyValueRow(label = strings.chargerSource, value = strings.plugSource(power.plugSource))
        KeyValueRow(label = strings.chargerCurrentVoltage, value = formatVoltage(power.voltageVolts))
        KeyValueRow(label = strings.chargerHealthStatus, value = healthText)
        if (power.cycleCount >= 0) {
            KeyValueRow(label = strings.chargerCycles, value = "${power.cycleCount}")
        }
        KeyValueRow(label = strings.chargerChemistry, value = power.technology.ifBlank { "—" })
    }
}

@Composable
private fun SessionSummaryCard(
    snapshot: VoltSnapshot,
    tempUnit: TempUnit,
    onResetSession: () -> Unit,
) {
    val style = LocalVoltStyle.current
    val colors = style.colors
    val strings = LocalVoltStrings.current
    val session = snapshot.session
    val haptics = LocalHapticFeedback.current

    val deltaSign = if (session.mahDelta >= 0.0) "+" else "-"
    val deltaText = String.format(Locale.US, "%s%.0f mAh", deltaSign, abs(session.mahDelta))

    VoltCard {
        SectionHeader(
            title = strings.sessionTitle,
            subtitle = "${strings.sessionDurationPrefix} ${formatDuration(session.durationSec)}",
            trailing = {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(colors.surfaceAlt)
                        .border(0.75.dp, colors.border, RoundedCornerShape(50))
                        .clickable {
                            if (style.hapticsEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onResetSession()
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = VoltIcons.Refresh,
                        contentDescription = strings.sessionResetDesc,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = strings.sessionResetButton,
                        style = TextStyle(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textSecondary,
                        ),
                    )
                }
            },
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatTile(
                label = strings.sessionPeak,
                value = formatWatts(session.peakWatts),
                accent = colors.accent,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = strings.sessionAverage,
                value = formatWatts(session.avgWatts),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatTile(
                label = strings.sessionMaxTemp,
                value = formatTemp(session.maxTempC, tempUnit),
                accent = if (session.maxTempC >= 42.0) colors.warn else null,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = strings.sessionDeltaCharge,
                value = deltaText,
                subtitle = formatDuration(session.durationSec),
                modifier = Modifier.weight(1f),
            )
        }
    }
}
