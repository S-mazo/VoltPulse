package com.voltpulse.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.voltpulse.app.model.AppLanguage
import com.voltpulse.app.model.CardStyle
import com.voltpulse.app.model.ChartStyle
import com.voltpulse.app.model.CornerStyle
import com.voltpulse.app.model.CurrentUnit
import com.voltpulse.app.model.DashboardModule
import com.voltpulse.app.model.HeroGaugeStyle
import com.voltpulse.app.model.PolarityMode
import com.voltpulse.app.model.TempUnit
import com.voltpulse.app.model.ThemeAppearanceMode
import com.voltpulse.app.model.ThemePreset
import com.voltpulse.app.model.UiDensity
import com.voltpulse.app.model.UserPreferences
import com.voltpulse.app.model.VoltSnapshot
import com.voltpulse.app.ui.components.HairlineDivider
import com.voltpulse.app.ui.components.InfoPill
import com.voltpulse.app.ui.components.SectionHeader
import com.voltpulse.app.ui.components.SparklineChart
import com.voltpulse.app.ui.components.VoltCard
import com.voltpulse.app.ui.theme.LocalVoltStrings
import com.voltpulse.app.ui.theme.LocalVoltStyle
import com.voltpulse.app.ui.theme.VoltIcons
import com.voltpulse.app.ui.theme.hsvToColor
import com.voltpulse.app.ui.theme.paletteFor
import com.voltpulse.app.ui.util.formatSampleInterval
import com.voltpulse.app.ui.util.formatTemp
import com.voltpulse.app.ui.util.formatWatts
import com.voltpulse.app.ui.util.tabularStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val quickHues = listOf(160f, 195f, 215f, 255f, 290f, 340f, 10f, 35f, 75f, 130f)
private val sampleIntervals = listOf(500L, 1000L, 2000L, 3000L)
private val etaTargets = listOf(80, 85, 90, 100)
private val capacityOverrides = listOf(0, 4000, 4500, 5000, 5500, 6000)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizeScreen(
    snapshot: VoltSnapshot,
    prefs: UserPreferences,
    onUpdatePreferences: ((UserPreferences) -> UserPreferences) -> Unit,
    onToggleModuleVisibility: (DashboardModule) -> Unit,
    onMoveModule: (DashboardModule, Int) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onResetPreferences: () -> Unit,
    onSyncNotification: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalVoltStyle.current
    val strings = LocalVoltStrings.current
    val colors = style.colors
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    fun tickHaptic() {
        if (style.hapticsEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        onUpdatePreferences { it.copy(chargingNotificationEnabled = granted) }
        onSyncNotification(granted)
    }

    val darkPresets = remember { ThemePreset.entries.filter { it.isDark } }
    val lightPresets = remember { ThemePreset.entries.filter { !it.isDark } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = 28.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(style.sectionGap),
    ) {
        // 1. Live Preview Card
        item(key = "live_preview") {
            val power = snapshot.power
            val watts = if (abs(power.wattsSmoothed) >= 0.05) power.wattsSmoothed else power.wattsInstant
            val previewValues = remember(snapshot.history.watts) {
                if (snapshot.history.watts.size >= 3) snapshot.history.watts.takeLast(20)
                else listOf(12f, 16f, 15f, 21f, 24f, 22f, 27f, 25f, 29f, 28f)
            }
            VoltCard {
                SectionHeader(
                    title = strings.customizeLivePreview,
                    trailing = { InfoPill(text = strings.cardStyle(prefs.cardStyle), color = colors.accent) },
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = formatWatts(watts),
                            style = tabularStyle(
                                TextStyle(
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                ),
                            ),
                        )
                        Text(
                            text = "${power.levelPct}%  ·  ${formatTemp(power.temperatureC, prefs.tempUnit)}",
                            style = tabularStyle(
                                TextStyle(
                                    fontSize = 12.sp,
                                    color = colors.textSecondary,
                                ),
                            ),
                        )
                    }
                    Box(modifier = Modifier.weight(1.1f)) {
                        SparklineChart(
                            values = previewValues,
                            color = colors.accent,
                            formatValue = { formatWatts(it) },
                            height = 54.dp,
                            showHeader = false,
                        )
                    }
                }
            }
        }

        // 2. Idioma / Language
        item(key = "language_section") {
            VoltCard {
                SectionHeader(
                    title = strings.customizeLanguageTitle,
                    subtitle = strings.customizeLanguageSubtitle,
                    trailing = {
                        Icon(
                            imageVector = VoltIcons.Globe,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AppLanguage.entries.forEach { lang ->
                        LanguageChipButton(
                            language = lang,
                            selected = prefs.language == lang,
                            onClick = {
                                tickHaptic()
                                onSelectLanguage(lang)
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // 3. Temas & Apariencia
        item(key = "themes_section") {
            VoltCard {
                SectionHeader(
                    title = strings.customizeThemesTitle,
                    subtitle = strings.customizeThemesSubtitle,
                    trailing = {
                        Icon(
                            imageVector = VoltIcons.Palette,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Segmented appearance mode toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceAlt)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ThemeAppearanceMode.entries.forEach { mode ->
                        val selected = prefs.appearanceMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (selected) colors.surface else Color.Transparent)
                                .border(
                                    width = if (selected) 0.75.dp else 0.dp,
                                    color = if (selected) colors.border else Color.Transparent,
                                    shape = RoundedCornerShape(9.dp),
                                )
                                .clickable {
                                    tickHaptic()
                                    onUpdatePreferences { it.copy(appearanceMode = mode) }
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = strings.appearanceMode(mode),
                                style = TextStyle(
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) colors.accent else colors.textSecondary,
                                ),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (prefs.appearanceMode == ThemeAppearanceMode.FOLLOW_SYSTEM) {
                    Text(
                        text = strings.customizeSystemDarkPalette,
                        style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.textSecondary),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        darkPresets.forEach { preset ->
                            SelectableChip(
                                label = preset.displayName,
                                selected = prefs.darkPresetForSystem == preset,
                                dotColor = paletteFor(preset).accent,
                                onClick = {
                                    tickHaptic()
                                    onUpdatePreferences { it.copy(darkPresetForSystem = preset) }
                                },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = strings.customizeSystemLightPalette,
                        style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.textSecondary),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        lightPresets.forEach { preset ->
                            SelectableChip(
                                label = preset.displayName,
                                selected = prefs.lightPresetForSystem == preset,
                                dotColor = paletteFor(preset).accent,
                                onClick = {
                                    tickHaptic()
                                    onUpdatePreferences { it.copy(lightPresetForSystem = preset) }
                                },
                            )
                        }
                    }
                } else {
                    // 2-column grid of all 8 preset cards
                    val pairs = ThemePreset.entries.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        pairs.forEach { rowPresets ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                rowPresets.forEach { preset ->
                                    ThemeSwatchCard(
                                        preset = preset,
                                        selected = prefs.themePreset == preset,
                                        onClick = {
                                            tickHaptic()
                                            onUpdatePreferences {
                                                it.copy(
                                                    appearanceMode = ThemeAppearanceMode.PRESET,
                                                    themePreset = preset,
                                                    darkPresetForSystem = if (preset.isDark) preset else it.darkPresetForSystem,
                                                    lightPresetForSystem = if (!preset.isDark) preset else it.lightPresetForSystem,
                                                )
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (rowPresets.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Color de Acento
        item(key = "accent_section") {
            VoltCard {
                SectionHeader(title = strings.customizeAccentTitle)
                Spacer(modifier = Modifier.height(6.dp))

                ToggleSettingRow(
                    title = strings.customizeDynamicAccentTitle,
                    subtitle = strings.customizeDynamicAccentSubtitle,
                    checked = prefs.dynamicSemanticAccent,
                    enabled = !prefs.useCustomAccent,
                    onCheckedChange = { checked ->
                        tickHaptic()
                        onUpdatePreferences { it.copy(dynamicSemanticAccent = checked) }
                    },
                )
                HairlineDivider()
                ToggleSettingRow(
                    title = strings.customizeCustomColorTitle,
                    subtitle = strings.customizeCustomColorSubtitle,
                    checked = prefs.useCustomAccent,
                    onCheckedChange = { checked ->
                        tickHaptic()
                        onUpdatePreferences { it.copy(useCustomAccent = checked) }
                    },
                )

                if (prefs.useCustomAccent) {
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        quickHues.forEach { hue ->
                            val swatch = hsvToColor(hue, prefs.customAccentSaturation, if (colors.isDark) 0.94f else 0.68f)
                            val isSelected = abs(prefs.customAccentHue - hue) < 6f
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) colors.textPrimary else colors.border,
                                        shape = CircleShape,
                                    )
                                    .clickable {
                                        tickHaptic()
                                        onUpdatePreferences { it.copy(customAccentHue = hue) }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.9f)),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(text = strings.customizeHueLabel, style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.textSecondary))
                        Text(
                            text = "${prefs.customAccentHue.roundToInt()}°",
                            style = tabularStyle(TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.accent)),
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    HueGradientBar(
                        hue = prefs.customAccentHue,
                        saturation = prefs.customAccentSaturation,
                        onHueChange = { newHue ->
                            onUpdatePreferences { it.copy(customAccentHue = newHue) }
                        },
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(text = strings.customizeSaturationLabel, style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.textSecondary))
                        Text(
                            text = "${(prefs.customAccentSaturation * 100f).roundToInt()}%",
                            style = tabularStyle(TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.accent)),
                        )
                    }
                    Slider(
                        value = prefs.customAccentSaturation,
                        onValueChange = { sat ->
                            onUpdatePreferences { it.copy(customAccentSaturation = sat.coerceIn(0.2f, 1.0f)) }
                        },
                        valueRange = 0.2f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.accent,
                            activeTrackColor = colors.accent,
                            inactiveTrackColor = colors.surfaceAlt,
                        ),
                    )
                }
            }
        }

        // 5. Estilo Visual
        item(key = "visual_style_section") {
            VoltCard {
                SectionHeader(
                    title = strings.customizeVisualStyleTitle,
                    trailing = {
                        Icon(
                            imageVector = VoltIcons.Sliders,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )
                Spacer(modifier = Modifier.height(12.dp))

                ChipGroupLabel(strings.customizeCards)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CardStyle.entries.forEach { option ->
                        SelectableChip(
                            label = strings.cardStyle(option),
                            selected = prefs.cardStyle == option,
                            onClick = {
                                tickHaptic()
                                onUpdatePreferences { it.copy(cardStyle = option) }
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                ChipGroupLabel(strings.customizeCorners)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CornerStyle.entries.forEach { option ->
                        SelectableChip(
                            label = strings.cornerStyle(option),
                            selected = prefs.cornerStyle == option,
                            onClick = {
                                tickHaptic()
                                onUpdatePreferences { it.copy(cornerStyle = option) }
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                ChipGroupLabel(strings.customizeHeroGauge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HeroGaugeStyle.entries.forEach { option ->
                        SelectableChip(
                            label = strings.heroGaugeStyle(option),
                            selected = prefs.heroGaugeStyle == option,
                            onClick = {
                                tickHaptic()
                                onUpdatePreferences { it.copy(heroGaugeStyle = option) }
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                ChipGroupLabel(strings.customizeCharts)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ChartStyle.entries.forEach { option ->
                        SelectableChip(
                            label = strings.chartStyle(option),
                            selected = prefs.chartStyle == option,
                            onClick = {
                                tickHaptic()
                                onUpdatePreferences { it.copy(chartStyle = option) }
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                ChipGroupLabel(strings.customizeDensity)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    UiDensity.entries.forEach { option ->
                        SelectableChip(
                            label = strings.density(option),
                            selected = prefs.density == option,
                            onClick = {
                                tickHaptic()
                                onUpdatePreferences { it.copy(density = option) }
                            },
                        )
                    }
                }
            }
        }

        // 6. Módulos del Dashboard
        item(key = "modules_section") {
            VoltCard {
                SectionHeader(
                    title = strings.customizeModulesTitle,
                    subtitle = strings.customizeModulesSubtitle,
                )
                Spacer(modifier = Modifier.height(12.dp))

                ChipGroupLabel(strings.customizeGroupEnergy)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val energyList = prefs.energyModuleOrder.distinct()
                    energyList.forEachIndexed { idx, module ->
                        ModuleOrderRow(
                            module = module,
                            visible = module !in prefs.hiddenModules,
                            canMoveUp = idx > 0,
                            canMoveDown = idx < energyList.lastIndex,
                            onToggleVisible = {
                                tickHaptic()
                                onToggleModuleVisibility(module)
                            },
                            onMoveUp = {
                                tickHaptic()
                                onMoveModule(module, -1)
                            },
                            onMoveDown = {
                                tickHaptic()
                                onMoveModule(module, 1)
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                ChipGroupLabel(strings.customizeGroupSystem)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val systemList = prefs.systemModuleOrder.distinct()
                    systemList.forEachIndexed { idx, module ->
                        ModuleOrderRow(
                            module = module,
                            visible = module !in prefs.hiddenModules,
                            canMoveUp = idx > 0,
                            canMoveDown = idx < systemList.lastIndex,
                            onToggleVisible = {
                                tickHaptic()
                                onToggleModuleVisibility(module)
                            },
                            onMoveUp = {
                                tickHaptic()
                                onMoveModule(module, -1)
                            },
                            onMoveDown = {
                                tickHaptic()
                                onMoveModule(module, 1)
                            },
                        )
                    }
                }
            }
        }

        // 7. Telemetría y Sensores
        item(key = "telemetry_section") {
            VoltCard {
                SectionHeader(title = strings.customizeTelemetryTitle)
                Spacer(modifier = Modifier.height(12.dp))

                // Units row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        ChipGroupLabel(strings.customizeTempUnit)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TempUnit.entries.forEach { unit ->
                                SelectableChip(
                                    label = unit.symbol,
                                    selected = prefs.tempUnit == unit,
                                    onClick = {
                                        tickHaptic()
                                        onUpdatePreferences { it.copy(tempUnit = unit) }
                                    },
                                )
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        ChipGroupLabel(strings.customizeCurrentUnit)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CurrentUnit.entries.forEach { unit ->
                                SelectableChip(
                                    label = unit.symbol,
                                    selected = prefs.currentUnit == unit,
                                    onClick = {
                                        tickHaptic()
                                        onUpdatePreferences { it.copy(currentUnit = unit) }
                                    },
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                ChipGroupLabel(strings.customizeSampleInterval)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    sampleIntervals.forEach { ms ->
                        SelectableChip(
                            label = formatSampleInterval(ms),
                            selected = prefs.sampleIntervalMs == ms,
                            onClick = {
                                tickHaptic()
                                onUpdatePreferences { it.copy(sampleIntervalMs = ms) }
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                ChipGroupLabel(strings.customizeEtaTarget)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    etaTargets.forEach { pct ->
                        SelectableChip(
                            label = "$pct%",
                            selected = prefs.etaTargetPercent == pct,
                            onClick = {
                                tickHaptic()
                                onUpdatePreferences { it.copy(etaTargetPercent = pct) }
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = strings.customizeThermalAlert,
                        style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.textSecondary),
                    )
                    Text(
                        text = formatTemp(prefs.tempAlertThresholdC.toDouble(), prefs.tempUnit),
                        style = tabularStyle(TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.danger)),
                    )
                }
                Slider(
                    value = prefs.tempAlertThresholdC.toFloat(),
                    onValueChange = { v ->
                        onUpdatePreferences { it.copy(tempAlertThresholdC = v.roundToInt().coerceIn(38, 48)) }
                    },
                    valueRange = 38f..48f,
                    steps = 9,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.danger,
                        activeTrackColor = colors.danger,
                        inactiveTrackColor = colors.surfaceAlt,
                    ),
                )

                Spacer(modifier = Modifier.height(6.dp))
                ChipGroupLabel(strings.customizePolarity)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PolarityMode.entries.forEach { mode ->
                        SelectableChip(
                            label = strings.polarityMode(mode),
                            selected = prefs.polarityMode == mode,
                            onClick = {
                                tickHaptic()
                                onUpdatePreferences { it.copy(polarityMode = mode) }
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                ChipGroupLabel(strings.customizeDesignCapacity)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    capacityOverrides.forEach { cap ->
                        SelectableChip(
                            label = if (cap == 0) strings.customizeAuto else String.format(Locale.US, "%,d", cap),
                            selected = prefs.designCapacityOverrideMah == cap,
                            onClick = {
                                tickHaptic()
                                onUpdatePreferences { it.copy(designCapacityOverrideMah = cap) }
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HairlineDivider()

                ToggleSettingRow(
                    title = strings.customizeNotifTitle,
                    subtitle = strings.customizeNotifSubtitle,
                    checked = prefs.chargingNotificationEnabled,
                    onCheckedChange = { enable ->
                        tickHaptic()
                        if (enable) {
                            val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS,
                                ) != PackageManager.PERMISSION_GRANTED
                            if (needsPermission) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onUpdatePreferences { it.copy(chargingNotificationEnabled = true) }
                                onSyncNotification(true)
                            }
                        } else {
                            onUpdatePreferences { it.copy(chargingNotificationEnabled = false) }
                            onSyncNotification(false)
                        }
                    },
                )
                HairlineDivider()
                ToggleSettingRow(
                    title = strings.customizeHapticsTitle,
                    subtitle = strings.customizeHapticsSubtitle,
                    checked = prefs.hapticsEnabled,
                    onCheckedChange = { checked ->
                        onUpdatePreferences { it.copy(hapticsEnabled = checked) }
                    },
                )
                HairlineDivider()
                ToggleSettingRow(
                    title = strings.customizeReducedAnimTitle,
                    subtitle = strings.customizeReducedAnimSubtitle,
                    checked = prefs.reducedAnimations,
                    onCheckedChange = { checked ->
                        tickHaptic()
                        onUpdatePreferences { it.copy(reducedAnimations = checked) }
                    },
                )

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.danger.copy(alpha = 0.10f))
                        .border(1.dp, colors.danger.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
                        .clickable {
                            tickHaptic()
                            onResetPreferences()
                        }
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = VoltIcons.RotateCcw,
                        contentDescription = null,
                        tint = colors.danger,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.customizeResetButton,
                        style = TextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.danger,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguageChipButton(
    language: AppLanguage,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalVoltStyle.current.colors
    val shape = RoundedCornerShape(13.dp)

    Row(
        modifier = modifier
            .clip(shape)
            .background(if (selected) colors.accentSoft else colors.surfaceAlt)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) colors.accent.copy(alpha = 0.75f) else colors.border,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(7.dp))
                .background(if (selected) colors.accent else colors.surface)
                .border(
                    width = if (selected) 0.dp else 0.75.dp,
                    color = if (selected) Color.Transparent else colors.border,
                    shape = RoundedCornerShape(7.dp),
                )
                .padding(horizontal = 6.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = language.code.uppercase(),
                style = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    color = if (selected) colors.onAccent else colors.textSecondary,
                ),
            )
        }
        Text(
            text = language.nativeName,
            style = TextStyle(
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) colors.accent else colors.textPrimary,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(colors.accent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = VoltIcons.Check,
                    contentDescription = null,
                    tint = colors.onAccent,
                    modifier = Modifier.size(11.dp),
                )
            }
        }
    }
}

@Composable
private fun ThemeSwatchCard(
    preset: ThemePreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeColors = LocalVoltStyle.current.colors
    val palette = remember(preset) { paletteFor(preset) }
    val shape = RoundedCornerShape(14.dp)

    Column(
        modifier = modifier
            .clip(shape)
            .background(palette.canvas)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) activeColors.accent else palette.border,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(palette.surface)
                        .border(0.75.dp, palette.border, CircleShape),
                )
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(palette.accent),
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(activeColors.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = VoltIcons.Check,
                        contentDescription = null,
                        tint = activeColors.onAccent,
                        modifier = Modifier.size(11.dp),
                    )
                }
            }
        }
        Text(
            text = preset.displayName,
            style = TextStyle(
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HueGradientBar(
    hue: Float,
    saturation: Float,
    onHueChange: (Float) -> Unit,
) {
    val colors = LocalVoltStyle.current.colors
    val spectrum = remember(saturation) {
        List(13) { idx ->
            hsvToColor(idx * 30f, saturation.coerceIn(0.4f, 1f), if (colors.isDark) 0.94f else 0.72f)
        }
    }
    val normalized = (hue / 360f).coerceIn(0f, 1f)
    val thumbColor = hsvToColor(hue, saturation, if (colors.isDark) 0.94f else 0.68f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onHueChange(fraction * 360f)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val fraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onHueChange(fraction * 360f)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val barH = 12.dp.toPx()
            val top = (size.height - barH) / 2f
            drawRoundRect(
                brush = Brush.horizontalGradient(spectrum),
                topLeft = Offset(0f, top),
                size = androidx.compose.ui.geometry.Size(size.width, barH),
                cornerRadius = CornerRadius(barH / 2f, barH / 2f),
            )
            val cx = (size.width * normalized).coerceIn(10.dp.toPx(), size.width - 10.dp.toPx())
            drawCircle(color = colors.surface, radius = 10.5.dp.toPx(), center = Offset(cx, size.height / 2f))
            drawCircle(color = thumbColor, radius = 7.5.dp.toPx(), center = Offset(cx, size.height / 2f))
        }
    }
}

@Composable
private fun ModuleOrderRow(
    module: DashboardModule,
    visible: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onToggleVisible: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    val colors = LocalVoltStyle.current.colors
    val strings = LocalVoltStrings.current
    val shape = RoundedCornerShape(12.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceAlt.copy(alpha = if (visible) 0.85f else 0.42f))
            .border(0.75.dp, colors.border.copy(alpha = 0.7f), shape)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onToggleVisible),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = if (visible) VoltIcons.Eye else VoltIcons.EyeOff,
                contentDescription = if (visible) strings.customizeHideDesc else strings.customizeShowDesc,
                tint = if (visible) colors.accent else colors.textTertiary,
                modifier = Modifier.size(17.dp),
            )
            Text(
                text = strings.dashboardModule(module),
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (visible) colors.textPrimary else colors.textTertiary,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconActionChip(
                icon = VoltIcons.ArrowUp,
                contentDescription = strings.customizeMoveUpDesc,
                enabled = canMoveUp,
                onClick = onMoveUp,
            )
            IconActionChip(
                icon = VoltIcons.ArrowDown,
                contentDescription = strings.customizeMoveDownDesc,
                enabled = canMoveDown,
                onClick = onMoveDown,
            )
        }
    }
}

@Composable
private fun IconActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalVoltStyle.current.colors
    Box(
        modifier = Modifier
            .size(28.dp)
            .alpha(if (enabled) 1f else 0.3f)
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surface)
            .border(0.75.dp, colors.border, RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = colors.textSecondary,
            modifier = Modifier.size(14.dp),
        )
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = LocalVoltStyle.current.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.textPrimary),
            )
            Text(
                text = subtitle,
                style = TextStyle(fontSize = 11.sp, color = colors.textTertiary),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccent,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = colors.textTertiary,
                uncheckedTrackColor = colors.surfaceAlt,
                uncheckedBorderColor = colors.border,
            ),
        )
    }
}

@Composable
private fun ChipGroupLabel(text: String) {
    val colors = LocalVoltStyle.current.colors
    Text(
        text = text,
        style = TextStyle(
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = colors.textSecondary,
        ),
        modifier = Modifier.padding(bottom = 6.dp),
    )
}

@Composable
private fun SelectableChip(
    label: String,
    selected: Boolean,
    dotColor: Color? = null,
    onClick: () -> Unit,
) {
    val colors = LocalVoltStyle.current.colors
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) colors.accentSoft else colors.surfaceAlt)
            .border(
                width = 1.dp,
                color = if (selected) colors.accent.copy(alpha = 0.65f) else colors.border,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
        }
        Text(
            text = label,
            style = tabularStyle(
                TextStyle(
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) colors.accent else colors.textSecondary,
                ),
            ),
            maxLines = 1,
        )
    }
}
