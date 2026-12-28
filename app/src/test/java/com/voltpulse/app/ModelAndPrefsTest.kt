package com.voltpulse.app

import com.voltpulse.app.data.PreferencesRepository
import com.voltpulse.app.model.ChargeTier
import com.voltpulse.app.model.CpuCoreInfo
import com.voltpulse.app.model.DashboardModule
import com.voltpulse.app.model.PlugSource
import com.voltpulse.app.model.RamMetrics
import com.voltpulse.app.model.StorageMetrics
import com.voltpulse.app.model.ThemePreset
import com.voltpulse.app.model.ThermalLevel
import com.voltpulse.app.nativebridge.NativeTelemetryBridge.SnapshotIdx
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelAndPrefsTest {

    @Test
    fun chargeTierFromCodeMapsAllEntriesAndFallsBack() {
        assertEquals(ChargeTier.DISCHARGING, ChargeTier.fromCode(0))
        assertEquals(ChargeTier.FULL, ChargeTier.fromCode(1))
        assertEquals(ChargeTier.TRICKLE, ChargeTier.fromCode(2))
        assertEquals(ChargeTier.STANDARD, ChargeTier.fromCode(3))
        assertEquals(ChargeTier.FAST, ChargeTier.fromCode(4))
        assertEquals(ChargeTier.SUPER_FAST, ChargeTier.fromCode(5))
        assertEquals(ChargeTier.HYPER_CHARGE, ChargeTier.fromCode(6))
        assertEquals(ChargeTier.WIRELESS, ChargeTier.fromCode(7))
        assertEquals(ChargeTier.DISCHARGING, ChargeTier.fromCode(99))
        assertEquals(ChargeTier.DISCHARGING, ChargeTier.fromCode(-1))
    }

    @Test
    fun plugSourceFromCodeMapsAllEntriesAndFallsBack() {
        assertEquals(PlugSource.NONE, PlugSource.fromCode(0))
        assertEquals(PlugSource.AC, PlugSource.fromCode(1))
        assertEquals(PlugSource.USB, PlugSource.fromCode(2))
        assertEquals(PlugSource.WIRELESS, PlugSource.fromCode(4))
        assertEquals(PlugSource.NONE, PlugSource.fromCode(3))
        assertEquals(PlugSource.NONE, PlugSource.fromCode(-5))
    }

    @Test
    fun thermalLevelFromSeverityMapsAllEntriesAndFallsBack() {
        assertEquals(ThermalLevel.NONE, ThermalLevel.fromSeverity(0))
        assertEquals(ThermalLevel.LIGHT, ThermalLevel.fromSeverity(1))
        assertEquals(ThermalLevel.MODERATE, ThermalLevel.fromSeverity(2))
        assertEquals(ThermalLevel.SEVERE, ThermalLevel.fromSeverity(3))
        assertEquals(ThermalLevel.CRITICAL, ThermalLevel.fromSeverity(4))
        assertEquals(ThermalLevel.EMERGENCY, ThermalLevel.fromSeverity(5))
        assertEquals(ThermalLevel.SHUTDOWN, ThermalLevel.fromSeverity(6))
        assertEquals(ThermalLevel.NONE, ThermalLevel.fromSeverity(42))
    }

    @Test
    fun cpuCoreUtilizationRatioHandlesBoundsAndEqualFrequencies() {
        val mid = CpuCoreInfo(index = 0, minMhz = 500, curMhz = 1500, maxMhz = 2500)
        assertEquals(0.5f, mid.utilizationRatio, 0.0001f)

        val clampedHigh = CpuCoreInfo(index = 1, minMhz = 500, curMhz = 3000, maxMhz = 2500)
        assertEquals(1f, clampedHigh.utilizationRatio, 0.0001f)

        val clampedLow = CpuCoreInfo(index = 2, minMhz = 500, curMhz = 100, maxMhz = 2500)
        assertEquals(0f, clampedLow.utilizationRatio, 0.0001f)

        val fixed = CpuCoreInfo(index = 3, minMhz = 1800, curMhz = 900, maxMhz = 1800)
        assertEquals(0.5f, fixed.utilizationRatio, 0.0001f)

        val zeroMax = CpuCoreInfo(index = 4, minMhz = 0, curMhz = 500, maxMhz = 0)
        assertEquals(0f, zeroMax.utilizationRatio, 0.0001f)
    }

    @Test
    fun ramAndStorageUsedPercentComputeSafely() {
        val ram = RamMetrics(totalMb = 8192.0, usedMb = 4096.0, availableMb = 4096.0)
        assertEquals(50f, ram.usedPercent, 0.001f)
        assertEquals(0f, RamMetrics(totalMb = 0.0, usedMb = 100.0).usedPercent, 0.001f)
        assertEquals(100f, RamMetrics(totalMb = 100.0, usedMb = 150.0).usedPercent, 0.001f)

        val storage = StorageMetrics(totalGb = 256.0, usedGb = 64.0, freeGb = 192.0)
        assertEquals(25f, storage.usedPercent, 0.001f)
        assertEquals(0f, StorageMetrics(totalGb = 0.0, usedGb = 10.0).usedPercent, 0.001f)
    }

    @Test
    fun dashboardModuleFromIdAndOrderNormalization() {
        assertEquals(DashboardModule.POWER_SPARKLINE, DashboardModule.fromId("power_sparkline"))
        assertEquals(DashboardModule.DISPLAY, DashboardModule.fromId("display"))
        assertNull(DashboardModule.fromId("unknown_module"))

        val normalized = PreferencesRepository.normalizeModuleOrder(
            raw = "session_summary,invalid,session_summary,thermal_card,cpu_clusters",
            defaults = DashboardModule.defaultEnergyOrder,
        )
        assertEquals(
            listOf(
                DashboardModule.SESSION_SUMMARY,
                DashboardModule.THERMAL_CARD,
                DashboardModule.POWER_SPARKLINE,
                DashboardModule.CHARGER_SPECS,
            ),
            normalized,
        )

        val moved = PreferencesRepository.moveInList(
            DashboardModule.defaultEnergyOrder,
            DashboardModule.POWER_SPARKLINE,
            delta = 1,
        )
        assertEquals(DashboardModule.THERMAL_CARD, moved[0])
        assertEquals(DashboardModule.POWER_SPARKLINE, moved[1])
    }

    @Test
    fun themePresetFromIdResolvesAllPresetsAndFallback() {
        for (preset in ThemePreset.entries) {
            assertEquals(preset, ThemePreset.fromId(preset.id))
        }
        assertEquals(ThemePreset.OBSIDIAN_OLED, ThemePreset.fromId(null))
        assertEquals(ThemePreset.OBSIDIAN_OLED, ThemePreset.fromId("missing_theme"))
    }

    @Test
    fun snapshotIndicesCoverExactRangeZeroToThirtyOne() {
        val indices = listOf(
            SnapshotIdx.WATTS_INSTANT,
            SnapshotIdx.WATTS_SMOOTHED,
            SnapshotIdx.CURRENT_MA_INSTANT,
            SnapshotIdx.CURRENT_MA_SMOOTHED,
            SnapshotIdx.VOLTAGE_VOLTS,
            SnapshotIdx.TEMPERATURE_C,
            SnapshotIdx.ETA_SECONDS,
            SnapshotIdx.CHARGE_TIER_CODE,
            SnapshotIdx.ESTIMATED_CAPACITY_MAH,
            SnapshotIdx.HEALTH_PERCENT,
            SnapshotIdx.PEAK_WATTS,
            SnapshotIdx.AVG_WATTS,
            SnapshotIdx.MAX_TEMP_C,
            SnapshotIdx.MAH_DELTA,
            SnapshotIdx.SESSION_DURATION_SEC,
            SnapshotIdx.CPU_USAGE_PERCENT,
            SnapshotIdx.CPU_CORE_COUNT,
            SnapshotIdx.CPU_AVG_FREQ_MHZ,
            SnapshotIdx.CPU_MAX_FREQ_MHZ,
            SnapshotIdx.CPU_SOURCE_CODE,
            SnapshotIdx.RAM_TOTAL_MB,
            SnapshotIdx.RAM_USED_MB,
            SnapshotIdx.RAM_AVAILABLE_MB,
            SnapshotIdx.RAM_CACHED_MB,
            SnapshotIdx.ZRAM_TOTAL_MB,
            SnapshotIdx.ZRAM_USED_MB,
            SnapshotIdx.UPTIME_SECONDS,
            SnapshotIdx.WATTS_MIN,
            SnapshotIdx.WATTS_MAX,
            SnapshotIdx.TEMP_MIN,
            SnapshotIdx.TEMP_MAX,
            SnapshotIdx.MAX_CHARGER_WATTS,
        )

        assertEquals(SnapshotIdx.SNAPSHOT_SIZE, indices.size)
        assertEquals((0..31).toList(), indices)
        assertTrue(indices.distinct().size == 32)
    }
}
