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
import androidx.fragment.app.FragmentActivity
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
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Lifecycle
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
import org.havenapp.neruppu.domain.repository.AuthProtectionRepository
import org.havenapp.neruppu.domain.repository.DeletePasswordRepository
import org.havenapp.neruppu.service.MonitoringService
import org.havenapp.neruppu.ui.features.dashboard.DashboardScreen
import org.havenapp.neruppu.ui.features.logs.LogsScreen
import org.havenapp.neruppu.ui.features.logs.LogsViewModel
import org.havenapp.neruppu.ui.features.permission.PermissionScreen
import org.havenapp.neruppu.ui.features.settings.SettingsScreen
import org.havenapp.neruppu.ui.features.settings.PasswordField
import org.havenapp.neruppu.ui.features.settings.PasswordManagementDialog
import org.havenapp.neruppu.ui.security.AUTH_INVALID_CODE_MESSAGE
import org.havenapp.neruppu.ui.security.BiometricAuth
import javax.inject.Inject
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var deletePasswordRepository: DeletePasswordRepository

    @Inject
    lateinit var authProtectionRepository: AuthProtectionRepository

    private var stopAuthRequest by mutableIntStateOf(0)

    private val monitoringService = mutableStateOf<MonitoringService?>(null)
    private var isBound = false
    private var hasPermissions by mutableStateOf(false)

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(className: ComponentName?, service: IBinder?) {
            val binder = service as MonitoringService.LocalBinder
            monitoringService.value = binder.getService()
            isBound = true
        }

        override fun onServiceDisconnected(arg0: ComponentName?) {
            monitoringService.value = null
            isBound = false
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                if (!isBound) {
                    bindService(Intent(this@MainActivity, MonitoringService::class.java), this, BIND_AUTO_CREATE)
                }
            }, 2000)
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
        if (!isBound) {
            bindService(Intent(this, MonitoringService::class.java), connection, BIND_AUTO_CREATE)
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
        super.onDestroy()
        if (isBound) {
            unbindService(connection)
            isBound = false
        }
    }

    private fun handleStopAuthIntent(intent: Intent?) {
        if (intent?.action == MonitoringService.ACTION_STOP_GUARDING_AUTH) {
            stopAuthRequest++
            intent.action = null
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleStopAuthIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { !hasPermissions }
        super.onCreate(savedInstanceState)
        handleStopAuthIntent(intent)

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
        var useFrontCamera by remember { mutableStateOf(prefs.getBoolean("use_front_camera", false)) }

        val stopAuthRequestToken = stopAuthRequest
        var pendingStopAfterAuth by remember { mutableStateOf(false) }
        var showStopCodeDialog by remember { mutableStateOf(false) }
        var stopCode by remember { mutableStateOf("") }
        var showEventsCodeDialog by remember { mutableStateOf(false) }
        var eventsCode by remember { mutableStateOf("") }

        val performVerifiedStop: () -> Unit = {
            val currentService = monitoringService.value
            if (currentService != null) {
                if (currentService.isMonitoring.value) currentService.toggleMonitoring()
            } else {
                pendingStopAfterAuth = true
            }
        }

        val requestStopAuthentication: () -> Unit = {
            val protected = deletePasswordRepository.hasPassword() &&
                authProtectionRepository.protectStopping
            if (!protected) {
                performVerifiedStop()
            } else {
                val activity = context as? FragmentActivity
                if (activity != null && authProtectionRepository.useBiometric && BiometricAuth.isAvailable(context)) {
                    BiometricAuth.authenticate(
                        activity = activity,
                        title = "Verify to stop guarding",
                        subtitle = "Confirm your fingerprint to stop Neruppu"
                    ) { result ->
                        when (result) {
                            BiometricAuth.Result.Authenticated -> performVerifiedStop()
                            BiometricAuth.Result.UseCode -> {
                                stopCode = ""
                                showStopCodeDialog = true
                            }
                            BiometricAuth.Result.Cancelled -> Unit
                        }
                    }
                } else {
                    stopCode = ""
                    showStopCodeDialog = true
                }
            }
        }

        val requestEventsAuthentication: () -> Unit = {
            val protectedEvents = deletePasswordRepository.hasPassword() &&
                authProtectionRepository.protectEvents
            if (!protectedEvents) {
                selectedTab = 1
            } else {
                val activity = context as? FragmentActivity
                if (activity != null && authProtectionRepository.useBiometric && BiometricAuth.isAvailable(context)) {
                    BiometricAuth.authenticate(
                        activity = activity,
                        title = "Verify to view past events",
                        subtitle = "Confirm your fingerprint to view past events"
                    ) { result ->
                        when (result) {
                            BiometricAuth.Result.Authenticated -> selectedTab = 1
                            BiometricAuth.Result.UseCode -> {
                                eventsCode = ""
                                showEventsCodeDialog = true
                            }
                            BiometricAuth.Result.Cancelled -> Unit
                        }
                    }
                } else {
                    eventsCode = ""
                    showEventsCodeDialog = true
                }
            }
        }

        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_STOP && selectedTab == 1 &&
                    deletePasswordRepository.hasPassword() && authProtectionRepository.protectEvents
                ) {
                    selectedTab = 0
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        LaunchedEffect(stopAuthRequestToken) {
            if (stopAuthRequestToken > 0) {
                selectedTab = 0
                requestStopAuthentication()
            }
        }

        LaunchedEffect(monitoringService.value, pendingStopAfterAuth) {
            val currentService = monitoringService.value
            if (pendingStopAfterAuth && currentService != null) {
                if (currentService.isMonitoring.value) currentService.toggleMonitoring()
                pendingStopAfterAuth = false
            }
        }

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
                        onClick = { requestEventsAuthentication() },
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
                                            service.toggleMonitoring()
                                        } else {
                                            requestStopAuthentication()
                                        }
                                    },
                                useFrontCamera = useFrontCamera,
                                sessionStartTime = sessionStartTime,
                                lastGuardedTime = lastGuardedTime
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
                            }
                        )
                    }
                }

                if (showStopCodeDialog) {
                    PasswordManagementDialog(
                        title = "Verify code",
                        description = "Enter your code to stop guarding. If you cancel, guarding continues.",
                        fields = listOf(
                            PasswordField(
                                label = "Code",
                                value = stopCode,
                                onValueChange = { stopCode = it.filter(Char::isDigit) },
                                isPassword = true,
                                digitsOnly = true
                            )
                        ),
                        confirmText = "Verify",
                        isVisible = showStopCodeDialog,
                        onConfirm = {
                            if (deletePasswordRepository.verifyPassword(stopCode)) {
                                showStopCodeDialog = false
                                stopCode = ""
                                performVerifiedStop()
                            } else {
                                android.widget.Toast.makeText(
                                    context,
                                    AUTH_INVALID_CODE_MESSAGE,
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        onDismiss = {
                            showStopCodeDialog = false
                            stopCode = ""
                        }
                    )
                }

                if (showEventsCodeDialog) {
                    PasswordManagementDialog(
                        title = "Verify code",
                        description = "Enter your code to view past events. If you cancel, events stay hidden.",
                        fields = listOf(
                            PasswordField(
                                label = "Code",
                                value = eventsCode,
                                onValueChange = { eventsCode = it.filter(Char::isDigit) },
                                isPassword = true,
                                digitsOnly = true
                            )
                        ),
                        confirmText = "Verify",
                        isVisible = showEventsCodeDialog,
                        onConfirm = {
                            if (deletePasswordRepository.verifyPassword(eventsCode)) {
                                showEventsCodeDialog = false
                                eventsCode = ""
                                selectedTab = 1
                            } else {
                                android.widget.Toast.makeText(
                                    context,
                                    AUTH_INVALID_CODE_MESSAGE,
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        onDismiss = {
                            showEventsCodeDialog = false
                            eventsCode = ""
                        }
                    )
                }
            }
        }
    }
}
