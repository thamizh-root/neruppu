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

package org.havenapp.neruppu.ui.features.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Surface
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.fragment.app.FragmentActivity
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.coroutines.delay
import org.havenapp.neruppu.ui.security.BiometricAuth
import org.havenapp.neruppu.core.ui.theme.BackgroundPrimary
import org.havenapp.neruppu.core.ui.theme.BackgroundSecondary
import org.havenapp.neruppu.core.ui.theme.BorderTertiary
import org.havenapp.neruppu.core.ui.theme.NeruppuBlue
import org.havenapp.neruppu.core.ui.theme.NeruppuGreen
import org.havenapp.neruppu.core.ui.theme.NeruppuOrange
import org.havenapp.neruppu.core.ui.theme.NeruppuRed
import org.havenapp.neruppu.core.ui.theme.NeruppuTheme
import org.havenapp.neruppu.core.ui.theme.TextPrimary
import org.havenapp.neruppu.core.ui.theme.TextSecondary
import org.havenapp.neruppu.ui.components.ScreenHeader
import org.havenapp.neruppu.ui.security.AUTH_INVALID_CODE_MESSAGE

private const val AUTH_SETTINGS_UNLOCK_TIMEOUT_MS = 60_000L

@Composable
fun SettingsScreen(
    motionEnabled: Boolean,
    onMotionToggle: (Boolean) -> Unit,
    soundEnabled: Boolean,
    onSoundToggle: (Boolean) -> Unit,
    lightEnabled: Boolean,
    onLightToggle: (Boolean) -> Unit,
    motionSensitivity: Float,
    onMotionSensitivityChange: (Float) -> Unit,
    soundThreshold: Float,
    onSoundThresholdChange: (Float) -> Unit,
    pushAlerts: Boolean,
    onPushAlertsToggle: (Boolean) -> Unit,
    savePhotos: Boolean,
    onSavePhotosToggle: (Boolean) -> Unit,
    telegramViewModel: TelegramSettingsViewModel = hiltViewModel(),
    matrixViewModel: MatrixSettingsViewModel = hiltViewModel(),
    deletePasswordViewModel: DeletePasswordSettingsViewModel = hiltViewModel()
) {

    val telegramUiState by telegramViewModel.uiState.collectAsState()
    val matrixUiState by matrixViewModel.uiState.collectAsState()
    val deletePasswordUiState by deletePasswordViewModel.uiState.collectAsState()
    val context = LocalContext.current

    val snackbarHostState = remember { SnackbarHostState() }

    var showTelegramConfig by remember { mutableStateOf(false) }
    var showMatrixConfig by remember { mutableStateOf(false) }
    var showSetupPasswordDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showRemovePasswordDialog by remember { mutableStateOf(false) }

    var setupNewPassword by remember { mutableStateOf("") }
    var setupConfirmPassword by remember { mutableStateOf("") }
    var changeCurrentPassword by remember { mutableStateOf("") }
    var changeNewPassword by remember { mutableStateOf("") }
    var changeConfirmPassword by remember { mutableStateOf("") }
    var removeCurrentPassword by remember { mutableStateOf("") }

    var authSectionExpanded by remember { mutableStateOf(false) }
    var authSectionUnlockedUntil by remember { mutableLongStateOf(0L) }
    var authLockRemainingSeconds by remember { mutableIntStateOf(0) }
    var showAuthCodeDialog by remember { mutableStateOf(false) }
    var authCode by remember { mutableStateOf("") }

    val lockAuthSection: () -> Unit = {
        authSectionExpanded = false
        authSectionUnlockedUntil = 0L
        authLockRemainingSeconds = 0
        showAuthCodeDialog = false
        authCode = ""
        showSetupPasswordDialog = false
        showChangePasswordDialog = false
        showRemovePasswordDialog = false
        setupNewPassword = ""
        setupConfirmPassword = ""
        changeCurrentPassword = ""
        changeNewPassword = ""
        changeConfirmPassword = ""
        removeCurrentPassword = ""
    }
    val unlockAuthSection: () -> Unit = {
        authSectionUnlockedUntil = System.currentTimeMillis() + AUTH_SETTINGS_UNLOCK_TIMEOUT_MS
        authSectionExpanded = true
        showAuthCodeDialog = false
        authCode = ""
    }
    val isAuthUnlocked: () -> Boolean = {
        System.currentTimeMillis() < authSectionUnlockedUntil
    }
    val requestAuthSectionAccess: () -> Unit = {
        if (!deletePasswordUiState.hasPassword) {
            authSectionExpanded = true
        } else {
            val activity = context as? FragmentActivity
            if (activity != null && deletePasswordUiState.useBiometric && BiometricAuth.isAvailable(context)) {
                BiometricAuth.authenticate(
                    activity = activity,
                    title = "Verify to change authentication",
                    subtitle = "Confirm your fingerprint to change protected settings"
                ) { result ->
                    when (result) {
                        BiometricAuth.Result.Authenticated -> unlockAuthSection()
                        BiometricAuth.Result.UseCode -> {
                            authCode = ""
                            showAuthCodeDialog = true
                        }
                        BiometricAuth.Result.Cancelled -> Unit
                    }
                }
            } else {
                authCode = ""
                showAuthCodeDialog = true
            }
        }
    }

    LaunchedEffect(authSectionExpanded, authSectionUnlockedUntil) {
        if (authSectionExpanded && authSectionUnlockedUntil > 0L) {
            while (true) {
                val remaining = authSectionUnlockedUntil - System.currentTimeMillis()
                if (remaining <= 0L) {
                    lockAuthSection()
                    break
                }
                authLockRemainingSeconds = ((remaining + 999L) / 1000L).toInt()
                delay(500)
            }
        } else {
            authLockRemainingSeconds = 0
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && authSectionExpanded) {
                lockAuthSection()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(deletePasswordUiState.successMessage, deletePasswordUiState.errorMessage) {
        val message = deletePasswordUiState.successMessage ?: deletePasswordUiState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = message,
            duration = SnackbarDuration.Short
        )
        deletePasswordViewModel.clearMessages()
    }

    val telegramFields = listOf(
        IntegrationField(
            label = "Bot Token",
            placeholder = "123456:ABC-DEF...",
            value = telegramUiState.botToken,
            onValueChange = telegramViewModel::onTokenChange,
            isPassword = true
        ),
        IntegrationField(
            label = "Chat ID",
            placeholder = "123456789",
            value = telegramUiState.chatId,
            onValueChange = telegramViewModel::onChatIdChange
        )
    )

    val matrixFields = listOf(
        IntegrationField(
            label = "Homeserver URL",
            placeholder = "https://matrix.org",
            value = matrixUiState.homeserverUrl,
            onValueChange = matrixViewModel::onHomeserverChange
        ),
        IntegrationField(
            label = "Room ID",
            placeholder = "!abc123:matrix.org",
            value = matrixUiState.roomId,
            onValueChange = matrixViewModel::onRoomIdChange
        ),
        IntegrationField(
            label = "Access Token",
            placeholder = "syt_...",
            value = matrixUiState.accessToken,
            onValueChange = matrixViewModel::onTokenChange,
            isPassword = true
        )
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = BackgroundPrimary,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ScreenHeader(title = "Settings")

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp)
            ) {
                SectionTitle("Sensors")
                SettingsList {
                    SettingRow(
                        icon = Icons.Default.CameraAlt,
                        label = "Motion detection",
                        subLabel = "CameraX analysis",
                        checked = motionEnabled,
                        onCheckedChange = onMotionToggle
                    )
                    SettingRow(
                        icon = Icons.Default.Mic,
                        label = "Acoustic monitor",
                        subLabel = "Mic level tracking",
                        checked = soundEnabled,
                        onCheckedChange = onSoundToggle
                    )
                    SettingRow(
                        icon = Icons.Default.WbSunny,
                        label = "Luminosity",
                        subLabel = "Ambient light sensor",
                        checked = lightEnabled,
                        onCheckedChange = onLightToggle
                    )
                }

                SectionTitle("Sensitivity")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BackgroundSecondary, RoundedCornerShape(12.dp))
                        .border(0.5.dp, BorderTertiary, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    SliderWrap(
                        label = "Motion threshold",
                        value = motionSensitivity,
                        onValueChange = onMotionSensitivityChange,
                        displayValue = if (motionSensitivity < 0.3f) "Low" else if (motionSensitivity < 0.7f) "Medium" else "High",
                        color = NeruppuOrange
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    SliderWrap(
                        label = "Sound threshold",
                        value = soundThreshold,
                        onValueChange = onSoundThresholdChange,
                        displayValue = "${(soundThreshold * 100).toInt()} dB",
                        color = NeruppuBlue
                    )
                }

                SectionTitle("Notifications")
                SettingsList {
                    SettingRow(
                        icon = Icons.Default.Notifications,
                        label = "Push alerts",
                        subLabel = "On every event",
                        checked = pushAlerts,
                        onCheckedChange = onPushAlertsToggle
                    )
                    SettingRow(
                        icon = Icons.Default.Photo,
                        label = "Save photos",
                        subLabel = "On motion trigger",
                        checked = savePhotos,
                        onCheckedChange = onSavePhotosToggle
                    )
                }

                SectionTitle("Security")
                AuthenticationSection(
                    hasCode = deletePasswordUiState.hasPassword,
                    protectClearing = deletePasswordUiState.protectClearing,
                    protectStopping = deletePasswordUiState.protectStopping,
                    protectEvents = deletePasswordUiState.protectEvents,
                    useBiometric = deletePasswordUiState.useBiometric,
                    expanded = authSectionExpanded,
                    unlockedSecondsRemaining = authLockRemainingSeconds,
                    onToggleExpanded = {
                        if (authSectionExpanded) lockAuthSection() else requestAuthSectionAccess()
                    },
                    onSetCode = { showSetupPasswordDialog = true },
                    onChangeCode = {
                        if (isAuthUnlocked()) showChangePasswordDialog = true else lockAuthSection()
                    },
                    onRemoveCode = {
                        if (isAuthUnlocked()) showRemovePasswordDialog = true else lockAuthSection()
                    },
                    onProtectClearingChange = { enabled ->
                        if (isAuthUnlocked()) deletePasswordViewModel.setProtectClearing(enabled) else lockAuthSection()
                    },
                    onProtectStoppingChange = { enabled ->
                        if (isAuthUnlocked()) deletePasswordViewModel.setProtectStopping(enabled) else lockAuthSection()
                    },
                    onProtectEventsChange = { enabled ->
                        if (isAuthUnlocked()) deletePasswordViewModel.setProtectEvents(enabled) else lockAuthSection()
                    },
                    onUseBiometricChange = { enabled ->
                        if (isAuthUnlocked()) deletePasswordViewModel.setUseBiometric(enabled) else lockAuthSection()
                    }
                )

                SectionTitle("Integrations")
                SettingsList {
                    IntegrationSettingRow(
                        icon = Icons.Default.Send,
                        label = "Telegram Alerts",
                        isConfigured = telegramUiState.isSaved,
                        onClick = { showTelegramConfig = true }
                    )
                    IntegrationSettingRow(
                        icon = Icons.Default.Message,
                        label = "Matrix Alerts",
                        isConfigured = matrixUiState.isSaved,
                        onClick = { showMatrixConfig = true }
                    )
                }
            }
        }
    }

    PasswordManagementDialog(
        title = "Set code",
        description = "Use a numeric code to prevent unauthorized access.",
        fields = listOf(
            PasswordField(
                label = "New code",
                value = setupNewPassword,
                onValueChange = { setupNewPassword = it },
                isPassword = true,
                digitsOnly = true
            ),
            PasswordField(
                label = "Confirm code",
                value = setupConfirmPassword,
                onValueChange = { setupConfirmPassword = it },
                isPassword = true,
                digitsOnly = true
            )
        ),
        confirmText = "Set code",
        isVisible = showSetupPasswordDialog,
        onConfirm = {
            deletePasswordViewModel.setPassword(setupNewPassword, setupConfirmPassword) { success ->
                showSetupPasswordDialog = false
                setupNewPassword = ""
                setupConfirmPassword = ""
                if (success) unlockAuthSection()
            }
        },
        onDismiss = {
            showSetupPasswordDialog = false
            setupNewPassword = ""
            setupConfirmPassword = ""
        }
    )

    PasswordManagementDialog(
        title = "Change code",
        description = "Choose a new numeric code.",
        fields = listOf(
            PasswordField(
                label = "New code",
                value = changeNewPassword,
                onValueChange = { changeNewPassword = it },
                isPassword = true,
                digitsOnly = true
            ),
            PasswordField(
                label = "Confirm code",
                value = changeConfirmPassword,
                onValueChange = { changeConfirmPassword = it },
                isPassword = true,
                digitsOnly = true
            )
        ),
        confirmText = "Change code",
        isVisible = showChangePasswordDialog,
        onConfirm = {
            deletePasswordViewModel.changePasswordAuthenticated(changeNewPassword, changeConfirmPassword) { success ->
                showChangePasswordDialog = false
                changeNewPassword = ""
                changeConfirmPassword = ""
                if (success) unlockAuthSection()
            }
        },
        onDismiss = {
            showChangePasswordDialog = false
            changeNewPassword = ""
            changeConfirmPassword = ""
        }
    )

    PasswordManagementDialog(
        title = "Remove code",
        description = "Removing your code will turn off clearing, stopping and past events protection.",
        fields = emptyList(),
        confirmText = "Remove code",
        destructive = true,
        isVisible = showRemovePasswordDialog,
        onConfirm = {
            deletePasswordViewModel.removePasswordAuthenticated { success ->
                showRemovePasswordDialog = false
                if (success) lockAuthSection()
            }
        },
        onDismiss = {
            showRemovePasswordDialog = false
        }
    )

    PasswordManagementDialog(
        title = "Verify code",
        description = "Enter your code to change authentication settings.",
        fields = listOf(
            PasswordField(
                label = "Code",
                value = authCode,
                onValueChange = { authCode = it.filter(Char::isDigit) },
                isPassword = true,
                digitsOnly = true
            )
        ),
        confirmText = "Verify",
        isVisible = showAuthCodeDialog,
        onConfirm = {
            if (deletePasswordViewModel.verifyCode(authCode)) {
                unlockAuthSection()
            } else {
                authCode = ""
                android.widget.Toast.makeText(
                    context,
                    AUTH_INVALID_CODE_MESSAGE,
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        },
        onDismiss = {
            showAuthCodeDialog = false
            authCode = ""
        }
    )

    IntegrationConfigPopup(
        integrationType = IntegrationType.TELEGRAM,
        isVisible = showTelegramConfig,
        onDismiss = { showTelegramConfig = false },
        uiState = telegramUiState,
        actions = telegramViewModel,
        fields = telegramFields,
        descriptionText = "Provide Telegram bot credentials to receive real-time alerts. Use @BotFather to create a bot."
    )

    IntegrationConfigPopup(
        integrationType = IntegrationType.MATRIX,
        isVisible = showMatrixConfig,
        onDismiss = { showMatrixConfig = false },
        uiState = matrixUiState,
        actions = matrixViewModel,
        fields = matrixFields,
        descriptionText = "Provide Matrix credentials to receive real-time alerts on other devices."
    )
}

@Composable
fun AuthenticationSection(
    hasCode: Boolean,
    protectClearing: Boolean,
    protectStopping: Boolean,
    protectEvents: Boolean,
    useBiometric: Boolean,
    expanded: Boolean,
    unlockedSecondsRemaining: Int,
    onToggleExpanded: () -> Unit,
    onSetCode: () -> Unit,
    onChangeCode: () -> Unit,
    onRemoveCode: () -> Unit,
    onProtectClearingChange: (Boolean) -> Unit,
    onProtectStoppingChange: (Boolean) -> Unit,
    onProtectEventsChange: (Boolean) -> Unit,
    onUseBiometricChange: (Boolean) -> Unit
) {
    val protectedAreas = buildList {
        if (protectClearing) add("clearing")
        if (protectStopping) add("stopping")
        if (protectEvents) add("past events")
    }
    val summary = when {
        !hasCode -> "Prevent unauthorized access with a code"
        protectedAreas.isEmpty() -> "Code set · No protection"
        protectedAreas.size == 1 -> "Protects ${protectedAreas.first()}"
        else -> "Protects " +
            protectedAreas.dropLast(1).joinToString(", ") +
            " and " + protectedAreas.last()
    }

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggleExpanded() }
                .background(BackgroundSecondary, RoundedCornerShape(12.dp))
                .border(0.5.dp, BorderTertiary, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Lock,
                contentDescription = null,
                tint = if (hasCode) NeruppuGreen else TextSecondary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Authentication",
                    color = TextPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    summary,
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Icon(
                if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (expanded) "Collapse authentication" else "Expand authentication",
                tint = TextSecondary,
                modifier = Modifier.size(22.dp)
            )
        }

        if (expanded) {
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BackgroundSecondary, RoundedCornerShape(12.dp))
                    .border(0.5.dp, BorderTertiary, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "USE FOR",
                        color = TextSecondary,
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.1.sp,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    if (unlockedSecondsRemaining > 0) {
                        Text(
                            "Locks in ${unlockedSecondsRemaining}s",
                            color = NeruppuOrange,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                }
                AuthScopeRow(
                    icon = Icons.Default.DeleteSweep,
                    title = "Clearing logs and media",
                    hint = "Prevent unauthorized clearing of logs and media",
                    checked = protectClearing,
                    enabled = hasCode,
                    onCheckedChange = onProtectClearingChange
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(BorderTertiary)
                )
                AuthScopeRow(
                    icon = Icons.Default.Stop,
                    title = "Stopping guarding",
                    hint = "Prevent unauthorized stopping of guarding",
                    checked = protectStopping,
                    enabled = hasCode,
                    onCheckedChange = onProtectStoppingChange
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(BorderTertiary)
                )
                AuthScopeRow(
                    icon = Icons.Default.Visibility,
                    title = "Accessing past events",
                    hint = "Prevent unauthorized access to past events",
                    checked = protectEvents,
                    enabled = hasCode,
                    onCheckedChange = onProtectEventsChange
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .height(0.5.dp)
                        .background(BorderTertiary)
                )
                if (hasCode) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Code",
                                color = TextPrimary,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onChangeCode,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeruppuOrange)
                        ) {
                            Text("Change code", fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = onRemoveCode,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeruppuRed),
                            border = androidx.compose.foundation.BorderStroke(1.dp, NeruppuRed)
                        ) {
                            Text("Remove code", fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else {
                    Button(
                        onClick = onSetCode,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeruppuOrange)
                    ) {
                        Text("Set code", fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFFF3EC), RoundedCornerShape(8.dp))
                        .clickable(enabled = hasCode) { onUseBiometricChange(!useBiometric) }
                        .alpha(if (hasCode) 1f else 0.55f)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Fingerprint,
                        contentDescription = null,
                        tint = NeruppuOrange,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Use fingerprint",
                            color = TextPrimary,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            when {
                                !hasCode -> "Set a code first to choose what to protect."
                                useBiometric -> "Fingerprint is used first when available. Otherwise enter your code."
                                else -> "Fingerprint is off. Enter your code to verify protected actions."
                            },
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 16.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Checkbox(
                        checked = useBiometric,
                        onCheckedChange = onUseBiometricChange,
                        enabled = hasCode,
                        modifier = Modifier.scale(0.85f),
                        colors = CheckboxDefaults.colors(
                            checkedColor = NeruppuOrange,
                            uncheckedColor = TextSecondary,
                            checkmarkColor = Color.White
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthScopeRow(
    icon: ImageVector,
    title: String,
    hint: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .alpha(if (enabled) 1f else 0.55f)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                color = TextPrimary,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                hint,
                color = TextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier.scale(0.8f),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = NeruppuOrange,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = BackgroundSecondary,
                uncheckedBorderColor = BorderTertiary
            )
        )
    }
}

data class PasswordField(
    val label: String,
    val value: String,
    val onValueChange: (String) -> Unit,
    val isPassword: Boolean = true,
    val digitsOnly: Boolean = false
)

@Composable
private fun PasswordFieldInput(
    field: PasswordField,
    focusRequester: FocusRequester? = null
) {
    var passwordVisible by remember(field.label) { mutableStateOf(false) }

    OutlinedTextField(
        value = field.value,
        onValueChange = { newValue ->
            field.onValueChange(if (field.digitsOnly) newValue.filter(Char::isDigit) else newValue)
        },
        label = { Text(field.label, color = TextSecondary) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (field.digitsOnly) KeyboardType.NumberPassword else KeyboardType.Password
        ),
        visualTransformation = if (field.isPassword && !passwordVisible) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        trailingIcon = if (field.isPassword) {
            {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (passwordVisible) "Hide password" else "Show password",
                        tint = TextSecondary
                    )
                }
            }
        } else {
            null
        },
        modifier = Modifier
            .fillMaxWidth()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier),
        shape = RoundedCornerShape(8.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            cursorColor = NeruppuOrange,
            focusedBorderColor = NeruppuOrange,
            unfocusedBorderColor = BorderTertiary,
            unfocusedContainerColor = Color.White,
            focusedContainerColor = Color.White
        )
    )
}

