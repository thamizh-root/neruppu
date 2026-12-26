/*
 * Copyright (C) 2026 thamizh-root
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.havenapp.neruppu

import android.Manifest
import android.content.*
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import org.havenapp.neruppu.core.ui.theme.BackgroundSecondary
import org.havenapp.neruppu.core.ui.theme.NeruppuOrange
import org.havenapp.neruppu.core.ui.theme.NeruppuTheme
import org.havenapp.neruppu.core.ui.theme.TextPrimary
import org.havenapp.neruppu.core.ui.theme.TextSecondary
import org.havenapp.neruppu.domain.util.HeartbeatInterval
import org.havenapp.neruppu.service.MonitoringService
import org.havenapp.neruppu.ui.features.dashboard.DashboardScreen
import org.havenapp.neruppu.ui.features.logs.LogsScreen
import org.havenapp.neruppu.ui.features.logs.LogsViewModel
import org.havenapp.neruppu.ui.features.permission.PermissionScreen
import org.havenapp.neruppu.ui.features.settings.SettingsScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val monitoringService = mutableStateOf<MonitoringService?>(null)
    private var isBinding = false
    private var isBound = false
    private var hasPermissions by mutableStateOf(false)

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(className: ComponentName?, service: IBinder?) {
            if (isDestroyed) return
            val binder = service as MonitoringService.LocalBinder
            monitoringService.value = binder.getService()
            isBound = true
        }

        override fun onServiceDisconnected(arg0: ComponentName?) {
            monitoringService.value = null
            isBound = false
        }
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.entries.all { it.value }
        hasPermissions = allGranted
        if (allGranted) {
            bindMonitoringService()
        }
    }

    private fun bindMonitoringService() {
        if (!isBinding) {
            isBinding = bindService(Intent(this, MonitoringService::class.java), connection, BIND_AUTO_CREATE)
        }
    }

    private fun getRequiredPermissions(): Array<String> {
        val permissions = mutableListOf(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        return permissions.toTypedArray()
    }

    private fun hasAllPermissions(): Boolean {
        return getRequiredPermissions().all { permission ->
            ContextCompat.checkSelfPermission(this, permission) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    private fun checkAndRequestPermissions() {
        if (!hasAllPermissions()) {
            requestPermissionLauncher.launch(getRequiredPermissions())
        } else {
            hasPermissions = true
            bindMonitoringService()
        }
    }

    override fun onResume() {
        super.onResume()
        val currentlyHasPermissions = hasAllPermissions()
        if (hasPermissions != currentlyHasPermissions) {
            hasPermissions = currentlyHasPermissions
            if (hasPermissions) {
                bindMonitoringService()
            }
        }
    }

    override fun onPause() {
        super.onPause()
    }

    override fun onDestroy() {
        if (isBinding || isBound) {
            try {
                unbindService(connection)
            } catch (_: IllegalArgumentException) {
            }
        }
        isBinding = false
        isBound = false
        monitoringService.value = null
        super.onDestroy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { !hasPermissions }
        super.onCreate(savedInstanceState)

        checkAndRequestPermissions()

        setContent {
            NeruppuTheme {
                if (!hasPermissions) {
                    PermissionScreen(
                        onPermissionsGranted = {
                            hasPermissions = true
                            bindMonitoringService()
                        },
                        onOpenSettings = {
                            startActivity(
                                Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", packageName, null)
                                )
                            )
                        }
                    )
                } else {
                    MainAppScreen()
                }
            }
        }
    }

    @Composable
    private fun MainAppScreen() {
        var selectedTab by remember { mutableIntStateOf(0) }
        val logsViewModel: LogsViewModel = hiltViewModel()

        val context = LocalContext.current
        val prefs = context.getSharedPreferences("neruppu_prefs", MODE_PRIVATE)

        var motionEnabled by remember { mutableStateOf(prefs.getBoolean("motion_enabled", true)) }
        var soundEnabled by remember { mutableStateOf(prefs.getBoolean("sound_enabled", true)) }
        var lightEnabled by remember { mutableStateOf(prefs.getBoolean("light_enabled", false)) }
        var motionSensitivity by remember { mutableStateOf(prefs.getFloat("motion_sensitivity", 0.5f)) }
        var soundThreshold by remember { mutableStateOf(prefs.getFloat("sound_threshold", 0.6f)) }
        var pushAlerts by remember { mutableStateOf(prefs.getBoolean("push_alerts", true)) }
        var savePhotos by remember { mutableStateOf(prefs.getBoolean("save_photos", true)) }
        var flashOnAlert by remember { mutableStateOf(prefs.getBoolean("flash_on_alert", false)) }
        var accelerometerEnabled by remember { mutableStateOf(prefs.getBoolean("accelerometer_enabled", true)) }
        var wifiEnabled by remember { mutableStateOf(prefs.getBoolean("wifi_enabled", true)) }
        var chargerEnabled by remember { mutableStateOf(prefs.getBoolean("charger_enabled", true)) }
        var lowBatteryEnabled by remember { mutableStateOf(prefs.getBoolean("low_battery_enabled", true)) }
        var heartbeatEnabled by remember { mutableStateOf(prefs.getBoolean("heartbeat_enabled", false)) }
        var monitoringEventsEnabled by remember {
            mutableStateOf(prefs.getBoolean("monitoring_events_enabled", true))
        }
        var heartbeatIntervalMinutes by remember {
            mutableIntStateOf(prefs.getInt("heartbeat_interval_minutes", HeartbeatInterval.DEFAULT_MINUTES))
        }
        var alertCooldownSeconds by remember { mutableIntStateOf(prefs.getInt("alert_cooldown_seconds", 30)) }
        var useFrontCamera by remember { mutableStateOf(prefs.getBoolean("use_front_camera", false)) }

        Scaffold(
            bottomBar = {
                NavigationBar(
                    containerColor = BackgroundSecondary,
                    modifier = Modifier.height(80.dp),
                    tonalElevation = 0.dp
                ) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_home), style = MaterialTheme.typography.labelMedium) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = TextPrimary,
                            selectedTextColor = TextPrimary,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary,
                            indicatorColor = NeruppuOrange.copy(alpha = 0.1f)
                        )
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_events), style = MaterialTheme.typography.labelMedium) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = TextPrimary,
                            selectedTextColor = TextPrimary,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary,
                            indicatorColor = NeruppuOrange.copy(alpha = 0.1f)
                        )
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_settings), style = MaterialTheme.typography.labelMedium) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = TextPrimary,
                            selectedTextColor = TextPrimary,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary,
                            indicatorColor = NeruppuOrange.copy(alpha = 0.1f)
                        )
                    )
                }
            }
        ) { paddingValues ->
            Box(modifier = Modifier.padding(paddingValues)) {
                when (selectedTab) {
                    0 -> {
                        val service = monitoringService.value
                        if (service != null) {
                            val isMonitoring by service.isMonitoring.collectAsState()
                            val motionLevel by service.motionLevel.collectAsState()
                            val audioLevel by service.audioLevel.collectAsState()
                            val lightLevel by service.lightLevel.collectAsState()
                            val sessionStartTime by service.sessionStartTime.collectAsState()
                            val lastGuardedTime by service.lastGuardedTime.collectAsState()
                            val cooldownRemainingSeconds by service.cooldownRemainingSeconds.collectAsState()
                            val cooldownSource by service.cooldownSource.collectAsState()

                            DashboardScreen(
                                isMonitoring = isMonitoring,
                                motionLevel = motionLevel,
                                audioLevel = audioLevel,
                                lightLevel = lightLevel,
                                accelerometerStable = true,
                                    onToggleMonitoring = {
                                        if (!isMonitoring) {
                                            val hasCamera = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                                            val hasAudio = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                            if (!hasCamera || !hasAudio) {
                                                hasPermissions = false
                                                return@DashboardScreen
                                            }
                                            val intent = Intent(context, MonitoringService::class.java)
                                            context.startForegroundService(intent)
                                        }
                                        service.toggleMonitoring()
                                    },
                                useFrontCamera = useFrontCamera,
                                sessionStartTime = sessionStartTime,
                                lastGuardedTime = lastGuardedTime,
                                cooldownRemainingSeconds = cooldownRemainingSeconds,
                                cooldownSource = cooldownSource
                            )

                            val lifecycleOwner = LocalLifecycleOwner.current
                            DisposableEffect(lifecycleOwner) {
                                service.setUiActive(true)
                                onDispose {
                                    service.setUiActive(false)
                                }
                            }
                        } else {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = NeruppuOrange)
                            }
                        }
                    }
                    1 -> {
                        LogsScreen(
                            viewModel = logsViewModel,
                            onRequestDelete = { logsViewModel.requestDelete() }
                        )
                    }
                    2 -> {
                        SettingsScreen(
                            motionEnabled = motionEnabled,
                            onMotionToggle = {
                                motionEnabled = it
                                prefs.edit().putBoolean("motion_enabled", it).apply()
                            },
                            soundEnabled = soundEnabled,
                            onSoundToggle = {
                                soundEnabled = it
                                prefs.edit().putBoolean("sound_enabled", it).apply()
                            },
                            lightEnabled = lightEnabled,
                            onLightToggle = {
                                lightEnabled = it
                                prefs.edit().putBoolean("light_enabled", it).apply()
                            },
                            accelerometerEnabled = accelerometerEnabled,
                            onAccelerometerToggle = {
                                accelerometerEnabled = it
                                prefs.edit().putBoolean("accelerometer_enabled", it).apply()
                            },
                            motionSensitivity = motionSensitivity,
                            onMotionSensitivityChange = {
                                motionSensitivity = it
                                prefs.edit().putFloat("motion_sensitivity", it).apply()
                            },
                            soundThreshold = soundThreshold,
                            onSoundThresholdChange = {
                                soundThreshold = it
                                prefs.edit().putFloat("sound_threshold", it).apply()
                            },
                            pushAlerts = pushAlerts,
                            onPushAlertsToggle = {
                                pushAlerts = it
                                prefs.edit().putBoolean("push_alerts", it).apply()
                            },
                            savePhotos = savePhotos,
                            onSavePhotosToggle = {
                                savePhotos = it
                                prefs.edit().putBoolean("save_photos", it).apply()
                            },
                            flashOnAlert = flashOnAlert,
                            onFlashOnAlertToggle = {
                                flashOnAlert = it
                                prefs.edit().putBoolean("flash_on_alert", it).apply()
                            },
                            wifiEnabled = wifiEnabled,
                            onWifiToggle = {
                                wifiEnabled = it
                                prefs.edit().putBoolean("wifi_enabled", it).apply()
                            },
                            chargerEnabled = chargerEnabled,
                            onChargerToggle = {
                                chargerEnabled = it
                                prefs.edit().putBoolean("charger_enabled", it).apply()
                            },
                            lowBatteryEnabled = lowBatteryEnabled,
                            onLowBatteryToggle = {
                                lowBatteryEnabled = it
                                prefs.edit().putBoolean("low_battery_enabled", it).apply()
                            },
                            heartbeatEnabled = heartbeatEnabled,
                            onHeartbeatToggle = {
                                heartbeatEnabled = it
                                prefs.edit().putBoolean("heartbeat_enabled", it).apply()
                            },
                            monitoringEventsEnabled = monitoringEventsEnabled,
                            onMonitoringEventsToggle = {
                                monitoringEventsEnabled = it
                                prefs.edit().putBoolean("monitoring_events_enabled", it).apply()
                            },
                            heartbeatIntervalMinutes = heartbeatIntervalMinutes,
                            onHeartbeatIntervalChange = {
                                heartbeatIntervalMinutes = it
                                prefs.edit().putInt("heartbeat_interval_minutes", it).apply()
                            },
                            alertCooldownSeconds = alertCooldownSeconds,
                            onAlertCooldownChange = {
                                alertCooldownSeconds = it
                                prefs.edit().putInt("alert_cooldown_seconds", it).apply()
                            }
                        )
                    }
                }
            }
        }
    }
}
