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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.havenapp.neruppu.core.ui.theme.*
import org.havenapp.neruppu.domain.util.NtfyConfig

data class TestStatus(
    val success: Boolean,
    val error: String? = null
)

enum class IntegrationType {
    TELEGRAM, MATRIX, NTFY
}

data class IntegrationField(
    val label: String,
    val placeholder: String,
    val value: String,
    val onValueChange: (String) -> Unit,
    val isPassword: Boolean = false,
    val helperText: String? = null
)

data class NtfyPopupExtras(
    val attachMedia: Boolean,
    val onAttachMediaChange: (Boolean) -> Unit,
    val onGenerateTopic: () -> Unit,
    val onCopyTopic: () -> Unit,
    val canCopyTopic: Boolean
)

interface IntegrationConfigUiState {
    val isSaved: Boolean
    val isLoading: Boolean
    val testStatus: TestStatus?
}

interface IntegrationConfigActions {
    fun saveConfig(): Boolean
    fun testConnection()
    fun sendMockMessage()
}

@Composable
fun IntegrationConfigPopup(
    integrationType: IntegrationType,
    isVisible: Boolean,
    onDismiss: () -> Unit,
    uiState: IntegrationConfigUiState,
    actions: IntegrationConfigActions,
    fields: List<IntegrationField>,
    descriptionText: String,
    ntfyExtras: NtfyPopupExtras? = null,
    showMockMessage: Boolean = true,
    testButtonLabel: String = "Test connection",
    mockButtonLabel: String = "Send mock alert"
) {
    if (!isVisible) return

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = when (integrationType) {
                    IntegrationType.TELEGRAM -> "Telegram alerts"
                    IntegrationType.MATRIX -> "Matrix alerts"
                    IntegrationType.NTFY -> "ntfy alerts"
                },
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                fields.forEach { field ->
                    IntegrationFieldInput(field)
                }

                if (integrationType == IntegrationType.NTFY && ntfyExtras != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = ntfyExtras.onGenerateTopic,
                            modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 44.dp),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, NeruppuOrange),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeruppuOrange)
                        ) {
                            Text("Generate random topic", fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = ntfyExtras.onCopyTopic,
                            enabled = ntfyExtras.canCopyTopic,
                            modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 44.dp),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, NeruppuOrange),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeruppuOrange)
                        ) {
                            Text("Copy topic", fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Text(
                        text = NtfyConfig.TOPIC_HELP,
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 16.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Attach media",
                                color = TextPrimary,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Photo, video clip and audio",
                                color = TextSecondary,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(
                            checked = ntfyExtras.attachMedia,
                            onCheckedChange = ntfyExtras.onAttachMediaChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = NeruppuOrange,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = BackgroundSecondary,
                                uncheckedBorderColor = BorderTertiary
                            )
                        )
                    }
                    Text(
                        text = NtfyConfig.MEDIA_WARNING,
                        color = NeruppuOrange,
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 16.sp
                    )
                    Text(
                        text = NtfyConfig.SERVER_LIMITS_HELP,
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 16.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { if (actions.saveConfig()) onDismiss() },
                        modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 44.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeruppuOrange)
                    ) {
                        Text("Save Config", fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = { actions.testConnection() },
                        modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 44.dp),
                        enabled = uiState.isSaved && !uiState.isLoading,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeruppuOrange),
                        border = BorderStroke(1.dp, if (uiState.isSaved && !uiState.isLoading) NeruppuOrange else BorderTertiary)
                    ) {
                        if (uiState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = NeruppuOrange,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(testButtonLabel, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (uiState.isSaved && showMockMessage) {
                    Button(
                        onClick = { actions.sendMockMessage() },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                        enabled = !uiState.isLoading,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeruppuGreen)
                    ) {
                        if (uiState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(mockButtonLabel, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                uiState.testStatus?.let { status ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (status.success) NeruppuGreen.copy(alpha = 0.1f) else NeruppuRed.copy(alpha = 0.1f),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (status.success) Icons.Default.CheckCircle else Icons.Default.Error,
                            contentDescription = null,
                            tint = if (status.success) NeruppuGreen else NeruppuRed,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (status.success) "Connection successful" else status.error ?: "Connection failed",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (status.success) NeruppuGreen else NeruppuRed,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (!uiState.isSaved) {
                    Text(
                        text = descriptionText,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        lineHeight = 16.sp
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = TextSecondary)
            }
        },
        containerColor = Color.White,
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
private fun IntegrationFieldInput(field: IntegrationField) {
    val isVisibleState = remember(field.label) { mutableStateOf(false) }
    val isVisible = if (field.isPassword) isVisibleState.value else true

    Column(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = field.value,
            onValueChange = field.onValueChange,
            label = { Text(field.label, color = TextSecondary) },
            placeholder = { Text(field.placeholder) },
            singleLine = true,
            visualTransformation = if (field.isPassword && !isVisible) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
            trailingIcon = if (field.isPassword) {
                {
                    IconButton(onClick = { isVisibleState.value = !isVisibleState.value }) {
                        Icon(
                            imageVector = if (isVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (isVisible) "Hide token" else "Show token",
                            tint = TextSecondary
                        )
                    }
                }
            } else {
                null
            },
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
        field.helperText?.let { helper ->
            Text(
                text = helper,
                color = TextSecondary,
                style = MaterialTheme.typography.bodySmall,
                lineHeight = 16.sp,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )
        }
    }
}