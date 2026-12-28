package com.voltpulse.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.voltpulse.app.VoltPulseApplication
import com.voltpulse.app.model.AppLanguage
import com.voltpulse.app.model.DashboardModule
import com.voltpulse.app.model.DeviceInfo
import com.voltpulse.app.model.UserPreferences
import com.voltpulse.app.model.VoltSnapshot
import com.voltpulse.app.service.ChargingNotificationService
import kotlinx.coroutines.flow.StateFlow

class VoltPulseViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as VoltPulseApplication
    private val prefsRepo = app.preferencesRepository
    private val telemetryRepo = app.telemetryRepository

    val snapshot: StateFlow<VoltSnapshot> = telemetryRepo.snapshot
    val preferences: StateFlow<UserPreferences> = prefsRepo.preferences
    val deviceInfo: StateFlow<DeviceInfo> = telemetryRepo.deviceInfo
    val isPaused: StateFlow<Boolean> = telemetryRepo.isPaused

    fun onForegroundChanged(isForeground: Boolean) {
        telemetryRepo.setForegroundActive(isForeground)
    }

    fun togglePause() {
        telemetryRepo.setPaused(!telemetryRepo.isPaused.value)
    }

    fun resetSession() {
        telemetryRepo.resetSession()
    }

    fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
        prefsRepo.update(transform)
    }

    fun toggleModuleVisibility(module: DashboardModule) {
        prefsRepo.toggleModuleVisibility(module)
    }

    fun moveModule(module: DashboardModule, delta: Int) {
        prefsRepo.moveModule(module, delta)
    }

    fun selectLanguage(language: AppLanguage) {
        prefsRepo.selectLanguage(language)
    }

    fun resetPreferences() {
        prefsRepo.resetToDefaults()
        ChargingNotificationService.syncServiceState(app, false)
    }

    fun syncNotificationService(enabled: Boolean) {
        ChargingNotificationService.syncServiceState(app, enabled)
    }
}
