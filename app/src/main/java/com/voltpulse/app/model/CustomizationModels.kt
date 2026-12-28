package com.voltpulse.app.model

enum class AppLanguage(val code: String, val nativeName: String) {
    ENGLISH("en", "English"),
    SPANISH("es", "Español");

    companion object {
        fun fromCode(code: String?): AppLanguage = when (code?.lowercase()) {
            "es" -> SPANISH
            "en" -> ENGLISH
            else -> ENGLISH
        }
    }
}

enum class ThemePreset(val id: String, val displayName: String, val isDark: Boolean) {
    OBSIDIAN_OLED("obsidian_oled", "Obsidian OLED", true),
    MIDNIGHT_SLATE("midnight_slate", "Midnight Slate", true),
    NORDIC_FROST("nordic_frost", "Nordic Frost", true),
    AMBER_CARBON("amber_carbon", "Amber Carbon", true),
    CRIMSON_PULSE("crimson_pulse", "Crimson Pulse", true),
    VIOLET_NEBULA("violet_nebula", "Violet Nebula", true),
    PORCELAIN_LIGHT("porcelain_light", "Porcelain Light", false),
    PAPER_WARM("paper_warm", "Paper Warm", false);

    companion object {
        fun fromId(id: String?): ThemePreset = entries.firstOrNull { it.id == id } ?: OBSIDIAN_OLED
    }
}

enum class ThemeAppearanceMode(val labelEs: String) {
    PRESET("Manual"),
    FOLLOW_SYSTEM("Sistema");
}

enum class CardStyle(val labelEs: String) {
    HAIRLINE("Hairline"),
    ELEVATED("Elevada"),
    GLASS("Cristal"),
    PURE_AMOLED("AMOLED"),
}

enum class CornerStyle(val labelEs: String, val radiusDp: Int) {
    COMPACT("Compacto", 12),
    BALANCED("Equilibrado", 20),
    SOFT("Suave", 28),
}

enum class HeroGaugeStyle(val labelEs: String) {
    RADIAL_RING("Anillo"),
    SPEEDOMETER_ARC("Velocímetro"),
    MINIMAL_BAR("Barra"),
}

enum class ChartStyle(val labelEs: String) {
    GRADIENT_LINE("Gradiente"),
    THIN_LINE("Línea fina"),
    BARS("Barras"),
}

enum class UiDensity(val labelEs: String) {
    COMPACT("Compacta"),
    COMFORTABLE("Cómoda"),
    SPACIOUS("Amplia"),
}

enum class TempUnit(val symbol: String) {
    CELSIUS("°C"),
    FAHRENHEIT("°F"),
}

enum class CurrentUnit(val symbol: String) {
    MILLIAMPS("mA"),
    AMPS("A"),
}

enum class PolarityMode(val code: Int, val labelEs: String) {
    AUTO(0, "Automática"),
    INVERT(1, "Invertida"),
    NORMAL(2, "Normal"),
}

enum class DashboardModule(val id: String, val tab: String, val labelEs: String) {
    // Tab Energía
    POWER_SPARKLINE("power_sparkline", "energy", "Gráfica de potencia"),
    THERMAL_CARD("thermal_card", "energy", "Térmica y Headroom"),
    CHARGER_SPECS("charger_specs", "energy", "Cargador y salud"),
    SESSION_SUMMARY("session_summary", "energy", "Sesión actual"),
    // Tab Sistema
    CPU_CLUSTERS("cpu_clusters", "system", "CPU y clústeres"),
    RAM_ZRAM("ram_zram", "system", "RAM y ZRAM"),
    STORAGE("storage", "system", "Almacenamiento"),
    NETWORK("network", "system", "Red y Wi-Fi"),
    DISPLAY("display", "system", "Pantalla y Hz");

    companion object {
        val defaultEnergyOrder = listOf(POWER_SPARKLINE, THERMAL_CARD, CHARGER_SPECS, SESSION_SUMMARY)
        val defaultSystemOrder = listOf(CPU_CLUSTERS, RAM_ZRAM, STORAGE, NETWORK, DISPLAY)
        fun fromId(id: String): DashboardModule? = entries.firstOrNull { it.id == id }
    }
}

data class UserPreferences(
    val appearanceMode: ThemeAppearanceMode = ThemeAppearanceMode.PRESET,
    val themePreset: ThemePreset = ThemePreset.OBSIDIAN_OLED,
    val darkPresetForSystem: ThemePreset = ThemePreset.OBSIDIAN_OLED,
    val lightPresetForSystem: ThemePreset = ThemePreset.PORCELAIN_LIGHT,
    val useCustomAccent: Boolean = false,
    val customAccentHue: Float = 160f,         // 0..360
    val customAccentSaturation: Float = 0.85f, // 0.2..1.0
    val dynamicSemanticAccent: Boolean = true,
    val cardStyle: CardStyle = CardStyle.HAIRLINE,
    val cornerStyle: CornerStyle = CornerStyle.BALANCED,
    val heroGaugeStyle: HeroGaugeStyle = HeroGaugeStyle.RADIAL_RING,
    val chartStyle: ChartStyle = ChartStyle.GRADIENT_LINE,
    val density: UiDensity = UiDensity.COMFORTABLE,
    val energyModuleOrder: List<DashboardModule> = DashboardModule.defaultEnergyOrder,
    val systemModuleOrder: List<DashboardModule> = DashboardModule.defaultSystemOrder,
    val hiddenModules: Set<DashboardModule> = emptySet(),
    val tempUnit: TempUnit = TempUnit.CELSIUS,
    val currentUnit: CurrentUnit = CurrentUnit.MILLIAMPS,
    val sampleIntervalMs: Long = 1000L, // 500, 1000, 2000, 3000
    val etaTargetPercent: Int = 100,    // 80, 85, 90, 100
    val polarityMode: PolarityMode = PolarityMode.AUTO,
    val designCapacityOverrideMah: Int = 0, // 0 = auto
    val tempAlertThresholdC: Int = 42,      // 38..48
    val chargingNotificationEnabled: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val reducedAnimations: Boolean = false,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val hasSelectedLanguage: Boolean = false,
)
