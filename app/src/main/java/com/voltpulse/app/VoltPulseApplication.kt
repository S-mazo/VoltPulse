package com.voltpulse.app

import android.app.Application
import com.voltpulse.app.data.PreferencesRepository
import com.voltpulse.app.data.TelemetryRepository

class VoltPulseApplication : Application() {

    val preferencesRepository: PreferencesRepository by lazy {
        PreferencesRepository(this)
    }

    val telemetryRepository: TelemetryRepository by lazy {
        TelemetryRepository(this, preferencesRepository)
    }
}
