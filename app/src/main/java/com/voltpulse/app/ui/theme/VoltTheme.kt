package com.voltpulse.app.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.voltpulse.app.model.CardStyle
import com.voltpulse.app.model.ChargeTier
import com.voltpulse.app.model.ChartStyle
import com.voltpulse.app.model.HeroGaugeStyle
import com.voltpulse.app.model.ThemeAppearanceMode
import com.voltpulse.app.model.ThemePreset
import com.voltpulse.app.model.ThermalLevel
import com.voltpulse.app.model.UiDensity
import com.voltpulse.app.model.UserPreferences
import com.voltpulse.app.model.VoltSnapshot
import kotlin.math.abs

@Immutable
data class VoltColors(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val surfaceGlass: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val good: Color,
    val warn: Color,
    val danger: Color,
)

@Immutable
data class VoltStyle(
    val colors: VoltColors,
    val cardStyle: CardStyle,
    val cornerRadius: Dp,
    val density: UiDensity,
    val cardPadding: Dp,
    val sectionGap: Dp,
    val itemGap: Dp,
    val chartStyle: ChartStyle,
    val heroGaugeStyle: HeroGaugeStyle,
    val reducedAnimations: Boolean,
    val hapticsEnabled: Boolean,
)

fun paletteFor(preset: ThemePreset): VoltColors = when (preset) {
    ThemePreset.OBSIDIAN_OLED -> VoltColors(
        isDark = true,
        canvas = Color(0xFF000000),
        surface = Color(0xFF0B0E14),
        surfaceAlt = Color(0xFF121722),
        surfaceGlass = Color(0xCC0D121A),
        border = Color(0xFF1B2230),
        textPrimary = Color(0xFFF3F6FA),
        textSecondary = Color(0xFF94A3B8),
        textTertiary = Color(0xFF64748B),
        accent = Color(0xFF10B981),
        accentSoft = Color(0x2610B981),
        onAccent = Color(0xFF021C14),
        good = Color(0xFF10B981),
        warn = Color(0xFFF59E0B),
        danger = Color(0xFFFB7185),
    )

    ThemePreset.MIDNIGHT_SLATE -> VoltColors(
        isDark = true,
        canvas = Color(0xFF0B1120),
        surface = Color(0xFF131C31),
        surfaceAlt = Color(0xFF1A2540),
        surfaceGlass = Color(0xCC131C31),
        border = Color(0xFF22304C),
        textPrimary = Color(0xFFF1F5F9),
        textSecondary = Color(0xFF97A9C3),
        textTertiary = Color(0xFF657996),
        accent = Color(0xFF38BDF8),
        accentSoft = Color(0x2638BDF8),
        onAccent = Color(0xFF041A29),
        good = Color(0xFF34D399),
        warn = Color(0xFFFBBF24),
        danger = Color(0xFFFB7185),
    )

    ThemePreset.NORDIC_FROST -> VoltColors(
        isDark = true,
        canvas = Color(0xFF0F141B),
        surface = Color(0xFF171F2A),
        surfaceAlt = Color(0xFF1E2938),
        surfaceGlass = Color(0xCC171F2A),
        border = Color(0xFF273446),
        textPrimary = Color(0xFFECF3F8),
        textSecondary = Color(0xFF96A9BA),
        textTertiary = Color(0xFF66798C),
        accent = Color(0xFF5EEAD4),
        accentSoft = Color(0x265EEAD4),
        onAccent = Color(0xFF04211D),
        good = Color(0xFF4ADE80),
        warn = Color(0xFFFBBF24),
        danger = Color(0xFFF87171),
    )

    ThemePreset.AMBER_CARBON -> VoltColors(
        isDark = true,
        canvas = Color(0xFF0B0A08),
        surface = Color(0xFF15130F),
        surfaceAlt = Color(0xFF1F1C16),
        surfaceGlass = Color(0xCC15130F),
        border = Color(0xFF2A251D),
        textPrimary = Color(0xFFF7F3EC),
        textSecondary = Color(0xFFA89F91),
        textTertiary = Color(0xFF756C5F),
        accent = Color(0xFFF59E0B),
        accentSoft = Color(0x26F59E0B),
        onAccent = Color(0xFF1F1300),
        good = Color(0xFF34D399),
        warn = Color(0xFFFBBF24),
        danger = Color(0xFFFB7185),
    )

    ThemePreset.CRIMSON_PULSE -> VoltColors(
        isDark = true,
        canvas = Color(0xFF0C080A),
        surface = Color(0xFF171014),
        surfaceAlt = Color(0xFF21171D),
        surfaceGlass = Color(0xCC171014),
        border = Color(0xFF2E1E26),
        textPrimary = Color(0xFFF8F1F4),
        textSecondary = Color(0xFFB39BA6),
        textTertiary = Color(0xFF7D6671),
        accent = Color(0xFFFB7185),
        accentSoft = Color(0x26FB7185),
        onAccent = Color(0xFF2B060D),
        good = Color(0xFF34D399),
        warn = Color(0xFFFBBF24),
        danger = Color(0xFFF43F5E),
    )

    ThemePreset.VIOLET_NEBULA -> VoltColors(
        isDark = true,
        canvas = Color(0xFF09070F),
        surface = Color(0xFF130F21),
        surfaceAlt = Color(0xFF1C1630),
        surfaceGlass = Color(0xCC130F21),
        border = Color(0xFF261E3D),
        textPrimary = Color(0xFFF4F1FC),
        textSecondary = Color(0xFFA49BBD),
        textTertiary = Color(0xFF70678A),
        accent = Color(0xFFA78BFA),
        accentSoft = Color(0x26A78BFA),
        onAccent = Color(0xFF160B36),
        good = Color(0xFF34D399),
        warn = Color(0xFFFBBF24),
        danger = Color(0xFFFB7185),
    )

    ThemePreset.PORCELAIN_LIGHT -> VoltColors(
        isDark = false,
        canvas = Color(0xFFF4F6F9),
        surface = Color(0xFFFFFFFF),
        surfaceAlt = Color(0xFFECEFF4),
        surfaceGlass = Color(0xD9FFFFFF),
        border = Color(0xFFE2E8F0),
        textPrimary = Color(0xFF0F172A),
        textSecondary = Color(0xFF475569),
        textTertiary = Color(0xFF64748B),
        accent = Color(0xFF059669),
        accentSoft = Color(0x1F059669),
        onAccent = Color(0xFFFFFFFF),
        good = Color(0xFF059669),
        warn = Color(0xFFD97706),
        danger = Color(0xFFE11D48),
    )

    ThemePreset.PAPER_WARM -> VoltColors(
        isDark = false,
        canvas = Color(0xFFF6F2EA),
        surface = Color(0xFFFFFDF8),
        surfaceAlt = Color(0xFFEFE9DC),
        surfaceGlass = Color(0xD9FFFDF8),
        border = Color(0xFFE5DCCB),
        textPrimary = Color(0xFF1C1917),
        textSecondary = Color(0xFF57534E),
        textTertiary = Color(0xFF78716C),
        accent = Color(0xFFB45309),
        accentSoft = Color(0x1FB45309),
        onAccent = Color(0xFFFFFFFF),
        good = Color(0xFF047857),
        warn = Color(0xFFC2410C),
        danger = Color(0xFFBE123C),
    )
}