@Composable
fun PasswordManagementDialog(
    title: String,
    description: String,
    fields: List<PasswordField>,
    confirmText: String,
    isVisible: Boolean,
    destructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!isVisible) return

    val firstFieldFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        delay(150)
        runCatching { firstFieldFocusRequester.requestFocus() }
        keyboardController?.show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                fields.forEachIndexed { index, field ->
                    PasswordFieldInput(
                        field = field,
                        focusRequester = if (index == 0) firstFieldFocusRequester else null
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = fields.all { it.value.isNotBlank() },
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (destructive) NeruppuRed else NeruppuOrange
                )
            ) {
                Text(confirmText, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
        containerColor = Color.White,
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
fun IntegrationSettingRow(
    icon: ImageVector,
    label: String,
    isConfigured: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .background(BackgroundSecondary, RoundedCornerShape(12.dp))
            .border(0.5.dp, BorderTertiary, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (isConfigured) NeruppuGreen else TextSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, color = TextPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                if (isConfigured) "Configured" else "Not configured",
                color = if (isConfigured) NeruppuGreen else TextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Icon(
            Icons.Default.ChevronRight,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        color = TextSecondary,
        style = MaterialTheme.typography.labelMedium,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
    )
}

@Composable
fun SettingsList(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = content
    )
}

@Composable
fun SettingRow(
    icon: ImageVector,
    label: String,
    subLabel: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(BackgroundSecondary, RoundedCornerShape(12.dp))
            .border(0.5.dp, BorderTertiary, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, color = TextPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subLabel, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        }
        androidx.compose.material3.Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = androidx.compose.material3.SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = NeruppuOrange,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = BackgroundSecondary,
                uncheckedBorderColor = BorderTertiary
            ),
            modifier = Modifier.scale(0.8f)
        )
    }
}

@Composable
fun SliderWrap(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    displayValue: String,
    color: Color
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = TextSecondary, style = MaterialTheme.typography.labelMedium)
            Text(displayValue, color = color, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium)
        }
        androidx.compose.material3.Slider(
            value = value,
            onValueChange = onValueChange,
            colors = androidx.compose.material3.SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = color,
                inactiveTrackColor = BorderTertiary
            ),
            modifier = Modifier.height(24.dp)
        )
    }
}

@Preview(showBackground = true)
@Composable
fun SettingsScreenPreview() {
    NeruppuTheme {
        SettingsScreen(
            motionEnabled = true,
            onMotionToggle = {},
            soundEnabled = true,
            onSoundToggle = {},
            lightEnabled = false,
            onLightToggle = {},
            motionSensitivity = 0.5f,
            onMotionSensitivityChange = {},
            soundThreshold = 0.6f,
            onSoundThresholdChange = {},
            pushAlerts = true,
            onPushAlertsToggle = {},
            savePhotos = true,
            onSavePhotosToggle = {}
        )
    }
}
