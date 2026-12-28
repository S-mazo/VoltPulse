package com.voltpulse.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voltpulse.app.model.ThemeAppearanceMode
import com.voltpulse.app.model.ThemePreset
import com.voltpulse.app.ui.components.LivePulseBadge
import com.voltpulse.app.ui.screens.CustomizeScreen
import com.voltpulse.app.ui.screens.DeviceScreen
import com.voltpulse.app.ui.screens.EnergyScreen
import com.voltpulse.app.ui.screens.LanguageOnboardingOverlay
import com.voltpulse.app.ui.screens.SystemScreen
import com.voltpulse.app.ui.theme.LocalVoltStrings
import com.voltpulse.app.ui.theme.LocalVoltStyle
import com.voltpulse.app.ui.theme.VoltIcons
import com.voltpulse.app.ui.theme.VoltPulseTheme
import com.voltpulse.app.ui.theme.VoltStrings
import com.voltpulse.app.viewmodel.VoltPulseViewModel

private enum class VoltTab {
    ENERGY,
    SYSTEM,
    DEVICE,
    CUSTOMIZE,
}

private fun VoltTab.label(strings: VoltStrings): String = when (this) {
    VoltTab.ENERGY -> strings.tabEnergy
    VoltTab.SYSTEM -> strings.tabSystem
    VoltTab.DEVICE -> strings.tabDevice
    VoltTab.CUSTOMIZE -> strings.tabThemes
}

private fun VoltTab.icon(): ImageVector = when (this) {
    VoltTab.ENERGY -> VoltIcons.Bolt
    VoltTab.SYSTEM -> VoltIcons.Cpu
    VoltTab.DEVICE -> VoltIcons.Device
    VoltTab.CUSTOMIZE -> VoltIcons.Palette
}

@Composable
fun VoltPulseApp(viewModel: VoltPulseViewModel) {
    val snapshot by viewModel.snapshot.collectAsState()
    val prefs by viewModel.preferences.collectAsState()
    val deviceInfo by viewModel.deviceInfo.collectAsState()
    val isPaused by viewModel.isPaused.collectAsState()

    VoltPulseTheme(prefs = prefs, snapshot = snapshot) {
        val style = LocalVoltStyle.current
        val colors = style.colors
        val haptics = LocalHapticFeedback.current
        var currentTab by rememberSaveable { mutableStateOf(VoltTab.ENERGY) }

        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = colors.canvas,
                topBar = {
                    VoltTopBar(
                        isPaused = isPaused,
                        intervalMs = prefs.sampleIntervalMs,
                        isDark = colors.isDark,
                        onTogglePause = { viewModel.togglePause() },
                        onToggleDarkLight = {
                            if (style.hapticsEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            viewModel.updatePreferences { current ->
                                if (colors.isDark) {
                                    val nextLight = if (!current.lightPresetForSystem.isDark) {
                                        current.lightPresetForSystem
                                    } else ThemePreset.PORCELAIN_LIGHT
                                    current.copy(
                                        appearanceMode = ThemeAppearanceMode.PRESET,
                                        darkPresetForSystem = if (current.themePreset.isDark) current.themePreset else current.darkPresetForSystem,
                                        themePreset = nextLight,
                                    )
                                } else {
                                    val nextDark = if (current.darkPresetForSystem.isDark) {
                                        current.darkPresetForSystem
                                    } else ThemePreset.OBSIDIAN_OLED
                                    current.copy(
                                        appearanceMode = ThemeAppearanceMode.PRESET,
                                        lightPresetForSystem = if (!current.themePreset.isDark) current.themePreset else current.lightPresetForSystem,
                                        themePreset = nextDark,
                                    )
                                }
                            }
                        },
                    )
                },
                bottomBar = {
                    VoltBottomBar(
                        currentTab = currentTab,
                        onSelectTab = { tab ->
                            if (tab != currentTab) {
                                if (style.hapticsEnabled) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                currentTab = tab
                            }
                        },
                    )
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    Crossfade(
                        targetState = currentTab,
                        animationSpec = if (style.reducedAnimations) tween(0) else tween(200),
                        label = "tab_crossfade",
                    ) { tab ->
                        when (tab) {
                            VoltTab.ENERGY -> EnergyScreen(
                                snapshot = snapshot,
                                prefs = prefs,
                                onResetSession = { viewModel.resetSession() },
                            )

                            VoltTab.SYSTEM -> SystemScreen(
                                snapshot = snapshot,
                                prefs = prefs,
                            )

                            VoltTab.DEVICE -> DeviceScreen(
                                deviceInfo = deviceInfo,
                                snapshot = snapshot,
                                prefs = prefs,
                            )

                            VoltTab.CUSTOMIZE -> CustomizeScreen(
                                snapshot = snapshot,
                                prefs = prefs,
                                onUpdatePreferences = { transform -> viewModel.updatePreferences(transform) },
                                onToggleModuleVisibility = { module -> viewModel.toggleModuleVisibility(module) },
                                onMoveModule = { module, delta -> viewModel.moveModule(module, delta) },
                                onSelectLanguage = { lang -> viewModel.selectLanguage(lang) },
                                onResetPreferences = { viewModel.resetPreferences() },
                                onSyncNotification = { enabled -> viewModel.syncNotificationService(enabled) },
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = !prefs.hasSelectedLanguage,
                enter = EnterTransition.None,
                exit = if (style.reducedAnimations) ExitTransition.None else fadeOut(tween(240)),
            ) {
                LanguageOnboardingOverlay(
                    initialLanguage = prefs.language,
                    onConfirmLanguage = { lang -> viewModel.selectLanguage(lang) },
                )
            }
        }
    }
}

@Composable
private fun VoltTopBar(
    isPaused: Boolean,
    intervalMs: Long,
    isDark: Boolean,
    onTogglePause: () -> Unit,
    onToggleDarkLight: () -> Unit,
) {
    val colors = LocalVoltStyle.current.colors
    val strings = LocalVoltStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.canvas)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Text(
                text = "VoltPulse",
                style = TextStyle(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    color = colors.textPrimary,
                ),
            )
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(colors.accent),
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LivePulseBadge(
                isPaused = isPaused,
                intervalMs = intervalMs,
                onClick = onTogglePause,
            )
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .border(1.dp, colors.border, CircleShape)
                    .clickable(onClick = onToggleDarkLight),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isDark) VoltIcons.Sun else VoltIcons.Moon,
                    contentDescription = if (isDark) strings.lightModeDesc else strings.darkModeDesc,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun VoltBottomBar(
    currentTab: VoltTab,
    onSelectTab: (VoltTab) -> Unit,
) {
    val style = LocalVoltStyle.current
    val strings = LocalVoltStrings.current
    val colors = style.colors
    val dockShape = RoundedCornerShape(22.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.canvas)
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(dockShape)
                .background(colors.surface)
                .border(1.dp, colors.border, dockShape)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VoltTab.entries.forEach { tab ->
                val selected = tab == currentTab
                val tabLabel = tab.label(strings)
                Row(
                    modifier = Modifier
                        .weight(if (selected) 1.38f else 0.88f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) colors.accentSoft else Color.Transparent)
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 10.dp, horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = tab.icon(),
                        contentDescription = tabLabel,
                        tint = if (selected) colors.accent else colors.textTertiary,
                        modifier = Modifier.size(18.dp),
                    )
                    if (selected) {
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = tabLabel,
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.accent,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