fun hsvToColor(hue: Float, sat: Float, value: Float): Color {
    val h = ((hue % 360f) + 360f) % 360f
    val s = sat.coerceIn(0f, 1f)
    val v = value.coerceIn(0f, 1f)
    val c = v * s
    val x = c * (1f - abs((h / 60f) % 2f - 1f))
    val m = v - c
    val (r1, g1, b1) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(
        red = (r1 + m).coerceIn(0f, 1f),
        green = (g1 + m).coerceIn(0f, 1f),
        blue = (b1 + m).coerceIn(0f, 1f),
        alpha = 1f,
    )
}

private fun contrastOnColor(bg: Color): Color =
    if (bg.luminance() > 0.45f) Color(0xFF0B1117) else Color(0xFFFFFFFF)

private fun applyAccent(base: VoltColors, accent: Color): VoltColors = base.copy(
    accent = accent,
    accentSoft = accent.copy(alpha = if (base.isDark) 0.16f else 0.12f),
    onAccent = contrastOnColor(accent),
)

private fun blendColors(from: Color, to: Color, fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    return Color(
        red = from.red + (to.red - from.red) * t,
        green = from.green + (to.green - from.green) * t,
        blue = from.blue + (to.blue - from.blue) * t,
        alpha = from.alpha + (to.alpha - from.alpha) * t,
    )
}

fun resolvePreset(prefs: UserPreferences, systemDark: Boolean): ThemePreset = when (prefs.appearanceMode) {
    ThemeAppearanceMode.PRESET -> prefs.themePreset
    ThemeAppearanceMode.FOLLOW_SYSTEM -> if (systemDark) {
        if (prefs.darkPresetForSystem.isDark) prefs.darkPresetForSystem else ThemePreset.OBSIDIAN_OLED
    } else {
        if (!prefs.lightPresetForSystem.isDark) prefs.lightPresetForSystem else ThemePreset.PORCELAIN_LIGHT
    }
}

fun resolveColors(
    prefs: UserPreferences,
    snapshot: VoltSnapshot,
    systemDark: Boolean,
): VoltColors {
    val preset = resolvePreset(prefs, systemDark)
    val base = paletteFor(preset)

    if (prefs.useCustomAccent) {
        val value = if (base.isDark) 0.94f else 0.66f
        val custom = hsvToColor(prefs.customAccentHue, prefs.customAccentSaturation, value)
        return applyAccent(base, custom)
    }

    if (!prefs.dynamicSemanticAccent) return base

    val power = snapshot.power
    val thermal = snapshot.thermal
    val tempC = if (thermal.batteryTempC > 0.0) thermal.batteryTempC else power.temperatureC

    val semanticAccent: Color? = when {
        thermal.isOverheatingAlert || thermal.thermalLevel.severity >= ThermalLevel.SEVERE.severity -> {
            blendColors(base.accent, base.danger, 0.85f)
        }
        thermal.thermalLevel == ThermalLevel.MODERATE || tempC >= prefs.tempAlertThresholdC - 2.0 -> {
            blendColors(base.accent, base.warn, 0.72f)
        }
        power.isCharging && (power.chargeTier == ChargeTier.HYPER_CHARGE || power.chargeTier == ChargeTier.SUPER_FAST) -> {
            if (base.isDark) Color(0xFF22D3EE) else Color(0xFF0284C7)
        }
        power.isCharging && power.isFull -> {
            base.good
        }
        else -> null
    }

    return if (semanticAccent != null) applyAccent(base, semanticAccent) else base
}

