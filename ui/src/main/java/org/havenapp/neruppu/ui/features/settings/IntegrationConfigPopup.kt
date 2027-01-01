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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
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

data class TestStatus(
    val success: Boolean,
    val error: String? = null
)

enum class IntegrationType {
    TELEGRAM, MATRIX, SMS
}

data class IntegrationField(
    val label: String,
    val placeholder: String,
    val value: String,
    val onValueChange: (String) -> Unit,
    val isPassword: Boolean = false
)

interface IntegrationConfigUiState {
    val isSaved: Boolean
    val isLoading: Boolean
    val testStatus: TestStatus?
}

interface IntegrationConfigActions {
    fun saveConfig()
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
    warningText: String? = null,
    onOpenSettings: (() -> Unit)? = null
) {
    if (!isVisible) return

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = when (integrationType) {
                    IntegrationType.TELEGRAM -> "Telegram Alerts"
                    IntegrationType.MATRIX -> "Matrix Alerts"
                    IntegrationType.SMS -> "SMS Alerts"
                },
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                fields.forEach { field ->
                    OutlinedTextField(
                        value = field.value,
                        onValueChange = field.onValueChange,
                        label = { Text(field.label, color = TextSecondary) },
                        placeholder = { Text(field.placeholder) },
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { actions.saveConfig() },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeruppuOrange)
                    ) {
                        Text(
                            if (integrationType == IntegrationType.SMS) "Save config" else "Save Config",
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    OutlinedButton(
                        onClick = { actions.testConnection() },
                        modifier = Modifier.weight(1f),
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
                            Text(
                                if (integrationType == IntegrationType.SMS) "Test SMS" else "Test",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (uiState.isSaved && integrationType != IntegrationType.SMS) {
                    Button(
                        onClick = { actions.sendMockMessage() },
                        modifier = Modifier.fillMaxWidth(),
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
                            Text("Send Mock Message", fontWeight = FontWeight.SemiBold)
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
                            text = if (status.success) {
                                if (integrationType == IntegrationType.SMS) "Test SMS sent!" else "Connection successful"
                            } else {
                                status.error ?: "Connection failed"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (status.success) NeruppuGreen else NeruppuRed,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    if (!status.success && onOpenSettings != null) {
                        TextButton(
                            onClick = onOpenSettings,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text(
                                "Open app settings",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                if (!uiState.isSaved || integrationType == IntegrationType.SMS) {
                    Text(
                        text = descriptionText,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        lineHeight = 16.sp
                    )
                }

                if (warningText != null) {
                    Text(
                        text = warningText,
                        style = MaterialTheme.typography.bodySmall,
                        color = NeruppuRed,
                        lineHeight = 16.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(NeruppuRed.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                            .padding(10.dp)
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