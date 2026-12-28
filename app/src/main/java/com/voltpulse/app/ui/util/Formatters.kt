package com.voltpulse.app.ui.util

import androidx.compose.ui.text.TextStyle
import com.voltpulse.app.model.AppLanguage
import com.voltpulse.app.model.CurrentUnit
import com.voltpulse.app.model.TempUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

fun tabularStyle(base: TextStyle): TextStyle =
    base.copy(fontFeatureSettings = "tnum")

private fun Double.safeOr(fallback: Double = 0.0): Double =
    if (isNaN() || isInfinite()) fallback else this

fun formatWatts(watts: Double, showSign: Boolean = false): String {
    val safe = watts.safeOr()
    val rounded = if (abs(safe) < 0.05) 0.0 else safe
    val sign = if (showSign && rounded > 0.0) "+" else ""
    return if (abs(rounded) >= 100.0) {
        String.format(Locale.US, "%s%.0f W", sign, rounded)
    } else {
        String.format(Locale.US, "%s%.1f W", sign, rounded)
    }
}

fun formatCurrent(ma: Double, unit: CurrentUnit, showSign: Boolean = true): String {
    val safe = ma.safeOr()
    val roundedMa = if (abs(safe) < 0.5) 0.0 else safe
    val sign = when {
        showSign && roundedMa > 0.0 -> "+"
        roundedMa < 0.0 -> "-"
        else -> ""
    }
    val absMa = abs(roundedMa)
    return when (unit) {
        CurrentUnit.MILLIAMPS -> String.format(Locale.US, "%s%,d mA", sign, absMa.roundToLong())
        CurrentUnit.AMPS -> String.format(Locale.US, "%s%.2f A", sign, absMa / 1000.0)
    }
}

fun formatTemp(tempC: Double, unit: TempUnit): String {
    val safe = tempC.safeOr()
    if (safe <= -100.0) return "—"
    return when (unit) {
        TempUnit.CELSIUS -> String.format(Locale.US, "%.1f °C", safe)
        TempUnit.FAHRENHEIT -> String.format(Locale.US, "%.1f °F", safe * 9.0 / 5.0 + 32.0)
    }
}

fun formatVoltage(volts: Double): String {
    val safe = volts.safeOr()
    if (safe <= 0.0) return "—"
    return String.format(Locale.US, "%.2f V", safe)
}

fun formatEta(
    etaSeconds: Long,
    isCharging: Boolean,
    isFull: Boolean,
    targetPct: Int,
    language: AppLanguage = AppLanguage.ENGLISH,
): String {
    val isSpanish = language == AppLanguage.SPANISH
    if (isFull) return if (isSpanish) "Carga completa" else "Fully charged"
    if (etaSeconds <= 0L) return if (isSpanish) "Calculando…" else "Calculating…"
    val totalMinutes = ((etaSeconds + 30L) / 60L).coerceAtLeast(1L)
    val days = totalMinutes / 1440L
    val hours = (totalMinutes % 1440L) / 60L
    val mins = totalMinutes % 60L
    val timeText = when {
        days > 0L -> String.format(Locale.US, "%dd %dh", days, hours)
        hours > 0L -> String.format(Locale.US, "%dh %dm", hours, mins)
        else -> String.format(Locale.US, "%d min", mins)
    }
    return if (isCharging) {
        if (isSpanish) "~$timeText para $targetPct%" else "~$timeText to $targetPct%"
    } else {
        if (isSpanish) "~$timeText restantes" else "~$timeText remaining"
    }
}

fun formatDuration(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    val days = safe / 86400L
    val hours = (safe % 86400L) / 3600L
    val mins = (safe % 3600L) / 60L
    val secs = safe % 60L
    return when {
        days > 0L -> String.format(Locale.US, "%dd %02dh %02dm", days, hours, mins)
        hours > 0L -> String.format(Locale.US, "%dh %02dm", hours, mins)
        else -> String.format(Locale.US, "%dm %02ds", mins, secs)
    }
}

fun formatBytesPerSec(bps: Long): String {
    val safe = bps.coerceAtLeast(0L).toDouble()
    return when {
        safe < 1024.0 -> String.format(Locale.US, "%.0f B/s", safe)
        safe < 1024.0 * 1024.0 -> String.format(Locale.US, "%.1f KB/s", safe / 1024.0)
        safe < 1024.0 * 1024.0 * 1024.0 -> String.format(Locale.US, "%.1f MB/s", safe / (1024.0 * 1024.0))
        else -> String.format(Locale.US, "%.2f GB/s", safe / (1024.0 * 1024.0 * 1024.0))
    }
}

fun formatMbToGb(mb: Double): String {
    val safe = mb.safeOr().coerceAtLeast(0.0)
    return if (safe >= 1024.0) {
        String.format(Locale.US, "%.2f GB", safe / 1024.0)
    } else {
        String.format(Locale.US, "%d MB", safe.roundToInt())
    }
}

fun formatFreqMhz(mhz: Int): String {
    if (mhz <= 0) return "—"
    return if (mhz >= 1000) {
        String.format(Locale.US, "%.2f GHz", mhz / 1000.0)
    } else {
        "$mhz MHz"
    }
}

fun formatWifiBand(freqMhz: Int): String? = when (freqMhz) {
    in 2400..2500 -> "2.4 GHz"
    in 4900..5900 -> "5 GHz"
    in 5925..7125 -> "6 GHz"
    else -> null
}

fun formatSampleInterval(intervalMs: Long): String = when {
    intervalMs < 1000L -> String.format(Locale.US, "%.1fs", intervalMs / 1000.0)
    intervalMs % 1000L == 0L -> "${intervalMs / 1000L}s"
    else -> String.format(Locale.US, "%.1fs", intervalMs / 1000.0)
}
