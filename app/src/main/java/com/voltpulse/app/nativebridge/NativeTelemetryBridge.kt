package com.voltpulse.app.nativebridge

object NativeTelemetryBridge {

    val isNativeLoaded: Boolean = try {
        System.loadLibrary("voltpulse_core")
        true
    } catch (_: Throwable) {
        false
    }

    object SnapshotIdx {
        const val WATTS_INSTANT = 0
        const val WATTS_SMOOTHED = 1
        const val CURRENT_MA_INSTANT = 2
        const val CURRENT_MA_SMOOTHED = 3
        const val VOLTAGE_VOLTS = 4
        const val TEMPERATURE_C = 5
        const val ETA_SECONDS = 6
        const val CHARGE_TIER_CODE = 7
        const val ESTIMATED_CAPACITY_MAH = 8
        const val HEALTH_PERCENT = 9
        const val PEAK_WATTS = 10
        const val AVG_WATTS = 11
        const val MAX_TEMP_C = 12
        const val MAH_DELTA = 13
        const val SESSION_DURATION_SEC = 14
        const val CPU_USAGE_PERCENT = 15
        const val CPU_CORE_COUNT = 16
        const val CPU_AVG_FREQ_MHZ = 17
        const val CPU_MAX_FREQ_MHZ = 18
        const val CPU_SOURCE_CODE = 19
        const val RAM_TOTAL_MB = 20
        const val RAM_USED_MB = 21
        const val RAM_AVAILABLE_MB = 22
        const val RAM_CACHED_MB = 23
        const val ZRAM_TOTAL_MB = 24
        const val ZRAM_USED_MB = 25
        const val UPTIME_SECONDS = 26
        const val WATTS_MIN = 27
        const val WATTS_MAX = 28
        const val TEMP_MIN = 29
        const val TEMP_MAX = 30
        const val MAX_CHARGER_WATTS = 31

        const val SNAPSHOT_SIZE = 32
    }

    const val CH_WATTS = 0
    const val CH_CURRENT_MA = 1
    const val CH_TEMP_C = 2
    const val CH_CPU_PCT = 3
    const val CH_RAM_PCT = 4

    @JvmStatic
    external fun nativeInit(designCapacityMah: Double, historyCapacity: Int): Long

    @JvmStatic
    external fun nativeDestroy(handle: Long)

    @JvmStatic
    external fun nativeResetSession(handle: Long)

    @JvmStatic
    external fun nativeConfigure(
        handle: Long,
        designCapacityMah: Double,
        etaTargetPct: Int,
        polarityMode: Int,
    )

    @JvmStatic
    external fun nativeIngestAndSample(
        handle: Long,
        timestampMs: Long,
        levelPct: Int,
        isCharging: Boolean,
        isFull: Boolean,
        plugged: Int,
        voltageMv: Int,
        tempTenthsC: Int,
        rawCurrentNow: Long,
        rawChargeCounter: Long,
        androidEtaMs: Long,
        maxChargerUa: Long,
        maxChargerUv: Long,
    ): DoubleArray

    @JvmStatic
    external fun nativeGetCpuCores(handle: Long): IntArray

    @JvmStatic
    external fun nativeGetHistory(handle: Long, channel: Int): FloatArray

    @JvmStatic
    external fun nativeEngineVersion(): String

    fun safeInit(designCapacityMah: Double, historyCapacity: Int): Long {
        if (!isNativeLoaded) return 0L
        return try {
            nativeInit(designCapacityMah, historyCapacity)
        } catch (_: Throwable) {
            0L
        }
    }

    fun safeDestroy(handle: Long) {
        if (!isNativeLoaded || handle == 0L) return
        try {
            nativeDestroy(handle)
        } catch (_: Throwable) {
            // No-op during teardown
        }
    }

    fun safeResetSession(handle: Long) {
        if (!isNativeLoaded || handle == 0L) return
        try {
            nativeResetSession(handle)
        } catch (_: Throwable) {
            // Ignore bridge error safely
        }
    }

    fun safeConfigure(
        handle: Long,
        designCapacityMah: Double,
        etaTargetPct: Int,
        polarityMode: Int,
    ) {
        if (!isNativeLoaded || handle == 0L) return
        try {
            nativeConfigure(handle, designCapacityMah, etaTargetPct, polarityMode)
        } catch (_: Throwable) {
            // Ignore bridge error safely
        }
    }

    fun safeIngestAndSample(
        handle: Long,
        timestampMs: Long,
        levelPct: Int,
        isCharging: Boolean,
        isFull: Boolean,
        plugged: Int,
        voltageMv: Int,
        tempTenthsC: Int,
        rawCurrentNow: Long,
        rawChargeCounter: Long,
        androidEtaMs: Long,
        maxChargerUa: Long,
        maxChargerUv: Long,
    ): DoubleArray? {
        if (!isNativeLoaded || handle == 0L) return null
        return try {
            nativeIngestAndSample(
                handle = handle,
                timestampMs = timestampMs,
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
            )
        } catch (_: Throwable) {
            null
        }
    }

    fun safeGetCpuCores(handle: Long): IntArray {
        if (!isNativeLoaded || handle == 0L) return IntArray(0)
        return try {
            nativeGetCpuCores(handle)
        } catch (_: Throwable) {
            IntArray(0)
        }
    }

    fun safeGetHistory(handle: Long, channel: Int): FloatArray {
        if (!isNativeLoaded || handle == 0L) return FloatArray(0)
        return try {
            nativeGetHistory(handle, channel)
        } catch (_: Throwable) {
            FloatArray(0)
        }
    }

    fun safeEngineVersion(): String {
        if (!isNativeLoaded) return "Fallback Kotlin"
        return try {
            nativeEngineVersion()
        } catch (_: Throwable) {
            "Fallback Kotlin"
        }
    }
}
