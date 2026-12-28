package com.voltpulse.app.data

import android.content.Context
import android.content.SharedPreferences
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class PreferencesRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val lock = Any()

    private val _preferences = MutableStateFlow(loadFromPrefs())
    val preferences: StateFlow<UserPreferences> = _preferences.asStateFlow()

    fun update(transform: (UserPreferences) -> UserPreferences) {
        synchronized(lock) {
            val sanitized = sanitize(transform(_preferences.value))
            _preferences.value = sanitized
            saveToPrefs(sanitized)
        }
    }

    fun toggleModuleVisibility(module: DashboardModule) {
        update { current ->
            val updatedHidden = if (module in current.hiddenModules) {
                current.hiddenModules - module
            } else {
                current.hiddenModules + module
            }
            current.copy(hiddenModules = updatedHidden)
        }
    }

    fun moveModule(module: DashboardModule, delta: Int) {
        if (delta == 0) return
        update { current ->
            if (module.tab == "energy") {
                val reordered = moveInList(current.energyModuleOrder, module, delta)
                current.copy(energyModuleOrder = reordered)
            } else {
                val reordered = moveInList(current.systemModuleOrder, module, delta)
                current.copy(systemModuleOrder = reordered)
            }
        }
    }

    fun selectLanguage(language: AppLanguage) {
        update { current ->
            current.copy(
                language = language,
                hasSelectedLanguage = true,
            )
        }
    }

    fun resetToDefaults() {
        synchronized(lock) {
            val preservedLanguage = _preferences.value.language
            prefs.edit()
                .clear()
                .putString(KEY_LANGUAGE, preservedLanguage.code)
                .putBoolean(KEY_HAS_SELECTED_LANGUAGE, true)
                .apply()
            _preferences.value = UserPreferences(
                language = preservedLanguage,
                hasSelectedLanguage = true,
            )
        }
    }

    private fun loadFromPrefs(): UserPreferences {
        val defaults = UserPreferences()
        val initialLanguage = if (prefs.contains(KEY_LANGUAGE)) {
            AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, null))
        } else {
            if (Locale.getDefault().language.equals("es", ignoreCase = true)) {
                AppLanguage.SPANISH
            } else {
                AppLanguage.ENGLISH
            }
        }
        val raw = UserPreferences(
            appearanceMode = enumByName(
                prefs.getString(KEY_APPEARANCE_MODE, null),
                defaults.appearanceMode,
            ),
            themePreset = ThemePreset.fromId(prefs.getString(KEY_THEME_PRESET, null)),
            darkPresetForSystem = ThemePreset.fromId(
                prefs.getString(KEY_DARK_PRESET_SYSTEM, defaults.darkPresetForSystem.id),
            ).takeIf { it.isDark } ?: defaults.darkPresetForSystem,
            lightPresetForSystem = ThemePreset.fromId(
                prefs.getString(KEY_LIGHT_PRESET_SYSTEM, defaults.lightPresetForSystem.id),
            ).takeIf { !it.isDark } ?: defaults.lightPresetForSystem,
            useCustomAccent = prefs.getBoolean(KEY_USE_CUSTOM_ACCENT, defaults.useCustomAccent),
            customAccentHue = prefs.getFloat(KEY_CUSTOM_ACCENT_HUE, defaults.customAccentHue),
            customAccentSaturation = prefs.getFloat(
                KEY_CUSTOM_ACCENT_SATURATION,
                defaults.customAccentSaturation,
            ),
            dynamicSemanticAccent = prefs.getBoolean(
                KEY_DYNAMIC_SEMANTIC_ACCENT,
                defaults.dynamicSemanticAccent,
            ),
            cardStyle = enumByName(prefs.getString(KEY_CARD_STYLE, null), defaults.cardStyle),
            cornerStyle = enumByName(prefs.getString(KEY_CORNER_STYLE, null), defaults.cornerStyle),
            heroGaugeStyle = enumByName(
                prefs.getString(KEY_HERO_GAUGE_STYLE, null),
                defaults.heroGaugeStyle,
            ),
            chartStyle = enumByName(prefs.getString(KEY_CHART_STYLE, null), defaults.chartStyle),
            density = enumByName(prefs.getString(KEY_DENSITY, null), defaults.density),
            energyModuleOrder = normalizeModuleOrder(
                raw = prefs.getString(KEY_ENERGY_MODULE_ORDER, null),
                defaults = DashboardModule.defaultEnergyOrder,
            ),
            systemModuleOrder = normalizeModuleOrder(
                raw = prefs.getString(KEY_SYSTEM_MODULE_ORDER, null),
                defaults = DashboardModule.defaultSystemOrder,
            ),
            hiddenModules = prefs.getStringSet(KEY_HIDDEN_MODULES, null)
                ?.mapNotNull { DashboardModule.fromId(it) }
                ?.toSet()
                ?: emptySet(),
            tempUnit = enumByName(prefs.getString(KEY_TEMP_UNIT, null), defaults.tempUnit),
            currentUnit = enumByName(prefs.getString(KEY_CURRENT_UNIT, null), defaults.currentUnit),
            sampleIntervalMs = prefs.getLong(KEY_SAMPLE_INTERVAL_MS, defaults.sampleIntervalMs),
            etaTargetPercent = prefs.getInt(KEY_ETA_TARGET_PCT, defaults.etaTargetPercent),
            polarityMode = enumByName(
                prefs.getString(KEY_POLARITY_MODE, null),
                defaults.polarityMode,
            ),
            designCapacityOverrideMah = prefs.getInt(
                KEY_DESIGN_CAPACITY_OVERRIDE_MAH,
                defaults.designCapacityOverrideMah,
            ),
            tempAlertThresholdC = prefs.getInt(
                KEY_TEMP_ALERT_THRESHOLD_C,
                defaults.tempAlertThresholdC,
            ),
            chargingNotificationEnabled = prefs.getBoolean(
                KEY_CHARGING_NOTIFICATION_ENABLED,
                defaults.chargingNotificationEnabled,
            ),
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS_ENABLED, defaults.hapticsEnabled),
            reducedAnimations = prefs.getBoolean(
                KEY_REDUCED_ANIMATIONS,
                defaults.reducedAnimations,
            ),
            language = initialLanguage,
            hasSelectedLanguage = prefs.getBoolean(KEY_HAS_SELECTED_LANGUAGE, false),
        )
        return sanitize(raw)
    }

    private fun saveToPrefs(p: UserPreferences) {
        prefs.edit()
            .putString(KEY_APPEARANCE_MODE, p.appearanceMode.name)
            .putString(KEY_THEME_PRESET, p.themePreset.id)
            .putString(KEY_DARK_PRESET_SYSTEM, p.darkPresetForSystem.id)
            .putString(KEY_LIGHT_PRESET_SYSTEM, p.lightPresetForSystem.id)
            .putBoolean(KEY_USE_CUSTOM_ACCENT, p.useCustomAccent)
            .putFloat(KEY_CUSTOM_ACCENT_HUE, p.customAccentHue)
            .putFloat(KEY_CUSTOM_ACCENT_SATURATION, p.customAccentSaturation)
            .putBoolean(KEY_DYNAMIC_SEMANTIC_ACCENT, p.dynamicSemanticAccent)
            .putString(KEY_CARD_STYLE, p.cardStyle.name)
            .putString(KEY_CORNER_STYLE, p.cornerStyle.name)
            .putString(KEY_HERO_GAUGE_STYLE, p.heroGaugeStyle.name)
            .putString(KEY_CHART_STYLE, p.chartStyle.name)
            .putString(KEY_DENSITY, p.density.name)
            .putString(KEY_ENERGY_MODULE_ORDER, serializeModuleOrder(p.energyModuleOrder))
            .putString(KEY_SYSTEM_MODULE_ORDER, serializeModuleOrder(p.systemModuleOrder))
            .putStringSet(KEY_HIDDEN_MODULES, p.hiddenModules.map { it.id }.toSet())
            .putString(KEY_TEMP_UNIT, p.tempUnit.name)
            .putString(KEY_CURRENT_UNIT, p.currentUnit.name)
            .putLong(KEY_SAMPLE_INTERVAL_MS, p.sampleIntervalMs)
            .putInt(KEY_ETA_TARGET_PCT, p.etaTargetPercent)
            .putString(KEY_POLARITY_MODE, p.polarityMode.name)
            .putInt(KEY_DESIGN_CAPACITY_OVERRIDE_MAH, p.designCapacityOverrideMah)
            .putInt(KEY_TEMP_ALERT_THRESHOLD_C, p.tempAlertThresholdC)
            .putBoolean(KEY_CHARGING_NOTIFICATION_ENABLED, p.chargingNotificationEnabled)
            .putBoolean(KEY_HAPTICS_ENABLED, p.hapticsEnabled)
            .putBoolean(KEY_REDUCED_ANIMATIONS, p.reducedAnimations)
            .putString(KEY_LANGUAGE, p.language.code)
            .putBoolean(KEY_HAS_SELECTED_LANGUAGE, p.hasSelectedLanguage)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "voltpulse_prefs"

        private const val KEY_APPEARANCE_MODE = "appearance_mode"
        private const val KEY_THEME_PRESET = "theme_preset"
        private const val KEY_DARK_PRESET_SYSTEM = "dark_preset_system"
        private const val KEY_LIGHT_PRESET_SYSTEM = "light_preset_system"
        private const val KEY_USE_CUSTOM_ACCENT = "use_custom_accent"
        private const val KEY_CUSTOM_ACCENT_HUE = "custom_accent_hue"
        private const val KEY_CUSTOM_ACCENT_SATURATION = "custom_accent_saturation"
        private const val KEY_DYNAMIC_SEMANTIC_ACCENT = "dynamic_semantic_accent"
        private const val KEY_CARD_STYLE = "card_style"
        private const val KEY_CORNER_STYLE = "corner_style"
        private const val KEY_HERO_GAUGE_STYLE = "hero_gauge_style"
        private const val KEY_CHART_STYLE = "chart_style"
        private const val KEY_DENSITY = "density"
        private const val KEY_ENERGY_MODULE_ORDER = "energy_module_order"
        private const val KEY_SYSTEM_MODULE_ORDER = "system_module_order"
        private const val KEY_HIDDEN_MODULES = "hidden_modules"
        private const val KEY_TEMP_UNIT = "temp_unit"
        private const val KEY_CURRENT_UNIT = "current_unit"
        private const val KEY_SAMPLE_INTERVAL_MS = "sample_interval_ms"
        private const val KEY_ETA_TARGET_PCT = "eta_target_pct"
        private const val KEY_POLARITY_MODE = "polarity_mode"
        private const val KEY_DESIGN_CAPACITY_OVERRIDE_MAH = "design_capacity_override_mah"
        private const val KEY_TEMP_ALERT_THRESHOLD_C = "temp_alert_threshold_c"
        private const val KEY_CHARGING_NOTIFICATION_ENABLED = "charging_notification_enabled"
        private const val KEY_HAPTICS_ENABLED = "haptics_enabled"
        private const val KEY_REDUCED_ANIMATIONS = "reduced_animations"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_HAS_SELECTED_LANGUAGE = "has_selected_language"

        fun serializeModuleOrder(order: List<DashboardModule>): String =
            order.joinToString(",") { it.id }

        fun normalizeModuleOrder(
            raw: String?,
            defaults: List<DashboardModule>,
        ): List<DashboardModule> {
            val allowed = defaults.toSet()
            val result = ArrayList<DashboardModule>(defaults.size)
            if (!raw.isNullOrBlank()) {
                for (token in raw.split(',')) {
                    val module = DashboardModule.fromId(token.trim()) ?: continue
                    if (module in allowed && module !in result) {
                        result.add(module)
                    }
                }
            }
            for (module in defaults) {
                if (module !in result) {
                    result.add(module)
                }
            }
            return result
        }

        fun moveInList(
            order: List<DashboardModule>,
            module: DashboardModule,
            delta: Int,
        ): List<DashboardModule> {
            val index = order.indexOf(module)
            if (index < 0) return order
            val targetIndex = (index + delta).coerceIn(0, order.lastIndex)
            if (targetIndex == index) return order
            val mutable = order.toMutableList()
            val item = mutable.removeAt(index)
            mutable.add(targetIndex, item)
            return mutable
        }

        private fun sanitize(p: UserPreferences): UserPreferences = p.copy(
            customAccentHue = p.customAccentHue.takeIf { it.isFinite() }?.coerceIn(0f, 360f) ?: 160f,
            customAccentSaturation =
                p.customAccentSaturation.takeIf { it.isFinite() }?.coerceIn(0.2f, 1.0f) ?: 0.85f,
            energyModuleOrder = normalizeModuleOrder(
                serializeModuleOrder(p.energyModuleOrder),
                DashboardModule.defaultEnergyOrder,
            ),
            systemModuleOrder = normalizeModuleOrder(
                serializeModuleOrder(p.systemModuleOrder),
                DashboardModule.defaultSystemOrder,
            ),
            sampleIntervalMs = p.sampleIntervalMs.coerceIn(500L, 3000L),
            etaTargetPercent = p.etaTargetPercent.coerceIn(80, 100),
            designCapacityOverrideMah = p.designCapacityOverrideMah.coerceAtLeast(0),
            tempAlertThresholdC = p.tempAlertThresholdC.coerceIn(38, 48),
        )

        private inline fun <reified T : Enum<T>> enumByName(name: String?, fallback: T): T {
            if (name.isNullOrBlank()) return fallback
            return enumValues<T>().firstOrNull { it.name == name } ?: fallback
        }
    }
}
