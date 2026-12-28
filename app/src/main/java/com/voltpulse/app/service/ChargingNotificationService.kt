package com.voltpulse.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.voltpulse.app.MainActivity
import com.voltpulse.app.R
import com.voltpulse.app.VoltPulseApplication
import com.voltpulse.app.model.AppLanguage
import com.voltpulse.app.model.CurrentUnit
import com.voltpulse.app.model.TempUnit
import com.voltpulse.app.model.UserPreferences
import com.voltpulse.app.model.VoltSnapshot
import com.voltpulse.app.ui.theme.stringsFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

class ChargingNotificationService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var notificationManager: NotificationManager? = null
    private var powerManager: PowerManager? = null
    private var receiverRegistered = false
    private var observerStarted = false
    private var channelLanguage: AppLanguage? = null
    private var lastNotifKey: Triple<String, String, AppLanguage>? = null

    private val powerDisconnectedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_POWER_DISCONNECTED) {
                stopServiceCleanly()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        val initialLanguage = (application as? VoltPulseApplication)
            ?.preferencesRepository
            ?.preferences
            ?.value
            ?.language
            ?: AppLanguage.fromCode(Locale.getDefault().language)
        ensureNotificationChannel(initialLanguage)

        if (!receiverRegistered) {
            ContextCompat.registerReceiver(
                this,
                powerDisconnectedReceiver,
                IntentFilter(Intent.ACTION_POWER_DISCONNECTED),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            receiverRegistered = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as VoltPulseApplication
        if (intent?.action == ACTION_STOP_MONITORING) {
            app.preferencesRepository.update { it.copy(chargingNotificationEnabled = false) }
            stopServiceCleanly()
            return START_NOT_STICKY
        }

        val initialSnapshot = app.telemetryRepository.snapshot.value
        val initialPrefs = app.preferencesRepository.preferences.value

        ensureNotificationChannel(initialPrefs.language)
        val initialPair = formatTitleAndSummary(initialSnapshot, initialPrefs)
        lastNotifKey = Triple(initialPair.first, initialPair.second, initialPrefs.language)
        startInForeground(buildNotification(initialPair.first, initialPair.second, initialPrefs))

        if (!initialPrefs.chargingNotificationEnabled) {
            stopServiceCleanly()
            return START_NOT_STICKY
        }

        app.telemetryRepository.setServiceActive(true)
        app.telemetryRepository.sampleNow()

        if (!observerStarted) {
            observerStarted = true
            serviceScope.launch {
                combine(
                    app.telemetryRepository.snapshot,
                    app.preferencesRepository.preferences,
                ) { snap, prefs -> snap to prefs }
                    .collect { (snap, prefs) ->
                        if (!prefs.chargingNotificationEnabled) {
                            stopServiceCleanly()
                            return@collect
                        }
                        val isInteractive = try {
                            powerManager?.isInteractive ?: true
                        } catch (_: Throwable) {
                            true
                        }
                        if (!isInteractive) return@collect

                        ensureNotificationChannel(prefs.language)
                        val (title, summary) = formatTitleAndSummary(snap, prefs)
                        val key = Triple(title, summary, prefs.language)
                        if (key == lastNotifKey) return@collect
                        lastNotifKey = key
                        try {
                            notificationManager?.notify(
                                NOTIFICATION_ID,
                                buildNotification(title, summary, prefs),
                            )
                        } catch (_: Throwable) {
                            // Ignore transient notification update errors
                        }
                    }
            }
        }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        val app = application as? VoltPulseApplication
        app?.telemetryRepository?.setServiceActive(false)
        if (receiverRegistered) {
            try {
                unregisterReceiver(powerDisconnectedReceiver)
            } catch (_: Throwable) {
                // Already unregistered
            }
            receiverRegistered = false
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startInForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun stopServiceCleanly() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun ensureNotificationChannel(language: AppLanguage) {
        if (channelLanguage == language) return
        val localizedContext = createLocalizedContext(language)
        val channel = NotificationChannel(
            CHANNEL_ID,
            localizedContext.getString(R.string.notif_channel_charging_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = localizedContext.getString(R.string.notif_channel_charging_desc)
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }
        notificationManager?.createNotificationChannel(channel)
        channelLanguage = language
    }

    private fun createLocalizedContext(language: AppLanguage): Context {
        val config = Configuration(resources.configuration)
        config.setLocale(Locale.forLanguageTag(language.code))
        return createConfigurationContext(config)
    }

    private fun formatTitleAndSummary(
        snapshot: VoltSnapshot,
        prefs: UserPreferences,
    ): Pair<String, String> {
        val strings = stringsFor(prefs.language)
        val power = snapshot.power
        val wattsText = String.format(Locale.US, "%.1f W", abs(power.wattsSmoothed))
        val currentText = when (prefs.currentUnit) {
            CurrentUnit.MILLIAMPS -> String.format(Locale.US, "%+,.0f mA", power.currentMaSmoothed)
            CurrentUnit.AMPS -> String.format(Locale.US, "%+.2f A", power.currentMaSmoothed / 1000.0)
        }
        val tempText = when (prefs.tempUnit) {
            TempUnit.CELSIUS -> String.format(Locale.US, "%.1f°C", power.temperatureC)
            TempUnit.FAHRENHEIT ->
                String.format(Locale.US, "%.1f°F", power.temperatureC * 9.0 / 5.0 + 32.0)
        }

        val summary = buildString {
            append(wattsText)
            append(" · ")
            append(currentText)
            append(" · ")
            append(tempText)
            val etaText = formatEtaShort(power.etaSeconds)
            if (etaText != null) {
                append(" · ETA ")
                append(etaText)
            }
        }

        val title = "${power.levelPct}% · ${strings.chargeTier(power.chargeTier)}"
        return title to summary
    }

    private fun buildNotification(
        title: String,
        summary: String,
        prefs: UserPreferences,
    ): Notification {
        val strings = stringsFor(prefs.language)
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(this, ChargingNotificationService::class.java).apply {
            action = ACTION_STOP_MONITORING
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            REQUEST_STOP,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_bolt)
            .setContentTitle(title)
            .setContentText(summary)
            .setContentIntent(contentPendingIntent)
            .addAction(0, strings.notifStopMonitoring, stopPendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .build()
    }

    private fun formatEtaShort(etaSeconds: Long): String? {
        if (etaSeconds <= 0L) return null
        val totalMinutes = (etaSeconds + 30L) / 60L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return if (hours > 0L) "${hours}h ${minutes}m" else "${minutes}m"
    }

    companion object {
        const val CHANNEL_ID = "voltpulse_charging"
        const val NOTIFICATION_ID = 4201
        const val ACTION_STOP_MONITORING = "com.voltpulse.app.action.STOP_MONITORING"
        private const val REQUEST_STOP = 4202

        fun syncServiceState(context: Context, enabled: Boolean) {
            val appContext = context.applicationContext
            val intent = Intent(appContext, ChargingNotificationService::class.java)
            try {
                if (enabled) {
                    ContextCompat.startForegroundService(appContext, intent)
                } else {
                    appContext.stopService(intent)
                }
            } catch (_: SecurityException) {
                // Missing foreground/notification permission
            } catch (_: IllegalStateException) {
                // Background start disallowed on API 31+
            } catch (_: Throwable) {
                // Fail safely without crashing UI
            }
        }
    }
}
