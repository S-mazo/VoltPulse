package com.voltpulse.app.data

import android.content.Context
import android.os.SystemClock
import com.voltpulse.app.model.ChargeTier
import com.voltpulse.app.model.CpuCoreInfo
import com.voltpulse.app.model.CpuMetrics
import com.voltpulse.app.model.CpuSource
import com.voltpulse.app.model.DeviceInfo
import com.voltpulse.app.model.HistorySeries
import com.voltpulse.app.model.PlugSource
import com.voltpulse.app.model.PolarityMode
import com.voltpulse.app.model.PowerMetrics
import com.voltpulse.app.model.RamMetrics
import com.voltpulse.app.model.SessionSummary
import com.voltpulse.app.model.UserPreferences
import com.voltpulse.app.model.VoltSnapshot
import com.voltpulse.app.nativebridge.NativeTelemetryBridge
import com.voltpulse.app.nativebridge.NativeTelemetryBridge.SnapshotIdx
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.Closeable
import kotlin.math.abs

class TelemetryRepository(
    context: Context,
    private val prefsRepo: PreferencesRepository,
) : Closeable {

    private val collector = AndroidTelemetryCollector(context.applicationContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val stateLock = Any()
    private val engineLock = Any()

    private var nativeHandle: Long = 0L
    private var isClosed: Boolean = false
    private var foregroundActive: Boolean = false
    private var serviceActive: Boolean = false
    private var samplingJob: Job? = null

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _snapshot = MutableStateFlow(VoltSnapshot())
    val snapshot: StateFlow<VoltSnapshot> = _snapshot.asStateFlow()

    private val _deviceInfo = MutableStateFlow(DeviceInfo())
    val deviceInfo: StateFlow<DeviceInfo> = _deviceInfo.asStateFlow()

    // Fallback state (used only when libvoltpulse_core.so is unavailable)
    private val fallbackWattsHistory = ArrayDeque<Float>(HISTORY_CAPACITY)
    private val fallbackCurrentHistory = ArrayDeque<Float>(HISTORY_CAPACITY)
    private val fallbackTempHistory = ArrayDeque<Float>(HISTORY_CAPACITY)
    private val fallbackCpuHistory = ArrayDeque<Float>(HISTORY_CAPACITY)
    private val fallbackRamHistory = ArrayDeque<Float>(HISTORY_CAPACITY)
    private var fallbackSessionStartMs: Long = SystemClock.elapsedRealtime()
    private var fallbackPeakWatts: Double = 0.0
    private var fallbackWattsSum: Double = 0.0
    private var fallbackSampleCount: Long = 0L
    private var fallbackMaxTempC: Double = 0.0

    init {
        val initialPrefs = prefsRepo.preferences.value
        val designMah = effectiveDesignCapacityMah(initialPrefs)
        val handle = NativeTelemetryBridge.safeInit(designMah, HISTORY_CAPACITY)
        synchronized(engineLock) {
            nativeHandle = handle
            if (handle != 0L) {
                NativeTelemetryBridge.safeConfigure(
                    handle = handle,
                    designCapacityMah = designMah,
                    etaTargetPct = initialPrefs.etaTargetPercent,
                    polarityMode = initialPrefs.polarityMode.code,
                )
            }
        }

        val rustActive = NativeTelemetryBridge.isNativeLoaded && handle != 0L
        val rustVersion = if (rustActive) {
            NativeTelemetryBridge.safeEngineVersion()
        } else {
            "Fallback Kotlin"
        }
        _deviceInfo.value = collector.readDeviceInfo(
            isRustActive = rustActive,
            rustVersion = rustVersion,
        )

        scope.launch {
            prefsRepo.preferences
                .map { Triple(it.designCapacityOverrideMah, it.etaTargetPercent, it.polarityMode) }
                .distinctUntilChanged()
                .collect { (overrideMah, etaTargetPct, polarityMode) ->
                    val effectiveMah = if (overrideMah > 0) {
                        overrideMah.toDouble()
                    } else {
                        collector.designCapacityMah
                    }
                    synchronized(engineLock) {
                        if (!isClosed && nativeHandle != 0L) {
                            NativeTelemetryBridge.safeConfigure(
                                handle = nativeHandle,
                                designCapacityMah = effectiveMah,
                                etaTargetPct = etaTargetPct,
                                polarityMode = polarityMode.code,
                            )
                        }
                    }
                }
        }
    }

    fun setForegroundActive(active: Boolean) {
        synchronized(stateLock) {
            if (foregroundActive == active) return
            val wokeFromBackground = active && !foregroundActive
            foregroundActive = active
            reconcileSamplingLoopLocked(restartImmediately = wokeFromBackground)
        }
    }

    fun setServiceActive(active: Boolean) {
        synchronized(stateLock) {
            if (serviceActive == active) return
            serviceActive = active
            reconcileSamplingLoopLocked()
        }
    }

    fun setPaused(paused: Boolean) {
        synchronized(stateLock) {
            if (_isPaused.value == paused) return
            _isPaused.value = paused
            reconcileSamplingLoopLocked()
        }
    }

    fun resetSession() {
        synchronized(engineLock) {
            if (isClosed) return
            if (nativeHandle != 0L) {
                NativeTelemetryBridge.safeResetSession(nativeHandle)
            }
            fallbackWattsHistory.clear()
            fallbackCurrentHistory.clear()
            fallbackTempHistory.clear()
            fallbackCpuHistory.clear()
            fallbackRamHistory.clear()
            fallbackSessionStartMs = SystemClock.elapsedRealtime()
            fallbackPeakWatts = 0.0
            fallbackWattsSum = 0.0
            fallbackSampleCount = 0L
            fallbackMaxTempC = 0.0
        }
        sampleNow()
    }

    fun sampleNow() {
        synchronized(stateLock) {
            if (isClosed) return
        }
        scope.launch {
            performSample()
        }
    }

    override fun close() {
        val handleToDestroy: Long
        synchronized(stateLock) {
            if (isClosed) return
            isClosed = true
            samplingJob?.cancel()
            samplingJob = null
        }
        synchronized(engineLock) {
            handleToDestroy = nativeHandle
            nativeHandle = 0L
        }
        NativeTelemetryBridge.safeDestroy(handleToDestroy)
        scope.cancel()
    }

    private fun shouldSample(): Boolean = synchronized(stateLock) {
        !isClosed && (foregroundActive || serviceActive) && !_isPaused.value
    }

    private fun effectiveIntervalMs(prefs: UserPreferences): Long {
        val isForeground = synchronized(stateLock) { foregroundActive }
        return when {
            isForeground -> prefs.sampleIntervalMs.coerceIn(MIN_INTERVAL_MS, MAX_INTERVAL_MS)
            collector.isScreenInteractive() -> maxOf(prefs.sampleIntervalMs, BG_SCREEN_ON_INTERVAL_MS)
            else -> BG_SCREEN_OFF_INTERVAL_MS
        }
    }

    private fun reconcileSamplingLoopLocked(restartImmediately: Boolean = false) {
        val shouldRun = !isClosed && (foregroundActive || serviceActive) && !_isPaused.value
        if (shouldRun) {
            if (restartImmediately) {
                samplingJob?.cancel()
                samplingJob = null
            }
            if (samplingJob?.isActive != true) {
                samplingJob = scope.launch {
                    while (isActive && shouldSample()) {
                        performSample()
                        delay(effectiveIntervalMs(prefsRepo.preferences.value))
                    }
                }
            }
        } else {
            samplingJob?.cancel()
            samplingJob = null
        }
    }

    private fun performSample() {
        val prefs = prefsRepo.preferences.value
        val nowWallMs = System.currentTimeMillis()
        val raw = collector.readBattery()

        val nativeResult = synchronized(engineLock) {
            if (isClosed || nativeHandle == 0L) {
                null
            } else {
                val values = NativeTelemetryBridge.safeIngestAndSample(
                    handle = nativeHandle,
                    timestampMs = nowWallMs,
                    levelPct = raw.levelPct,
                    isCharging = raw.isCharging,
                    isFull = raw.isFull,
                    plugged = raw.plugged,
                    voltageMv = raw.voltageMv,
                    tempTenthsC = raw.tempTenthsC,
                    rawCurrentNow = raw.rawCurrentNow,
                    rawChargeCounter = raw.rawChargeCounter,
                    androidEtaMs = raw.androidEtaMs,
                    maxChargerUa = raw.maxChargerUa,
                    maxChargerUv = raw.maxChargerUv,
                )
                if (values != null && values.size >= SnapshotIdx.SNAPSHOT_SIZE) {
                    val cores = NativeTelemetryBridge.safeGetCpuCores(nativeHandle)
                    val wattsHist = NativeTelemetryBridge.safeGetHistory(
                        nativeHandle,
                        NativeTelemetryBridge.CH_WATTS,
                    )
                    val currentHist = NativeTelemetryBridge.safeGetHistory(
                        nativeHandle,
                        NativeTelemetryBridge.CH_CURRENT_MA,
                    )
                    val tempHist = NativeTelemetryBridge.safeGetHistory(
                        nativeHandle,
                        NativeTelemetryBridge.CH_TEMP_C,
                    )
                    val cpuHist = NativeTelemetryBridge.safeGetHistory(
                        nativeHandle,
                        NativeTelemetryBridge.CH_CPU_PCT,
                    )
                    val ramHist = NativeTelemetryBridge.safeGetHistory(
                        nativeHandle,
                        NativeTelemetryBridge.CH_RAM_PCT,
                    )
                    NativeSampleBundle(
                        values = values,
                        coresRaw = cores,
                        wattsHist = wattsHist,
                        currentHist = currentHist,
                        tempHist = tempHist,
                        cpuHist = cpuHist,
                        ramHist = ramHist,
                    )
                } else {
                    null
                }
            }
        }

        val isForeground = synchronized(stateLock) { foregroundActive }
        val prevSnapshot = _snapshot.value
        val storage = if (isForeground) collector.readStorage() else prevSnapshot.storage
        val network = if (isForeground) collector.readNetwork() else prevSnapshot.network
        val display = if (isForeground) collector.readDisplay() else prevSnapshot.display

        val built = if (nativeResult != null) {
            buildNativeSnapshot(
                nowWallMs = nowWallMs,
                raw = raw,
                prefs = prefs,
                bundle = nativeResult,
                storage = storage,
                network = network,
                display = display,
            )
        } else {
            buildFallbackSnapshot(
                nowWallMs = nowWallMs,
                raw = raw,
                prefs = prefs,
                storage = storage,
                network = network,
                display = display,
            )
        }

        _snapshot.value = built
    }

    private fun buildNativeSnapshot(
        nowWallMs: Long,
        raw: RawBatteryData,
        prefs: UserPreferences,
        bundle: NativeSampleBundle,
        storage: com.voltpulse.app.model.StorageMetrics,
        network: com.voltpulse.app.model.NetworkMetrics,
        display: com.voltpulse.app.model.DisplayMetrics,
    ): VoltSnapshot {
        val d = bundle.values
        val tempC = d[SnapshotIdx.TEMPERATURE_C].finiteOr(raw.tempTenthsC / 10.0)
        val maxChargerVoltageV = if (raw.maxChargerUv > 0L) {
            raw.maxChargerUv / 1_000_000.0
        } else {
            0.0
        }
        val maxChargerCurrentA = if (raw.maxChargerUa > 0L) {
            raw.maxChargerUa / 1_000_000.0
        } else {
            0.0
        }
        val nativeMaxChargerW = d[SnapshotIdx.MAX_CHARGER_WATTS].finiteOr(0.0)
        val maxChargerWatts = if (nativeMaxChargerW > 0.0) {
            nativeMaxChargerW
        } else {
            maxChargerVoltageV * maxChargerCurrentA
        }

        val healthRaw = d[SnapshotIdx.HEALTH_PERCENT].finiteOr(-1.0).toInt()
        val healthPct = if (healthRaw < 0) -1 else healthRaw
        val etaSeconds = d[SnapshotIdx.ETA_SECONDS].finiteOr(-1.0).toLong().let {
            if (it < 0L) -1L else it
        }

        val power = PowerMetrics(
            levelPct = raw.levelPct,
            isCharging = raw.isCharging,
            isFull = raw.isFull,
            plugSource = PlugSource.fromCode(raw.plugged),
            chargeTier = ChargeTier.fromCode(d[SnapshotIdx.CHARGE_TIER_CODE].finiteOr(0.0).toInt()),
            wattsInstant = d[SnapshotIdx.WATTS_INSTANT].finiteOr(0.0),
            wattsSmoothed = d[SnapshotIdx.WATTS_SMOOTHED].finiteOr(0.0),
            currentMaInstant = d[SnapshotIdx.CURRENT_MA_INSTANT].finiteOr(0.0),
            currentMaSmoothed = d[SnapshotIdx.CURRENT_MA_SMOOTHED].finiteOr(0.0),
            voltageVolts = d[SnapshotIdx.VOLTAGE_VOLTS].finiteOr(raw.voltageMv / 1000.0),
            temperatureC = tempC,
            etaSeconds = etaSeconds,
            etaTargetPct = prefs.etaTargetPercent,
            maxChargerVoltageV = maxChargerVoltageV,
            maxChargerCurrentA = maxChargerCurrentA,
            maxChargerWatts = maxChargerWatts,
            estimatedCapacityMah = d[SnapshotIdx.ESTIMATED_CAPACITY_MAH].finiteOr(0.0),
            designCapacityMah = effectiveDesignCapacityMah(prefs),
            healthPercent = healthPct,
            batteryHealthLabel = raw.batteryHealthLabel,
            technology = raw.technology,
            cycleCount = raw.cycleCount,
        )

        val thermal = collector.readThermal(tempC, prefs.tempAlertThresholdC)

        val session = SessionSummary(
            peakWatts = d[SnapshotIdx.PEAK_WATTS].finiteOr(0.0),
            avgWatts = d[SnapshotIdx.AVG_WATTS].finiteOr(0.0),
            maxTempC = d[SnapshotIdx.MAX_TEMP_C].finiteOr(tempC),
            mahDelta = d[SnapshotIdx.MAH_DELTA].finiteOr(0.0),
            durationSec = d[SnapshotIdx.SESSION_DURATION_SEC].finiteOr(0.0).toLong().coerceAtLeast(0L),
        )

        val cores = parseCpuCores(bundle.coresRaw)
        val cpu = CpuMetrics(
            usagePercent = d[SnapshotIdx.CPU_USAGE_PERCENT].finiteOr(0.0).coerceIn(0.0, 100.0),
            coreCount = d[SnapshotIdx.CPU_CORE_COUNT].finiteOr(cores.size.toDouble()).toInt()
                .coerceAtLeast(0),
            avgFreqMhz = d[SnapshotIdx.CPU_AVG_FREQ_MHZ].finiteOr(0.0).toInt().coerceAtLeast(0),
            maxFreqMhz = d[SnapshotIdx.CPU_MAX_FREQ_MHZ].finiteOr(0.0).toInt().coerceAtLeast(0),
            source = CpuSource.fromCode(d[SnapshotIdx.CPU_SOURCE_CODE].finiteOr(0.0).toInt()),
            cores = cores,
        )

        val ram = RamMetrics(
            totalMb = d[SnapshotIdx.RAM_TOTAL_MB].finiteOr(0.0).coerceAtLeast(0.0),
            usedMb = d[SnapshotIdx.RAM_USED_MB].finiteOr(0.0).coerceAtLeast(0.0),
            availableMb = d[SnapshotIdx.RAM_AVAILABLE_MB].finiteOr(0.0).coerceAtLeast(0.0),
            cachedMb = d[SnapshotIdx.RAM_CACHED_MB].finiteOr(0.0).coerceAtLeast(0.0),
            zramTotalMb = d[SnapshotIdx.ZRAM_TOTAL_MB].finiteOr(0.0).coerceAtLeast(0.0),
            zramUsedMb = d[SnapshotIdx.ZRAM_USED_MB].finiteOr(0.0).coerceAtLeast(0.0),
        )

        val history = HistorySeries(
            watts = bundle.wattsHist.toList(),
            currentMa = bundle.currentHist.toList(),
            tempC = bundle.tempHist.toList(),
            cpuPct = bundle.cpuHist.toList(),
            ramPct = bundle.ramHist.toList(),
            wattsMin = d[SnapshotIdx.WATTS_MIN].finiteOr(0.0),
            wattsMax = d[SnapshotIdx.WATTS_MAX].finiteOr(0.0),
            tempMin = d[SnapshotIdx.TEMP_MIN].finiteOr(tempC),
            tempMax = d[SnapshotIdx.TEMP_MAX].finiteOr(tempC),
        )

        val uptimeSeconds = d[SnapshotIdx.UPTIME_SECONDS].finiteOr(0.0).toLong().let {
            if (it > 0L) it else SystemClock.elapsedRealtime() / 1000L
        }

        return VoltSnapshot(
            timestampMs = nowWallMs,
            uptimeSeconds = uptimeSeconds,
            power = power,
            thermal = thermal,
            session = session,
            cpu = cpu,
            ram = ram,
            storage = storage,
            network = network,
            display = display,
            history = history,
        )
    }

    private fun buildFallbackSnapshot(
        nowWallMs: Long,
        raw: RawBatteryData,
        prefs: UserPreferences,
        storage: com.voltpulse.app.model.StorageMetrics,
        network: com.voltpulse.app.model.NetworkMetrics,
        display: com.voltpulse.app.model.DisplayMetrics,
    ): VoltSnapshot {
        val voltageVolts = raw.voltageMv / 1000.0
        val tempC = raw.tempTenthsC / 10.0
        val rawMa = if (raw.rawCurrentNow == Long.MIN_VALUE || raw.rawCurrentNow == 0L) {
            0.0
        } else if (abs(raw.rawCurrentNow) > 10_000L) {
            raw.rawCurrentNow / 1000.0
        } else {
            raw.rawCurrentNow.toDouble()
        }

        val currentMa = when (prefs.polarityMode) {
            PolarityMode.AUTO -> if (raw.isCharging) abs(rawMa) else -abs(rawMa)
            PolarityMode.INVERT -> -rawMa
            PolarityMode.NORMAL -> rawMa
        }
        val watts = (abs(currentMa) * voltageVolts) / 1000.0
        val plugSource = PlugSource.fromCode(raw.plugged)

        val tier = when {
            raw.isFull -> ChargeTier.FULL
            !raw.isCharging -> ChargeTier.DISCHARGING
            plugSource == PlugSource.WIRELESS -> ChargeTier.WIRELESS
            watts >= 45.0 -> ChargeTier.HYPER_CHARGE
            watts >= 25.0 -> ChargeTier.SUPER_FAST
            watts >= 15.0 -> ChargeTier.FAST
            watts >= 5.0 -> ChargeTier.STANDARD
            else -> ChargeTier.TRICKLE
        }

        val maxChargerVoltageV = if (raw.maxChargerUv > 0L) raw.maxChargerUv / 1_000_000.0 else 0.0
        val maxChargerCurrentA = if (raw.maxChargerUa > 0L) raw.maxChargerUa / 1_000_000.0 else 0.0
        val maxChargerWatts = maxChargerVoltageV * maxChargerCurrentA
        val etaSeconds = if (raw.androidEtaMs > 0L) raw.androidEtaMs / 1000L else -1L

        val ramFallback = collector.readRamFallback()
        val ram = RamMetrics(
            totalMb = ramFallback.totalMb,
            usedMb = ramFallback.usedMb,
            availableMb = ramFallback.availableMb,
        )

        val (session, history) = synchronized(engineLock) {
            fallbackWattsSum += watts
            fallbackSampleCount += 1L
            if (watts > fallbackPeakWatts) fallbackPeakWatts = watts
            if (tempC > fallbackMaxTempC) fallbackMaxTempC = tempC

            pushHistory(fallbackWattsHistory, watts.toFloat())
            pushHistory(fallbackCurrentHistory, currentMa.toFloat())
            pushHistory(fallbackTempHistory, tempC.toFloat())
            pushHistory(fallbackCpuHistory, 0f)
            pushHistory(fallbackRamHistory, ram.usedPercent)

            val durationSec = ((SystemClock.elapsedRealtime() - fallbackSessionStartMs) / 1000L)
                .coerceAtLeast(0L)
            val avgW = if (fallbackSampleCount > 0L) fallbackWattsSum / fallbackSampleCount else 0.0

            val summary = SessionSummary(
                peakWatts = fallbackPeakWatts,
                avgWatts = avgW,
                maxTempC = fallbackMaxTempC,
                mahDelta = 0.0,
                durationSec = durationSec,
            )

            val wList = fallbackWattsHistory.toList()
            val tList = fallbackTempHistory.toList()
            val series = HistorySeries(
                watts = wList,
                currentMa = fallbackCurrentHistory.toList(),
                tempC = tList,
                cpuPct = fallbackCpuHistory.toList(),
                ramPct = fallbackRamHistory.toList(),
                wattsMin = (wList.minOrNull() ?: 0f).toDouble(),
                wattsMax = (wList.maxOrNull() ?: 0f).toDouble(),
                tempMin = (tList.minOrNull() ?: tempC.toFloat()).toDouble(),
                tempMax = (tList.maxOrNull() ?: tempC.toFloat()).toDouble(),
            )
            summary to series
        }

        val power = PowerMetrics(
            levelPct = raw.levelPct,
            isCharging = raw.isCharging,
            isFull = raw.isFull,
            plugSource = plugSource,
            chargeTier = tier,
            wattsInstant = watts,
            wattsSmoothed = watts,
            currentMaInstant = currentMa,
            currentMaSmoothed = currentMa,
            voltageVolts = voltageVolts,
            temperatureC = tempC,
            etaSeconds = etaSeconds,
            etaTargetPct = prefs.etaTargetPercent,
            maxChargerVoltageV = maxChargerVoltageV,
            maxChargerCurrentA = maxChargerCurrentA,
            maxChargerWatts = maxChargerWatts,
            estimatedCapacityMah = 0.0,
            designCapacityMah = effectiveDesignCapacityMah(prefs),
            healthPercent = -1,
            batteryHealthLabel = raw.batteryHealthLabel,
            technology = raw.technology,
            cycleCount = raw.cycleCount,
        )

        return VoltSnapshot(
            timestampMs = nowWallMs,
            uptimeSeconds = SystemClock.elapsedRealtime() / 1000L,
            power = power,
            thermal = collector.readThermal(tempC, prefs.tempAlertThresholdC),
            session = session,
            cpu = CpuMetrics(
                coreCount = Runtime.getRuntime().availableProcessors().coerceAtLeast(0),
                source = CpuSource.UNAVAILABLE,
            ),
            ram = ram,
            storage = storage,
            network = network,
            display = display,
            history = history,
        )
    }

    private fun parseCpuCores(raw: IntArray): List<CpuCoreInfo> {
        if (raw.size < CPU_CORE_STRIDE) return emptyList()
        val list = ArrayList<CpuCoreInfo>(raw.size / CPU_CORE_STRIDE)
        var i = 0
        while (i + CPU_CORE_STRIDE - 1 < raw.size) {
            list.add(
                CpuCoreInfo(
                    index = raw[i],
                    minMhz = (raw[i + 1] / 1000).coerceAtLeast(0),
                    curMhz = (raw[i + 2] / 1000).coerceAtLeast(0),
                    maxMhz = (raw[i + 3] / 1000).coerceAtLeast(0),
                ),
            )
            i += CPU_CORE_STRIDE
        }
        return list
    }

    private fun pushHistory(buffer: ArrayDeque<Float>, value: Float) {
        if (buffer.size >= HISTORY_CAPACITY) {
            buffer.removeFirst()
        }
        buffer.addLast(if (value.isFinite()) value else 0f)
    }

    private fun effectiveDesignCapacityMah(prefs: UserPreferences): Double =
        if (prefs.designCapacityOverrideMah > 0) {
            prefs.designCapacityOverrideMah.toDouble()
        } else {
            collector.designCapacityMah
        }

    private fun Double.finiteOr(fallback: Double): Double = if (isFinite()) this else fallback

    private data class NativeSampleBundle(
        val values: DoubleArray,
        val coresRaw: IntArray,
        val wattsHist: FloatArray,
        val currentHist: FloatArray,
        val tempHist: FloatArray,
        val cpuHist: FloatArray,
        val ramHist: FloatArray,
    )

    companion object {
        private const val HISTORY_CAPACITY = 120
        private const val CPU_CORE_STRIDE = 4
        private const val MIN_INTERVAL_MS = 500L
        private const val MAX_INTERVAL_MS = 3000L
        private const val BG_SCREEN_ON_INTERVAL_MS = 3000L
        private const val BG_SCREEN_OFF_INTERVAL_MS = 15_000L
    }
}
