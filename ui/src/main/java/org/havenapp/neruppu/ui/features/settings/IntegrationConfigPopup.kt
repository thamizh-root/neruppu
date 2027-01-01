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
    TELEGRAM, MATRIX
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
    descriptionText: String
) {
    if (!isVisible) return

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = when (integrationType) {
                    IntegrationType.TELEGRAM -> "Telegram Alerts"
                    IntegrationType.MATRIX -> "Matrix Alerts"
                },
                style = MaterialTheme.typography.headlineSmall,
                color = Neruppu.colors.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                fields.forEach { field ->
                    OutlinedTextField(
                        value = field.value,
                        onValueChange = field.onValueChange,
                        label = { Text(field.label, color = Neruppu.colors.textSecondary) },
                        placeholder = { Text(field.placeholder) },
                        singleLine = true,
                        visualTransformation = if (field.isPassword) PasswordVisualTransformation() else VisualTransformation.None,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Neruppu.colors.textPrimary,
                            unfocusedTextColor = Neruppu.colors.textPrimary,
                            cursorColor = Neruppu.colors.orange,
                            focusedBorderColor = Neruppu.colors.orange,
                            unfocusedBorderColor = Neruppu.colors.border,
                            unfocusedContainerColor = Neruppu.colors.surfaceElevated,
                            focusedContainerColor = Neruppu.colors.surfaceElevated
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
                        colors = ButtonDefaults.buttonColors(containerColor = Neruppu.colors.orange)
                    ) {
                        Text("Save Config", fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = { actions.testConnection() },
                        modifier = Modifier.weight(1f),
                        enabled = uiState.isSaved && !uiState.isLoading,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Neruppu.colors.orange),
                        border = BorderStroke(1.dp, if (uiState.isSaved && !uiState.isLoading) Neruppu.colors.orange else Neruppu.colors.border)
                    ) {
                        if (uiState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Neruppu.colors.orange,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Test", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (uiState.isSaved) {
                    Button(
                        onClick = { actions.sendMockMessage() },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !uiState.isLoading,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Neruppu.colors.green)
                    ) {
                        if (uiState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Neruppu.colors.onGreen,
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
                                if (status.success) Neruppu.colors.green.copy(alpha = 0.1f) else Neruppu.colors.red.copy(alpha = 0.1f),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (status.success) Icons.Default.CheckCircle else Icons.Default.Error,
                            contentDescription = null,
                            tint = if (status.success) Neruppu.colors.green else Neruppu.colors.red,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (status.success) "Connection successful" else status.error ?: "Connection failed",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (status.success) Neruppu.colors.green else Neruppu.colors.red,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (!uiState.isSaved) {
                    Text(
                        text = descriptionText,
                        style = MaterialTheme.typography.bodySmall,
                        color = Neruppu.colors.textSecondary,
                        lineHeight = 16.sp
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = Neruppu.colors.textSecondary)
            }
        },
        containerColor = Neruppu.colors.surfaceElevated,
        shape = RoundedCornerShape(16.dp)
    )
}