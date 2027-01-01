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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import org.havenapp.neruppu.core.ui.theme.BackgroundPrimary
import org.havenapp.neruppu.core.ui.theme.BackgroundSecondary
import org.havenapp.neruppu.core.ui.theme.BorderTertiary
import org.havenapp.neruppu.core.ui.theme.NeruppuAmber
import org.havenapp.neruppu.core.ui.theme.NeruppuBlue
import org.havenapp.neruppu.core.ui.theme.NeruppuGreen
import org.havenapp.neruppu.core.ui.theme.NeruppuOrange
import org.havenapp.neruppu.core.ui.theme.NeruppuRed
import org.havenapp.neruppu.core.ui.theme.NeruppuTheme
import org.havenapp.neruppu.core.ui.theme.TextPrimary
import org.havenapp.neruppu.core.ui.theme.TextSecondary
import org.havenapp.neruppu.domain.model.SensorCapabilities
import org.havenapp.neruppu.domain.util.SensorSensitivity
import org.havenapp.neruppu.ui.components.ScreenHeader
import org.havenapp.neruppu.ui.components.SensorCard
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    motionEnabled: Boolean,
    onMotionToggle: (Boolean) -> Unit,
    soundEnabled: Boolean,
    onSoundToggle: (Boolean) -> Unit,
    lightEnabled: Boolean,
    onLightToggle: (Boolean) -> Unit,
    cameraSensitivityPercent: Int,
    onCameraSensitivityChange: (Int) -> Unit,
    microphoneSensitivityPercent: Int,
    onMicrophoneSensitivityChange: (Int) -> Unit,
    lightSensitivityPercent: Int = SensorSensitivity.DEFAULT_SENSITIVITY_PERCENT,
    onLightSensitivityChange: (Int) -> Unit = {},
    pushAlerts: Boolean,
    onPushAlertsToggle: (Boolean) -> Unit,
    savePhotos: Boolean,
    onSavePhotosToggle: (Boolean) -> Unit,
    capabilities: SensorCapabilities = SensorCapabilities(),
    calibrationAvailable: Boolean = false,
    calibrationActive: Boolean = false,
    onCalibrationToggle: (Boolean) -> Unit = {},
    isMonitoring: Boolean = false,
    motionLevel: Double = 0.0,
    audioLevel: Float = 0f,
    motionThresholdPercent: Float = 15f,
    audioThresholdRms: Float = 200f,
    lightLevel: Float = 0f,
    lightDeltaLux: Float = 0f,
    lightThresholdLux: Float = SensorSensitivity.MIN_LIGHT_CHANGE_LUX,
    telegramViewModel: TelegramSettingsViewModel = hiltViewModel(),
    matrixViewModel: MatrixSettingsViewModel = hiltViewModel(),
    deletePasswordViewModel: DeletePasswordSettingsViewModel = hiltViewModel()
) {

    val telegramUiState by telegramViewModel.uiState.collectAsState()
    val matrixUiState by matrixViewModel.uiState.collectAsState()
    val deletePasswordUiState by deletePasswordViewModel.uiState.collectAsState()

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
                    if (capabilities.hasCamera) {
                        SettingRow(
                            icon = Icons.Default.CameraAlt,
                            label = "Motion detection",
                            subLabel = "CameraX analysis",
                            checked = motionEnabled,
                            onCheckedChange = onMotionToggle
                        )
                    }
                    if (capabilities.hasMicrophone) {
                        SettingRow(
                            icon = Icons.Default.Mic,
                            label = "Acoustic monitor",
                            subLabel = "Mic level tracking",
                            checked = soundEnabled,
                            onCheckedChange = onSoundToggle
                        )
                    }
                    if (capabilities.hasLight) {
                        SettingRow(
                            icon = Icons.Default.WbSunny,
                            label = "Luminosity",
                            subLabel = "Ambient light sensor",
                            checked = lightEnabled,
                            onCheckedChange = onLightToggle
                        )
                    }
                }

                val showCameraSensitivity = capabilities.hasCamera && motionEnabled
                val showMicrophoneSensitivity = capabilities.hasMicrophone && soundEnabled
                val showLightSensitivity = capabilities.hasLight && lightEnabled
                if (showCameraSensitivity || showMicrophoneSensitivity || showLightSensitivity) {
                    SectionTitle("Sensitivity")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BackgroundSecondary, RoundedCornerShape(12.dp))
                            .border(0.5.dp, BorderTertiary, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        if (showCameraSensitivity) {
                            SliderWrap(
                                label = "Camera: higher = more sensitive",
                                value = cameraSensitivityPercent / 100f,
                                onValueChange = { onCameraSensitivityChange((it * 100).roundToInt().coerceIn(0, 100)) },
                                displayValue = "$cameraSensitivityPercent %",
                                color = NeruppuOrange
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            SensitivityPresets(
                                currentPercent = cameraSensitivityPercent,
                                onValueChange = onCameraSensitivityChange
                            )
                        }
                        if (showCameraSensitivity && showMicrophoneSensitivity) {
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                        if (showMicrophoneSensitivity) {
                            SliderWrap(
                                label = "Microphone: higher = more sensitive",
                                value = microphoneSensitivityPercent / 100f,
                                onValueChange = { onMicrophoneSensitivityChange((it * 100).roundToInt().coerceIn(0, 100)) },
                                displayValue = "$microphoneSensitivityPercent %",
                                color = NeruppuBlue
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            SensitivityPresets(
                                currentPercent = microphoneSensitivityPercent,
                                onValueChange = onMicrophoneSensitivityChange
                            )
                        }
                        if (showLightSensitivity) {
                            if (showCameraSensitivity || showMicrophoneSensitivity) {
                                Spacer(modifier = Modifier.height(14.dp))
                            }
                            SliderWrap(
                                label = "Light: higher = more sensitive",
                                value = lightSensitivityPercent / 100f,
                                onValueChange = { onLightSensitivityChange((it * 100).roundToInt().coerceIn(0, 100)) },
                                displayValue = "$lightSensitivityPercent %",
                                color = NeruppuAmber
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            SensitivityPresets(
                                currentPercent = lightSensitivityPercent,
                                onValueChange = onLightSensitivityChange
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedButton(
                            onClick = { onCalibrationToggle(!calibrationActive) },
                            enabled = calibrationAvailable,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (calibrationAvailable) NeruppuOrange else BorderTertiary
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeruppuOrange)
                        ) {
                            Icon(
                                imageVector = if (calibrationActive) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (calibrationActive) "Stop test" else "Test sensitivity",
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (calibrationActive) {
                            Spacer(modifier = Modifier.height(10.dp))
                            val calibrationCards = buildList {
                                if (capabilities.hasCamera && motionEnabled) {
                                    val ratio = if (motionThresholdPercent > 0f) {
                                        motionLevel.toFloat() / motionThresholdPercent
                                    } else 0f
                                    add(
                                        CalibrationCardData(
                                            icon = Icons.Default.CameraAlt,
                                            name = "Motion",
                                            value = calibrationThresholdText(ratio),
                                            progress = (ratio / 2f).coerceIn(0f, 1f),
                                            color = NeruppuOrange
                                        )
                                    )
                                }
                                if (capabilities.hasMicrophone && soundEnabled) {
                                    val ratio = if (audioThresholdRms > 0f) {
                                        audioLevel / audioThresholdRms
                                    } else 0f
                                    add(
                                        CalibrationCardData(
                                            icon = Icons.Default.Mic,
                                            name = "Sound",
                                            value = calibrationThresholdText(ratio),
                                            progress = (ratio / 2f).coerceIn(0f, 1f),
                                            color = NeruppuBlue
                                        )
                                    )
                                }
                                if (capabilities.hasLight && lightEnabled) {
                                    val ratio = if (lightThresholdLux > 0f) {
                                        lightDeltaLux / lightThresholdLux
                                    } else 0f
                                    add(
                                        CalibrationCardData(
                                            icon = Icons.Default.WbSunny,
                                            name = "Luminosity",
                                            value = when {
                                                ratio >= 1f -> "Threshold reached"
                                                ratio <= 0.01f -> "Stable"
                                                else -> "${(ratio * 100f).roundToInt()}% of threshold"
                                            },
                                            progress = (ratio / 2f).coerceIn(0f, 1f),
                                            color = NeruppuAmber
                                        )
                                    )
                                }
                            }
                            if (calibrationCards.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    calibrationCards.chunked(2).forEach { rowCards ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            rowCards.forEach { card ->
                                                SensorCard(
                                                    icon = card.icon,
                                                    name = card.name,
                                                    value = card.value,
                                                    progress = card.progress,
                                                    color = card.color,
                                                    thresholdFraction = 0.5f,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            if (rowCards.size == 1 && calibrationCards.size > 1) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                            if (capabilities.hasLight && lightEnabled) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Current light: ${lightLevel.roundToInt()} lx",
                                    color = TextSecondary,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "Triggers after a ${lightThresholdLux.roundToInt()} lx change",
                                    color = TextSecondary,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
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

                SectionTitle("Log deletion")
                DeletePasswordManagementRow(
                    hasPassword = deletePasswordUiState.hasPassword,
                    onSetClick = { showSetupPasswordDialog = true },
                    onChangeClick = { showChangePasswordDialog = true },
                    onRemoveClick = { showRemovePasswordDialog = true }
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
        title = "Set delete password",
        description = "This password is required every time logs and media are cleared.",
        fields = listOf(
            PasswordField(
                label = "New password",
                value = setupNewPassword,
                onValueChange = { setupNewPassword = it },
                isPassword = true
            ),
            PasswordField(
                label = "Confirm password",
                value = setupConfirmPassword,
                onValueChange = { setupConfirmPassword = it },
                isPassword = true
            )
        ),
        confirmText = "Set password",
        isVisible = showSetupPasswordDialog,
        onConfirm = {
            deletePasswordViewModel.setPassword(setupNewPassword, setupConfirmPassword) {
                showSetupPasswordDialog = false
                setupNewPassword = ""
                setupConfirmPassword = ""
            }
        },
        onDismiss = {
            showSetupPasswordDialog = false
            setupNewPassword = ""
            setupConfirmPassword = ""
        }
    )

    PasswordManagementDialog(
        title = "Change delete password",
        description = "Enter the current password, then set the new password.",
        fields = listOf(
            PasswordField(
                label = "Current password",
                value = changeCurrentPassword,
                onValueChange = { changeCurrentPassword = it },
                isPassword = true
            ),
            PasswordField(
                label = "New password",
                value = changeNewPassword,
                onValueChange = { changeNewPassword = it },
                isPassword = true
            ),
            PasswordField(
                label = "Confirm password",
                value = changeConfirmPassword,
                onValueChange = { changeConfirmPassword = it },
                isPassword = true
            )
        ),
        confirmText = "Change password",
        isVisible = showChangePasswordDialog,
        onConfirm = {
            deletePasswordViewModel.changePassword(changeCurrentPassword, changeNewPassword, changeConfirmPassword) {
                showChangePasswordDialog = false
                changeCurrentPassword = ""
                changeNewPassword = ""
                changeConfirmPassword = ""
            }
        },
        onDismiss = {
            showChangePasswordDialog = false
            changeCurrentPassword = ""
            changeNewPassword = ""
            changeConfirmPassword = ""
        }
    )

    PasswordManagementDialog(
        title = "Remove delete password",
        description = "Removing this password will block log and media deletion until a new password is set.",
        fields = listOf(
            PasswordField(
                label = "Current password",
                value = removeCurrentPassword,
                onValueChange = { removeCurrentPassword = it },
                isPassword = true
            )
        ),
        confirmText = "Remove password",
        isVisible = showRemovePasswordDialog,
        onConfirm = {
            deletePasswordViewModel.removePassword(removeCurrentPassword) {
                showRemovePasswordDialog = false
                removeCurrentPassword = ""
            }
        },
        onDismiss = {
            showRemovePasswordDialog = false
            removeCurrentPassword = ""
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
fun DeletePasswordManagementRow(
    hasPassword: Boolean,
    onSetClick: () -> Unit,
    onChangeClick: () -> Unit,
    onRemoveClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(BackgroundSecondary, RoundedCornerShape(12.dp))
            .border(0.5.dp, BorderTertiary, RoundedCornerShape(12.dp))
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Default.Shield,
            contentDescription = null,
            tint = if (hasPassword) NeruppuGreen else TextSecondary,
            modifier = Modifier.size(24.dp)
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                "Delete password",
                color = TextPrimary,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                if (hasPassword) "Required before clearing events and media" else "Set a password to enable clearing",
                color = TextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = onSetClick,
            enabled = !hasPassword,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NeruppuOrange)
        ) {
            Text("Set", fontWeight = FontWeight.SemiBold)
        }
        Button(
            onClick = onChangeClick,
            enabled = hasPassword,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NeruppuBlue)
        ) {
            Text("Change", fontWeight = FontWeight.SemiBold)
        }
        OutlinedButton(
            onClick = onRemoveClick,
            enabled = hasPassword,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeruppuRed),
            border = androidx.compose.foundation.BorderStroke(1.dp, if (hasPassword) NeruppuRed else BorderTertiary)
        ) {
            Text("Remove", fontWeight = FontWeight.SemiBold)
        }
    }
}

data class PasswordField(
    val label: String,
    val value: String,
    val onValueChange: (String) -> Unit,
    val isPassword: Boolean = true
)

@Composable
fun PasswordManagementDialog(
    title: String,
    description: String,
    fields: List<PasswordField>,
    confirmText: String,
    isVisible: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!isVisible) return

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
                fields.forEach { field ->
                    OutlinedTextField(
                        value = field.value,
                        onValueChange = field.onValueChange,
                        label = { Text(field.label, color = TextSecondary) },
                        singleLine = true,
                        visualTransformation = if (field.isPassword) PasswordVisualTransformation() else VisualTransformation.None,
                        modifier = Modifier.fillMaxWidth(),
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
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = fields.all { it.value.isNotBlank() },
                shape = RoundedCornerShape(8.dp),
                colors = if (confirmText == "Remove password") {
                    ButtonDefaults.buttonColors(containerColor = NeruppuRed)
                } else {
                    ButtonDefaults.buttonColors(containerColor = NeruppuOrange)
                }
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
private fun SensitivityPresets(
    currentPercent: Int,
    onValueChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(25 to "Low", 50 to "Balanced", 75 to "High").forEach { (value, label) ->
            val selected = currentPercent == value
            Surface(
                onClick = { onValueChange(value) },
                shape = RoundedCornerShape(16.dp),
                color = if (selected) NeruppuOrange else Color.Transparent,
                border = if (selected) null else androidx.compose.foundation.BorderStroke(1.dp, BorderTertiary),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = label,
                    color = if (selected) Color.White else TextSecondary,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }
        }
        TextButton(
            onClick = { onValueChange(50) },
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
        ) {
            Text(
                text = "Reset",
                color = TextSecondary,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

private data class CalibrationCardData(
    val icon: ImageVector,
    val name: String,
    val value: String,
    val progress: Float,
    val color: Color
)

private fun calibrationThresholdText(ratio: Float): String =
    if (ratio >= 1f) "Threshold reached" else "${(ratio * 100f).roundToInt()}% of threshold"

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
            Text(
                text = label,
                color = TextSecondary,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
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
            cameraSensitivityPercent = 50,
            onCameraSensitivityChange = {},
            microphoneSensitivityPercent = 50,
            onMicrophoneSensitivityChange = {},
            pushAlerts = true,
            onPushAlertsToggle = {},
            savePhotos = true,
            onSavePhotosToggle = {}
        )
    }
}
