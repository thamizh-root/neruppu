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

package org.havenapp.neruppu.ui.features.logs

import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.core.content.FileProvider
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import coil.compose.rememberAsyncImagePainter
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.havenapp.neruppu.core.ui.theme.*
import org.havenapp.neruppu.domain.model.Event
import org.havenapp.neruppu.domain.model.SensorType
import org.havenapp.neruppu.domain.model.UploadStatus
import org.havenapp.neruppu.ui.R
import org.havenapp.neruppu.ui.security.BiometricAuth
import org.havenapp.neruppu.ui.components.ScreenHeader
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogsScreen(
    viewModel: LogsViewModel,
    onRequestDelete: () -> Unit
) {
    val pagingItems = viewModel.events.collectAsLazyPagingItems()
    val selectedFilter by viewModel.filter.collectAsState()
    val deleteState by viewModel.deleteState.collectAsState()
    val clearingProtected = viewModel.isClearingProtected()
    val hasDeleteCode = viewModel.hasDeleteCode()
    val snackbarHostState = remember { SnackbarHostState() }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    val context = LocalContext.current

    LaunchedEffect(deleteState.showBiometricPrompt) {
        if (!deleteState.showBiometricPrompt) return@LaunchedEffect
        val activity = context as? FragmentActivity
        if (activity != null && BiometricAuth.isAvailable(context)) {
            BiometricAuth.authenticate(
                activity = activity,
                title = "Verify to clear events",
                subtitle = "Confirm your fingerprint to clear events and media"
            ) { result ->
                when (result) {
                    BiometricAuth.Result.Authenticated -> viewModel.clearLogsAfterAuth()
                    BiometricAuth.Result.UseCode -> viewModel.fallbackToPasswordDialog()
                    BiometricAuth.Result.Cancelled -> viewModel.cancelBiometricAuth()
                }
            }
        } else {
            viewModel.fallbackToPasswordDialog()
        }
    }

    LaunchedEffect(deleteState.deleteMessage) {
        val message = deleteState.deleteMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = when (message) {
                LogsDeleteMessage.Success -> "Events and media cleared"
                is LogsDeleteMessage.Error -> message.text
            },
            duration = SnackbarDuration.Short
        )
        viewModel.clearDeleteMessage()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = BackgroundPrimary,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 4.dp)
        ) {
            ScreenHeader(title = "Events") {
                IconButton(onClick = { showDeleteDialog = true }) {
                    Icon(
                        Icons.Default.DeleteSweep,
                        contentDescription = "Clear all",
                        tint = TextSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            if (showDeleteDialog) {
                DeleteConfirmationDialog(
                    protectionEnabled = clearingProtected,
                    hasCode = hasDeleteCode,
                    onConfirm = {
                        onRequestDelete()
                        showDeleteDialog = false
                    },
                    onDismiss = { showDeleteDialog = false }
                )
            }

            if (deleteState.showPasswordDialog) {
                DeletePasswordDialog(
                    password = password,
                    onPasswordChange = { password = it },
                    onConfirm = {
                        viewModel.clearLogs(password)
                        password = ""
                    },
                    onDismiss = {
                        viewModel.hidePasswordDialog()
                        password = ""
                    },
                    isLoading = deleteState.isDeleting
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EventTag("All", active = selectedFilter == "All", onClick = { viewModel.setFilter("All") })
                EventTag("Motion", active = selectedFilter == "Motion", onClick = { viewModel.setFilter("Motion") })
                EventTag("Sound", active = selectedFilter == "Sound", onClick = { viewModel.setFilter("Sound") })
                EventTag("Light", active = selectedFilter == "Light", onClick = { viewModel.setFilter("Light") })
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(pagingItems.itemCount) { index ->
                    pagingItems[index]?.let { event ->
                        EventItem(event)
                    }
                }

                pagingItems.apply {
                    if (loadState.refresh is LoadState.Loading) {
                        item {
                            Box(Modifier.fillParentMaxSize(), Alignment.Center) {
                                CircularProgressIndicator(color = NeruppuOrange)
                            }
                        }
                    } else if (itemCount == 0) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillParentMaxSize()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.neruppu_brand_logo),
                                    contentDescription = null,
                                    tint = BorderTertiary,
                                    modifier = Modifier.size(100.dp)
                                )
                                Spacer(modifier = Modifier.height(24.dp))
                                Text(
                                    "No events recorded",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "When sensors are triggered during monitoring, events will be listed here.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    lineHeight = 20.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EventTag(text: String, active: Boolean = false, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (active) NeruppuOrange else Color.Transparent,
        border = if (active) null else BorderStroke(1.dp, BorderTertiary),
        modifier = Modifier.height(36.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Text(
                text = text,
                color = if (active) Color.White else TextSecondary,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
            )
        }
    }
}

@Composable
fun EventItem(event: Event) {
    var expanded by remember { mutableStateOf(false) }
    val timeFormatter = DateTimeFormatter.ofPattern("hh:mm a").withZone(ZoneId.systemDefault())
    val (color, icon) = when (event.sensorType) {
        SensorType.CAMERA_MOTION -> NeruppuOrange to Icons.Default.CameraAlt
        SensorType.MICROPHONE -> NeruppuBlue to Icons.Default.Mic
        SensorType.LIGHT -> NeruppuAmber to Icons.Default.WbSunny
        else -> NeruppuGreen to Icons.Default.OpenWith
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BackgroundSecondary, RoundedCornerShape(12.dp))
            .border(0.5.dp, BorderTertiary, RoundedCornerShape(12.dp))
            .clickable { expanded = !expanded }
            .animateContentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(color.copy(alpha = 0.1f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when(event.sensorType) {
                        SensorType.CAMERA_MOTION -> "Motion detected"
                        SensorType.MICROPHONE -> "Loud noise burst"
                        SensorType.LIGHT -> "Light change"
                        else -> event.sensorType.name
                    },
                    color = TextPrimary,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = timeFormatter.format(event.timestamp),
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    if (event.mediaUri != null) {
                        IconIndicator(Icons.Default.Image, NeruppuOrange)
                    } else if (event.audioUri != null) {
                        IconIndicator(Icons.Default.AudioFile, NeruppuBlue)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    when (event.uploadStatus) {
                        UploadStatus.PENDING -> IconIndicator(Icons.Default.Schedule, NeruppuAmber)
                        UploadStatus.UPLOADED -> IconIndicator(Icons.Default.CheckCircle, NeruppuGreen)
                        UploadStatus.FAILED -> IconIndicator(Icons.Default.Error, NeruppuRed)
                    }
                }
            }

            IconButton(onClick = { expanded = !expanded }, modifier = Modifier.size(24.dp)) {
                Icon(
                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (expanded) {
            val mediaExists = event.mediaUri?.let { File(Uri.parse(it).path ?: "").exists() } ?: false
            val audioExists = event.audioUri?.let { File(Uri.parse(it).path ?: "").exists() } ?: false

            if (mediaExists && event.mediaUri != null) {
                Image(
                    painter = rememberAsyncImagePainter(event.mediaUri),
                    contentDescription = "Event Photo",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black),
                    contentScale = ContentScale.Fit
                )
                Spacer(modifier = Modifier.height(12.dp))
            } else if (event.mediaUri != null && event.uploadStatus == UploadStatus.UPLOADED && !mediaExists) {
                DeletedMediaPlaceholder("Image uploaded and deleted locally")
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (audioExists && event.audioUri != null) {
                AudioPlayer(uriString = event.audioUri!!)
                Spacer(modifier = Modifier.height(12.dp))
            } else if (event.audioUri != null && event.uploadStatus == UploadStatus.UPLOADED && !audioExists) {
                DeletedMediaPlaceholder("Audio uploaded and deleted locally")
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (event.sensorType == SensorType.MICROPHONE) {
                Waveform(color = NeruppuBlue)
                Spacer(modifier = Modifier.height(8.dp))
            }

            val detailMeta = when(event.sensorType) {
                SensorType.CAMERA_MOTION -> "High confidence motion detected via CameraX analysis."
                SensorType.MICROPHONE -> "Sound level exceeded threshold."
                SensorType.LIGHT -> "Ambient light shifted significantly."
                else -> "Sensor trigger event."
            }
            Text(detailMeta, color = TextSecondary, style = MaterialTheme.typography.bodySmall)

            Column(modifier = Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (event.mediaUri != null || event.audioUri != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (event.mediaUri != null) {
                            Icon(Icons.Default.Image, null, modifier = Modifier.size(14.dp), tint = NeruppuOrange)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Photo", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                        if (event.audioUri != null) {
                            Icon(Icons.Default.AudioFile, null, modifier = Modifier.size(14.dp), tint = NeruppuBlue)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Audio", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                when (event.uploadStatus) {
                    UploadStatus.PENDING -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Schedule, null, modifier = Modifier.size(14.dp), tint = NeruppuAmber)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Pending upload", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    UploadStatus.UPLOADED -> {
                        val targetText = when (event.uploadTarget) {
                            "TELEGRAM" -> "Uploaded to Telegram"
                            "MATRIX" -> "Uploaded to Matrix"
                            else -> "Uploaded"
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CloudDone, null, modifier = Modifier.size(14.dp), tint = NeruppuGreen)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(targetText, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    UploadStatus.FAILED -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Error, null, modifier = Modifier.size(14.dp), tint = NeruppuRed)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Upload failed", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AudioPlayer(uriString: String) {
    val context = LocalContext.current
    var isPlaying by remember { mutableStateOf(false) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var duration by remember { mutableIntStateOf(0) }
    var currentPosition by remember { mutableIntStateOf(0) }
    var isReleased by remember { mutableStateOf(false) }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            val mp = mediaPlayer
            if (mp != null && mp.isPlaying) {
                currentPosition = mp.currentPosition
            } else if (mp != null && !mp.isPlaying) {
                break
            }
            delay(100)
        }
    }

    DisposableEffect(uriString) {
        onDispose {
            isReleased = true
            try {
                mediaPlayer?.release()
            } catch (_: Exception) {
            }
            mediaPlayer = null
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = Color(0xFFF0F0F0),
                shape = RoundedCornerShape(24.dp)
            )
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        IconButton(
            onClick = {
                if (isPlaying) {
                    mediaPlayer?.pause()
                    isPlaying = false
                } else {
                    try {
                        if (mediaPlayer == null) {
                            val uri = Uri.parse(uriString)
                            val contentUri = if (uri.scheme == "file") {
                                val file = File(uri.path ?: "")
                                FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    file
                                )
                            } else {
                                uri
                            }
                            val player = MediaPlayer().apply {
                                setDataSource(context, contentUri)
                                setOnPreparedListener {
                                    if (!isReleased && mediaPlayer == this@apply) {
                                        duration = this.duration
                                        start()
                                        isPlaying = true
                                    }
                                }
                                setOnCompletionListener {
                                    isPlaying = false
                                    currentPosition = 0
                                    seekTo(0)
                                }
                                setOnErrorListener { _, _, _ ->
                                    isReleased = true
                                    try {
                                        release()
                                    } catch (_: Exception) {
                                    }
                                    mediaPlayer = null
                                    true
                                }
                                prepareAsync()
                            }
                            mediaPlayer = player
                        } else if (!isReleased) {
                            mediaPlayer?.start()
                            isPlaying = true
                        }
                    } catch (e: Exception) {
                        Log.e("LogsScreen", "Error playing audio", e)
                        try {
                            mediaPlayer?.release()
                        } catch (_: Exception) {
                        }
                        mediaPlayer = null
                    }
                }
            },
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = null,
                tint = Color(0xFF555555),
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.width(4.dp))

        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            Slider(
                value = if (duration > 0) currentPosition.toFloat() else 0f,
                onValueChange = {
                    currentPosition = it.toInt()
                    mediaPlayer?.seekTo(it.toInt())
                },
                valueRange = 0f..(if (duration > 0) duration.toFloat() else 1f),
                modifier = Modifier.fillMaxWidth().height(32.dp),
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFF075E54),
                    activeTrackColor = Color(0xFF075E54),
                    inactiveTrackColor = Color(0xFFCCCCCC)
                )
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = formatTime(if (isPlaying) currentPosition else duration),
            fontSize = 11.sp,
            color = Color(0xFF666666),
            modifier = Modifier.padding(end = 8.dp)
        )
    }
}

fun formatTime(ms: Int): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}

@Composable
fun DeleteConfirmationDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    protectionEnabled: Boolean = false,
    hasCode: Boolean = false
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Clear all events and media?",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "This will permanently remove all recorded security events and their media files from this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Text(
                    deletionProtectionMessage(protectionEnabled, hasCode),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = NeruppuRed),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Continue", fontWeight = FontWeight.Bold)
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

private fun deletionProtectionMessage(protectionEnabled: Boolean, hasCode: Boolean): String = when {
    protectionEnabled -> "You will be asked to verify your fingerprint or your code before anything is deleted."
    hasCode -> "Authentication protection is off for clearing. You can enable it in Settings → Security → Authentication."
    else -> "You can protect this action with authentication in Settings → Security → Authentication."
}

@Composable
fun DeletePasswordDialog(
    password: String,
    onPasswordChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isLoading: Boolean
) {
    AlertDialog(
        onDismissRequest = if (isLoading) { {} } else onDismiss,
        title = {
            Text(
                "Verify code",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Enter your code to remove all events and media files.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { newValue -> onPasswordChange(newValue.filter(Char::isDigit)) },
                    label = { Text("Code", color = TextSecondary) },
                    singleLine = true,
                    enabled = !isLoading,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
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
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = password.isNotBlank() && !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = NeruppuOrange),
                shape = RoundedCornerShape(8.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("Clear All", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading
            ) {
                Text("Cancel", color = TextSecondary)
            }
        },
        containerColor = Color.White,
        shape = RoundedCornerShape(16.dp)
    )
}

@Preview(showBackground = true)
@Composable
fun LogsScreenPreview() {
}

@Preview(showBackground = true)
@Composable
fun LogsScreenEmptyPreview() {
}

@Preview
@Composable
fun DeleteConfirmationDialogPreview() {
    NeruppuTheme {
        DeleteConfirmationDialog(onConfirm = {}, onDismiss = {})
    }
}

@Composable
fun DeletedMediaPlaceholder(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFF5F5F5), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = Icons.Default.CloudDone,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            color = TextSecondary,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
fun IconIndicator(icon: ImageVector, tint: Color) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .background(tint.copy(alpha = 0.12f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(14.dp)
        )
    }
}

@Composable
fun Waveform(color: Color) {
    Row(
        modifier = Modifier
            .padding(vertical = 8.dp)
            .height(20.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val heights = listOf(4, 9, 16, 18, 11, 7, 14, 6, 3)
        heights.forEach { h ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(h.dp)
                    .background(color, RoundedCornerShape(2.dp))
            )
        }
    }
}