private data class DensityTokens(
    val cardPadding: Dp,
    val sectionGap: Dp,
    val itemGap: Dp,
)

private fun densityTokensFor(density: UiDensity): DensityTokens = when (density) {
    UiDensity.COMPACT -> DensityTokens(cardPadding = 12.dp, sectionGap = 10.dp, itemGap = 6.dp)
    UiDensity.COMFORTABLE -> DensityTokens(cardPadding = 16.dp, sectionGap = 14.dp, itemGap = 10.dp)
    UiDensity.SPACIOUS -> DensityTokens(cardPadding = 20.dp, sectionGap = 18.dp, itemGap = 12.dp)
}

private val DefaultVoltStyle = VoltStyle(
    colors = paletteFor(ThemePreset.OBSIDIAN_OLED),
    cardStyle = CardStyle.HAIRLINE,
    cornerRadius = 20.dp,
    density = UiDensity.COMFORTABLE,
    cardPadding = 16.dp,
    sectionGap = 14.dp,
    itemGap = 10.dp,
    chartStyle = ChartStyle.GRADIENT_LINE,
    heroGaugeStyle = HeroGaugeStyle.RADIAL_RING,
    reducedAnimations = false,
    hapticsEnabled = true,
)

val LocalVoltStyle = staticCompositionLocalOf { DefaultVoltStyle }

private fun buildTypography(colors: VoltColors): Typography = Typography(
    displaySmall = TextStyle(
        fontSize = 32.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.6).sp,
        color = colors.textPrimary,
    ),
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.3).sp,
        color = colors.textPrimary,
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        color = colors.textPrimary,
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold,
        color = colors.textPrimary,
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
        color = colors.textPrimary,
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal,
        color = colors.textSecondary,
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        color = colors.textSecondary,
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.3.sp,
        color = colors.textTertiary,
    ),
)

@Composable
fun VoltPulseTheme(
    prefs: UserPreferences,
    snapshot: VoltSnapshot,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val colors = remember(prefs, snapshot.power.isCharging, snapshot.power.isFull, snapshot.power.chargeTier, snapshot.thermal.thermalLevel, snapshot.thermal.isOverheatingAlert, snapshot.thermal.batteryTempC, systemDark) {
        resolveColors(prefs, snapshot, systemDark)
    }
    val densityTokens = remember(prefs.density) { densityTokensFor(prefs.density) }
    val voltStyle = remember(colors, prefs.cardStyle, prefs.cornerStyle, prefs.density, densityTokens, prefs.chartStyle, prefs.heroGaugeStyle, prefs.reducedAnimations, prefs.hapticsEnabled) {
        VoltStyle(
            colors = colors,
            cardStyle = prefs.cardStyle,
            cornerRadius = prefs.cornerStyle.radiusDp.dp,
            density = prefs.density,
            cardPadding = densityTokens.cardPadding,
            sectionGap = densityTokens.sectionGap,
            itemGap = densityTokens.itemGap,
            chartStyle = prefs.chartStyle,
            heroGaugeStyle = prefs.heroGaugeStyle,
            reducedAnimations = prefs.reducedAnimations,
            hapticsEnabled = prefs.hapticsEnabled,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context.findActivity()
            val window = activity?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !colors.isDark
                controller.isAppearanceLightNavigationBars = !colors.isDark
            }
        }
    }

    val materialColors = if (colors.isDark) {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            primaryContainer = colors.accentSoft,
            onPrimaryContainer = colors.accent,
            secondary = colors.accent,
            onSecondary = colors.onAccent,
            background = colors.canvas,
            onBackground = colors.textPrimary,
            surface = colors.surface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.surfaceAlt,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.border,
            error = colors.danger,
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            primaryContainer = colors.accentSoft,
            onPrimaryContainer = colors.accent,
            secondary = colors.accent,
            onSecondary = colors.onAccent,
            background = colors.canvas,
            onBackground = colors.textPrimary,
            surface = colors.surface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.surfaceAlt,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.border,
            error = colors.danger,
        )
    }

    val voltStrings = remember(prefs.language) { stringsFor(prefs.language) }

    CompositionLocalProvider(
        LocalVoltStyle provides voltStyle,
        LocalVoltStrings provides voltStrings,
    ) {
        MaterialTheme(
            colorScheme = materialColors,
            typography = buildTypography(colors),
            content = content,
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
