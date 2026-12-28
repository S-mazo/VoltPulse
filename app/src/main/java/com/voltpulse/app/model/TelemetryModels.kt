package com.voltpulse.app.model

enum class ChargeTier(val code: Int, val labelEs: String) {
    DISCHARGING(0, "Descargando"),
    FULL(1, "Carga completa"),
    TRICKLE(2, "Carga lenta"),
    STANDARD(3, "Carga estándar"),
    FAST(4, "Carga rápida"),
    SUPER_FAST(5, "Super Fast"),
    HYPER_CHARGE(6, "HyperCharge"),
    WIRELESS(7, "Inalámbrica");

    companion object {
        fun fromCode(code: Int): ChargeTier = entries.firstOrNull { it.code == code } ?: DISCHARGING
    }
}

enum class PlugSource(val code: Int, val labelEs: String) {
    NONE(0, "Batería"),
    AC(1, "Adaptador AC"),
    USB(2, "USB"),
    WIRELESS(4, "Inalámbrico");

    companion object {
        fun fromCode(code: Int): PlugSource = entries.firstOrNull { it.code == code } ?: NONE
    }
}

enum class ThermalLevel(val severity: Int, val labelEs: String) {
    NONE(0, "Óptima"),
    LIGHT(1, "Templada"),
    MODERATE(2, "Moderada"),
    SEVERE(3, "Alta"),
    CRITICAL(4, "Crítica"),
    EMERGENCY(5, "Emergencia"),
    SHUTDOWN(6, "Apagado");

    companion object {
        fun fromSeverity(sev: Int): ThermalLevel = entries.firstOrNull { it.severity == sev } ?: NONE
    }
}

enum class CpuSource(val code: Int, val labelEs: String) {
    UNAVAILABLE(0, "No disponible"),
    PROC_STAT(1, "Kernel /proc/stat"),
    CPUFREQ(2, "Frecuencias cpufreq");

    companion object {
        fun fromCode(code: Int): CpuSource = entries.firstOrNull { it.code == code } ?: UNAVAILABLE
    }
}

data class CpuCoreInfo(
    val index: Int,
    val minMhz: Int,
    val curMhz: Int,
    val maxMhz: Int,
) {
    val utilizationRatio: Float
        get() = if (maxMhz > minMhz) {
            ((curMhz - minMhz).toFloat() / (maxMhz - minMhz).toFloat()).coerceIn(0f, 1f)
        } else if (maxMhz > 0) {
            (curMhz.toFloat() / maxMhz.toFloat()).coerceIn(0f, 1f)
        } else 0f
}

data class PowerMetrics(
    val levelPct: Int = 0,
    val isCharging: Boolean = false,
    val isFull: Boolean = false,
    val plugSource: PlugSource = PlugSource.NONE,
    val chargeTier: ChargeTier = ChargeTier.DISCHARGING,
    val wattsInstant: Double = 0.0,
    val wattsSmoothed: Double = 0.0,
    val currentMaInstant: Double = 0.0,
    val currentMaSmoothed: Double = 0.0,
    val voltageVolts: Double = 0.0,
    val temperatureC: Double = 0.0,
    val etaSeconds: Long = -1L, // -1 = calculando / no disponible
    val etaTargetPct: Int = 100,
    val maxChargerVoltageV: Double = 0.0,
    val maxChargerCurrentA: Double = 0.0,
    val maxChargerWatts: Double = 0.0,
    val estimatedCapacityMah: Double = 0.0,
    val designCapacityMah: Double = 5000.0,
    val healthPercent: Int = -1,
    val batteryHealthLabel: String = "Buena",
    val technology: String = "Li-poly",
    val cycleCount: Int = -1,
)

data class ThermalMetrics(
    val batteryTempC: Double = 0.0,
    val thermalLevel: ThermalLevel = ThermalLevel.NONE,
    val thermalHeadroom: Float = -1f, // 0.0..1.0+ (-1 si no soportado)
    val isOverheatingAlert: Boolean = false,
)

data class SessionSummary(
    val peakWatts: Double = 0.0,
    val avgWatts: Double = 0.0,
    val maxTempC: Double = 0.0,
    val mahDelta: Double = 0.0,
    val durationSec: Long = 0L,
)

data class CpuMetrics(
    val usagePercent: Double = 0.0,
    val coreCount: Int = 0,
    val avgFreqMhz: Int = 0,
    val maxFreqMhz: Int = 0,
    val source: CpuSource = CpuSource.UNAVAILABLE,
    val cores: List<CpuCoreInfo> = emptyList(),
)

data class RamMetrics(
    val totalMb: Double = 0.0,
    val usedMb: Double = 0.0,
    val availableMb: Double = 0.0,
    val cachedMb: Double = 0.0,
    val zramTotalMb: Double = 0.0,
    val zramUsedMb: Double = 0.0,
) {
    val usedPercent: Float
        get() = if (totalMb > 0.0) ((usedMb / totalMb) * 100.0).toFloat().coerceIn(0f, 100f) else 0f
}

data class StorageMetrics(
    val totalGb: Double = 0.0,
    val usedGb: Double = 0.0,
    val freeGb: Double = 0.0,
) {
    val usedPercent: Float
        get() = if (totalGb > 0.0) ((usedGb / totalGb) * 100.0).toFloat().coerceIn(0f, 100f) else 0f
}

data class NetworkMetrics(
    val transportLabel: String = "Sin conexión",
    val rxBytesPerSec: Long = 0L,
    val txBytesPerSec: Long = 0L,
    val wifiLinkSpeedMbps: Int = -1,
    val wifiFrequencyMhz: Int = -1,
    val wifiRssiDbm: Int = 0,
    val isMetered: Boolean = false,
)

data class DisplayMetrics(
    val widthPx: Int = 0,
    val heightPx: Int = 0,
    val refreshRateHz: Float = 60f,
    val densityDpi: Int = 0,
    val brightnessPct: Int = -1,
)

data class HistorySeries(
    val watts: List<Float> = emptyList(),
    val currentMa: List<Float> = emptyList(),
    val tempC: List<Float> = emptyList(),
    val cpuPct: List<Float> = emptyList(),
    val ramPct: List<Float> = emptyList(),
    val wattsMin: Double = 0.0,
    val wattsMax: Double = 0.0,
    val tempMin: Double = 0.0,
    val tempMax: Double = 0.0,
)

data class DeviceInfo(
    val manufacturer: String = "",
    val model: String = "",
    val deviceCode: String = "",
    val socModel: String = "",
    val abi: String = "",
    val androidVersion: String = "",
    val sdkInt: Int = 0,
    val kernelVersion: String = "",
    val rustEngineVersion: String = "",
    val isRustActive: Boolean = false,
)

data class VoltSnapshot(
    val timestampMs: Long = 0L,
    val uptimeSeconds: Long = 0L,
    val power: PowerMetrics = PowerMetrics(),
    val thermal: ThermalMetrics = ThermalMetrics(),
    val session: SessionSummary = SessionSummary(),
    val cpu: CpuMetrics = CpuMetrics(),
    val ram: RamMetrics = RamMetrics(),
    val storage: StorageMetrics = StorageMetrics(),
    val network: NetworkMetrics = NetworkMetrics(),
    val display: DisplayMetrics = DisplayMetrics(),
    val history: HistorySeries = HistorySeries(),
)
