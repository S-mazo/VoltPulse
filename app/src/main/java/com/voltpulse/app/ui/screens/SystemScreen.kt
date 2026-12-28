package com.voltpulse.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voltpulse.app.model.DashboardModule
import com.voltpulse.app.model.UserPreferences
import com.voltpulse.app.model.VoltSnapshot
import com.voltpulse.app.ui.components.CpuClusterBars
import com.voltpulse.app.ui.components.HairlineDivider
import com.voltpulse.app.ui.components.InfoPill
import com.voltpulse.app.ui.components.KeyValueRow
import com.voltpulse.app.ui.components.SectionHeader
import com.voltpulse.app.ui.components.SegmentedProgressBar
import com.voltpulse.app.ui.components.SparklineChart
import com.voltpulse.app.ui.components.StatTile
import com.voltpulse.app.ui.components.VoltCard
import com.voltpulse.app.ui.theme.LocalVoltStrings
import com.voltpulse.app.ui.theme.LocalVoltStyle
import com.voltpulse.app.ui.theme.VoltIcons
import com.voltpulse.app.ui.util.formatBytesPerSec
import com.voltpulse.app.ui.util.formatFreqMhz
import com.voltpulse.app.ui.util.formatMbToGb
import com.voltpulse.app.ui.util.formatWifiBand
import com.voltpulse.app.ui.util.tabularStyle
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SystemScreen(
    snapshot: VoltSnapshot,
    prefs: UserPreferences,
    modifier: Modifier = Modifier,
) {
    val style = LocalVoltStyle.current
    val strings = LocalVoltStrings.current
    val visibleModules = prefs.systemModuleOrder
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
        if (visibleModules.isEmpty()) {
            item(key = "empty_system") {
                VoltCard {
                    Text(
                        text = strings.systemAllHiddenTitle,
                        style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, color = style.colors.textSecondary),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.systemAllHiddenHint,
                        style = TextStyle(fontSize = 12.sp, color = style.colors.textTertiary),
                    )
                }
            }
        }

        items(items = visibleModules, key = { it.id }) { module ->
            when (module) {
                DashboardModule.CPU_CLUSTERS -> CpuCard(snapshot)
                DashboardModule.RAM_ZRAM -> RamZramCard(snapshot)
                DashboardModule.STORAGE -> StorageCard(snapshot)
                DashboardModule.NETWORK -> NetworkCard(snapshot)
                DashboardModule.DISPLAY -> DisplayCard(snapshot)
                else -> Unit
            }
        }
    }
}

@Composable
private fun CpuCard(snapshot: VoltSnapshot) {
    val colors = LocalVoltStyle.current.colors
    val strings = LocalVoltStrings.current
    val cpu = snapshot.cpu

    VoltCard {
        SectionHeader(
            title = strings.cpuTitle,
            trailing = {
                Icon(
                    imageVector = VoltIcons.Cpu,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp),
                )
            },
        )
        Spacer(modifier = Modifier.height(10.dp))

        CpuClusterBars(cpu = cpu)

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatTile(
                label = strings.cpuAvgFreq,
                value = formatFreqMhz(cpu.avgFreqMhz),
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = strings.cpuMaxFreq,
                value = formatFreqMhz(cpu.maxFreqMhz),
                modifier = Modifier.weight(1f),
            )
        }

        if (snapshot.history.cpuPct.size >= 2) {
            Spacer(modifier = Modifier.height(12.dp))
            HairlineDivider()
            Spacer(modifier = Modifier.height(8.dp))
            SparklineChart(
                values = snapshot.history.cpuPct,
                color = colors.accent,
                formatValue = { String.format(Locale.US, "%.0f%%", it.coerceIn(0.0, 100.0)) },
                height = 76.dp,
            )
        }
    }
}

@Composable
private fun RamZramCard(snapshot: VoltSnapshot) {
    val colors = LocalVoltStyle.current.colors
    val strings = LocalVoltStrings.current
    val ram = snapshot.ram
    val usedFraction = (ram.usedPercent / 100f).coerceIn(0f, 1f)
    val cachedFraction = if (ram.totalMb > 0.0) {
        ((ram.usedMb + ram.cachedMb) / ram.totalMb).toFloat().coerceIn(usedFraction, 1f)
    } else 0f
    val zramFraction = if (ram.zramTotalMb > 0.0) {
        (ram.zramUsedMb / ram.zramTotalMb).toFloat().coerceIn(0f, 1f)
    } else 0f

    VoltCard {
        SectionHeader(
            title = strings.ramTitle,
            trailing = {
                Icon(
                    imageVector = VoltIcons.Memory,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp),
                )
            },
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = String.format(Locale.US, "%.0f%%", ram.usedPercent),
                style = tabularStyle(
                    TextStyle(
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.7).sp,
                        color = colors.textPrimary,
                    ),
                ),
            )
            Text(
                text = "${formatMbToGb(ram.usedMb)} / ${formatMbToGb(ram.totalMb)}",
                style = tabularStyle(
                    TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textSecondary,
                    ),
                ),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        SegmentedProgressBar(
            progress = usedFraction,
            color = if (ram.usedPercent >= 88f) colors.warn else colors.accent,
            secondaryProgress = cachedFraction,
            secondaryColor = colors.accent.copy(alpha = 0.28f),
            height = 9.dp,
            segments = 20,
        )

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatTile(label = strings.ramAvailable, value = formatMbToGb(ram.availableMb), modifier = Modifier.weight(1f))
            StatTile(label = strings.ramCached, value = formatMbToGb(ram.cachedMb), modifier = Modifier.weight(1f))
        }

        if (snapshot.history.ramPct.size >= 2) {
            Spacer(modifier = Modifier.height(10.dp))
            SparklineChart(
                values = snapshot.history.ramPct,
                color = colors.accent,
                formatValue = { String.format(Locale.US, "%.0f%%", it.coerceIn(0.0, 100.0)) },
                height = 68.dp,
            )
        }

        if (ram.zramTotalMb > 0.0) {
            Spacer(modifier = Modifier.height(12.dp))
            HairlineDivider()
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.ramZramSwap,
                    style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.textSecondary),
                )
                Text(
                    text = "${formatMbToGb(ram.zramUsedMb)} / ${formatMbToGb(ram.zramTotalMb)}",
                    style = tabularStyle(TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)),
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            SegmentedProgressBar(
                progress = zramFraction,
                color = colors.textSecondary,
                height = 6.dp,
                segments = 16,
            )
        }
    }
}

