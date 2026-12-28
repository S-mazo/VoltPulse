package com.voltpulse.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voltpulse.app.model.CpuCoreInfo
import com.voltpulse.app.model.CpuMetrics
import com.voltpulse.app.model.CpuSource
import com.voltpulse.app.ui.theme.LocalVoltStrings
import com.voltpulse.app.ui.theme.LocalVoltStyle
import com.voltpulse.app.ui.theme.VoltStrings
import com.voltpulse.app.ui.util.formatFreqMhz
import com.voltpulse.app.ui.util.tabularStyle
import java.util.Locale

private data class CpuClusterGroup(
    val name: String,
    val maxMhz: Int,
    val cores: List<CpuCoreInfo>,
)

@Composable
fun CpuClusterBars(
    cpu: CpuMetrics,
    modifier: Modifier = Modifier,
) {
    val style = LocalVoltStyle.current
    val colors = style.colors
    val strings = LocalVoltStrings.current

    val clusters = remember(cpu.cores, strings) {
        groupCoresIntoClusters(cpu.cores, strings)
    }

    val sourceTint = when (cpu.source) {
        CpuSource.PROC_STAT -> colors.good
        CpuSource.CPUFREQ -> colors.accent
        CpuSource.UNAVAILABLE -> colors.warn
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = String.format(Locale.US, "%.0f%%", cpu.usagePercent.coerceIn(0.0, 100.0)),
                    style = tabularStyle(
                        TextStyle(
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.8).sp,
                            color = colors.textPrimary,
                        ),
                    ),
                )
                Text(
                    text = strings.cpuCoresCount(cpu.coreCount),
                    style = tabularStyle(
                        TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textTertiary,
                        ),
                    ),
                    modifier = Modifier.paddingBottom(5.dp),
                )
            }
            InfoPill(text = strings.cpuSource(cpu.source), color = sourceTint)
        }

        if (clusters.isEmpty()) {
            Text(
                text = strings.cpuFreqUnavailable,
                style = TextStyle(
                    fontSize = 12.sp,
                    color = colors.textTertiary,
                ),
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                clusters.forEach { cluster ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${cluster.name} (${cluster.cores.size})",
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textSecondary,
                                ),
                            )
                            Text(
                                text = "${strings.cpuMaxPrefix} ${formatFreqMhz(cluster.maxMhz)}",
                                style = tabularStyle(
                                    TextStyle(
                                        fontSize = 11.sp,
                                        color = colors.textTertiary,
                                    ),
                                ),
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            cluster.cores.forEach { core ->
                                CoreFrequencyBar(core = core)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun Modifier.paddingBottom(dp: androidx.compose.ui.unit.Dp): Modifier =
    this.padding(bottom = dp)

@Composable
private fun CoreFrequencyBar(core: CpuCoreInfo) {
    val colors = LocalVoltStyle.current.colors
    val ratio = core.utilizationRatio
    val barColor = when {
        ratio >= 0.85f -> colors.warn
        ratio >= 0.55f -> colors.accent
        else -> colors.accent.copy(alpha = 0.72f)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "C${core.index}",
            style = tabularStyle(
                TextStyle(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textTertiary,
                ),
            ),
            modifier = Modifier.width(28.dp),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(colors.surfaceAlt),
        ) {
            if (ratio > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(ratio.coerceIn(0.02f, 1f))
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(barColor),
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = formatFreqMhz(core.curMhz),
            style = tabularStyle(
                TextStyle(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textSecondary,
                ),
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(66.dp),
        )
    }
}

private fun groupCoresIntoClusters(
    cores: List<CpuCoreInfo>,
    strings: VoltStrings,
): List<CpuClusterGroup> {
    if (cores.isEmpty()) return emptyList()
    val grouped = cores
        .groupBy { it.maxMhz }
        .entries
        .sortedBy { it.key }

    val names = when (grouped.size) {
        1 -> listOf(strings.cpuClusterCores)
        2 -> listOf(strings.cpuClusterEfficiency, strings.cpuClusterPerformance)
        3 -> listOf(strings.cpuClusterEfficiency, strings.cpuClusterPerformance, strings.cpuClusterPrime)
        else -> grouped.indices.map { idx ->
            when (idx) {
                0 -> strings.cpuClusterEfficiency
                1 -> strings.cpuClusterPerformance
                grouped.lastIndex -> strings.cpuClusterPrime
                else -> strings.cpuClusterIndexed(idx + 1)
            }
        }
    }

    return grouped.mapIndexed { idx, entry ->
        CpuClusterGroup(
            name = names.getOrElse(idx) { strings.cpuClusterIndexed(idx + 1) },
            maxMhz = entry.key,
            cores = entry.value.sortedBy { it.index },
        )
    }
}
