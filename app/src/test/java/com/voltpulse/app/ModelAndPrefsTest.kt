package com.voltpulse.app

import com.voltpulse.app.data.PreferencesRepository
import com.voltpulse.app.model.AppLanguage
import com.voltpulse.app.model.CardStyle
import com.voltpulse.app.model.ChargeTier
import com.voltpulse.app.model.ChartStyle
import com.voltpulse.app.model.CornerStyle
import com.voltpulse.app.model.CpuCoreInfo
import com.voltpulse.app.model.CpuSource
import com.voltpulse.app.model.DashboardModule
import com.voltpulse.app.model.HeroGaugeStyle
import com.voltpulse.app.model.PlugSource
import com.voltpulse.app.model.PolarityMode
import com.voltpulse.app.model.RamMetrics
import com.voltpulse.app.model.StorageMetrics
import com.voltpulse.app.model.ThemeAppearanceMode
import com.voltpulse.app.model.ThemePreset
import com.voltpulse.app.model.ThermalLevel
import com.voltpulse.app.model.UiDensity
import com.voltpulse.app.model.UserPreferences
import com.voltpulse.app.nativebridge.NativeTelemetryBridge.SnapshotIdx
import com.voltpulse.app.ui.theme.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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

    @Test
    fun appLanguageFromCodeResolvesAndFallsBackToEnglish() {
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromCode("es"))
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromCode("ES"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode(null))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("fr"))
    }

    @Test
    fun userPreferencesDefaultHasSelectedLanguageFalse() {
        val defaults = UserPreferences()
        assertFalse(defaults.hasSelectedLanguage)
    }

    @Test
    fun stringsForEnglishAndSpanishCoverCoreStringsAndAllEnumMaps() {
        val en = stringsFor(AppLanguage.ENGLISH)
        val es = stringsFor(AppLanguage.SPANISH)

        assertNotEquals(en.tabEnergy, es.tabEnergy)
        assertNotEquals(en.tabSystem, es.tabSystem)
        assertNotEquals(en.tabDevice, es.tabDevice)
        assertNotEquals(en.tabThemes, es.tabThemes)

        for (strings in listOf(en, es)) {
            val coreStrings = listOf(
                strings.tabEnergy,
                strings.tabSystem,
                strings.tabDevice,
                strings.tabThemes,
                strings.badgeLive,
                strings.badgePaused,
                strings.onboardingTitleEn,
                strings.onboardingTitleEs,
                strings.onboardingSubtitle,
                strings.onboardingContinue,
                strings.labelCurrent,
                strings.labelVoltage,
                strings.labelTemp,
                strings.labelBattery,
                strings.energyTrendTitle,
                strings.thermalTitle,
                strings.chargerTitle,
                strings.sessionTitle,
                strings.cpuTitle,
                strings.ramTitle,
                strings.storageTitle,
                strings.networkTitle,
                strings.networkDisconnected,
                strings.displayTitle,
                strings.rustEngineTitle,
                strings.hardwareTitle,
                strings.batteryTechTitle,
                strings.customizeLanguageTitle,
                strings.customizeThemesTitle,
                strings.customizeResetButton,
            )
            assertTrue(coreStrings.all { it.isNotBlank() })

            assertEnumMapComplete(ChargeTier.entries, strings.chargeTierLabels)
            assertEnumMapComplete(PlugSource.entries, strings.plugSourceLabels)
            assertEnumMapComplete(ThermalLevel.entries, strings.thermalLevelLabels)
            assertEnumMapComplete(CpuSource.entries, strings.cpuSourceLabels)
            assertEnumMapComplete(ThemeAppearanceMode.entries, strings.appearanceModeLabels)
            assertEnumMapComplete(CardStyle.entries, strings.cardStyleLabels)
            assertEnumMapComplete(CornerStyle.entries, strings.cornerStyleLabels)
            assertEnumMapComplete(HeroGaugeStyle.entries, strings.heroGaugeStyleLabels)
            assertEnumMapComplete(ChartStyle.entries, strings.chartStyleLabels)
            assertEnumMapComplete(UiDensity.entries, strings.densityLabels)
            assertEnumMapComplete(PolarityMode.entries, strings.polarityModeLabels)
            assertEnumMapComplete(DashboardModule.entries, strings.dashboardModuleLabels)
        }
    }

    @Test
    fun localizeBatteryHealthAndTransportWorkForBothLanguages() {
        val en = stringsFor(AppLanguage.ENGLISH)
        val es = stringsFor(AppLanguage.SPANISH)

        assertEquals("Good", en.localizeBatteryHealth("Buena"))
        assertEquals("Buena", es.localizeBatteryHealth("Good"))
        assertEquals("Overheated", en.localizeBatteryHealth("Sobrecalentada"))
        assertEquals("Sobrecalentada", es.localizeBatteryHealth("overheat"))
        assertEquals("Damaged", en.localizeBatteryHealth("Dañada"))
        assertEquals("Dañada", es.localizeBatteryHealth("dead"))
        assertEquals("Over voltage", en.localizeBatteryHealth("Sobretensión"))
        assertEquals("Sobretensión", es.localizeBatteryHealth("over voltage"))
        assertEquals("Cold", en.localizeBatteryHealth("Fría"))
        assertEquals("Fría", es.localizeBatteryHealth("cold"))
        assertEquals("Unknown", en.localizeBatteryHealth("Desconocida"))
        assertEquals("Desconocida", es.localizeBatteryHealth(""))
        assertEquals("CustomStatus", en.localizeBatteryHealth("CustomStatus"))

        assertEquals("Disconnected", en.localizeTransport("Sin conexión"))
        assertEquals("Sin conexión", es.localizeTransport("Disconnected"))
        assertEquals("Sin conexión", es.localizeTransport(""))
        assertEquals("Cellular", en.localizeTransport("Celular"))
        assertEquals("Celular", es.localizeTransport("Cellular"))
        assertEquals("Connected", en.localizeTransport("Conectado"))
        assertEquals("Conectado", es.localizeTransport("Connected"))
        assertEquals("Wi-Fi", en.localizeTransport("wifi"))
        assertEquals("Ethernet", es.localizeTransport("ethernet"))
        assertEquals("Bluetooth", es.localizeTransport("bluetooth"))
        assertEquals("VPN", es.localizeTransport("vpn"))
        assertEquals("Satellite", en.localizeTransport("Satellite"))
        assertEquals("Stop monitoring", en.notifStopMonitoring)
        assertEquals("Detener monitoreo", es.notifStopMonitoring)
    }

    private fun <E : Enum<E>> assertEnumMapComplete(entries: List<E>, map: Map<E, String>) {
        assertEquals(entries.toSet(), map.keys)
        for (entry in entries) {
            assertTrue("Blank label for $entry", !map[entry].isNullOrBlank())
        }
    }
}