@Composable
private fun StorageCard(snapshot: VoltSnapshot) {
    val colors = LocalVoltStyle.current.colors
    val strings = LocalVoltStrings.current
    val storage = snapshot.storage
    val pct = (storage.usedPercent / 100f).coerceIn(0f, 1f)

    VoltCard {
        SectionHeader(
            title = strings.storageTitle,
            trailing = {
                Icon(
                    imageVector = VoltIcons.HardDrive,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp),
                )
            },
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = String.format(Locale.US, "%.0f%%", storage.usedPercent),
                style = tabularStyle(
                    TextStyle(
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                    ),
                ),
            )
            Text(
                text = String.format(Locale.US, "%.1f GB / %.1f GB", storage.usedGb, storage.totalGb),
                style = tabularStyle(
                    TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textSecondary,
                    ),
                ),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        SegmentedProgressBar(
            progress = pct,
            color = if (storage.usedPercent >= 90f) colors.danger else colors.accent,
            height = 9.dp,
            segments = 20,
        )
        Spacer(modifier = Modifier.height(8.dp))
        KeyValueRow(
            label = strings.storageFree,
            value = String.format(Locale.US, "%.1f GB", storage.freeGb),
            valueColor = colors.good,
        )
    }
}

@Composable
private fun NetworkCard(snapshot: VoltSnapshot) {
    val colors = LocalVoltStyle.current.colors
    val strings = LocalVoltStrings.current
    val net = snapshot.network
    val band = formatWifiBand(net.wifiFrequencyMhz)
    val transportText = strings.localizeTransport(net.transportLabel)
    val isDisconnected = strings.isDisconnectedTransport(net.transportLabel)

    VoltCard {
        SectionHeader(
            title = strings.networkTitle,
            trailing = {
                InfoPill(
                    text = transportText,
                    color = if (isDisconnected) null else colors.accent,
                )
            },
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatTile(
                label = strings.networkDownload,
                value = formatBytesPerSec(net.rxBytesPerSec),
                accent = colors.good,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = strings.networkUpload,
                value = formatBytesPerSec(net.txBytesPerSec),
                accent = colors.accent,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        HairlineDivider()
        Spacer(modifier = Modifier.height(6.dp))

        if (net.wifiLinkSpeedMbps > 0) {
            KeyValueRow(label = strings.networkLinkSpeed, value = "${net.wifiLinkSpeedMbps} Mbps")
        }
        if (band != null) {
            KeyValueRow(label = strings.networkWifiBand, value = "$band (${net.wifiFrequencyMhz} MHz)")
        }
        if (net.wifiRssiDbm != 0) {
            val rssiColor = when {
                net.wifiRssiDbm >= -60 -> colors.good
                net.wifiRssiDbm >= -75 -> colors.warn
                else -> colors.danger
            }
            KeyValueRow(label = strings.networkRssi, value = "${net.wifiRssiDbm} dBm", valueColor = rssiColor)
        }
        KeyValueRow(
            label = strings.networkMetered,
            value = if (net.isMetered) strings.networkMeteredYes else strings.networkNo,
        )
    }
}

@Composable
private fun DisplayCard(snapshot: VoltSnapshot) {
    val colors = LocalVoltStyle.current.colors
    val strings = LocalVoltStrings.current
    val display = snapshot.display
    val hzText = "${display.refreshRateHz.roundToInt()} Hz"
    val resolution = if (display.widthPx > 0 && display.heightPx > 0) {
        "${display.widthPx} × ${display.heightPx} px"
    } else "—"

    VoltCard {
        SectionHeader(
            title = strings.displayTitle,
            trailing = {
                InfoPill(text = hzText, color = colors.accent)
            },
        )
        Spacer(modifier = Modifier.height(10.dp))

        KeyValueRow(label = strings.displayResolution, value = resolution)
        KeyValueRow(label = strings.displayRefreshRate, value = String.format(Locale.US, "%.1f Hz", display.refreshRateHz))
        KeyValueRow(label = strings.displayDensity, value = if (display.densityDpi > 0) "${display.densityDpi} dpi" else "—")
        KeyValueRow(
            label = strings.displayBrightness,
            value = if (display.brightnessPct >= 0) "${display.brightnessPct}%" else strings.displayBrightnessAuto,
        )
        if (display.brightnessPct >= 0) {
            Spacer(modifier = Modifier.height(8.dp))
            SegmentedProgressBar(
                progress = (display.brightnessPct / 100f).coerceIn(0f, 1f),
                color = colors.accent,
                height = 7.dp,
                segments = 20,
            )
        }
    }
}
