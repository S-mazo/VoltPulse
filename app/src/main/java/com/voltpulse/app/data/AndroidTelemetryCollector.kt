package com.voltpulse.app.data

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.os.SystemClock
import android.provider.Settings
import android.view.Display
import android.view.WindowManager
import com.voltpulse.app.model.DeviceInfo
import com.voltpulse.app.model.DisplayMetrics
import com.voltpulse.app.model.NetworkMetrics
import com.voltpulse.app.model.StorageMetrics
import com.voltpulse.app.model.ThermalLevel
import com.voltpulse.app.model.ThermalMetrics

data class RawBatteryData(
    val levelPct: Int = 0,
    val isCharging: Boolean = false,
    val isFull: Boolean = false,
    val plugged: Int = 0,
    val voltageMv: Int = 0,
    val tempTenthsC: Int = 0,
    val rawCurrentNow: Long = 0L,
    val rawChargeCounter: Long = 0L,
    val androidEtaMs: Long = -1L,
    val maxChargerUa: Long = 0L,
    val maxChargerUv: Long = 0L,
    val batteryHealthLabel: String = "Desconocida",
    val technology: String = "Li-poly",
    val cycleCount: Int = -1,
)

data class RamFallbackData(
    val totalMb: Double = 0.0,
    val usedMb: Double = 0.0,
    val availableMb: Double = 0.0,
)

class AndroidTelemetryCollector(private val context: Context) {

    private val appContext = context.applicationContext
    private val batteryManager = appContext.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
    private val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private val activityManager = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    private val displayManager = appContext.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager

