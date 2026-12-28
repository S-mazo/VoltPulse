package com.voltpulse.app

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.voltpulse.app.model.ThemeAppearanceMode
import com.voltpulse.app.ui.VoltPulseApp
import com.voltpulse.app.viewmodel.VoltPulseViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: VoltPulseViewModel by viewModels()

    private val lifecycleObserver = LifecycleEventObserver { _, event ->
        when (event) {
            Lifecycle.Event.ON_START -> viewModel.onForegroundChanged(true)
            Lifecycle.Event.ON_STOP -> viewModel.onForegroundChanged(false)
            else -> Unit
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycle.addObserver(lifecycleObserver)

        setContent {
            val prefs by viewModel.preferences.collectAsState()
            val systemDark = (LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
            val isDark = when (prefs.appearanceMode) {
                ThemeAppearanceMode.PRESET -> prefs.themePreset.isDark
                ThemeAppearanceMode.FOLLOW_SYSTEM -> if (systemDark) {
                    prefs.darkPresetForSystem.isDark
                } else {
                    prefs.lightPresetForSystem.isDark
                }
            }

            SideEffect {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }

            VoltPulseApp(viewModel = viewModel)
        }
    }

    override fun onDestroy() {
        lifecycle.removeObserver(lifecycleObserver)
        super.onDestroy()
    }
}
