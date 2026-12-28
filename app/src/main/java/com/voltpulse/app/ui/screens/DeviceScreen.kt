package com.voltpulse.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voltpulse.app.model.DeviceInfo
import com.voltpulse.app.model.UserPreferences
import com.voltpulse.app.model.VoltSnapshot
import com.voltpulse.app.ui.components.HairlineDivider
import com.voltpulse.app.ui.components.InfoPill
import com.voltpulse.app.ui.components.KeyValueRow
import com.voltpulse.app.ui.components.SectionHeader
import com.voltpulse.app.ui.components.StatTile
import com.voltpulse.app.ui.components.VoltCard
import com.voltpulse.app.ui.theme.LocalVoltStyle
import com.voltpulse.app.ui.theme.VoltIcons
import com.voltpulse.app.ui.util.formatDuration
import com.voltpulse.app.ui.util.formatVoltage
import com.voltpulse.app.ui.util.tabularStyle
import kotlin.math.roundToInt

@Composable
fun DeviceScreen(
    deviceInfo: DeviceInfo,
    snapshot: VoltSnapshot,
    prefs: UserPreferences,
    modifier: Modifier = Modifier,
) {
    val style = LocalVoltStyle.current
    val colors = style.colors
    val engineTint = if (deviceInfo.isRustActive) colors.good else colors.warn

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
        // Rust Core Engine hero card
        item(key = "rust_engine") {
            VoltCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(engineTint.copy(alpha = 0.14f))
                                .border(1.dp, engineTint.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = VoltIcons.Zap,
                                contentDescription = null,
                                tint = engineTint,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "Rust Core Engine",
                                style = TextStyle(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                ),
                            )
                            Text(
                                text = deviceInfo.rustEngineVersion.ifBlank { "Versión no disponible" },
                                style = tabularStyle(
                                    TextStyle(
                                        fontSize = 12.sp,
                                        color = colors.textSecondary,
                                    ),
                                ),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(engineTint.copy(alpha = 0.14f))
                            .border(1.dp, engineTint.copy(alpha = 0.35f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(engineTint),
                        )
                        Text(
                            text = if (deviceInfo.isRustActive) "Activo" else "Fallback JVM",
                            style = TextStyle(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = engineTint,
                            ),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HairlineDivider()
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Motor nativo encargado del muestreo de baja latencia sobre /proc/meminfo, /proc/uptime y cpufreq con enlace JNI aarch64 (16KB aligned).",
                    style = TextStyle(
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = colors.textSecondary,
                    ),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfoPill(text = "/proc/meminfo")
                    InfoPill(text = "cpufreq")
                    InfoPill(text = "16KB aligned", color = if (deviceInfo.isRustActive) colors.accent else null)
                }
            }
        }

        // Hardware & OS card
        item(key = "hardware_os") {
            VoltCard {
                SectionHeader(
                    title = "Hardware y SO",
                    trailing = {
                        Icon(
                            imageVector = VoltIcons.Device,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )
                Spacer(modifier = Modifier.height(10.dp))

                KeyValueRow(label = "Fabricante", value = deviceInfo.manufacturer.ifBlank { "—" }, tabular = false)
                KeyValueRow(label = "Modelo", value = deviceInfo.model.ifBlank { "—" }, tabular = false)
                KeyValueRow(label = "Código", value = deviceInfo.deviceCode.ifBlank { "—" }, tabular = false)
                KeyValueRow(label = "SoC / Plataforma", value = deviceInfo.socModel.ifBlank { "—" }, tabular = false)
                KeyValueRow(label = "Arquitectura ABI", value = deviceInfo.abi.ifBlank { "—" }, tabular = false)
                HairlineDivider()
                KeyValueRow(
                    label = "Android",
                    value = if (deviceInfo.androidVersion.isNotBlank()) {
                        "${deviceInfo.androidVersion} (API ${deviceInfo.sdkInt})"
                    } else "API ${deviceInfo.sdkInt}",
                )
                KeyValueRow(label = "Kernel", value = deviceInfo.kernelVersion.ifBlank { "—" }, tabular = false)
                KeyValueRow(
                    label = "Tiempo encendido",
                    value = formatDuration(snapshot.uptimeSeconds),
                    valueColor = colors.accent,
                )
            }
        }

        // Battery technical card
        item(key = "battery_tech") {
            val power = snapshot.power
            VoltCard {
                SectionHeader(
                    title = "Batería técnica",
                    trailing = {
                        Icon(
                            imageVector = VoltIcons.Battery,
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
                    StatTile(
                        label = "Diseño",
                        value = if (power.designCapacityMah > 0.0) "${power.designCapacityMah.roundToInt()} mAh" else "—",
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        label = "Estimada",
                        value = if (power.estimatedCapacityMah > 0.0) "${power.estimatedCapacityMah.roundToInt()} mAh" else "Calculando…",
                        accent = if (power.estimatedCapacityMah > 0.0) colors.accent else null,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                HairlineDivider()
                Spacer(modifier = Modifier.height(6.dp))

                KeyValueRow(
                    label = "Salud",
                    value = if (power.healthPercent >= 0) {
                        "${power.batteryHealthLabel} (${power.healthPercent}%)"
                    } else power.batteryHealthLabel,
                    valueColor = if (power.healthPercent in 0..79) colors.warn else colors.good,
                )
                KeyValueRow(label = "Tecnología", value = power.technology.ifBlank { "—" }, tabular = false)
                KeyValueRow(
                    label = "Ciclos registrados",
                    value = if (power.cycleCount >= 0) "${power.cycleCount}" else "No reportado",
                )
                KeyValueRow(label = "Voltaje actual", value = formatVoltage(power.voltageVolts))
                KeyValueRow(label = "Polaridad activa", value = prefs.polarityMode.labelEs, tabular = false)
            }
        }
    }
}