    private val batteryFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)

    val designCapacityMah: Double by lazy { readDesignCapacityMah() }

    private var lastHeadroomQueryMs: Long = 0L
    private var cachedHeadroom: Float = -1f

    private var hasNetworkBaseline: Boolean = false
    private var prevRxBytes: Long = 0L
    private var prevTxBytes: Long = 0L
    private var prevNetTimeMs: Long = 0L

    fun readBattery(): RawBatteryData {
        val intent = try {
            appContext.registerReceiver(null, batteryFilter)
        } catch (_: Throwable) {
            null
        }

        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val levelPct = if (scale > 0) {
            ((level * 100f) / scale.toFloat()).toInt().coerceIn(0, 100)
        } else {
            0
        }

        val status = intent?.getIntExtra(
            BatteryManager.EXTRA_STATUS,
            BatteryManager.BATTERY_STATUS_UNKNOWN,
        ) ?: BatteryManager.BATTERY_STATUS_UNKNOWN
        val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val isFull = status == BatteryManager.BATTERY_STATUS_FULL
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING

        val voltageMv = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)?.coerceAtLeast(0) ?: 0
        val tempTenthsC = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0

        val rawCurrentNow = try {
            batteryManager?.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: 0L
        } catch (_: Throwable) {
            0L
        }

        val rawChargeCounter = try {
            batteryManager?.getLongProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER) ?: 0L
        } catch (_: Throwable) {
            0L
        }

        val androidEtaMs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                batteryManager?.computeChargeTimeRemaining() ?: -1L
            } catch (_: Throwable) {
                -1L
            }
        } else {
            -1L
        }

        val maxChargerUa = try {
            (intent?.getIntExtra("max_charging_current", 0) ?: 0).toLong().coerceAtLeast(0L)
        } catch (_: Throwable) {
            0L
        }

        val maxChargerUv = try {
            (intent?.getIntExtra("max_charging_voltage", 0) ?: 0).toLong().coerceAtLeast(0L)
        } catch (_: Throwable) {
            0L
        }

        val healthCode = intent?.getIntExtra(
            BatteryManager.EXTRA_HEALTH,
            BatteryManager.BATTERY_HEALTH_UNKNOWN,
        ) ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
        val healthLabel = when (healthCode) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Buena"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Sobrecalentada"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dañada"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Sobretensión"
            BatteryManager.BATTERY_HEALTH_COLD -> "Fría"
            else -> "Desconocida"
        }

        val technology = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)
            ?.takeIf { it.isNotBlank() }
            ?: "Li-poly"

        val cycleCount = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            try {
                intent?.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1) ?: -1
            } catch (_: Throwable) {
                -1
            }
        } else {
            -1
        }

        return RawBatteryData(
            levelPct = levelPct,
            isCharging = isCharging,
            isFull = isFull,
            plugged = plugged,
            voltageMv = voltageMv,
            tempTenthsC = tempTenthsC,
            rawCurrentNow = rawCurrentNow,
            rawChargeCounter = rawChargeCounter,
            androidEtaMs = androidEtaMs,
            maxChargerUa = maxChargerUa,
            maxChargerUv = maxChargerUv,
            batteryHealthLabel = healthLabel,
            technology = technology,
            cycleCount = cycleCount,
        )
    }

    fun readThermal(tempC: Double, alertThresholdC: Int): ThermalMetrics {
        val severity = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                powerManager?.currentThermalStatus ?: 0
            } catch (_: Throwable) {
                0
            }
        } else {
            0
        }
        val level = ThermalLevel.fromSeverity(severity)

        val headroom = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val nowMs = SystemClock.elapsedRealtime()
            if (lastHeadroomQueryMs == 0L || (nowMs - lastHeadroomQueryMs) >= HEADROOM_CACHE_MS) {
                lastHeadroomQueryMs = nowMs
                cachedHeadroom = try {
                    val value = powerManager?.getThermalHeadroom(10) ?: Float.NaN
                    if (value.isFinite() && value >= 0f) value else -1f
                } catch (_: Throwable) {
                    -1f
                }
            }
            cachedHeadroom
        } else {
            -1f
        }

        val isOverheating = tempC >= alertThresholdC.toDouble() ||
            level.severity >= ThermalLevel.SEVERE.severity

        return ThermalMetrics(
            batteryTempC = tempC,
            thermalLevel = level,
            thermalHeadroom = headroom,
            isOverheatingAlert = isOverheating,
        )
    }

    fun isScreenInteractive(): Boolean = try {
        powerManager?.isInteractive ?: true
    } catch (_: Throwable) {
        true
    }

    fun readStorage(): StorageMetrics {
        return try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val totalBytes = stat.totalBytes.coerceAtLeast(0L)
            val freeBytes = stat.availableBytes.coerceAtLeast(0L)
            val usedBytes = (totalBytes - freeBytes).coerceAtLeast(0L)
            StorageMetrics(
                totalGb = totalBytes / BYTES_PER_GIB,
                usedGb = usedBytes / BYTES_PER_GIB,
                freeGb = freeBytes / BYTES_PER_GIB,
            )
        } catch (_: Throwable) {
            StorageMetrics()
        }
    }

    @Suppress("DEPRECATION")
    fun readNetwork(): NetworkMetrics {
        val nowMs = SystemClock.elapsedRealtime()
        val rxTotal = try {
            TrafficStats.getTotalRxBytes()
        } catch (_: Throwable) {
            TrafficStats.UNSUPPORTED.toLong()
        }
        val txTotal = try {
            TrafficStats.getTotalTxBytes()
        } catch (_: Throwable) {
            TrafficStats.UNSUPPORTED.toLong()
        }

        var rxPerSec = 0L
        var txPerSec = 0L
        val supported = rxTotal != TrafficStats.UNSUPPORTED.toLong() &&
            txTotal != TrafficStats.UNSUPPORTED.toLong()

        if (supported) {
            if (hasNetworkBaseline) {
                val dtMs = nowMs - prevNetTimeMs
                if (dtMs > 0L) {
                    val rxDelta = (rxTotal - prevRxBytes).coerceAtLeast(0L)
                    val txDelta = (txTotal - prevTxBytes).coerceAtLeast(0L)
                    rxPerSec = (rxDelta * 1000L) / dtMs
                    txPerSec = (txDelta * 1000L) / dtMs
                }
            }
            prevRxBytes = rxTotal
            prevTxBytes = txTotal
            prevNetTimeMs = nowMs
            hasNetworkBaseline = true
        }

        var transportLabel = "Sin conexión"
        var isMetered = false
        var wifiLinkSpeedMbps = -1
        var wifiFrequencyMhz = -1
        var wifiRssiDbm = 0

        try {
            val cm = connectivityManager
            val network = cm?.activeNetwork
            val caps = if (network != null) cm.getNetworkCapabilities(network) else null
            if (caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                isMetered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
                val isWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                transportLabel = when {
                    isWifi -> "Wi-Fi"
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Celular"
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> "Bluetooth"
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
                    else -> "Conectado"
                }

                if (isWifi) {
                    val wifiInfo: WifiInfo? = try {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            (caps.transportInfo as? WifiInfo) ?: wifiManager?.connectionInfo
                        } else {
                            wifiManager?.connectionInfo
                        }
                    } catch (_: Throwable) {
                        null
                    }
                    if (wifiInfo != null) {
                        val speed = wifiInfo.linkSpeed
                        if (speed > 0) wifiLinkSpeedMbps = speed
                        val freq = wifiInfo.frequency
                        if (freq > 0) wifiFrequencyMhz = freq
                        val rssi = wifiInfo.rssi
                        if (rssi in -126..-1) wifiRssiDbm = rssi
                    }
                }
            }
        } catch (_: Throwable) {
            // Keep safe defaults
        }

        return NetworkMetrics(
            transportLabel = transportLabel,
            rxBytesPerSec = rxPerSec,
            txBytesPerSec = txPerSec,
            wifiLinkSpeedMbps = wifiLinkSpeedMbps,
            wifiFrequencyMhz = wifiFrequencyMhz,
            wifiRssiDbm = wifiRssiDbm,
            isMetered = isMetered,
        )
    }

    @Suppress("DEPRECATION")
    fun readDisplay(): DisplayMetrics {
        val defaultDisplay = try {
            displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
        } catch (_: Throwable) {
            null
        }

        var widthPx = 0
        var heightPx = 0
        var refreshRateHz = 60f

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && defaultDisplay != null) {
            try {
                val displayContext = appContext.createDisplayContext(defaultDisplay)
                val wm = displayContext.getSystemService(WindowManager::class.java)
                val bounds = wm?.currentWindowMetrics?.bounds
                if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
                    widthPx = bounds.width()
                    heightPx = bounds.height()
                }
            } catch (_: Throwable) {
                // Fall back to display metrics below
            }
        }

        if (defaultDisplay != null) {
            try {
                refreshRateHz = defaultDisplay.refreshRate.takeIf { it.isFinite() && it > 0f } ?: 60f
                if (widthPx == 0 || heightPx == 0) {
                    val mode = defaultDisplay.mode
                    widthPx = mode.physicalWidth
                    heightPx = mode.physicalHeight
                }
            } catch (_: Throwable) {
                // Fall back to resources metrics below
            }
        }

        val resMetrics = appContext.resources.displayMetrics
        if (widthPx == 0 || heightPx == 0) {
            widthPx = resMetrics.widthPixels
            heightPx = resMetrics.heightPixels
        }

        val brightnessPct = try {
            val rawBrightness = Settings.System.getInt(
                appContext.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
            )
            ((rawBrightness / 255f) * 100f).toInt().coerceIn(0, 100)
        } catch (_: Throwable) {
            -1
        }

        return DisplayMetrics(
            widthPx = widthPx,
            heightPx = heightPx,
            refreshRateHz = refreshRateHz,
            densityDpi = resMetrics.densityDpi,
            brightnessPct = brightnessPct,
        )
    }

    fun readRamFallback(): RamFallbackData {
        return try {
            val info = ActivityManager.MemoryInfo()
            activityManager?.getMemoryInfo(info)
            val totalMb = info.totalMem / BYTES_PER_MIB
            val availableMb = info.availMem / BYTES_PER_MIB
            val usedMb = (totalMb - availableMb).coerceAtLeast(0.0)
            RamFallbackData(
                totalMb = totalMb,
                usedMb = usedMb,
                availableMb = availableMb,
            )
        } catch (_: Throwable) {
            RamFallbackData()
        }
    }

    fun readDeviceInfo(isRustActive: Boolean, rustVersion: String): DeviceInfo {
        val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL.orEmpty().ifBlank { Build.HARDWARE.orEmpty() }
        } else {
            Build.HARDWARE.orEmpty()
        }

        return DeviceInfo(
            manufacturer = Build.MANUFACTURER.orEmpty(),
            model = Build.MODEL.orEmpty(),
            deviceCode = Build.DEVICE.orEmpty(),
            socModel = soc,
            abi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty(),
            androidVersion = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            kernelVersion = System.getProperty("os.version").orEmpty(),
            rustEngineVersion = rustVersion,
            isRustActive = isRustActive,
        )
    }

    @SuppressLint("PrivateApi")
    private fun readDesignCapacityMah(): Double {
        return try {
            val profileClass = Class.forName("com.android.internal.os.PowerProfile")
            val ctor = profileClass.getConstructor(Context::class.java)
            val profile = ctor.newInstance(appContext)
            val method = profileClass.getMethod("getBatteryCapacity")
            val capacity = (method.invoke(profile) as? Number)?.toDouble() ?: DEFAULT_CAPACITY_MAH
            if (capacity.isFinite() && capacity in MIN_CAPACITY_MAH..MAX_CAPACITY_MAH) {
                capacity
            } else {
                DEFAULT_CAPACITY_MAH
            }
        } catch (_: Throwable) {
            DEFAULT_CAPACITY_MAH
        }
    }

    companion object {
        private const val HEADROOM_CACHE_MS = 5_000L
        private const val BYTES_PER_MIB = 1_048_576.0
        private const val BYTES_PER_GIB = 1_073_741_824.0
        private const val DEFAULT_CAPACITY_MAH = 5000.0
        private const val MIN_CAPACITY_MAH = 500.0
        private const val MAX_CAPACITY_MAH = 30_000.0
    }
}
